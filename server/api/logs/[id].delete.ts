import { createError } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const id = event.context.params?.id;
    if (!id) {
        throw createError({ statusCode: 400, statusMessage: "Invalid id" });
    }

    const log = await FoodLog.findOneAndDelete({ _id: id, userId: user._id });
    if (!log) {
        throw createError({ statusCode: 404, statusMessage: "Not found" });
    }

    return null;
});
