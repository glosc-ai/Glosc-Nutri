import { createError, getHeader, readBody } from "h3";
import { requireUser } from "~~/server/utils/auth";
import { generateText, Output } from "ai";
import { webSearch } from "@exalabs/ai-sdk";

import { z } from "zod";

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
        image: z.string().min(1),
        locale: z.string().optional(),
        lang: z.string().optional(),
    });

    const parsed = bodySchema.safeParse(await readBody(event));
    if (!parsed.success) {
        throw createError({ statusCode: 400, statusMessage: "Image required" });
    }

    const image = parsed.data.image.trim();
    const uiLocale = normalizeLocale(
        parsed.data.locale ??
            parsed.data.lang ??
            getHeader(event, "accept-language"),
    );
    const languageName = localeToLanguageName(uiLocale);

    // Extract base64 and mimeType from data URL
    const matches = image.match(/^data:([A-Za-z-+\/]+);base64,(.+)$/);
    const mimeType = matches?.[1] ?? "image/png";
    const base64Data = matches?.[2] ?? image;

    const content: any[] = [
        {
            type: "text",
            text: `You will be given a food image.

Task:
1) Identify the food items in the image.
2) Output a list of food items.
3) For each item, output:
- name: the food name in ${languageName}
- weight: portion weight in grams (number). If not clear, estimate a reasonable serving size.
- calories/protein/fat/carbs: TOTAL nutrition values for the portion weight (numbers)
4) Provide a short suggestion string in ${languageName}.

Rule: 如果用户没有提供主食，默认使用 米饭 作为主食 (If the user did not provide a staple food, default to rice as the staple).

Important:
- Return ONLY valid JSON that matches the schema.
- All numbers must be plain numbers (no units).`,
        },
        {
            type: "image",
            image: Buffer.from(base64Data, "base64"),
            mimeType,
        },
    ];

    const { output } = await generateText({
        model: "google/gemini-3-flash",
        system: `You are a nutritionist AI that analyzes food images and provides nutritional information and meal suggestions. Always respond in ${languageName}.`,
        messages: [
            {
                role: "user",
                content,
            },
        ],
        tools: {
            webSearch: webSearch(),
        },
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
