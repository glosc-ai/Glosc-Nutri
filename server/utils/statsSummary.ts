import { getHeader, getQuery } from "h3";
import FoodLog from "~~/server/models/FoodLog";

export type SummaryLocale = "zh" | "en";
export type SummaryPeriod = "week" | "month";

export const normalizeLocale = (raw?: string | null) => {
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

export const localeToLanguageName = (locale: SummaryLocale) =>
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

export const estimateDailyBurnCalories = (profile: any) => {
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

export const formatBalanceMessage = (args: {
    locale: SummaryLocale;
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

export const buildRuleSuggestions = (params: {
    locale: SummaryLocale;
    totalCalories: number;
    totals: { protein: number; fat: number; carbs: number };
    balanceMessage: string;
}) => {
    // NOTE:
    // - We intentionally DO NOT surface `formatBalanceMessage` in `suggestions`.
    // - If user hasn't generated AI suggestions, we show a simple placeholder.
    return [
        params.locale === "zh"
            ? "暂无建议，请先生成"
            : "No suggestions yet. Please generate first.",
    ];
};

const pad2 = (n: number) => String(n).padStart(2, "0");

// Use local date key to match how we build day windows (setHours(0,0,0,0)).
// Using toISOString() would bucket by UTC day and can shift data for non-UTC locales.
const getDateKey = (d: Date) =>
    `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;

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

export const getPeriodFromEvent = (event: any): SummaryPeriod => {
    const query = getQuery(event);
    return query.period === "month" ? "month" : "week";
};

export const getLocaleFromEvent = (event: any): SummaryLocale => {
    const query = getQuery(event);
    return normalizeLocale(
        (query.locale as string | undefined) ??
            getHeader(event, "accept-language"),
    );
};

export const computeStatsSummary = async (args: {
    user: any;
    period: SummaryPeriod;
    locale: SummaryLocale;
}) => {
    const end = new Date();
    const windowDays = args.period === "month" ? 30 : 7;
    const windowStart = new Date();
    windowStart.setHours(0, 0, 0, 0);
    windowStart.setDate(windowStart.getDate() - (windowDays - 1));

    const logs = await (FoodLog as any)
        .find({
            userId: args.user._id,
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

    const totalCalories = Math.round(totals.calories);

    const dailyBurn = estimateDailyBurnCalories(args.user?.profile);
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
        locale: args.locale,
        weeklyIntakeCalories: totalCalories,
        weeklyBurnCalories,
        netCalories,
        status,
    });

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
        locale: args.locale,
        totalCalories,
        totals,
        balanceMessage,
    });

    return {
        windowDays,
        dayKeys,
        totals,
        completionRate,
        trends,
        totalCalories,
        weeklyBurnCalories,
        netCalories,
        status,
        balanceMessage,
        baseSuggestions,
        foodLines,
        foodDiary,
    };
};
