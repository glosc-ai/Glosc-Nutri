import { getQuery } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";

const buildSuggestions = (avgCalories: number) => {
    if (avgCalories === 0) {
        return ["Start by logging a meal to get recommendations."];
    }
    if (avgCalories < 1600) {
        return ["Increase calories with lean protein and whole grains."];
    }
    if (avgCalories > 2400) {
        return ["Consider lighter meals with more vegetables."];
    }
    return [
        "Keep the balance. Add more colorful vegetables for micronutrients.",
    ];
};

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const query = getQuery(event);
    const period = query.period === "month" ? "month" : "week";

    const end = new Date();
    const start = new Date();
    if (period === "month") {
        start.setDate(start.getDate() - 30);
    } else {
        start.setDate(start.getDate() - 7);
    }

    const logs = await FoodLog.find({
        userId: user._id,
        loggedAt: { $gte: start, $lte: end },
    }).lean();

    const totalCalories = logs.reduce(
        (sum, log) => sum + (log.totalNutrition?.calories || 0),
        0,
    );
    const avgCalories = logs.length
        ? Math.round(totalCalories / logs.length)
        : 0;
    const completionRate = logs.length
        ? Math.min(1, logs.length / (period === "month" ? 30 : 7))
        : 0;

    const trends = logs.map((log) => ({
        date: log.loggedAt.toISOString().slice(0, 10),
        value: log.totalNutrition?.calories || 0,
    }));

    return {
        period,
        avgCalories,
        completionRate,
        trends,
        suggestions: buildSuggestions(avgCalories),
    };
});
