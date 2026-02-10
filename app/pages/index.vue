<script setup lang="ts">
import {
    ArrowRight,
    Camera,
    Sparkles,
    PieChart,
    TrendingUp,
} from "lucide-vue-next";

const { t } = useI18n();
const session = useSessionStore();

useHead({
    title: t("home.title"),
    meta: [
        {
            name: "description",
            content: t("home.subtitle"),
        },
    ],
});
</script>

<template>
    <div class="space-y-24 pb-20">
        <!-- Hero Section -->
        <div class="relative pt-10 pb-16 md:pt-20 md:pb-32 overflow-hidden">
            <!-- Background Decoration -->
            <div
                class="absolute inset-0 -z-10 bg-[radial-gradient(ellipse_at_top,var(--tw-gradient-stops))] from-brand/20 via-background to-background opacity-40"
            ></div>

            <div class="mx-auto max-w-5xl px-4 text-center space-y-8">
                <div
                    class="inline-flex items-center rounded-full border border-brand/20 bg-brand/5 px-3 py-1 text-sm font-medium text-brand"
                >
                    <Sparkles class="mr-1.5 size-3.5" />
                    {{ t("app.tagline") }}
                </div>

                <h1
                    class="font-display text-5xl font-black tracking-tight text-foreground sm:text-7xl leading-tight text-balance"
                >
                    {{ t("home.title") }}
                </h1>

                <p
                    class="mx-auto max-w-2xl text-xl text-muted-foreground leading-relaxed text-pretty"
                >
                    {{ t("home.subtitle") }}
                </p>

                <div
                    class="flex flex-col sm:flex-row items-center justify-center gap-4 pt-4"
                >
                    <Button
                        v-if="session.isAuthenticated"
                        as-child
                        size="lg"
                        class="rounded-full px-8 text-lg h-14"
                    >
                        <NuxtLink to="/dashboard" class="gap-2 font-bold">
                            {{ t("home.ctaDashboard") }}
                            <ArrowRight class="size-5" />
                        </NuxtLink>
                    </Button>

                    <template v-else>
                        <Button
                            as-child
                            size="lg"
                            class="rounded-full px-8 text-lg h-14 shadow-lg shadow-brand/20 hover:shadow-brand/30 transition-all hover:scale-105"
                        >
                            <NuxtLink to="/auth/register" class="font-bold">
                                {{ t("home.ctaRegister") }}
                            </NuxtLink>
                        </Button>
                        <Button
                            as-child
                            variant="outline"
                            size="lg"
                            class="rounded-full px-8 text-lg h-14 border-2 hover:bg-muted/50"
                        >
                            <NuxtLink to="/auth/login" class="font-bold">
                                {{ t("home.ctaLogin") }}
                            </NuxtLink>
                        </Button>
                    </template>
                </div>
            </div>
        </div>

        <!-- Features Grid -->
        <div class="mx-auto max-w-6xl px-4">
            <div class="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
                <!-- Feature 1: Record -->
                <Card
                    class="bg-card/50 border-border/50 transition-all hover:border-brand/50 hover:bg-card"
                >
                    <CardHeader>
                        <div
                            class="size-12 rounded-xl bg-blue-500/10 text-blue-500 flex items-center justify-center mb-4"
                        >
                            <Camera class="size-6" />
                        </div>
                        <CardTitle>{{
                            t("home.featureRecordTitle")
                        }}</CardTitle>
                        <CardDescription class="text-base pt-1">
                            {{ t("home.featureRecordDesc") }}
                        </CardDescription>
                    </CardHeader>
                </Card>

                <!-- Feature 2: Analysis -->
                <Card
                    class="bg-card/50 border-border/50 transition-all hover:border-brand/50 hover:bg-card"
                >
                    <CardHeader>
                        <div
                            class="size-12 rounded-xl bg-orange-500/10 text-orange-500 flex items-center justify-center mb-4"
                        >
                            <PieChart class="size-6" />
                        </div>
                        <CardTitle>{{ t("home.featAnalysisTitle") }}</CardTitle>
                        <CardDescription class="text-base pt-1">
                            {{ t("home.featAnalysisDesc") }}
                        </CardDescription>
                    </CardHeader>
                </Card>

                <!-- Feature 3: Recommend -->
                <Card
                    class="bg-card/50 border-border/50 transition-all hover:border-brand/50 hover:bg-card"
                >
                    <CardHeader>
                        <div
                            class="size-12 rounded-xl bg-green-500/10 text-green-500 flex items-center justify-center mb-4"
                        >
                            <Sparkles class="size-6" />
                        </div>
                        <CardTitle>{{
                            t("home.featureRecommendTitle")
                        }}</CardTitle>
                        <CardDescription class="text-base pt-1">
                            {{ t("home.featureRecommendDesc") }}
                        </CardDescription>
                    </CardHeader>
                </Card>

                <!-- Feature 4: Tracking -->
                <Card
                    class="bg-card/50 border-border/50 transition-all hover:border-brand/50 hover:bg-card"
                >
                    <CardHeader>
                        <div
                            class="size-12 rounded-xl bg-purple-500/10 text-purple-500 flex items-center justify-center mb-4"
                        >
                            <TrendingUp class="size-6" />
                        </div>
                        <CardTitle>{{ t("home.featTrackingTitle") }}</CardTitle>
                        <CardDescription class="text-base pt-1">
                            {{ t("home.featTrackingDesc") }}
                        </CardDescription>
                    </CardHeader>
                </Card>
            </div>
        </div>
    </div>
</template>
