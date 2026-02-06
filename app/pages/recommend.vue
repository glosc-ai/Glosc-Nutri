<script setup lang="ts">
definePageMeta({
    middleware: "auth",
});
import StatCard from "@/components/shared/StatCard.vue";

interface SummaryResponse {
    period: string;
    totalCalories: number;
    avgCalories?: number;
    completionRate: number;
    trends: { date: string; value: number }[];
    suggestions?: string[];
    balance?: {
        weeklyIntakeCalories: number;
        weeklyBurnCalories?: number;
        netCalories?: number;
        status: "deficit" | "balanced" | "surplus" | "unknown";
        message: string;
    };
    ai?: {
        nutritionBalance: string;
        nextMeal: {
            title: string;
            items: { name: string; serving?: string }[];
            reason: string;
        };
    };
}

const { t, locale } = useI18n();
const session = useSessionStore();

const requestHeaders = computed<Record<string, string>>(() => {
    const headers: Record<string, string> = {
        "Accept-Language": locale.value,
    };
    if (session.token) {
        headers.Authorization = `Bearer ${session.token}`;
    }
    return headers;
});

const { data: summary, refresh: refreshSummary } =
    await useFetch<SummaryResponse>("/api/stats/summary", {
        query: { period: "week" },
        headers: requestHeaders,
        immediate: false,
    });

const trendBars = computed(() => {
    const trends = summary.value?.trends || [];
    if (!trends.length) return [];
    const maxValue = Math.max(...trends.map((item) => item.value), 1);
    return trends.map((item) => ({
        ...item,
        height: Math.round((item.value / maxValue) * 100),
        label: new Date(item.date).toLocaleDateString(undefined, {
            month: "short",
            day: "numeric",
        }),
    }));
});

watch(
    () => session.isAuthenticated,
    (isReady) => {
        if (isReady) {
            refreshSummary();
        }
    },
    { immediate: true },
);
</script>

<template>
    <section class="space-y-6">
        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-2xl font-semibold text-foreground">
                    {{ t("recommend.title") }}
                </CardTitle>
                <CardDescription>
                    {{ t("recommend.insight") }}
                </CardDescription>
            </CardHeader>
            <CardContent>
                <div class="grid gap-4 sm:grid-cols-2">
                    <StatCard
                        :label="t('dashboard.calories')"
                        :value="
                            summary?.totalCalories ?? summary?.avgCalories ?? 0
                        "
                        unit="kcal"
                        tone="brand"
                    />
                    <StatCard
                        :label="t('dashboard.completionRate')"
                        :value="
                            Math.round((summary?.completionRate || 0) * 100)
                        "
                        unit="%"
                    />
                </div>
            </CardContent>
        </Card>

        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-lg font-semibold text-foreground">
                    {{ t("recommend.suggestions") }}
                </CardTitle>
            </CardHeader>
            <CardContent>
                <div class="grid gap-3">
                    <div
                        v-for="suggestion in summary?.suggestions || []"
                        :key="suggestion"
                        class="rounded-2xl border border-border bg-muted/40 px-4 py-3 text-sm"
                    >
                        {{ suggestion }}
                    </div>
                    <div
                        v-if="!summary?.suggestions?.length"
                        class="rounded-2xl border border-dashed border-border p-6 text-center text-sm text-muted-foreground"
                    >
                        {{ t("common.loading") }}
                    </div>
                </div>
            </CardContent>
        </Card>

        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-lg font-semibold text-foreground">
                    {{ t("recommend.trends") }}
                </CardTitle>
                <CardDescription>
                    {{ t("recommend.trendsHint") }}
                </CardDescription>
            </CardHeader>
            <CardContent>
                <div
                    v-if="trendBars.length"
                    class="rounded-2xl border border-border bg-muted/40 p-4"
                >
                    <div class="flex h-28 items-end gap-2">
                        <div
                            v-for="bar in trendBars"
                            :key="bar.date"
                            class="flex flex-1 flex-col items-center gap-2"
                        >
                            <div
                                class="w-full rounded-xl bg-gradient-to-t from-emerald-500 to-cyan-400"
                                :style="{ height: `${bar.height}%` }"
                            />
                            <span
                                class="text-[0.6rem] uppercase tracking-[0.2em] text-muted-foreground"
                            >
                                {{ bar.label }}
                            </span>
                        </div>
                    </div>
                </div>
                <div
                    v-else
                    class="rounded-2xl border border-dashed border-border p-6 text-center text-sm text-muted-foreground"
                >
                    {{ t("recommend.trendsEmpty") }}
                </div>
            </CardContent>
        </Card>
    </section>
</template>
