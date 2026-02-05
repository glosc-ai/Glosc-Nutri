<script setup lang="ts">
import { format } from "date-fns";
import FoodCard from "@/components/shared/FoodCard.vue";
import NutritionRing from "@/components/shared/NutritionRing.vue";
import StatCard from "@/components/shared/StatCard.vue";

interface FoodItem {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
}

interface FoodLog {
    _id: string;
    type: string;
    items: FoodItem[];
    totalNutrition: FoodItem;
    loggedAt: string;
    healthScore?: number;
}

const { t } = useI18n();
const session = useSessionStore();

const today = format(new Date(), "yyyy-MM-dd");

const { data: logs, refresh: refreshLogs } = await useFetch<FoodLog[]>(
    "/api/logs/daily",
    {
        query: { date: today },
        immediate: false,
    },
);

watch(
    () => session.isAuthenticated,
    (isReady) => {
        if (isReady) {
            refreshLogs();
        }
    },
    { immediate: true },
);

const totals = computed(() => {
    const base = { calories: 0, protein: 0, fat: 0, carbs: 0 };
    if (!logs.value) {
        return base;
    }
    return logs.value.reduce(
        (acc, log) => {
            acc.calories += log.totalNutrition?.calories || 0;
            acc.protein += log.totalNutrition?.protein || 0;
            acc.fat += log.totalNutrition?.fat || 0;
            acc.carbs += log.totalNutrition?.carbs || 0;
            return acc;
        },
        { ...base },
    );
});

const healthScore = computed(() => {
    if (!logs.value || logs.value.length === 0) {
        return 0;
    }
    const score = logs.value.reduce(
        (sum, log) => sum + (log.healthScore || 0),
        0,
    );
    return Math.round(score / logs.value.length);
});
</script>

<template>
    <section class="space-y-6">
        <div class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm">
            <div
                class="flex flex-col gap-2 md:flex-row md:items-end md:justify-between"
            >
                <div>
                    <h2 class="text-2xl font-semibold text-foreground">
                        {{ t("dashboard.title") }}
                    </h2>
                    <p class="text-sm text-muted-foreground">
                        {{ t("dashboard.subtitle") }}
                    </p>
                </div>
                <NutritionRing :value="healthScore" />
            </div>
            <div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <StatCard
                    :label="t('dashboard.calories')"
                    :value="totals.calories"
                    unit="kcal"
                    tone="brand"
                />
                <StatCard
                    :label="t('dashboard.protein')"
                    :value="totals.protein"
                    unit="g"
                />
                <StatCard
                    :label="t('dashboard.carbs')"
                    :value="totals.carbs"
                    unit="g"
                />
                <StatCard
                    :label="t('dashboard.fat')"
                    :value="totals.fat"
                    unit="g"
                    tone="accent"
                />
            </div>
        </div>

        <div class="space-y-4">
            <div class="flex items-center justify-between">
                <h3 class="text-lg font-semibold text-foreground">
                    {{ t("dashboard.recentLogs") }}
                </h3>
                <NuxtLink
                    to="/record"
                    class="text-sm font-semibold text-emerald-600"
                >
                    {{ t("dashboard.viewMore") }}
                </NuxtLink>
            </div>

            <div v-if="logs && logs.length" class="grid gap-4">
                <FoodCard
                    v-for="log in logs"
                    :key="log._id"
                    :title="log.type"
                    :time="new Date(log.loggedAt).toLocaleTimeString()"
                    :items="log.items"
                />
            </div>
            <div
                v-else
                class="rounded-2xl border border-dashed border-border p-10 text-center text-muted-foreground"
            >
                {{ t("dashboard.emptyLogs") }}
            </div>
        </div>
    </section>
</template>
