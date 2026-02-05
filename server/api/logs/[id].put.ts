import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";
import { z } from "zod";

const updateSchema = z.object({
    type: z.enum(["breakfast", "lunch", "dinner", "snack"]).optional(),
    items: z
        .array(
            z.object({
                name: z.string(),
                servingSize: z.string().optional(),
                calories: z.number(),
                protein: z.number(),
                fat: z.number(),
                carbs: z.number(),
            }),
        )
        .optional(),
    loggedAt: z.string().or(z.date()).optional(),
});

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const id = event.context.params?.id;
    const body = await readBody(event);

    const result = updateSchema.safeParse(body);
    if (!result.success) {
        throw createError({
            statusCode: 400,
            message: "Invalid data",
            data: result.error,
        });
    }

    const updateData = result.data;

    // Recalculate totals if items changed
    let totalNutrition = undefined;
    if (updateData.items) {
        totalNutrition = updateData.items.reduce(
            (acc, item) => ({
                calories: acc.calories + (item.calories || 0),
                protein: acc.protein + (item.protein || 0),
                fat: acc.fat + (item.fat || 0),
                carbs: acc.carbs + (item.carbs || 0),
            }),
            { calories: 0, protein: 0, fat: 0, carbs: 0 },
        );
    }

    const updatedLog = await FoodLog.findOneAndUpdate(
        { _id: id, userId: user._id },
        {
            ...updateData,
            ...(totalNutrition ? { totalNutrition } : {}),
        },
        { new: true },
    );

    if (!updatedLog) {
        throw createError({
            statusCode: 404,
            message: "Log not found",
        });
    }

    return updatedLog;
});
