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
const mealType = ref<MealType>("lunch");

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
                <div class="flex flex-col items-center justify-center gap-4">
                    <div
                        class="flex h-48 w-full max-w-md items-center justify-center rounded-2xl border border-dashed border-border bg-muted/30"
                        :class="
                            isDragOver ? 'ring-2 ring-ring bg-muted/40' : ''
                        "
                        @dragover.prevent="onDragOver"
                        @dragleave.prevent="onDragLeave"
                        @drop.prevent="onDrop"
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
                    <input
                        ref="cameraInput"
                        type="file"
                        accept="image/*"
                        capture="environment"
                        class="hidden"
                        @change="onCameraChange"
                    />
                    <div
                        class="flex flex-wrap items-center justify-center gap-3"
                    >
                        <Button variant="outline" @click="pickFile">
                            {{ t("record.upload") }}
                        </Button>
                        <Button variant="outline" @click="pickCamera">
                            {{ t("record.takePhoto") }}
                        </Button>
                        <Button
                            :disabled="!previewUrl || isLoading"
                            @click="analyze"
                        >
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
