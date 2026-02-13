<script setup lang="ts">
import {
    ArrowRight,
    Camera,
    ChartSpline,
    Download,
    Quote,
    Utensils,
    Zap,
} from "lucide-vue-next";

const { t } = useI18n();

useHead({
    title: t("home.heroTitle"),
    meta: [
        {
            name: "description",
            content: t("home.heroSubtitle"),
        },
    ],
});

const features = computed(() => [
    {
        icon: Camera,
        title: t("home.featureRecordTitle"),
        desc: t("home.featureRecordDesc"),
        color: "text-blue-500",
        bg: "bg-blue-500/10",
    },
    {
        icon: Zap,
        title: t("home.featureRecommendTitle"),
        desc: t("home.featureRecommendDesc"),
        color: "text-yellow-500",
        bg: "bg-yellow-500/10",
    },
    {
        icon: Utensils,
        title: t("home.featAnalysisTitle"),
        desc: t("home.featAnalysisDesc"),
        color: "text-green-500",
        bg: "bg-green-500/10",
    },
    {
        icon: ChartSpline,
        title: t("home.featTrackingTitle"),
        desc: t("home.featTrackingDesc"),
        color: "text-purple-500",
        bg: "bg-purple-500/10",
    },
]);

const testimonials = computed(() => [
    {
        text: t("home.testimonial1"),
        author: t("home.testimonialAuthor1"),
        avatar: "https://api.dicebear.com/7.x/avataaars/svg?seed=Mike",
    },
    {
        text: t("home.testimonial2"),
        author: t("home.testimonialAuthor2"),
        avatar: "https://api.dicebear.com/7.x/avataaars/svg?seed=Sarah",
    },
    {
        text: t("home.testimonial3"),
        author: t("home.testimonialAuthor3"),
        avatar: "https://api.dicebear.com/7.x/avataaars/svg?seed=John",
    },
]);
</script>

