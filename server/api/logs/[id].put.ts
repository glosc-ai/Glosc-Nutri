import { createError, readBody } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";
import { summarizeItems } from "~~/server/utils/nutrition";
import { z } from "zod";

const updateSchema = z.object({
    type: z.enum(["breakfast", "lunch", "dinner", "snack"]).optional(),
    items: z
        .array(
            z.object({
                name: z.string(),
                servingSize: z.string().optional(),
                weight: z.number().optional(),
                basis: z.enum(["per100g", "total"]).optional(),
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
    const totalNutrition = updateData.items
        ? summarizeItems(updateData.items as any)
        : undefined;

    const updatedLog = await (FoodLog as any).findOneAndUpdate(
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
