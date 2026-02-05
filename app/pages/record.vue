<script setup lang="ts">
import { UploadCloud } from "lucide-vue-next";
import { Skeleton } from "@/components/ui/skeleton";

interface VisionItem {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
}

interface VisionResponse {
    success: boolean;
    data: {
        items: VisionItem[];
        suggestion: string;
    };
}

const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const fileInput = ref<HTMLInputElement | null>(null);
const previewUrl = ref<string | null>(null);
const isLoading = ref(false);
const analysis = ref<VisionResponse["data"] | null>(null);

const pickFile = () => {
    fileInput.value?.click();
};

const onFileChange = (event: Event) => {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    previewUrl.value = URL.createObjectURL(file);
    analysis.value = null;
};

const toBase64 = (file: File) =>
    new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result as string);
        reader.onerror = () => reject(reader.error);
        reader.readAsDataURL(file);
    });

const analyze = async () => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }
    const file = fileInput.value?.files?.[0];
    if (!file) return;
    isLoading.value = true;
    try {
        const image = await toBase64(file);
        const res = await session.authFetch<VisionResponse>(
            "/api/vision/analyze",
            {
                method: "POST",
                body: { image },
            },
        );
        analysis.value = res.data;
    } finally {
        isLoading.value = false;
    }
};

const confirmLog = async () => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }
    if (!analysis.value) return;
    await session.authFetch("/api/logs", {
        method: "POST",
        body: {
            type: "lunch",
            imageUrl: previewUrl.value,
            items: analysis.value.items,
        },
    });
    analysis.value = null;
    previewUrl.value = null;
    if (fileInput.value) {
        fileInput.value.value = "";
    }
};
</script>

<template>
    <section class="space-y-6">
        <div
            class="rounded-3xl border border-border bg-card/80 p-6 text-center shadow-sm"
        >
            <h2 class="text-2xl font-semibold text-foreground">
                {{ t("record.title") }}
            </h2>
            <p class="mt-2 text-sm text-muted-foreground">
                {{ t("record.subtitle") }}
            </p>
            <div class="mt-6 flex flex-col items-center justify-center gap-4">
                <div
                    class="flex h-48 w-full max-w-md items-center justify-center rounded-2xl border border-dashed border-border bg-muted/30"
                >
                    <img
                        v-if="previewUrl"
                        :src="previewUrl"
                        alt="Preview"
                        class="h-full w-full rounded-2xl object-cover"
                    />
                    <div
                        v-else
                        class="flex flex-col items-center gap-2 text-muted-foreground"
                    >
                        <UploadCloud class="size-6" />
                        <span class="text-xs uppercase tracking-[0.3em]">{{
                            t("record.upload")
                        }}</span>
                    </div>
                </div>
                <input
                    ref="fileInput"
                    type="file"
                    accept="image/*"
                    class="hidden"
                    @change="onFileChange"
                />
                <div class="flex flex-wrap items-center justify-center gap-3">
                    <Button variant="outline" @click="pickFile">
                        {{ t("record.upload") }}
                    </Button>
                    <Button
                        :disabled="!previewUrl || isLoading"
                        @click="analyze"
                    >
                        {{ t("record.analyze") }}
                    </Button>
                </div>
            </div>
        </div>

        <div class="grid gap-4 lg:grid-cols-[1.2fr_0.8fr]">
            <div
                class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm"
            >
                <h3 class="text-lg font-semibold text-foreground">
                    {{ t("record.adjust") }}
                </h3>
                <div v-if="isLoading" class="mt-4 space-y-3">
                    <Skeleton class="h-6 w-2/3" />
                    <Skeleton class="h-16 w-full" />
                    <Skeleton class="h-16 w-full" />
                </div>
                <div v-else-if="analysis" class="mt-4 space-y-3">
                    <div
                        v-for="item in analysis.items"
                        :key="item.name"
                        class="flex items-center justify-between rounded-2xl border border-border bg-muted/40 px-4 py-3"
                    >
                        <div>
                            <p class="text-sm font-semibold text-foreground">
                                {{ item.name }}
                            </p>
                            <p class="text-xs text-muted-foreground">
                                {{ item.calories }} kcal · P {{ item.protein }}g
                                · C {{ item.carbs }}g · F {{ item.fat }}g
                            </p>
                        </div>
                        <Button size="sm" variant="ghost">{{
                            t("common.edit")
                        }}</Button>
                    </div>
                    <div
                        class="rounded-2xl border border-emerald-200/70 bg-emerald-50 p-4 text-sm text-emerald-900 dark:border-emerald-500/20 dark:bg-emerald-500/10 dark:text-emerald-100"
                    >
                        {{ analysis.suggestion }}
                    </div>
                </div>
                <div
                    v-else
                    class="mt-4 rounded-2xl border border-dashed border-border p-6 text-center text-sm text-muted-foreground"
                >
                    {{ t("record.analyzing") }}
                </div>
            </div>

            <div
                class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm"
            >
                <h3 class="text-lg font-semibold text-foreground">
                    {{ t("record.confirm") }}
                </h3>
                <p class="mt-2 text-sm text-muted-foreground">
                    {{ t("record.subtitle") }}
                </p>
                <Button
                    class="mt-6 w-full"
                    :disabled="!analysis"
                    @click="confirmLog"
                >
                    {{ t("record.confirm") }}
                </Button>
            </div>
        </div>
    </section>
</template>
