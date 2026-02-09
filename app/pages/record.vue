<script setup lang="ts">
definePageMeta({
    middleware: "auth",
});
import { UploadCloud } from "lucide-vue-next";
import { Skeleton } from "@/components/ui/skeleton";

interface VisionItem {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
    weight: number;
}

interface VisionResponse {
    success: boolean;
    data: {
        items: VisionItem[];
        suggestion: string;
    };
}

type MealType = "breakfast" | "lunch" | "dinner" | "snack";

const { t, locale } = useI18n();
const session = useSessionStore();
const router = useRouter();

const fileInput = ref<HTMLInputElement | null>(null);
const cameraInput = ref<HTMLInputElement | null>(null);
const selectedFile = ref<File | null>(null);
const previewUrl = ref<string | null>(null);
const isDragOver = ref(false);
const isLoading = ref(false);
const analysis = ref<VisionResponse["data"] | null>(null);

const getMealTypeByTime = (): MealType => {
    const hour = new Date().getHours();
    if (hour >= 5 && hour < 11) return "breakfast";
    if (hour >= 11 && hour < 16) return "lunch";
    if (hour >= 16 && hour < 22) return "dinner";
    return "snack";
};

const mealType = ref<MealType>(getMealTypeByTime());

const mealOptions = computed(() => [
    { value: "breakfast", label: t("meals.breakfast") },
    { value: "lunch", label: t("meals.lunch") },
    { value: "dinner", label: t("meals.dinner") },
    { value: "snack", label: t("meals.snack") },
]);

const analysisTotals = computed(() => {
    if (!analysis.value) return null;
    return analysis.value.items.reduce(
        (acc, item) => {
            // Assumption: per-item nutrition values are per 100g.
            const multiplier =
                typeof item.weight === "number" && Number.isFinite(item.weight)
                    ? Math.max(0, item.weight) / 100
                    : 1;
            acc.calories += (item.calories || 0) * multiplier;
            acc.protein += (item.protein || 0) * multiplier;
            acc.fat += (item.fat || 0) * multiplier;
            acc.carbs += (item.carbs || 0) * multiplier;
            return acc;
        },
        { calories: 0, protein: 0, fat: 0, carbs: 0 },
    );
});

const formatTotals = (totals: {
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
}) => ({
    calories: Math.round(totals.calories),
    protein: Math.round(totals.protein * 10) / 10,
    fat: Math.round(totals.fat * 10) / 10,
    carbs: Math.round(totals.carbs * 10) / 10,
});

const formattedAnalysisTotals = computed(() =>
    analysisTotals.value ? formatTotals(analysisTotals.value) : null,
);

const pickFile = () => {
    fileInput.value?.click();
};

const pickCamera = () => {
    cameraInput.value?.click();
};

const clearPreviewUrl = () => {
    if (previewUrl.value) {
        URL.revokeObjectURL(previewUrl.value);
    }
    previewUrl.value = null;
};

const setSelectedFile = (file: File) => {
    if (!file.type?.startsWith("image/")) return;
    selectedFile.value = file;
    clearPreviewUrl();
    previewUrl.value = URL.createObjectURL(file);
    analysis.value = null;
};

const onFileChange = (event: Event) => {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    setSelectedFile(file);
};

const onCameraChange = (event: Event) => {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    setSelectedFile(file);
};

const onDragOver = () => {
    isDragOver.value = true;
};

const onDragLeave = () => {
    isDragOver.value = false;
};

const onDrop = (event: DragEvent) => {
    isDragOver.value = false;
    const file = event.dataTransfer?.files?.[0];
    if (!file) return;
    setSelectedFile(file);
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
    const file = selectedFile.value;
    if (!file) return;
    isLoading.value = true;
    try {
        const image = await toBase64(file);
        const res = await session.authFetch<VisionResponse>(
            "/api/vision/analyze",
            {
                method: "POST",
                body: { image, locale: locale.value },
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
            type: mealType.value,
            imageUrl: previewUrl.value,
            items: analysis.value.items,
        },
    });
    analysis.value = null;
    selectedFile.value = null;
    clearPreviewUrl();
    if (fileInput.value) {
        fileInput.value.value = "";
    }
    if (cameraInput.value) {
        cameraInput.value.value = "";
    }
};

