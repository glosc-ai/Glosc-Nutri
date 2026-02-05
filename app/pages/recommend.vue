<script setup lang="ts">
import StatCard from "@/components/shared/StatCard.vue";

interface SummaryResponse {
    period: string;
    avgCalories: number;
    completionRate: number;
    trends: { date: string; value: number }[];
    suggestions?: string[];
}

const { t } = useI18n();
const session = useSessionStore();

const { data: summary, refresh: refreshSummary } =
    await useFetch<SummaryResponse>("/api/stats/summary", {
        query: { period: "week" },
        immediate: false,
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
        <div class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm">
            <h2 class="text-2xl font-semibold text-foreground">
                {{ t("recommend.title") }}
            </h2>
            <p class="mt-2 text-sm text-muted-foreground">
                {{ t("recommend.insight") }}
            </p>
            <div class="mt-6 grid gap-4 sm:grid-cols-2">
                <StatCard
                    :label="t('dashboard.calories')"
                    :value="summary?.avgCalories || 0"
                    unit="kcal"
                    tone="brand"
                />
                <StatCard
                    :label="t('dashboard.completionRate')"
                    :value="Math.round((summary?.completionRate || 0) * 100)"
                    unit="%"
                />
            </div>
        </div>

        <div class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm">
            <h3 class="text-lg font-semibold text-foreground">
                {{ t("recommend.suggestions") }}
            </h3>
            <div class="mt-4 grid gap-3">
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
        </div>
    </section>
</template>
