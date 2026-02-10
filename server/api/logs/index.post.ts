import { createError, readBody } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";
import { computeHealthScore, summarizeItems } from "~~/server/utils/nutrition";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const body = await readBody(event);

    const items = Array.isArray(body?.items) ? body.items : [];
    const type = body?.type || "snack";

    if (!items.length) {
        throw createError({ statusCode: 400, statusMessage: "Items required" });
    }

    const totalNutrition = summarizeItems(items);
    const healthScore = computeHealthScore(totalNutrition);

    const loggedAtRaw = body?.loggedAt;
    const loggedAt = loggedAtRaw ? new Date(loggedAtRaw) : undefined;
    const hasValidLoggedAt =
        loggedAt instanceof Date && !Number.isNaN(loggedAt.getTime());

    const log = await FoodLog.create({
        userId: user._id,
        type,
        imageUrl: body?.imageUrl,
        items,
        totalNutrition,
        healthScore,
        ...(hasValidLoggedAt ? { loggedAt } : {}),
    });

    return { id: log._id.toString(), healthScore };
});
