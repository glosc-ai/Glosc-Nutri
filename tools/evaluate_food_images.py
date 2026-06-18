#!/usr/bin/env python3
"""Batch-evaluate Glosc Nutri food image recognition samples."""

from __future__ import annotations

import argparse
import base64
import datetime as dt
import json
import mimetypes
import os
from pathlib import Path
import sys
import urllib.error
import urllib.request


DEFAULT_ENDPOINT = "https://one.gloscai.com/v1"
DEFAULT_MODEL = "google/gemini-3-flash"
ROOT = Path(__file__).resolve().parents[1]
DEFAULT_MANIFEST = ROOT / "test-images" / "food-recognition" / "manifest.json"
DEFAULT_OUTPUT_DIR = ROOT / "test-images" / "food-recognition"


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Send local food images to an OpenAI-compatible vision endpoint and score expected food keywords."
    )
    parser.add_argument("--manifest", type=Path, default=DEFAULT_MANIFEST)
    parser.add_argument("--output-dir", type=Path, default=DEFAULT_OUTPUT_DIR)
    parser.add_argument("--endpoint", default=os.getenv("NUTRI_ENDPOINT", DEFAULT_ENDPOINT))
    parser.add_argument("--model", default=os.getenv("NUTRI_MODEL", DEFAULT_MODEL))
    parser.add_argument("--api-key", default=os.getenv("NUTRI_API_KEY") or os.getenv("OPENAI_API_KEY"))
    parser.add_argument("--limit", type=int, default=0, help="Only evaluate the first N images.")
    parser.add_argument("--timeout", type=int, default=90)
    return parser.parse_args()


def normalize_endpoint(endpoint: str) -> str:
    endpoint = endpoint.strip().rstrip("/") or DEFAULT_ENDPOINT
    if endpoint.endswith("/chat/completions"):
        endpoint = endpoint[: -len("/chat/completions")]
    if endpoint.endswith("/models"):
        endpoint = endpoint[: -len("/models")]
    return endpoint


def image_to_data_url(path: Path) -> str:
    mime_type = mimetypes.guess_type(path.name)[0] or "image/jpeg"
    encoded = base64.b64encode(path.read_bytes()).decode("ascii")
    return f"data:{mime_type};base64,{encoded}"


def nutrition_prompt() -> str:
    return """
你将收到一张食物图片。

任务：
1. 识别图片中的食物。
2. 输出食物条目列表。
3. 每个条目输出：
   - name: 使用Simplified Chinese的食物名
   - weight: 估算份量克数，数字
   - calories/protein/fat/carbs: 当前份量的总营养值，数字，不要单位
4. 输出一句简短饮食建议。

规则：如果用户没有提供主食，默认用米饭作为主食。

只返回合法 JSON，不要 Markdown，不要解释。格式：
{
  "items": [
    {"name": "米饭", "weight": 150, "calories": 174, "protein": 3.9, "fat": 0.5, "carbs": 38.2}
  ],
  "suggestion": "..."
}
""".strip()


def build_payload(model: str, data_url: str) -> dict:
    return {
        "model": model,
        "temperature": 0.2,
        "max_tokens": 1200,
        "response_format": {"type": "json_object"},
        "messages": [
            {
                "role": "system",
                "content": "You are a nutritionist AI that converts meal photos into structured nutrition data. Always respond in Simplified Chinese. Return only valid JSON.",
            },
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": nutrition_prompt()},
                    {"type": "image_url", "image_url": {"url": data_url}},
                ],
            },
        ],
    }


def post_json(url: str, api_key: str, payload: dict, timeout: int) -> dict:
    body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    request = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "Authorization": f"Bearer {api_key.strip()}",
            "Content-Type": "application/json; charset=utf-8",
            "Accept": "application/json",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        detail = error.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {error.code}: {detail}") from error