<template>
    <div class="flex flex-col min-h-[calc(100vh-4rem)]">
        <!-- Hero Section -->
        <section class="relative pt-20 pb-20 md:pt-32 md:pb-32 overflow-hidden">
            <div
                class="absolute inset-0 -z-10 bg-[radial-gradient(ellipse_at_top,var(--tw-gradient-stops))] from-primary/20 via-background to-background opacity-60"
            ></div>

            <div class="container mx-auto px-4 text-center">
                <div
                    class="inline-flex items-center rounded-full border border-primary/20 bg-primary/5 px-3 py-1 text-sm text-primary mb-8 backdrop-blur-sm"
                >
                    <span
                        class="flex h-2 w-2 rounded-full bg-primary mr-2 animate-pulse"
                    ></span>
                    Glosc Nutri App v1.0
                </div>

                <h1
                    class="font-display text-4xl font-extrabold tracking-tight text-foreground sm:text-6xl md:text-7xl leading-[1.1] text-balance mb-6"
                >
                    {{ t("home.heroTitle") }}
                </h1>

                <p
                    class="mx-auto max-w-2xl text-lg md:text-xl text-muted-foreground mb-10 text-balance"
                >
                    {{ t("home.heroSubtitle") }}
                </p>

                <div
                    class="flex flex-col sm:flex-row items-center justify-center gap-4"
                >
                    <Button
                        as-child
                        size="lg"
                        class="rounded-full h-12 px-8 text-base shadow-lg shadow-primary/20 hover:shadow-primary/30 transition-all"
                    >
                        <NuxtLink to="/download">
                            <Download class="mr-2 h-5 w-5" />
                            {{ t("home.ctaDownload") }}
                        </NuxtLink>
                    </Button>
                    <Button
                        as-child
                        variant="outline"
                        size="lg"
                        class="rounded-full h-12 px-8 text-base border-primary/20 hover:bg-primary/5"
                    >
                        <NuxtLink to="#features">
                            {{ t("home.ctaLearnMore") }}
                            <ArrowRight class="ml-2 h-4 w-4" />
                        </NuxtLink>
                    </Button>
                </div>
            </div>
        </section>

        <!-- Features Section -->
        <section id="features" class="py-24 bg-muted/30 relative">
            <div class="container mx-auto px-4">
                <div class="text-center max-w-3xl mx-auto mb-16">
                    <h2
                        class="font-display text-3xl md:text-4xl font-bold mb-4"
                    >
                        {{ t("home.featuresTitle") }}
                    </h2>
                    <p class="text-lg text-muted-foreground">
                        {{ t("home.featuresSubtitle") }}
                    </p>
                </div>

                <div class="grid md:grid-cols-2 lg:grid-cols-4 gap-6 lg:gap-8">
                    <Card
                        v-for="(feature, index) in features"
                        :key="index"
                        class="border-border/50 bg-card/50 backdrop-blur-sm hover:border-primary/50 transition-colors duration-300"
                    >
                        <CardHeader>
                            <div
                                class="w-12 h-12 rounded-xl flex items-center justify-center mb-4 transition-transform group-hover:scale-110 duration-300"
                                :class="feature.bg"
                            >
                                <component
                                    :is="feature.icon"
                                    class="w-6 h-6"
                                    :class="feature.color"
                                />
                            </div>
                            <CardTitle class="text-xl">{{
                                feature.title
                            }}</CardTitle>
                        </CardHeader>
                        <CardContent>
                            <p class="text-muted-foreground leading-relaxed">
                                {{ feature.desc }}
                            </p>
                        </CardContent>
                    </Card>
                </div>
            </div>
        </section>

        <!-- Testimonials Section -->
        <section class="py-24 overflow-hidden relative">
            <div
                class="absolute top-0 left-1/2 -translate-x-1/2 w-full h-full max-w-7xl pointer-events-none"
            >
                <div
                    class="absolute top-24 left-10 w-64 h-64 bg-primary/5 rounded-full blur-3xl"
                ></div>
                <div
                    class="absolute bottom-24 right-10 w-64 h-64 bg-blue-500/5 rounded-full blur-3xl"
                ></div>
            </div>

            <div class="container mx-auto px-4 relative">
                <div class="text-center mb-16">
                    <h2
                        class="font-display text-3xl md:text-4xl font-bold mb-4"
                    >
                        {{ t("home.testimonialTitle") }}
                    </h2>
                    <p class="text-lg text-muted-foreground">
                        {{ t("home.testimonialSubtitle") }}
                    </p>
                </div>

                <div class="grid md:grid-cols-3 gap-8">
                    <Card
                        v-for="(item, i) in testimonials"
                        :key="i"
                        class="bg-card border-border/50"
                    >
                        <CardContent class="pt-6">
                            <Quote class="h-8 w-8 text-primary/20 mb-4" />
                            <p class="text-muted-foreground mb-6">
                                {{ item.text }}
                            </p>
                            <div class="flex items-center gap-3">
                                <div
                                    class="h-10 w-10 rounded-full bg-muted overflow-hidden"
                                >
                                    <img
                                        :src="item.avatar"
                                        :alt="item.author"
                                        class="h-full w-full object-cover"
                                    />
                                </div>
                                <div class="font-medium text-sm">
                                    {{ item.author }}
                                </div>
                            </div>
                        </CardContent>
                    </Card>
                </div>
            </div>
        </section>

        <!-- CTA Section -->
        <section class="py-24 bg-primary/5 border-y border-primary/10">
            <div class="container mx-auto px-4 text-center">
                <h2
                    class="font-display text-3xl md:text-5xl font-bold mb-6 max-w-3xl mx-auto"
                >
                    {{ t("home.heroTitle") }}
                </h2>
                <p
                    class="text-xl text-muted-foreground mb-10 max-w-2xl mx-auto"
                >
                    {{ t("home.heroSubtitle") }}
                </p>
                <Button
                    as-child
                    size="lg"
                    class="rounded-full h-14 px-10 text-lg shadow-xl shadow-primary/20"
                >
                    <NuxtLink to="/download">
                        <Download class="mr-2 h-5 w-5" />
                        {{ t("home.ctaDownload") }}
                    </NuxtLink>
                </Button>
            </div>
        </section>
    </div>
</template>