onBeforeUnmount(() => {
    clearPreviewUrl();
});
</script>

<template>
    <section class="space-y-6">
        <Card class="rounded-3xl bg-card/80 text-center shadow-sm">
            <CardHeader class="items-center">
                <CardTitle class="text-2xl font-semibold text-foreground">
                    {{ t("record.title") }}
                </CardTitle>
                <CardDescription>
                    {{ t("record.subtitle") }}
                </CardDescription>
            </CardHeader>
            <CardContent>
                <div
                    class="flex flex-col items-center justify-center gap-6 py-6"
                >
                    <div
                        class="group relative flex h-64 w-full max-w-md cursor-pointer flex-col items-center justify-center rounded-3xl border-2 border-dashed border-muted-foreground/25 bg-muted/10 transition-all hover:border-brand/50 hover:bg-brand/5"
                        :class="
                            isDragOver
                                ? 'border-brand bg-brand/10 ring-4 ring-brand/10'
                                : ''
                        "
                        @dragover.prevent="onDragOver"
                        @dragleave.prevent="onDragLeave"
                        @drop.prevent="onDrop"
                        @click="!previewUrl && pickFile()"
                    >
                        <img
                            v-if="previewUrl"
                            :src="previewUrl"
                            alt="Preview"
                            class="h-full w-full rounded-[20px] object-cover shadow-sm transition-transform group-hover:scale-[1.02]"
                        />
                        <div
                            v-else
                            class="flex flex-col items-center gap-4 text-muted-foreground transition-colors group-hover:text-brand"
                        >
                            <div
                                class="rounded-full bg-background p-4 shadow-sm ring-1 ring-border"
                            >
                                <UploadCloud class="size-8" />
                            </div>
                            <div
                                class="flex flex-col items-center gap-1 text-center"
                            >
                                <p class="text-sm font-semibold">
                                    {{ t("record.upload") }}
                                </p>
                                <p class="text-xs text-muted-foreground/70">
                                    Drag & drop or click to upload
                                </p>
                            </div>
                        </div>

                        <!-- Remove button if preview exists -->
                        <button
                            v-if="previewUrl"
                            @click.stop="clearPreviewUrl"
                            class="absolute top-2 right-2 rounded-full bg-black/50 p-1.5 text-white hover:bg-black/70 backdrop-blur-sm"
                        >
                            <svg
                                xmlns="http://www.w3.org/2000/svg"
                                width="16"
                                height="16"
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                stroke-width="2"
                                stroke-linecap="round"
                                stroke-linejoin="round"
                            >
                                <path d="M18 6 6 18" />
                                <path d="m6 6 12 12" />
                            </svg>
                        </button>
                    </div>

                    <input
                        ref="fileInput"
                        type="file"
                        accept="image/*"
                        class="hidden"
                        @change="onFileChange"
                    />
                    <input
                        ref="cameraInput"
                        type="file"
                        accept="image/*"
                        capture="environment"
                        class="hidden"
                        @change="onCameraChange"
                    />

                    <div
                        class="flex flex-col sm:flex-row items-center gap-3 w-full max-w-md"
                    >
                        <div class="grid grid-cols-2 gap-3 w-full">
                            <Button
                                variant="outline"
                                class="h-11"
                                @click="pickFile"
                            >
                                <UploadCloud class="mr-2 h-4 w-4" />
                                {{ t("record.upload") }}
                            </Button>
                            <Button
                                variant="outline"
                                class="h-11"
                                @click="pickCamera"
                            >
                                <svg
                                    xmlns="http://www.w3.org/2000/svg"
                                    width="16"
                                    height="16"
                                    viewBox="0 0 24 24"
                                    fill="none"
                                    stroke="currentColor"
                                    stroke-width="2"
                                    stroke-linecap="round"
                                    stroke-linejoin="round"
                                    class="mr-2"
                                >
                                    <path
                                        d="M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z"
                                    />
                                    <circle cx="12" cy="13" r="3" />
                                </svg>
                                {{ t("record.takePhoto") }}
                            </Button>
                        </div>
                        <Button
                            class="w-full sm:w-auto h-11 px-8 font-semibold shadow-lg shadow-brand/20 transition-all hover:scale-105 active:scale-95 disabled:hover:scale-100"
                            :disabled="!previewUrl || isLoading"
                            @click="analyze"
                        >
                            <span
                                v-if="isLoading"
                                class="mr-2 h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
                            />
                            <svg
                                v-else
                                xmlns="http://www.w3.org/2000/svg"
                                width="16"
                                height="16"
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                stroke-width="2"
                                stroke-linecap="round"
                                stroke-linejoin="round"
                                class="mr-2"
                            >
                                <path
                                    d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"
                                />
                            </svg>
                            {{ t("record.analyze") }}
                        </Button>
                    </div>
                </div>
            </CardContent>
        </Card>

        <div class="grid gap-4 lg:grid-cols-[1.2fr_0.8fr]">
            <Card class="rounded-3xl bg-card/80 shadow-sm">
                <CardHeader>
                    <CardTitle class="text-lg font-semibold text-foreground">
                        {{ t("record.adjust") }}
                    </CardTitle>
                </CardHeader>
                <CardContent>
                    <div v-if="isLoading" class="space-y-3">
                        <Skeleton class="h-6 w-2/3" />
                        <Skeleton class="h-16 w-full" />
                        <Skeleton class="h-16 w-full" />
                    </div>
                    <div v-else-if="analysis" class="space-y-3">
                        <div
                            v-for="item in analysis.items"
                            :key="item.name"
                            class="flex items-center justify-between rounded-2xl border border-border bg-muted/40 px-4 py-3"
                        >
                            <div>
                                <p
                                    class="text-sm font-semibold text-foreground"
                                >
                                    {{ item.name }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ item.calories }} kcal · P
                                    {{ item.protein }}g · C {{ item.carbs }}g ·
                                    F {{ item.fat }}g ·
                                    {{
                                        typeof item.weight === "number" &&
                                        Number.isFinite(item.weight)
                                            ? `${item.weight}g`
                                            : "100g"
                                    }}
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
                        class="rounded-2xl border border-dashed border-border p-6 text-center text-sm text-muted-foreground"
                    >
                        {{ t("record.analyzing") }}
                    </div>
                </CardContent>
            </Card>

            <Card class="rounded-3xl bg-card/80 shadow-sm">
                <CardHeader>
                    <CardTitle class="text-lg font-semibold text-foreground">
                        {{ t("record.confirm") }}
                    </CardTitle>
                    <CardDescription>
                        {{ t("record.subtitle") }}
                    </CardDescription>
                </CardHeader>
                <CardContent class="space-y-4">
                    <div class="space-y-2 text-sm">
                        <Label class="text-muted-foreground">
                            {{ t("record.mealType") }}
                        </Label>
                        <NativeSelect v-model="mealType" class="w-full">
                            <NativeSelectOption
                                v-for="option in mealOptions"
                                :key="option.value"
                                :value="option.value"
                            >
                                {{ option.label }}
                            </NativeSelectOption>
                        </NativeSelect>
                    </div>
                    <div
                        class="rounded-2xl border border-border bg-muted/40 p-4"
                    >
                        <p
                            class="text-xs uppercase tracking-[0.3em] text-muted-foreground"
                        >
                            {{ t("record.summary") }}
                        </p>
                        <div class="mt-3 grid grid-cols-2 gap-3 text-sm">
                            <div>
                                <p class="font-semibold text-foreground">
                                    {{
                                        formattedAnalysisTotals
                                            ? `${formattedAnalysisTotals.calories} kcal`
                                            : "--"
                                    }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.calories") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    {{
                                        formattedAnalysisTotals
                                            ? `P ${formattedAnalysisTotals.protein}g`
                                            : "--"
                                    }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.protein") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    {{
                                        formattedAnalysisTotals
                                            ? `C ${formattedAnalysisTotals.carbs}g`
                                            : "--"
                                    }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.carbs") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    {{
                                        formattedAnalysisTotals
                                            ? `F ${formattedAnalysisTotals.fat}g`
                                            : "--"
                                    }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.fat") }}
                                </p>
                            </div>
                        </div>
                    </div>
                    <Button
                        class="w-full"
                        :disabled="!analysis"
                        @click="confirmLog"
                    >
                        {{ t("record.confirm") }}
                    </Button>
                </CardContent>
            </Card>
        </div>
    </section>
</template>
