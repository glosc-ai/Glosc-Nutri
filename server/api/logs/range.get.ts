import { getQuery } from "h3";
import FoodLog from "~~/server/models/FoodLog";
import { requireUser } from "~~/server/utils/auth";

const startOfDay = (d: Date) => {
    const copy = new Date(d);
    copy.setHours(0, 0, 0, 0);
    return copy;
};

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const query = getQuery(event);

    const endParam = String(query.end || "");
    const startParam = String(query.start || "");

    const endDay = endParam ? startOfDay(new Date(endParam)) : null;
    const endExclusive = endDay
        ? new Date(endDay.getTime() + 24 * 60 * 60 * 1000)
        : new Date();

    const fallbackBase = endDay ?? new Date();
    const start = startParam
        ? startOfDay(new Date(startParam))
        : (() => {
              const s = startOfDay(fallbackBase);
              s.setDate(s.getDate() - 6);
              return s;
          })();

    const logs = await FoodLog.find({
        userId: user._id,
        loggedAt: { $gte: start, $lt: endExclusive },
    })
        .sort({ loggedAt: -1 })
        .lean();

    return logs;
});
