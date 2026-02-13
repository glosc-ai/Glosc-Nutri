<script setup lang="ts">
import StatCard from "@/components/shared/StatCard.vue";
import type { ChartConfig } from "@/components/ui/chart";
import {
    ChartContainer,
    ChartCrosshair,
    ChartTooltip,
    ChartTooltipContent,
    componentToString,
} from "@/components/ui/chart";
import { VisAxis, VisLine, VisXYContainer } from "@unovis/vue";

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
}

interface SummaryAiResponse {
    period: string;
    nutritionBalance: string;
    nextMeal: {
        title: string;
        items: { name: string; serving?: string }[];
        reason: string;
    };
    suggestions: string[];
}

interface SummaryAiCachedResponse {
    cached: boolean;
    period: string;
    nutritionBalance?: string;
    nextMeal?: {
        title: string;
        items: { name: string; serving?: string }[];
        reason: string;
    };
    suggestions?: string[];
    updatedAt?: string;
}

const { t, locale } = useI18n();
const session = useSessionStore();

const requestHeaders = computed<Record<string, string>>(() => ({
    "Accept-Language": locale.value,
}));

const summary = ref<SummaryResponse | null>(null);
const aiCached = ref<SummaryAiCachedResponse | null>(null);
const aiCachedError = ref<unknown>(null);
const ai = ref<SummaryAiResponse | null>(null);
const aiPending = ref(false);
const aiError = ref<unknown>(null);

const refreshSummary = async () => {
    summary.value = await session.authFetch<SummaryResponse>(
        "/api/stats/summary",
        {
            query: { period: "week" },
            headers: requestHeaders.value,
        },
    );
};

const refreshAiCached = async () => {
    aiCachedError.value = null;
    try {
        aiCached.value = await session.authFetch<SummaryAiCachedResponse>(
            "/api/stats/summary/ai",
            {
                method: "GET",
                query: { period: "week" },
                headers: requestHeaders.value,
            },
        );
    } catch (e) {
        aiCachedError.value = e;
        throw e;
    }
};

const refreshAi = async () => {
    aiPending.value = true;
    aiError.value = null;
    try {
        ai.value = await session.authFetch<SummaryAiResponse>(
            "/api/stats/summary/ai",
            {
                method: "POST",
                query: { period: "week" },
                headers: requestHeaders.value,
            },
        );
    } catch (e) {
        aiError.value = e;
        throw e;
    } finally {
        aiPending.value = false;
    }
};

const displayedAi = computed(() => {
    if (ai.value) return ai.value;
    if (aiCached.value?.cached) {
        return {
            period: aiCached.value.period,
            nutritionBalance: aiCached.value.nutritionBalance!,
            nextMeal: aiCached.value.nextMeal!,
            suggestions: aiCached.value.suggestions || [],
        };
    }
    return null;
});

const displayedSuggestions = computed(() => {
    if (displayedAi.value?.suggestions?.length)
        return displayedAi.value.suggestions;
    return summary.value?.suggestions || [];
});

const onGenerateAi = async () => {
    await refreshAi();
};

const parseLocalDateKey = (key: string) => {
    const [y, m, d] = key.split("-").map((v) => Number(v));
    if (!y || !m || !d) return new Date(key);
    return new Date(y, m - 1, d);
};

type TrendDatum = {
    date: number;
    value: number;
};

const trendData = computed<TrendDatum[] | null>(() => {
    const trends = summary.value?.trends || [];
    if (!trends.length) return null;
    return trends.map((t) => ({
        date: parseLocalDateKey(t.date).getTime(),
        value: t.value,
    }));
});

const trendChartConfig = computed<ChartConfig>(() => ({
    value: {
        label: t("dashboard.calories"),
        color: "var(--chart-1)",
    },
}));

const formatShortDate = (d: number | Date) => {
    const date = typeof d === "number" ? new Date(d) : d;
    return date.toLocaleDateString(undefined, {
        month: "short",
        day: "numeric",
    });
};

