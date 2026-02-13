<script setup lang="ts">
import {
    Download,
    Smartphone,
    Monitor,
    Terminal,
    QrCode,
    Apple,
    ArrowRight,
} from "lucide-vue-next";
import qrcode from "qrcode";

const { t } = useI18n();
const releaseUrl = "https://github.com/glosc-ai/Glosc-Nutri/releases";

useHead({
    title: t("download.title"),
    meta: [
        {
            name: "description",
            content: t("download.heroSubtitle"),
        },
    ],
});

const supportedPlatforms = computed(() => [
    { name: t("download.platformWindows"), icon: Monitor },
    { name: t("download.platformMac"), icon: Apple },
    { name: t("download.platformLinux"), icon: Terminal },
    { name: t("download.platformAndroid"), icon: Smartphone },
    { name: t("download.platformIos"), icon: Apple },
]);

const releaseQrcode = computed(() => {
    const canvas = document.createElement("canvas");
    qrcode.toCanvas(canvas, releaseUrl, { width: 256 });
    return canvas.toDataURL();
});
</script>

<template>
    <div class="flex flex-col min-h-[calc(100vh-4rem)]">
        <section
            class="py-20 md:py-32 text-center container mx-auto px-4 flex-1 flex flex-col items-center justify-center"
        >
            <!-- Icon Badge -->
            <div
                class="mx-auto mb-8 flex size-20 items-center justify-center rounded-3xl bg-primary/10 text-primary shadow-sm"
            >
                <Download class="size-10" />
            </div>

            <!-- Title & Subtitle -->
            <h1
                class="font-display text-4xl font-extrabold tracking-tight sm:text-6xl mb-6 bg-linear-to-r from-gray-900 to-gray-600 bg-clip-text text-transparent dark:from-white dark:to-gray-400"
            >
                {{ t("download.heroTitle") }}
            </h1>
            <p class="text-xl text-muted-foreground max-w-2xl mx-auto mb-10">
                {{ t("download.heroSubtitle") }}
            </p>

            <!-- Main Download Action -->
            <div class="flex flex-col items-center gap-6 mb-16 w-full max-w-md">
                <Button
                    as-child
                    size="lg"
                    class="w-full h-14 text-lg font-semibold rounded-full shadow-lg hover:shadow-xl transition-all"
                >
                    <a
                        :href="releaseUrl"
                        target="_blank"
                        rel="noopener noreferrer"
                        class="flex items-center justify-center gap-3"
                    >
                        <Download class="w-6 h-6" />
                        {{ t("download.openNow") }}
                        <ArrowRight class="w-5 h-5 opacity-50" />
                    </a>
                </Button>

                <!-- Supported Platforms List -->
                <div
                    class="flex flex-wrap items-center justify-center gap-4 text-sm text-muted-foreground"
                >
                    <span class="font-medium mr-2">{{
                        t("download.supportedVersions")
                    }}</span>
                    <div class="flex items-center gap-3">
                        <div
                            v-for="platform in supportedPlatforms"
                            :key="platform.name"
                            class="flex items-center justify-center w-8 h-8 rounded-full bg-muted/50 hover:bg-muted hover:text-primary transition-colors cursor-help"
                            :title="platform.name"
                        >
                            <component :is="platform.icon" class="w-4 h-4" />
                        </div>
                    </div>
                </div>
            </div>

            <!-- Mobile Scan Section (Simplified) -->
            <div
                class="bg-muted/30 border border-muted/50 rounded-3xl p-8 max-w-3xl mx-auto flex flex-col md:flex-row items-center gap-8 md:gap-12"
            >
                <div class="flex-1 text-left">
                    <h3
                        class="font-display text-xl font-bold mb-2 flex items-center gap-2"
                    >
                        <Smartphone class="w-5 h-5 text-primary" />
                        {{ t("download.scanQr") }}
                    </h3>
                    <p class="text-sm text-muted-foreground mb-4">
                        {{ t("download.qrDescription") }}
                    </p>
                    <div
                        class="flex flex-wrap gap-2 text-xs font-medium text-muted-foreground"
                    >
                        <span
                            class="px-2 py-1 rounded bg-background/50 border"
                            >{{ t("download.platformAndroid") }}</span
                        >
                        <span
                            class="px-2 py-1 rounded bg-background/50 border"
                            >{{ t("download.platformIos") }}</span
                        >
                    </div>
                </div>
                <div class="bg-white p-3 rounded-xl shadow-sm shrink-0">
                    <div
                        class="w-32 h-32 bg-neutral-100 flex items-center justify-center rounded border-2 border-dashed border-neutral-300"
                    >
                        <img
                            :src="releaseQrcode"
                            alt="QR Code"
                            class="w-32 h-32"
                        />
                    </div>
                </div>
            </div>
        </section>
    </div>
</template>
