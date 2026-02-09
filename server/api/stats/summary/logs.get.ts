import { requireUser } from "~~/server/utils/auth";
import {
    computeStatsSummary,
    getLocaleFromEvent,
    getPeriodFromEvent,
} from "~~/server/utils/statsSummary";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const period = getPeriodFromEvent(event);
    const locale = getLocaleFromEvent(event);

    const computed = await computeStatsSummary({ user, period, locale });

    return {
        period,
        windowDays: computed.windowDays,
        dayKeys: computed.dayKeys,
        foodLines: computed.foodLines,
        foodDiary: computed.foodDiary,
    };
});
