import AiSummary from "~~/server/models/AiSummary";
import { requireUser } from "~~/server/utils/auth";
import { getPeriodFromEvent } from "~~/server/utils/statsSummary";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const period = getPeriodFromEvent(event);

    const cached = await (AiSummary as any)
        .findOne({ userId: user._id, period })
        .sort({ updatedAt: -1 })
        .lean();

    if (!cached) {
        return { cached: false as const, period };
    }

    return {
        cached: true as const,
        period,
        nutritionBalance: cached.nutritionBalance,
        nextMeal: cached.nextMeal,
        suggestions: cached.suggestions,
        updatedAt: cached.updatedAt,
    };
});
