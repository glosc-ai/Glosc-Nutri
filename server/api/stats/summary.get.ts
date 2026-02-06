import { getHeader, getQuery } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";
import { generateText, Output } from "ai";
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

const activityFactor = (level?: string) => {
    switch (level) {
        case "sedentary":
            return 1.2;
        case "light":
            return 1.375;
        case "moderate":
            return 1.55;
        case "active":
            return 1.725;
        case "extreme":
            return 1.9;
        default:
            return null;
    }
};

const estimateDailyBurnCalories = (profile: any) => {
    const weight = Number(profile?.weight);
    const height = Number(profile?.height);
    const age = Number(profile?.age);
    const gender = String(profile?.gender || "").toLowerCase();
    const factor = activityFactor(profile?.activityLevel);
    if (
        !factor ||
        !Number.isFinite(weight) ||
        !Number.isFinite(height) ||
        !Number.isFinite(age)
    ) {
        return null;
    }
    const isFemale = gender === "female";
    const isMale = gender === "male";
    const sexConstant = isMale ? 5 : isFemale ? -161 : -78;
    const bmr = 10 * weight + 6.25 * height - 5 * age + sexConstant;
    const tdee = bmr * factor;
    if (!Number.isFinite(tdee) || tdee <= 0) return null;
    return Math.round(tdee);
};

const formatBalanceMessage = (args: {
    locale: "zh" | "en";
    weeklyIntakeCalories: number;
    weeklyBurnCalories: number | null;
    netCalories: number | null;
    status: "deficit" | "balanced" | "surplus" | "unknown";
}) => {
    const isZh = args.locale === "zh";
    if (args.status === "unknown") {
        return isZh
            ? "完善身高/体重/年龄和运动量后，可分析消耗与摄入是否均衡。"
            : "Complete height/weight/age and activity level to analyze burn vs intake.";
    }
    const weeklyBurn = args.weeklyBurnCalories || 0;
    const net = args.netCalories || 0;
    if (args.status === "balanced") {
        return isZh
            ? `本周摄入与消耗较均衡（净差约 ${net} kcal）。`
            : `This week looks balanced (net about ${net} kcal).`;
    }
    if (args.status === "surplus") {
        return isZh
            ? `本周摄入高于消耗（净盈余约 ${net} kcal）。可适当减少高油高糖，或增加活动。`
            : `This week intake is higher than burn (surplus about ${net} kcal). Consider lighter meals or more activity.`;
    }
    return isZh
        ? `本周摄入低于消耗（净缺口约 ${Math.abs(net)} kcal）。可适当增加主食和优质蛋白。`
        : `This week intake is lower than burn (deficit about ${Math.abs(net)} kcal). Consider adding carbs and lean protein.`;
};

const buildRuleSuggestions = (params: {
    locale: "zh" | "en";
    totalCalories: number;
    totals: { protein: number; fat: number; carbs: number };
    balanceMessage: string;
}) => {
    const isZh = params.locale === "zh";
    if (params.totalCalories === 0) {
        return [
            isZh
                ? "先记录一餐，系统会根据你的数据给出更准确的建议。"
                : "Start by logging a meal to get recommendations.",
        ];
    }
    const suggestions: string[] = [params.balanceMessage];
    const protein = params.totals.protein;
    if (protein > 0 && protein < 280) {
        suggestions.push(
            isZh
                ? "蛋白质偏少：下一顿可加入鸡蛋、鱼、鸡胸、豆制品或酸奶。"
                : "Protein seems low: add eggs, fish, chicken breast, tofu, or yogurt next meal.",
        );
    }
    suggestions.push(
        isZh
            ? "建议下一顿：一份优质蛋白 + 一份全谷物主食 + 两份蔬菜。"
            : "Next meal idea: lean protein + whole grains + two servings of vegetables.",
    );
    return suggestions.slice(0, 6);
};

const getDateKey = (d: Date) => d.toISOString().slice(0, 10);

