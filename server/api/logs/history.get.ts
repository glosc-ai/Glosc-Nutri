import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);

    // Default limit to 50 recent logs
    const limit = 50;

    const logs = await FoodLog.find({
        userId: user._id,
    })
        .sort({ loggedAt: -1 })
        .limit(limit)
        .lean();

    return logs;
});
