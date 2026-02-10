<script setup lang="ts">
definePageMeta({
    middleware: "auth",
});
import { format, subDays } from "date-fns";
import FoodCard from "@/components/shared/FoodCard.vue";
import NutritionRing from "@/components/shared/NutritionRing.vue";
import StatCard from "@/components/shared/StatCard.vue";
import {
    Plus,
    ArrowRight,
    Utensils,
    Zap,
    Flame,
    Droplet,
    Wheat,
} from "lucide-vue-next";
import { format as formatDate } from "date-fns";
import { zhCN, enUS } from "date-fns/locale";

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

const { t, locale } = useI18n();
const session = useSessionStore();

const dateLocale = computed(() => {
    return locale.value === "zh" ? zhCN : enUS;
});

const formattedDate = computed(() => {
    return formatDate(new Date(), "EEEE, MMMM do", {
        locale: dateLocale.value,
    });
});

const authHeaders = computed<any>(() =>
    session.token ? { Authorization: `Bearer ${session.token}` } : {},
);

const rangeEnd = computed(() => format(new Date(), "yyyy-MM-dd"));
const rangeStart = computed(() => format(subDays(new Date(), 6), "yyyy-MM-dd"));

const { data: rangeLogs, refresh: refreshRangeLogs } = await useFetch<
    FoodLog[]
>("/api/logs/range", {
    query: { start: rangeStart.value, end: rangeEnd.value },
    headers: authHeaders.value || {},
    immediate: false,
});

const { data: historyLogs, refresh: refreshHistoryLogs } = await useFetch<
    FoodLog[]
>("/api/logs/history", {
    headers: authHeaders.value || {},
    immediate: false,
});

watch(
    () => session.isAuthenticated,
    (isReady) => {
        if (isReady) {
            refreshRangeLogs();
            refreshHistoryLogs();
        }
    },
    { immediate: true },
);

const recentLogs = computed(() => {
    if (!historyLogs.value) {
        return [] as FoodLog[];
    }
    return historyLogs.value.slice(0, 4);
});

const totals = computed(() => {
    const base = { calories: 0, protein: 0, fat: 0, carbs: 0 };
    if (!rangeLogs.value) {
        return base;
    }
    const result = rangeLogs.value.reduce(
        (acc, log) => {
            acc.calories += log.totalNutrition?.calories || 0;
            acc.protein += log.totalNutrition?.protein || 0;
            acc.fat += log.totalNutrition?.fat || 0;
            acc.carbs += log.totalNutrition?.carbs || 0;
            return acc;
        },
        { ...base },
    );

    return {
        calories: Number(result.calories.toFixed(2)),
        protein: Number(result.protein.toFixed(2)),
        fat: Number(result.fat.toFixed(2)),
        carbs: Number(result.carbs.toFixed(2)),
    };
});

const healthScore = computed(() => {
    if (!rangeLogs.value || rangeLogs.value.length === 0) {
        return 0;
    }
    const score = rangeLogs.value.reduce(
        (sum, log) => sum + (log.healthScore || 0),
        0,
    );
    return Math.round(score / rangeLogs.value.length);
});

const mealLabels = computed(() => ({
    breakfast: t("meals.breakfast"),
    lunch: t("meals.lunch"),
    dinner: t("meals.dinner"),
    snack: t("meals.snack"),
}));

const formatMeal = (type: string) =>
    mealLabels.value[type as keyof typeof mealLabels.value] || type;
</script>

