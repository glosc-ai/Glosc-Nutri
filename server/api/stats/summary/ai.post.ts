import { createError } from "h3";
import { generateText, Output } from "ai";
import { z } from "zod";
import { requireUser } from "~~/server/utils/auth";
import AiSummary from "~~/server/models/AiSummary";
import {
    computeStatsSummary,
    getLocaleFromEvent,
    getPeriodFromEvent,
    localeToLanguageName,
} from "~~/server/utils/statsSummary";
import { webSearch } from "@exalabs/ai-sdk";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const period = getPeriodFromEvent(event);
    const locale = getLocaleFromEvent(event);

    const gender = String(user?.profile?.gender || "unknown");
    const age = Number(user?.profile?.age || 0);
    const heightCm = Number(user?.profile?.height || 0);
    const weightKg = Number(user?.profile?.weight || 0);

    const canComputeBmi =
        Number.isFinite(age) &&
        Number.isFinite(heightCm) &&
        Number.isFinite(weightKg) &&
        age > 0 &&
        heightCm > 0 &&
        weightKg > 0;

    const bmi = canComputeBmi
        ? weightKg / Math.pow(heightCm / 100, 2)
        : null;

    const canComputeBodyFat =
        bmi !== null && (gender === "male" || gender === "female");

    const bodyFatPercent = canComputeBodyFat
        ? 1.2 * bmi + 0.23 * age - 10.8 * (gender === "male" ? 1 : 0) - 5.4
        : null;

    const bmiForAi =
        bmi !== null && Number.isFinite(bmi)
            ? (Math.round(bmi * 10) / 10).toString()
            : "unknown";
    const bodyFatForAi =
        bodyFatPercent !== null && Number.isFinite(bodyFatPercent)
            ? `${Math.round(Math.max(0, bodyFatPercent) * 10) / 10}%`
            : "unknown";

    const computed = await computeStatsSummary({ user, period, locale });
    if (!computed.foodLines.length) {
        throw createError({
            statusCode: 400,
            statusMessage: "No food logs",
        });
    }

    const dayHeaderRegex = /^\d{4}-\d{2}-\d{2}:$/;
    const daysWithLogs = new Set(
        computed.foodLines
            .map((line) => String(line).trim())
            .filter((line) => dayHeaderRegex.test(line))
            .map((line) => line.slice(0, 10)),
    );
    const availableDays = Math.max(1, daysWithLogs.size);

    const foodPreferences = Array.isArray(user?.profile?.foodPreferences)
        ? user.profile.foodPreferences
              .map((item: unknown) => String(item || "").trim())
              .filter(Boolean)
        : [];
    const foodPreferencesForAi = foodPreferences.length
        ? foodPreferences.join(", ")
        : "none";

    const languageName = localeToLanguageName(locale);

    const { output } = await generateText({
        model: "google/gemini-3-flash",
        system: `You are a licensed clinical dietitian and nutrition coach.
Your tone is professional, warm, encouraging, and practical.
Give evidence-informed guidance, avoid judgment, and respect cultural food habits.
Always prioritize safety and user constraints (dislikes, exclusions, allergies).
Focus on actionable next-step advice the user can follow immediately.
Always respond in ${languageName}.`,
        tools: {
            webSearch: webSearch(),
        },
        messages: [
            {
                role: "user",
                content: [
                    {
                        type: "text",
                        text: `You are reviewing the user's recent diet records. Please provide a professional yet friendly nutrition consultation for the last ${availableDays} day(s) of available records (within the last ${computed.windowDays} days).
User profile (may be incomplete):
- gender: ${gender}
- age: ${user?.profile?.age || "unknown"}
- height_cm: ${user?.profile?.height || "unknown"}
- weight_kg: ${user?.profile?.weight || "unknown"}
- bmi: ${bmiForAi}
- estimatedBodyFatPercent: ${bodyFatForAi}
- activityLevel: ${user?.profile?.activityLevel || "unknown"}
- foodPreferences: ${foodPreferencesForAi}

Energy balance summary (based on available log days):
- intakeCalories: ${computed.totalCalories}

Food diary:
${computed.foodDiary}

Consultation requirements:
1) If foodPreferences is not "none", treat it as strict constraints (including dislikes, exclusions, and allergies).
2) Never recommend foods that violate those constraints.
3) Explain nutrition balance clearly in plain language, with an empathetic and supportive tone.
4) Prioritize practical, realistic food choices and portion sizes for one immediate next meal.
5) Recommendations should be specific, easy to execute, and suitable for daily life.

Output requirements:
- nutritionBalance: a concise assessment of current dietary balance and main gaps/excesses.
- nextMeal: one concrete meal plan (title + 3-6 items with servings) plus a brief reason.
- suggestions: 3-6 short, actionable, encouraging UI-friendly suggestion lines.`,
                    },
                ],
            },
        ],
        output: Output.object({
            schema: z.object({
                nutritionBalance: z.string(),
                nextMeal: z.object({
                    title: z.string(),
                    items: z.array(
                        z.object({
                            name: z.string(),
                            serving: z.string().optional(),
                        }),
                    ),
                    reason: z.string(),
                }),
                suggestions: z.array(z.string()).min(1).max(6),
            }),
        }),
    });

    const suggestions = output.suggestions.slice(0, 6);

    const existing = await (AiSummary as any)
        .findOne({ userId: user._id, period })
        .sort({ updatedAt: -1 });

    const doc = existing
        ? await (AiSummary as any).findByIdAndUpdate(
              existing._id,
              {
                  locale,
                  nutritionBalance: output.nutritionBalance,
                  nextMeal: output.nextMeal,
                  suggestions,
              },
              { new: true },
          )
        : await (AiSummary as any).create({
              userId: user._id,
              period,
              locale,
              nutritionBalance: output.nutritionBalance,
              nextMeal: output.nextMeal,
              suggestions,
          });

    // Cleanup any legacy duplicates (e.g., previously cached per-locale).
    await (AiSummary as any).deleteMany({
        userId: user._id,
        period,
        _id: { $ne: doc._id },
    });

    return {
        period,
        nutritionBalance: output.nutritionBalance,
        nextMeal: output.nextMeal,
        suggestions,
    };
});