def extract_message_content(response: dict) -> str:
    choices = response.get("choices") or []
    if not choices:
        raise RuntimeError("AI response has no choices")
    content = (choices[0].get("message") or {}).get("content")
    if isinstance(content, str):
        return content
    if isinstance(content, list):
        return "".join(part.get("text", "") for part in content if isinstance(part, dict))
    return json.dumps(content, ensure_ascii=False)


def extract_json_object(text: str) -> dict:
    stripped = text.strip()
    if stripped.startswith("```json"):
        stripped = stripped.removeprefix("```json").strip()
    if stripped.startswith("```"):
        stripped = stripped.removeprefix("```").strip()
    if stripped.endswith("```"):
        stripped = stripped.removesuffix("```").strip()
    try:
        return json.loads(stripped)
    except json.JSONDecodeError:
        start = stripped.find("{")
        end = stripped.rfind("}")
        if start >= 0 and end > start:
            return json.loads(stripped[start : end + 1])
        raise


def score_result(sample: dict, result: dict) -> dict:
    data = result.get("data") if isinstance(result.get("data"), dict) else result
    items = data.get("items") or []
    names = [str(item.get("name", "")) for item in items if isinstance(item, dict)]
    haystack = " ".join(names).casefold()
    expected = sample.get("expected_foods") or []
    matches = []
    for food in expected:
        keywords = [str(keyword).casefold() for keyword in food.get("keywords", [])]
        hit = any(keyword in haystack for keyword in keywords)
        matches.append({"label": food.get("label"), "hit": hit, "keywords": food.get("keywords", [])})
    hit_count = sum(1 for match in matches if match["hit"])
    return {
        "recognized_names": names,
        "matches": matches,
        "hit_count": hit_count,
        "expected_count": len(matches),
        "accuracy": hit_count / len(matches) if matches else 0,
    }


def main() -> int:
    args = parse_args()
    if not args.api_key:
        print("Missing API key. Set NUTRI_API_KEY or OPENAI_API_KEY, then rerun.", file=sys.stderr)
        return 2

    manifest = json.loads(args.manifest.read_text(encoding="utf-8"))
    if args.limit > 0:
        manifest = manifest[: args.limit]

    endpoint = normalize_endpoint(args.endpoint)
    url = f"{endpoint}/chat/completions"
    args.output_dir.mkdir(parents=True, exist_ok=True)

    rows = []
    for sample in manifest:
        image_path = args.manifest.parent / sample["file"]
        row = {
            "file": sample["file"],
            "expected_foods": sample.get("expected_foods", []),
            "source_url": sample.get("source_url"),
        }
        try:
            payload = build_payload(args.model, image_to_data_url(image_path))
            response = post_json(url, args.api_key, payload, args.timeout)
            parsed = extract_json_object(extract_message_content(response))
            row["result"] = parsed
            row["score"] = score_result(sample, parsed)
        except Exception as error:  # noqa: BLE001 - report per-image failures.
            row["error"] = str(error)
        rows.append(row)

        score = row.get("score", {})
        names = ", ".join(score.get("recognized_names", [])) if score else "ERROR"
        hits = f"{score.get('hit_count', 0)}/{score.get('expected_count', 0)}" if score else "0/0"
        print(f"{sample['file']:<28} {hits:<5} {names}")

    scored = [row["score"] for row in rows if "score" in row]
    hit_count = sum(score["hit_count"] for score in scored)
    expected_count = sum(score["expected_count"] for score in scored)
    summary = {
        "generated_at": dt.datetime.now(dt.timezone.utc).isoformat(),
        "endpoint": endpoint,
        "model": args.model,
        "image_count": len(rows),
        "expected_food_count": expected_count,
        "hit_count": hit_count,
        "accuracy": hit_count / expected_count if expected_count else 0,
        "rows": rows,
    }

    stamp = dt.datetime.now().strftime("%Y%m%d-%H%M%S")
    output_path = args.output_dir / f"results-{stamp}.json"
    output_path.write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\nOverall: {hit_count}/{expected_count} = {summary['accuracy']:.1%}")
    print(f"Saved: {output_path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
