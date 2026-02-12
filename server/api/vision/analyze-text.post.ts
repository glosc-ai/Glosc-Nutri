import { createError, getHeader, readBody } from "h3";
import { requireUser } from "~~/server/utils/auth";
import { generateText, Output } from "ai";
import { z } from "zod";
import { webSearch } from "@exalabs/ai-sdk";

const normalizeLocale = (raw?: string | null) => {
    const value = String(raw || "")
        .trim()
        .toLowerCase();
    if (!value) return "zh" as const;
    const primary = value.split(",")[0]?.trim() || value;
    const code = primary.split("-")[0];
    if (code === "zh") return "zh" as const;
    if (code === "en") return "en" as const;
    return "zh" as const;
};

const localeToLanguageName = (locale: "zh" | "en") =>
    locale === "zh" ? "Simplified Chinese" : "English";

export default defineEventHandler(async (event) => {
    await requireUser(event);

    const bodySchema = z.object({
        text: z.string().min(1),
        locale: z.string().optional(),
        lang: z.string().optional(),
    });

    const parsed = bodySchema.safeParse(await readBody(event));
    if (!parsed.success) {
        throw createError({ statusCode: 400, statusMessage: "Text required" });
    }

    const text = parsed.data.text.trim();
    const uiLocale = normalizeLocale(
        parsed.data.locale ??
            parsed.data.lang ??
            getHeader(event, "accept-language"),
    );
    const languageName = localeToLanguageName(uiLocale);

    const { output } = await generateText({
        model: "google/gemini-3-flash",
        system: `You are a nutritionist AI that converts textual meal descriptions into structured nutrition items. Always respond in ${languageName}.`,
        tools: {
            webSearch: webSearch(),
        },
        messages: [
            {
                role: "user",
                content: [
                    {
                        type: "text",
                        text: `The user will provide food names (possibly multiple items, with quantities/portions).

Task:
1) Parse the input into a list of food items.
2) For each item, output:
- name: the food name in ${languageName}
- weight: portion weight in grams (number). If not provided, estimate a reasonable serving size.
- calories/protein/fat/carbs: TOTAL nutrition values for the portion weight (numbers).
3) Provide a short suggestion string in ${languageName}.

Rule: If the user did not provide a staple food, default to rice as the staple.

Important:
- Return ONLY valid JSON that matches the schema.
- All numbers must be plain numbers (no units).

User input:
${text}`,
                    },
                ],
            },
        ],
        output: Output.object({
            schema: z.object({
                items: z.array(
                    z.object({
                        name: z.string(),
                        calories: z.number(),
                        protein: z.number(),
                        fat: z.number(),
                        carbs: z.number(),
                        weight: z.number(),
                    }),
                ),
                suggestion: z.string(),
            }),
        }),
    });

    return {
        success: true,
        data: output,
    };
});