const buildDayKeys = (end: Date, days: number) => {
    const keys: string[] = [];
    const cursor = new Date(end);
    cursor.setHours(0, 0, 0, 0);
    cursor.setDate(cursor.getDate() - (days - 1));
    for (let i = 0; i < days; i++) {
        keys.push(getDateKey(cursor));
        cursor.setDate(cursor.getDate() + 1);
    }
    return keys;
};

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const query = getQuery(event);
    const period = query.period === "month" ? "month" : "week";
    const locale = normalizeLocale(
        (query.locale as string | undefined) ??
            getHeader(event, "accept-language"),
    );

    const languageName = localeToLanguageName(locale);

    const end = new Date();
    const windowDays = period === "month" ? 30 : 7;
    const windowStart = new Date();
    windowStart.setHours(0, 0, 0, 0);
    windowStart.setDate(windowStart.getDate() - (windowDays - 1));

    const logs = await (FoodLog as any)
        .find({
            userId: user._id,
            loggedAt: { $gte: windowStart, $lte: end },
        })
        .lean();

    const dayKeys = buildDayKeys(end, windowDays);
    const perDay = new Map<
        string,
        {
            calories: number;
            protein: number;
            fat: number;
            carbs: number;
            meals: { type: string; items: any[] }[];
        }
    >();
    for (const k of dayKeys) {
        perDay.set(k, {
            calories: 0,
            protein: 0,
            fat: 0,
            carbs: 0,
            meals: [],
        });
    }

    for (const log of logs) {
        const day = getDateKey(new Date(log.loggedAt));
        const bucket = perDay.get(day);
        if (!bucket) continue;
        const cals = Number(log.totalNutrition?.calories) || 0;
        const p = Number(log.totalNutrition?.protein) || 0;
        const f = Number(log.totalNutrition?.fat) || 0;
        const c = Number(log.totalNutrition?.carbs) || 0;
        bucket.calories += cals;
        bucket.protein += p;
        bucket.fat += f;
        bucket.carbs += c;
        bucket.meals.push({
            type: String(log.type || ""),
            items: Array.isArray(log.items) ? log.items : [],
        });
    }

    const totals = dayKeys.reduce(
        (acc, k) => {
            const d = perDay.get(k)!;
            acc.calories += d.calories;
            acc.protein += d.protein;
            acc.fat += d.fat;
            acc.carbs += d.carbs;
            return acc;
        },
        { calories: 0, protein: 0, fat: 0, carbs: 0 },
    );

    const daysWithLogs = dayKeys.reduce((count, k) => {
        const d = perDay.get(k)!;
        return count + (d.meals.length ? 1 : 0);
    }, 0);
    const completionRate = Math.min(1, daysWithLogs / windowDays);

    const trends = dayKeys.map((k) => ({
        date: k,
        value: Math.round(perDay.get(k)!.calories),
    }));

    // 1) 最近 N 天总卡路里（recommend 页面默认 week=7 天）
    const totalCalories = Math.round(totals.calories);

    // 2) 基于运动量估算消耗并判断平衡（若资料不足则降级）
    const dailyBurn = estimateDailyBurnCalories(user?.profile);
    const weeklyBurnCalories = dailyBurn ? dailyBurn * windowDays : null;
    const netCalories = weeklyBurnCalories
        ? totalCalories - weeklyBurnCalories
        : null;
    const status = (() => {
        if (!weeklyBurnCalories || netCalories === null)
            return "unknown" as const;
        const ratio = Math.abs(netCalories) / Math.max(weeklyBurnCalories, 1);
        if (ratio <= 0.1) return "balanced" as const;
        return netCalories > 0 ? ("surplus" as const) : ("deficit" as const);
    })();
    const balanceMessage = formatBalanceMessage({
        locale,
        weeklyIntakeCalories: totalCalories,
        weeklyBurnCalories,
        netCalories,
        status,
    });

    // 3) AI：分析最近 7 天食物的营养均衡，并推荐下一顿
    const foodLines: string[] = [];
    for (const k of dayKeys) {
        const d = perDay.get(k)!;
        if (!d.meals.length) continue;
        foodLines.push(`${k}:`);
        for (const meal of d.meals) {
            const items = (meal.items || []).map((it: any) => {
                const name = String(it?.name || "").trim();
                const serving = String(it?.servingSize || "").trim();
                const cals = Number(it?.calories) || 0;
                return serving
                    ? `${name} (${serving}, ${cals} kcal)`
                    : `${name} (${cals} kcal)`;
            });
            foodLines.push(
                `- ${meal.type}: ${items.filter(Boolean).join(", ")}`,
            );
        }
    }
    const foodDiary = foodLines.length ? foodLines.join("\n") : "(no logs)";

    const baseSuggestions = buildRuleSuggestions({
        locale,
        totalCalories,
        totals,
        balanceMessage,
    });

    let aiResult:
        | {
              nutritionBalance: string;
              nextMeal: {
                  title: string;
                  items: { name: string; serving?: string }[];
                  reason: string;
              };
              suggestions: string[];
          }
        | undefined;

    if (foodLines.length) {
        try {
            const { output } = await generateText({
                model: "google/gemini-3-flash",
                system: `You are a registered dietitian. Always respond in ${languageName}.`,
                messages: [
                    {
                        role: "user",
                        content: [
                            {
                                type: "text",
                                text: `Analyze the user's food logs for the last ${windowDays} days.\n\nUser profile (may be incomplete):\n- gender: ${user?.profile?.gender || "unknown"}\n- age: ${user?.profile?.age || "unknown"}\n- height_cm: ${user?.profile?.height || "unknown"}\n- weight_kg: ${user?.profile?.weight || "unknown"}\n- activityLevel: ${user?.profile?.activityLevel || "unknown"}\n\nEnergy balance summary:\n- intakeCalories: ${totalCalories}\n- burnCalories: ${weeklyBurnCalories ?? "unknown"}\n- netCalories: ${netCalories ?? "unknown"}\n\nFood diary:\n${foodDiary}\n\nReturn: a short nutrition balance assessment, and a concrete next meal recommendation (title + 3-6 items with servings), and 3-6 short suggestions lines for the UI.`,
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
            aiResult = output;
        } catch {
            // AI 失败时不影响核心统计接口
            aiResult = undefined;
        }
    }

    const suggestions = aiResult?.suggestions?.length
        ? [balanceMessage, ...aiResult.suggestions].slice(0, 6)
        : baseSuggestions;

    return {
        period,
        totalCalories,
        // 兼容旧字段：如果前端仍在用 avgCalories，就当作“每日均值”返回
        avgCalories: Math.round(totalCalories / windowDays),
        completionRate,
        trends,
        suggestions,
        balance: {
            weeklyIntakeCalories: totalCalories,
            weeklyBurnCalories: weeklyBurnCalories ?? undefined,
            netCalories: netCalories ?? undefined,
            status,
            message: balanceMessage,
        },
        ai: aiResult
            ? {
                  nutritionBalance: aiResult.nutritionBalance,
                  nextMeal: aiResult.nextMeal,
              }
            : undefined,
    };
});
