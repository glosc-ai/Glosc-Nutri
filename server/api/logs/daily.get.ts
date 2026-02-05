import { getQuery } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const query = getQuery(event);
    const dateParam = String(query.date || "");
    const date = dateParam ? new Date(dateParam) : new Date();

    const start = new Date(date);
    start.setHours(0, 0, 0, 0);
    const end = new Date(start);
    end.setDate(start.getDate() + 1);

    const logs = await FoodLog.find({
        userId: user._id,
        loggedAt: { $gte: start, $lt: end },
    })
        .sort({ loggedAt: -1 })
        .lean();

    return logs;
});
