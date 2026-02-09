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
        totalCalories: computed.totalCalories,
        // 兼容旧字段：如果前端仍在用 avgCalories，就当作“每日均值”返回
        avgCalories: Math.round(computed.totalCalories / computed.windowDays),
        completionRate: computed.completionRate,
        trends: computed.trends,
        suggestions: computed.baseSuggestions,
        balance: {
            weeklyIntakeCalories: computed.totalCalories,
            weeklyBurnCalories: computed.weeklyBurnCalories ?? undefined,
            netCalories: computed.netCalories ?? undefined,
            status: computed.status,
            message: computed.balanceMessage,
        },
    };
});
