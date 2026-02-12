import { createError } from "h3";
import { generateText, Output } from "ai";
import { z } from "zod";
import { requireUser } from "~~/server/utils/auth";
import AiSummary from "~~/server/models/AiSummary";
import {
    computeStatsSummary,
    formatBalanceMessage,
    getLocaleFromEvent,
    getPeriodFromEvent,
    localeToLanguageName,
} from "~~/server/utils/statsSummary";
import { webSearch } from "@exalabs/ai-sdk";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const period = getPeriodFromEvent(event);
    const locale = getLocaleFromEvent(event);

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

    const estimatedDailyBurn = computed.weeklyBurnCalories
        ? Math.round(computed.weeklyBurnCalories / computed.windowDays)
        : null;
    const burnCaloriesForAi = estimatedDailyBurn
        ? estimatedDailyBurn * availableDays
        : null;
    const netCaloriesForAi = burnCaloriesForAi
        ? computed.totalCalories - burnCaloriesForAi
        : null;
    const statusForAi = (() => {
        if (!burnCaloriesForAi || netCaloriesForAi === null)
            return "unknown" as const;
        const ratio =
            Math.abs(netCaloriesForAi) / Math.max(burnCaloriesForAi, 1);
        if (ratio <= 0.1) return "balanced" as const;
        return netCaloriesForAi > 0
            ? ("surplus" as const)
            : ("deficit" as const);
    })();

    const balanceMessageForAi = formatBalanceMessage({
        locale,
        weeklyIntakeCalories: computed.totalCalories,
        weeklyBurnCalories: burnCaloriesForAi,
        netCalories: netCaloriesForAi,
        status: statusForAi,
    });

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
        system: `You are a registered dietitian. Always respond in ${languageName}.`,
        tools: {
            webSearch: webSearch(),
        },
        messages: [
            {
                role: "user",
                content: [
                    {
                        type: "text",
                        text: `Analyze the user's food logs for the last ${availableDays} day(s) of available records (within the last ${computed.windowDays} days).\n\nUser profile (may be incomplete):\n- gender: ${user?.profile?.gender || "unknown"}\n- age: ${user?.profile?.age || "unknown"}\n- height_cm: ${user?.profile?.height || "unknown"}\n- weight_kg: ${user?.profile?.weight || "unknown"}\n- activityLevel: ${user?.profile?.activityLevel || "unknown"}\n- foodPreferences: ${foodPreferencesForAi}\n\nEnergy balance summary (based on available log days):\n- intakeCalories: ${computed.totalCalories}\n- burnCalories: ${burnCaloriesForAi ?? "unknown"}\n- netCalories: ${netCaloriesForAi ?? "unknown"}\n\nFood diary:\n${computed.foodDiary}\n\nRules for recommendation:\n1) If foodPreferences is not \"none\", treat it as strict user preference constraints (including dislikes, exclusions, and allergies).\n2) Do not recommend foods that conflict with those constraints.\n3) Prioritize foods and cooking styles that align with those constraints while still addressing nutrition gaps.\n4) Keep servings practical and easy to execute in one next meal.\n\nReturn: a short nutrition balance assessment, and a concrete next meal recommendation (title + 3-6 items with servings), and 3-6 short suggestions lines for the UI.`,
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

    const suggestions = [balanceMessageForAi, ...output.suggestions].slice(
        0,
        6,
    );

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
