import { createError, readBody } from "h3";
import { requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    await requireUser(event);
    const body = await readBody(event);
    const image = String(body?.image || "").trim();

    if (!image) {
        throw createError({ statusCode: 400, statusMessage: "Image required" });
    }

    return {
        success: true,
        data: {
            items: [
                {
                    name: "Blueberry",
                    calories: 40,
                    protein: 0.5,
                    fat: 0.1,
                    carbs: 10.1,
                },
                {
                    name: "Oatmeal",
                    calories: 150,
                    protein: 5,
                    fat: 2,
                    carbs: 25,
                },
            ],
            suggestion: "Balanced meal. Consider adding lean protein.",
        },
    };
});