watch(
    () => session.isAuthenticated,
    (isReady) => {
        if (isReady) {
            void refreshSummary();
            void refreshAiCached();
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
                <div class="flex items-center justify-between gap-3">
                    <CardTitle class="text-lg font-semibold text-foreground">
                        {{ t("recommend.suggestions") }}
                    </CardTitle>
                    <Button
                        size="sm"
                        variant="outline"
                        class="rounded-full"
                        :disabled="aiPending"
                        @click="onGenerateAi"
                    >
                        {{
                            aiPending
                                ? t("recommend.generatingAi")
                                : displayedAi
                                  ? t("recommend.regenerateAi")
                                  : t("recommend.generateAi")
                        }}
                    </Button>
                </div>
            </CardHeader>
            <CardContent>
                <div class="grid gap-4">
                    <Transition name="fade" mode="out-in">
                        <div
                            v-if="aiPending"
                            class="flex flex-col items-center justify-center py-12 text-center"
                            key="loading"
                        >
                            <div
                                class="relative flex h-16 w-16 items-center justify-center mb-4"
                            >
                                <div
                                    class="absolute inset-0 animate-ping rounded-full bg-brand/20 delay-150"
                                ></div>
                                <div
                                    class="relative flex h-12 w-12 items-center justify-center rounded-full bg-brand/10 text-brand ring-1 ring-brand/20"
                                >
                                    <svg
                                        xmlns="http://www.w3.org/2000/svg"
                                        width="20"
                                        height="20"
                                        viewBox="0 0 24 24"
                                        fill="none"
                                        stroke="currentColor"
                                        stroke-width="2"
                                        stroke-linecap="round"
                                        stroke-linejoin="round"
                                        class="animate-pulse"
                                    >
                                        <path
                                            d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"
                                        />
                                    </svg>
                                </div>
                            </div>
                            <p
                                class="text-sm font-medium text-muted-foreground animate-pulse"
                            >
                                {{ t("recommend.generatingAi") }}...
                            </p>
                        </div>

                        <div v-else key="content" class="grid gap-4">
                            <!-- AI Analysis Result -->
                            <Transition name="slide-up" mode="out-in">
                                <div
                                    v-if="displayedAi"
                                    class="mt-2 space-y-4 rounded-3xl border border-border/60 bg-linear-to-br from-card to-muted/30 p-5 shadow-sm"
                                >
                                    <div class="space-y-2">
                                        <div class="flex items-center gap-2">
                                            <div
                                                class="flex h-5 w-5 items-center justify-center rounded-full bg-blue-500/10 text-blue-500"
                                            >
                                                <svg
                                                    xmlns="http://www.w3.org/2000/svg"
                                                    width="12"
                                                    height="12"
                                                    viewBox="0 0 24 24"
                                                    fill="none"
                                                    stroke="currentColor"
                                                    stroke-width="2"
                                                    stroke-linecap="round"
                                                    stroke-linejoin="round"
                                                >
                                                    <path
                                                        d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6"
                                                    />
                                                    <path
                                                        d="M18 9h1.5a2.5 2.5 0 0 0 0-5H18"
                                                    />
                                                    <path d="M4 22h16" />
                                                    <path
                                                        d="M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"
                                                    />
                                                    <path
                                                        d="M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"
                                                    />
                                                    <path
                                                        d="M18 2H6v7a6 6 0 0 0 12 0V2Z"
                                                    />
                                                </svg>
                                            </div>
                                            <h4
                                                class="text-xs font-bold uppercase tracking-wider text-muted-foreground"
                                            >
                                                {{ t("recommend.aiBalance") }}
                                            </h4>
                                        </div>
                                        <p
                                            class="text-sm font-medium leading-relaxed text-foreground pl-7"
                                        >
                                            {{ displayedAi.nutritionBalance }}
                                        </p>
                                    </div>

                                    <div class="h-px bg-border/40" />

                                    <div class="space-y-3">
                                        <div class="flex items-center gap-2">
                                            <div
                                                class="flex h-5 w-5 items-center justify-center rounded-full bg-emerald-500/10 text-emerald-500"
                                            >
                                                <svg
                                                    xmlns="http://www.w3.org/2000/svg"
                                                    width="12"
                                                    height="12"
                                                    viewBox="0 0 24 24"
                                                    fill="none"
                                                    stroke="currentColor"
                                                    stroke-width="2"
                                                    stroke-linecap="round"
                                                    stroke-linejoin="round"
                                                >
                                                    <path d="M8 10h8" />
                                                    <path d="M8 14h6" />
                                                    <path
                                                        d="M22 2c0 5-5 5-5 5s5 15 0 20S2 13 2 7 7 2 7 2s0 5 4 5 5-5 5-5 6 0 6 0Z"
                                                    />
                                                </svg>
                                            </div>
                                            <h4
                                                class="text-xs font-bold uppercase tracking-wider text-muted-foreground"
                                            >
                                                {{ t("recommend.aiNextMeal") }}
                                            </h4>
                                        </div>

                                        <div
                                            class="rounded-2xl border border-border/40 bg-background/50 p-4 transition-all hover:border-brand/30 hover:shadow-sm"
                                        >
                                            <div
                                                class="mb-3 flex items-center justify-between"
                                            >
                                                <p
                                                    class="text-base font-bold text-foreground"
                                                >
                                                    {{
                                                        displayedAi.nextMeal
                                                            .title
                                                    }}
                                                </p>
                                                <span
                                                    class="inline-flex items-center rounded-full border border-brand/20 bg-brand/5 px-2 py-0.5 text-[10px] font-semibold text-brand-foreground"
                                                    >Recommended</span
                                                >
                                            </div>
                                            <ul class="space-y-2 mb-4">
                                                <li
                                                    v-for="item in displayedAi
                                                        .nextMeal.items"
                                                    :key="item.name"
                                                    class="flex items-center text-sm text-foreground/80"
                                                >
                                                    <div
                                                        class="mr-2 h-1.5 w-1.5 rounded-full bg-brand/40"
                                                    />
                                                    <span
                                                        class="font-medium mr-1"
                                                        >{{ item.name }}</span
                                                    >
                                                    <span
                                                        v-if="item.serving"
                                                        class="text-muted-foreground text-xs"
                                                        >({{
                                                            item.serving
                                                        }})</span
                                                    >
                                                </li>
                                            </ul>
                                            <div
                                                class="rounded-xl bg-muted/30 p-3 text-xs italic text-muted-foreground"
                                            >
                                                <span
                                                    class="font-semibold not-italic text-foreground/70 mr-1"
                                                    >Why:</span
                                                >
                                                {{
                                                    displayedAi.nextMeal.reason
                                                }}
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            </Transition>

                            <!-- Suggestions List -->
                            <TransitionGroup
                                name="list"
                                tag="div"
                                class="space-y-3"
                                v-if="displayedSuggestions.length"
                            >
                                <div
                                    v-for="(
                                        suggestion, index
                                    ) in displayedSuggestions"
                                    :key="suggestion"
                                    class="flex gap-3 rounded-2xl border border-border/50 bg-card/50 p-4 text-sm shadow-sm transition-all hover:bg-card hover:shadow-md"
                                >
                                    <div
                                        class="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-brand/10 text-brand"
                                    >
                                        <svg
                                            xmlns="http://www.w3.org/2000/svg"
                                            width="14"
                                            height="14"
                                            viewBox="0 0 24 24"
                                            fill="none"
                                            stroke="currentColor"
                                            stroke-width="2"
                                            stroke-linecap="round"
                                            stroke-linejoin="round"
                                        >
                                            <path d="M12 2v4" />
                                            <path d="m16.2 7.8 2.9-2.9" />
                                            <path d="M18 12h4" />
                                            <path d="m16.2 16.2 2.9 2.9" />
                                            <path d="M12 18v4" />
                                            <path d="m4.9 19.1 2.9-2.9" />
                                            <path d="M2 12h4" />
                                            <path d="m4.9 4.9 2.9 2.9" />
                                        </svg>
                                    </div>
                                    <span
                                        class="text-foreground/90 leading-relaxed"
                                        >{{ suggestion }}</span
                                    >
                                </div>
                            </TransitionGroup>

                            <Transition name="fade" mode="out-in">
                                <div
                                    v-if="
                                        !displayedSuggestions.length &&
                                        !aiPending &&
                                        !aiError &&
                                        !displayedAi
                                    "
                                    class="rounded-2xl border border-dashed border-border p-8 text-center"
                                >
                                    <div
                                        class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-muted"
                                    >
                                        <svg
                                            xmlns="http://www.w3.org/2000/svg"
                                            width="24"
                                            height="24"
                                            viewBox="0 0 24 24"
                                            fill="none"
                                            stroke="currentColor"
                                            stroke-width="2"
                                            stroke-linecap="round"
                                            stroke-linejoin="round"
                                            class="text-muted-foreground"
                                        >
                                            <path
                                                d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"
                                            />
                                        </svg>
                                    </div>
                                    <p
                                        class="mt-3 text-sm text-muted-foreground"
                                    >
                                        {{ t("recommend.aiEmpty") }}
                                    </p>
                                </div>
                            </Transition>

                            <div
                                v-if="aiError || aiCachedError"
                                class="rounded-2xl border border-destructive/20 bg-destructive/5 p-4 text-center text-sm text-destructive"
                            >
                                {{ t("recommend.aiFailed") }}
                            </div>
                        </div>
                    </Transition>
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
                    v-if="trendData"
                    class="rounded-2xl border border-border bg-muted/40 p-4 space-y-3"
                >
                    <ChartContainer
                        :config="trendChartConfig"
                        class="h-32 w-full"
                        cursor
                    >
                        <VisXYContainer :data="trendData">
                            <VisLine
                                :x="(d: TrendDatum) => d.date"
                                :y="(d: TrendDatum) => d.value"
                                color="var(--color-value)"
                                :line-width="3"
                            />
                            <VisAxis
                                type="x"
                                :x="(d: TrendDatum) => d.date"
                                :tick-line="false"
                                :domain-line="false"
                                :grid-line="false"
                                :tick-format="formatShortDate"
                                :tick-values="trendData.map((d) => d.date)"
                            />
                            <VisAxis
                                type="y"
                                :tick-format="() => ''"
                                :tick-line="false"
                                :domain-line="false"
                                :grid-line="true"
                            />
                            <ChartTooltip />
                            <ChartCrosshair
                                :template="
                                    componentToString(
                                        trendChartConfig,
                                        ChartTooltipContent,
                                        { labelFormatter: formatShortDate },
                                    )
                                "
                                :color="['var(--color-value)']"
                            />
                        </VisXYContainer>
                    </ChartContainer>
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

<style scoped>
.fade-enter-active,
.fade-leave-active {
    transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
    opacity: 0;
}

.slide-up-enter-active,
.slide-up-leave-active {
    transition:
        opacity 0.4s ease,
        transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.slide-up-enter-from,
.slide-up-leave-to {
    opacity: 0;
    transform: translateY(20px);
}

.list-move,
.list-enter-active,
.list-leave-active {
    transition:
        opacity 0.4s ease,
        transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.list-enter-from,
.list-leave-to {
    opacity: 0;
    transform: translateX(-20px);
}

.list-leave-active {
    position: absolute;
}
</style>