<template>
    <div class="mx-auto max-w-4xl py-6 space-y-8">
        <!-- Hero Section -->
        <div
            class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"
        >
            <div class="space-y-1">
                <p
                    class="text-sm font-semibold uppercase tracking-wider text-brand"
                >
                    {{ formattedDate }}
                </p>
                <h2
                    class="font-display text-4xl font-bold tracking-tight text-foreground sm:text-5xl"
                >
                    {{ t("dashboard.title") }}
                </h2>
                <p class="text-lg text-muted-foreground/80">
                    {{ t("dashboard.subtitle") }}
                </p>
            </div>

            <div v-if="session.isAuthenticated" class="flex items-center gap-3">
                <Button
                    as-child
                    size="lg"
                    class="rounded-full px-6 shadow-lg shadow-brand/20 transition-all hover:scale-105 active:scale-95"
                >
                    <NuxtLink to="/record" class="gap-2 font-semibold">
                        <Plus class="size-5" />
                        {{ t("nav.record") }}
                    </NuxtLink>
                </Button>
            </div>
        </div>

        <!-- Main Dashboard Card -->
        <Card
            class="relative overflow-hidden border-0 bg-background/50 shadow-xl shadow-black/5 ring-1 ring-border/50 backdrop-blur-xl"
        >
            <div
                class="absolute inset-0 bg-linear-to-br from-brand/5 via-transparent to-accent/5 pointer-events-none"
            />

            <CardContent class="p-6 md:p-8">
                <div
                    class="flex flex-col-reverse gap-8 md:flex-row md:items-center md:justify-between"
                >
                    <!-- Stats Grid -->
                    <div class="flex-1 grid grid-cols-2 gap-4 sm:grid-cols-4">
                        <StatCard
                            :label="t('dashboard.calories')"
                            :value="totals.calories"
                            unit="kcal"
                            tone="brand"
                            class="bg-card/50"
                        >
                            <template #icon><Flame class="size-4" /></template>
                        </StatCard>
                        <StatCard
                            :label="t('dashboard.protein')"
                            :value="totals.protein"
                            unit="g"
                            class="bg-card/50"
                        >
                            <template #icon><Zap class="size-4" /></template>
                        </StatCard>
                        <StatCard
                            :label="t('dashboard.carbs')"
                            :value="totals.carbs"
                            unit="g"
                            class="bg-card/50"
                        >
                            <template #icon><Wheat class="size-4" /></template>
                        </StatCard>
                        <StatCard
                            :label="t('dashboard.fat')"
                            :value="totals.fat"
                            unit="g"
                            tone="accent"
                            class="bg-card/50"
                        >
                            <template #icon
                                ><Droplet class="size-4"
                            /></template>
                        </StatCard>
                    </div>

                    <!-- Ring Chart -->
                    <div class="flex flex-col items-center justify-center p-4">
                        <NutritionRing :value="healthScore" size="lg" />
                        <p
                            class="mt-2 text-sm font-medium text-muted-foreground"
                        ></p>
                    </div>
                </div>
            </CardContent>
        </Card>

        <!-- Dynamic Content Area -->
        <div class="space-y-6">
            <div
                class="flex items-end justify-between border-b border-border/50 pb-2"
            >
                <h3
                    class="flex items-center gap-2 text-xl font-bold text-foreground"
                >
                    <Utensils class="size-5 text-muted-foreground" />
                    {{ t("dashboard.recentLogs") }}
                </h3>
                <Button
                    v-if="historyLogs && historyLogs.length"
                    variant="link"
                    as-child
                    class="-mb-1.5 h-auto p-0 text-muted-foreground hover:text-brand"
                >
                    <NuxtLink to="/record" class="gap-1 text-sm font-medium">
                        {{ t("dashboard.viewMore") }}
                        <ArrowRight class="size-3.5" />
                    </NuxtLink>
                </Button>
            </div>

            <TransitionGroup
                name="list"
                tag="div"
                class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
            >
                <div
                    v-if="!session.isAuthenticated"
                    key="guest-empty"
                    class="col-span-full py-12"
                >
                    <div
                        class="mx-auto flex max-w-sm flex-col items-center justify-center text-center"
                    >
                        <div
                            class="mb-4 flex size-16 items-center justify-center rounded-3xl bg-muted/50 ring-1 ring-border"
                        >
                            <Utensils class="size-8 text-muted-foreground/50" />
                        </div>
                        <h3 class="text-lg font-semibold text-foreground">
                            Start Your Journey
                        </h3>
                        <p class="mt-2 text-muted-foreground">
                            Log your first meal to unlock detailed nutrition
                            insights and AI recommendations.
                        </p>
                        <Button
                            as-child
                            class="mt-6 w-full rounded-full"
                            size="lg"
                        >
                            <NuxtLink to="/auth/login">{{
                                t("profile.login")
                            }}</NuxtLink>
                        </Button>
                    </div>
                </div>

                <template v-else-if="recentLogs.length">
                    <FoodCard
                        v-for="log in recentLogs"
                        :key="log._id"
                        :title="formatMeal(log.type)"
                        :time="log.loggedAt"
                        :items="log.items"
                        class="h-full transition-all hover:-translate-y-1 hover:shadow-lg hover:shadow-brand/5"
                    />
                </template>

                <div v-else key="user-empty" class="col-span-full">
                    <Card
                        class="flex flex-col items-center justify-center border-dashed py-12 text-center bg-muted/20"
                    >
                        <div
                            class="mb-4 rounded-full bg-brand/10 p-4 text-brand"
                        >
                            <Plus class="size-8" />
                        </div>
                        <h3 class="font-semibold text-foreground">
                            {{ t("dashboard.emptyLogs") }}
                        </h3>
                        <p class="mt-1 max-w-xs text-sm text-muted-foreground">
                            Snap a photo or manually log your meal to get
                            started today.
                        </p>
                        <Button
                            as-child
                            variant="outline"
                            class="mt-6 rounded-full border-brand/20 text-brand hover:bg-brand/5 hover:text-brand-dark"
                        >
                            <NuxtLink to="/record">{{
                                t("nav.record")
                            }}</NuxtLink>
                        </Button>
                    </Card>
                </div>
            </TransitionGroup>
        </div>
    </div>
</template>

<style scoped>
.list-enter-active,
.list-leave-active {
    transition: all 0.5s ease;
}
.list-enter-from,
.list-leave-to {
    opacity: 0;
    transform: translateY(20px);
}
</style>
