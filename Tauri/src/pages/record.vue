<script setup lang="ts">
import {
    addDays,
    addMonths,
    subMonths,
    endOfMonth,
    endOfWeek,
    format,
    isSameDay,
    isSameMonth,
    startOfMonth,
    startOfWeek,
} from "date-fns";
import type { DateValue } from "@internationalized/date";
import { getLocalTimeZone, parseDate, today } from "@internationalized/date";
import {
    UploadCloud,
    ChevronLeft,
    ChevronRight,
    Calendar as CalendarIcon,
    Coffee,
    Utensils,
    Moon,
    Apple,
    Flame,
    Beef,
    Wheat,
    Droplet,
    Trash2,
    X,
    MoreHorizontal,
    Edit,
} from "lucide-vue-next";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
    DropdownMenu,
    DropdownMenuContent,
    DropdownMenuItem,
    DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";

interface VisionItem {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
    weight: number;
    basis?: "per100g" | "total";
}

interface VisionResponse {
    success: boolean;
    data: {
        items: VisionItem[];
        suggestion: string;
    };
}

interface NutritionTotals {
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
}

interface FoodItem extends NutritionTotals {
    name: string;
    servingSize?: string;
    weight?: number;
    basis?: "per100g" | "total";
}

interface FoodLog {
    _id: string;
    type: MealType;
    items: FoodItem[];
    totalNutrition: NutritionTotals;
    loggedAt: string;
    healthScore?: number;
}

type MealType = "breakfast" | "lunch" | "dinner" | "snack";

const { t, locale } = useI18n();
const session = useSessionStore();
const router = useRouter();

const monthCursor = ref(new Date());
const monthStart = computed(() => startOfMonth(monthCursor.value));
const monthEnd = computed(() => endOfMonth(monthCursor.value));
const monthStartKey = computed(() => format(monthStart.value, "yyyy-MM-dd"));
const monthEndKey = computed(() => format(monthEnd.value, "yyyy-MM-dd"));

const monthRangeQuery = computed(() => ({
    start: monthStartKey.value,
    end: monthEndKey.value,
}));

const prevMonth = () => {
    monthCursor.value = subMonths(monthCursor.value, 1);
};

const nextMonth = () => {
    monthCursor.value = addMonths(monthCursor.value, 1);
};

const monthLogs = ref<FoodLog[]>([]);
const refreshMonthLogs = async () => {
    monthLogs.value = await session.authFetch<FoodLog[]>("/api/logs/range", {
        query: monthRangeQuery.value,
        headers: { "Accept-Language": locale.value },
    });
};

watch(
    [() => session.isAuthenticated, monthRangeQuery],
    ([isReady]) => {
        if (isReady) {
            void refreshMonthLogs();
        } else {
            monthLogs.value = [];
        }
    },
    { immediate: true },
);

const selectedDate = ref(new Date());
const selectedDateKey = computed(() =>
    format(selectedDate.value, "yyyy-MM-dd"),
);

const logsByDate = computed(() => {
    const map = new Map<string, FoodLog[]>();
    for (const log of monthLogs.value || []) {
        const key = format(new Date(log.loggedAt), "yyyy-MM-dd");
        const bucket = map.get(key);
        if (bucket) bucket.push(log);
        else map.set(key, [log]);
    }
    for (const [, bucket] of map) {
        bucket.sort(
            (a, b) =>
                new Date(a.loggedAt).getTime() - new Date(b.loggedAt).getTime(),
        );
    }
    return map;
});

const selectedDayLogs = computed(
    () => logsByDate.value.get(selectedDateKey.value) || [],
);

const selectedDayTotals = computed(() => {
    const base = { calories: 0, protein: 0, fat: 0, carbs: 0 };
    if (!selectedDayLogs.value.length) return base;
    const result = selectedDayLogs.value.reduce(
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
        calories: Math.round(result.calories),
        protein: Math.round(result.protein * 10) / 10,
        fat: Math.round(result.fat * 10) / 10,
        carbs: Math.round(result.carbs * 10) / 10,
    };
});

const calendarDays = computed(() => {
    const start = startOfWeek(monthStart.value, { weekStartsOn: 1 });
    const end = endOfWeek(monthEnd.value, { weekStartsOn: 1 });
    const days: Date[] = [];
    let cursor = start;
    while (cursor <= end) {
        days.push(cursor);
        cursor = addDays(cursor, 1);
    }
    return days;
});

const weekdayLabels = computed(() => {
    const isZh = locale.value === "zh";
    return isZh
        ? ["一", "二", "三", "四", "五", "六", "日"]
        : ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
});

const mealOrder: MealType[] = ["breakfast", "lunch", "dinner", "snack"];
const mealShort = computed(() => {
    const labels = {
        breakfast: t("meals.breakfast"),
        lunch: t("meals.lunch"),
        dinner: t("meals.dinner"),
        snack: t("meals.snack"),
    } as const;
    return {
        breakfast: labels.breakfast.slice(0, 1),
        lunch: labels.lunch.slice(0, 1),
        dinner: labels.dinner.slice(0, 1),
        snack: labels.snack.slice(0, 1),
    };
});

const mealIcon = {
    breakfast: Coffee,
    lunch: Utensils,
    dinner: Moon,
    snack: Apple,
};

const getMealIcon = (type: MealType) => mealIcon[type];

const isEditOpen = ref(false);
const editingLogId = ref<string | null>(null);
const editMealType = ref<MealType>("snack");
const editLogDate = ref("");
const editLogTime = ref("");
const editItems = ref<FoodItem[]>([]);
const editAiText = ref("");
const editAiSuggestion = ref("");
const isRegeneratingEdit = ref(false);
const isSavingEdit = ref(false);
const isDeletingLog = ref(false);

const toNumberOrZero = (value: unknown) => {
    const num = typeof value === "number" ? value : Number(value);
    return Number.isFinite(num) ? num : 0;
};

const multiplierFromWeight = (weight?: number) => {
    const hasWeight = typeof weight === "number" && Number.isFinite(weight);
    return hasWeight ? Math.max(0, weight) / 100 : 1;
};

const toTotalFromMaybePer100g = (
    value: number,
    item: { weight?: number; basis?: "per100g" | "total" },
) => {
    const basis = item?.basis;
    if (basis === "total") return Number(value) || 0;
    // Backward compatibility: missing basis -> assume per100g when weight is present.
    return (Number(value) || 0) * multiplierFromWeight(item?.weight);
};

const openEditLog = (log: FoodLog) => {
    editingLogId.value = log._id;
    editMealType.value = log.type;

    const loggedAt = new Date(log.loggedAt);
    if (Number.isFinite(loggedAt.getTime())) {
        editLogDate.value = format(loggedAt, "yyyy-MM-dd");
        editLogTime.value = format(loggedAt, "HH:mm");
    } else {
        editLogDate.value = format(selectedDate.value, "yyyy-MM-dd");
        editLogTime.value = format(new Date(), "HH:mm");
    }

    editItems.value = (log.items || []).map((item) => {
        const weight =
            typeof item?.weight === "number" && Number.isFinite(item.weight)
                ? item.weight
                : undefined;
        const basis = (item as any)?.basis as FoodItem["basis"];
        return {
            name: item?.name || "",
            servingSize: item?.servingSize,
            weight,
            // Editor always shows totals for the portion.
            calories: toTotalFromMaybePer100g(toNumberOrZero(item?.calories), {
                weight,
                basis,
            }),
            protein: toTotalFromMaybePer100g(toNumberOrZero(item?.protein), {
                weight,
                basis,
            }),
            fat: toTotalFromMaybePer100g(toNumberOrZero(item?.fat), {
                weight,
                basis,
            }),
            carbs: toTotalFromMaybePer100g(toNumberOrZero(item?.carbs), {
                weight,
                basis,
            }),
            basis: "total",
        };
    });

    editAiText.value = editItems.value
        .map((item) => {
            const name = (item?.name || "").trim();
            if (!name) return "";
            const weight =
                typeof item?.weight === "number" && Number.isFinite(item.weight)
                    ? ` ${item.weight}g`
                    : "";
            return `${name}${weight}`;
        })
        .filter(Boolean)
        .join("\n");
    editAiSuggestion.value = "";
    isEditOpen.value = true;
};

const closeEditLog = () => {
    isEditOpen.value = false;
    editingLogId.value = null;
    editLogDate.value = "";
    editLogTime.value = "";
    editItems.value = [];
    editAiText.value = "";
    editAiSuggestion.value = "";
    isRegeneratingEdit.value = false;
};

const regenerateEditFromText = async () => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }

    const fallbackFromItems = editItems.value
        .map((item) => {
            const name = (item?.name || "").trim();
            if (!name) return "";
            const weight =
                typeof item?.weight === "number" && Number.isFinite(item.weight)
                    ? ` ${item.weight}g`
                    : "";
            return `${name}${weight}`;
        })
        .filter(Boolean)
        .join("\n");

    const text = (editAiText.value || "").trim() || fallbackFromItems;
    if (!text) return;

    isRegeneratingEdit.value = true;
    try {
        const res = await session.authFetch<VisionResponse>(
            "/api/vision/analyze-text",
            {
                method: "POST",
                body: { text, locale: locale.value },
            },
        );

        editItems.value = (res.data?.items || []).map((item) => ({
            name: String(item?.name || ""),
            weight:
                typeof item?.weight === "number" && Number.isFinite(item.weight)
                    ? item.weight
                    : undefined,
            calories: toNumberOrZero(item?.calories),
            protein: toNumberOrZero(item?.protein),
            fat: toNumberOrZero(item?.fat),
            carbs: toNumberOrZero(item?.carbs),
            basis: "total",
        }));
        editAiSuggestion.value = String(res.data?.suggestion || "");
    } catch (err) {
        editAiSuggestion.value = "";
        // Keep UX minimal: fallback to alert.
        window.alert(t("recommend.aiFailed"));
    } finally {
        isRegeneratingEdit.value = false;
    }
};

const canRegenerateEdit = computed(() => {
    const hasText = (editAiText.value || "").trim().length > 0;
    const hasItems = (editItems.value || []).some(
        (item) => (item?.name || "").trim().length > 0,
    );
    return hasText || hasItems;
});

const composeLoggedAt = (dateStr: string, timeStr: string) => {
    const d = (dateStr || "").trim();
    if (!d) return null;
    const t = (timeStr || "").trim() || "00:00";
    const timeWithSeconds = t.length === 5 ? `${t}:00` : t;
    const parsed = new Date(`${d}T${timeWithSeconds}`);
    return Number.isFinite(parsed.getTime()) ? parsed : null;
};

const editTotals = computed<NutritionTotals>(() => {
    return editItems.value.reduce(
        (acc, item) => {
            acc.calories += Number(item.calories) || 0;
            acc.protein += Number(item.protein) || 0;
            acc.fat += Number(item.fat) || 0;
            acc.carbs += Number(item.carbs) || 0;
            return acc;
        },
        { calories: 0, protein: 0, fat: 0, carbs: 0 },
    );
});

const formattedEditTotals = computed(() => formatTotals(editTotals.value));

const removeEditItem = (index: number) => {
    editItems.value.splice(index, 1);
};

const deleteLog = async (id: string) => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }
    if (!id) return;

    const ok = window.confirm(t("history.deleteConfirm"));
    if (!ok) return;

    isDeletingLog.value = true;
    try {
        await session.authFetch(`/api/logs/${id}`, {
            method: "DELETE",
        });

        if (editingLogId.value === id) {
            closeEditLog();
        }
        await refreshMonthLogs();
    } finally {
        isDeletingLog.value = false;
    }
};

const saveEditLog = async () => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }
    if (!editingLogId.value) return;

    const loggedAt = composeLoggedAt(editLogDate.value, editLogTime.value);

    isSavingEdit.value = true;
    try {
        const items = editItems.value
            .map((item) => ({
                name: (item?.name || "").trim(),
                servingSize: item?.servingSize?.trim() || undefined,
                weight:
                    typeof item?.weight === "number" &&
                    Number.isFinite(item.weight)
                        ? item.weight
                        : undefined,
                basis: "total" as const,
                calories: toNumberOrZero(item?.calories),
                protein: toNumberOrZero(item?.protein),
                fat: toNumberOrZero(item?.fat),
                carbs: toNumberOrZero(item?.carbs),
            }))
            .filter((item) => item.name.length > 0);

        await session.authFetch(`/api/logs/${editingLogId.value}`, {
            method: "PUT",
            body: {
                type: editMealType.value,
                items,
                ...(loggedAt ? { loggedAt: loggedAt.toISOString() } : {}),
            },
        });

        const target = loggedAt || new Date(selectedDate.value);
        monthCursor.value = target;
        selectedDate.value = target;

        closeEditLog();
        await refreshMonthLogs();
    } finally {
        isSavingEdit.value = false;
    }
};

const getDaySummary = (day: Date) => {
    const key = format(day, "yyyy-MM-dd");
    const logs = logsByDate.value.get(key) || [];
    const types = new Set<MealType>();
    let calories = 0;
    for (const log of logs) {
        types.add(log.type);
        calories += log.totalNutrition?.calories || 0;
    }
    return {
        key,
        logs,
        types,
        calories: Math.round(calories),
    };
};

const fileInput = ref<HTMLInputElement | null>(null);
const cameraInput = ref<HTMLInputElement | null>(null);
const selectedFile = ref<File | null>(null);
const previewUrl = ref<string | null>(null);
const isDragOver = ref(false);
const isLoading = ref(false);
const analysis = ref<VisionResponse["data"] | null>(null);
const isAddOpen = ref(false);
const manualText = ref("");
const addInputMode = ref<"image" | "manual">("image");
const logDate = ref(format(selectedDate.value, "yyyy-MM-dd"));
const logTime = ref(format(new Date(), "HH:mm"));

const defaultPlaceholder = today(getLocalTimeZone());

const addDateValue = computed<DateValue | undefined>({
    get() {
        const value = (logDate.value || "").trim();
        return value ? parseDate(value) : undefined;
    },
    set(v) {
        logDate.value = v
            ? format(v.toDate(getLocalTimeZone()), "yyyy-MM-dd")
            : "";
    },
});

const editDateValue = computed<DateValue | undefined>({
    get() {
        const value = (editLogDate.value || "").trim();
        return value ? parseDate(value) : undefined;
    },
    set(v) {
        editLogDate.value = v
            ? format(v.toDate(getLocalTimeZone()), "yyyy-MM-dd")
            : "";
    },
});

const resetAddLogDateTime = () => {
    logDate.value = format(selectedDate.value, "yyyy-MM-dd");
    logTime.value = format(new Date(), "HH:mm");
};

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
            acc.calories += Number(item.calories) || 0;
            acc.protein += Number(item.protein) || 0;
            acc.fat += Number(item.fat) || 0;
            acc.carbs += Number(item.carbs) || 0;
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
    addInputMode.value = "image";
    selectedFile.value = file;
    manualText.value = "";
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
    addInputMode.value = "image";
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

const analyzeText = async () => {
    if (!session.isAuthenticated) {
        await router.push("/auth/login");
        return;
    }
    const text = manualText.value.trim();
    if (!text) return;

    addInputMode.value = "manual";
    isLoading.value = true;
    try {
        // Manual mode: clear image preview to avoid mixed sources.
        selectedFile.value = null;
        clearPreviewUrl();
        if (fileInput.value) fileInput.value.value = "";
        if (cameraInput.value) cameraInput.value.value = "";

        const res = await session.authFetch<VisionResponse>(
            "/api/vision/analyze-text",
            {
                method: "POST",
                body: { text, locale: locale.value },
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

    const loggedAt =
        composeLoggedAt(logDate.value, logTime.value) || new Date();
    await session.authFetch("/api/logs", {
        method: "POST",
        body: {
            type: mealType.value,
            imageUrl: previewUrl.value,
            items: (analysis.value.items || []).map((item) => ({
                ...item,
                basis: "total" as const,
            })),
            loggedAt: loggedAt.toISOString(),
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

    isAddOpen.value = false;
    monthCursor.value = loggedAt;
    selectedDate.value = loggedAt;
    await refreshMonthLogs();
};

watch(
    () => isAddOpen.value,
    (open) => {
        if (open) {
            resetAddLogDateTime();
            return;
        }

        if (!open) {
            analysis.value = null;
            selectedFile.value = null;
            manualText.value = "";
            addInputMode.value = "image";
            clearPreviewUrl();
            isDragOver.value = false;
            isLoading.value = false;
            resetAddLogDateTime();
            if (fileInput.value) fileInput.value.value = "";
            if (cameraInput.value) cameraInput.value.value = "";
        }
    },
);

onBeforeUnmount(() => {
    clearPreviewUrl();
});
</script>

<template>
    <section class="space-y-6">
        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader
                class="flex flex-row items-center justify-between space-y-0 p-6"
            >
                <div class="flex items-center gap-4">
                    <!-- <CardTitle class="text-xl font-semibold text-foreground">
                        {{ t("record.title") }}
                    </CardTitle> -->
                    <div
                        class="flex items-center rounded-full border border-border bg-background shadow-sm"
                    >
                        <button
                            class="flex h-8 w-8 items-center justify-center rounded-l-full hover:bg-muted"
                            @click="prevMonth"
                        >
                            <ChevronLeft class="h-4 w-4" />
                        </button>
                        <span class="w-24 text-center text-sm font-medium">
                            {{ format(monthCursor, "yyyy-MM") }}
                        </span>
                        <button
                            class="flex h-8 w-8 items-center justify-center rounded-r-full hover:bg-muted"
                            @click="nextMonth"
                        >
                            <ChevronRight class="h-4 w-4" />
                        </button>
                    </div>
                </div>

                <Dialog v-model:open="isAddOpen">
                    <DialogTrigger as-child>
                        <Button class="rounded-full px-6 font-semibold">
                            {{ t("record.addLog") }}
                        </Button>
                    </DialogTrigger>

                    <DialogContent class="max-w-3xl max-h-screen">
                        <DialogHeader>
                            <DialogTitle>{{ t("record.title") }}</DialogTitle>
                            <DialogDescription>
                                {{ t("record.subtitle") }}
                            </DialogDescription>
                        </DialogHeader>

                        <div
                            class="space-y-6 pt-2 overflow-auto max-h-[calc(100vh-100px)]"
                        >
                            <div
                                class="grid gap-3 rounded-3xl border border-border bg-card/50 p-4 sm:grid-cols-2"
                            >
                                <div class="space-y-2">
                                    <Label class="text-muted-foreground">
                                        {{ t("record.logDate") }}
                                    </Label>
                                    <Popover v-slot="{ close }">
                                        <PopoverTrigger as-child>
                                            <Button
                                                variant="outline"
                                                class="w-full justify-start text-left font-normal"
                                            >
                                                <CalendarIcon
                                                    class="mr-2 h-4 w-4"
                                                />
                                                {{ logDate }}
                                            </Button>
                                        </PopoverTrigger>
                                        <PopoverContent
                                            class="w-auto p-0"
                                            align="start"
                                        >
                                            <Calendar
                                                v-model="addDateValue"
                                                :default-placeholder="
                                                    defaultPlaceholder
                                                "
                                                layout="month-and-year"
                                                initial-focus
                                                @update:model-value="close"
                                            />
                                        </PopoverContent>
                                    </Popover>
                                </div>
                                <div class="space-y-2">
                                    <Label class="text-muted-foreground">
                                        {{ t("record.logTime") }}
                                    </Label>
                                    <input
                                        v-model="logTime"
                                        type="time"
                                        class="file:text-foreground placeholder:text-muted-foreground selection:bg-primary selection:text-primary-foreground dark:bg-input/30 border-input h-9 w-full min-w-0 rounded-md border bg-transparent px-3 py-1 text-base shadow-xs transition-[color,box-shadow] outline-none disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-50 md:text-sm focus-visible:border-ring focus-visible:ring-ring/50 focus-visible:ring-[3px] aria-invalid:ring-destructive/20 dark:aria-invalid:ring-destructive/40 aria-invalid:border-destructive"
                                    />
                                </div>
                            </div>

                            <Tabs
                                v-model="addInputMode"
                                default-value="image"
                                class="w-full"
                            >
                                <TabsList>
                                    <TabsTrigger value="image">
                                        {{ t("record.upload") }}
                                    </TabsTrigger>
                                    <TabsTrigger value="manual">
                                        {{ t("record.manualInput") }}
                                    </TabsTrigger>
                                </TabsList>

                                <TabsContent value="image" class="space-y-4">
                                    <div
                                        class="group relative flex h-64 w-full cursor-pointer flex-col items-center justify-center rounded-3xl border-2 border-dashed border-muted-foreground/25 bg-muted/10 transition-all hover:border-brand/50 hover:bg-brand/5"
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
                                                <p
                                                    class="text-sm font-semibold"
                                                >
                                                    {{ t("record.upload") }}
                                                </p>
                                                <p
                                                    class="text-xs text-muted-foreground/70"
                                                >
                                                    Drag & drop or click to
                                                    upload
                                                </p>
                                            </div>
                                        </div>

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
                                        class="flex flex-col gap-3 sm:flex-row sm:items-center"
                                    >
                                        <div
                                            class="grid w-full grid-cols-2 gap-3"
                                        >
                                            <Button
                                                variant="outline"
                                                class="h-11"
                                                @click="pickFile"
                                            >
                                                <UploadCloud
                                                    class="mr-2 h-4 w-4"
                                                />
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
                                                    <circle
                                                        cx="12"
                                                        cy="13"
                                                        r="3"
                                                    />
                                                </svg>
                                                {{ t("record.takePhoto") }}
                                            </Button>
                                        </div>
                                        <Button
                                            class="h-11 w-full px-8 font-semibold shadow-lg shadow-brand/20 transition-all hover:scale-105 active:scale-95 disabled:hover:scale-100 sm:w-auto"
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
                                </TabsContent>

                                <TabsContent value="manual">
                                    <div
                                        class="rounded-3xl border border-border bg-muted/20 p-4"
                                    >
                                        <div
                                            class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between"
                                        >
                                            <div class="space-y-1">
                                                <p
                                                    class="text-sm font-semibold text-foreground"
                                                >
                                                    {{
                                                        t("record.manualInput")
                                                    }}
                                                </p>
                                                <p
                                                    class="text-xs text-muted-foreground"
                                                >
                                                    {{ t("record.manualHint") }}
                                                </p>
                                            </div>
                                            <Button
                                                variant="outline"
                                                class="h-11 shrink-0"
                                                :disabled="
                                                    !manualText.trim() ||
                                                    isLoading
                                                "
                                                @click="analyzeText"
                                            >
                                                <span
                                                    v-if="isLoading"
                                                    class="mr-2 h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
                                                />
                                                {{ t("record.manualAnalyze") }}
                                            </Button>
                                        </div>

                                        <textarea
                                            v-model="manualText"
                                            rows="3"
                                            class="mt-3 w-full resize-none rounded-2xl border border-input bg-background/60 px-3 py-2 text-sm text-foreground shadow-xs outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-2 focus-visible:ring-ring/30"
                                            :placeholder="
                                                t('record.manualPlaceholder')
                                            "
                                        />
                                    </div>
                                </TabsContent>
                            </Tabs>

                            <div class="grid gap-4 lg:grid-cols-[1.2fr_0.8fr]">
                                <Card class="rounded-3xl bg-card/80 shadow-sm">
                                    <CardHeader>
                                        <CardTitle
                                            class="text-lg font-semibold text-foreground"
                                        >
                                            {{ t("record.adjust") }}
                                        </CardTitle>
                                    </CardHeader>
                                    <CardContent>
                                        <Transition name="fade" mode="out-in">
                                            <div
                                                v-if="isLoading"
                                                class="space-y-3"
                                            >
                                                <div
                                                    class="rounded-2xl border border-brand/20 bg-brand/5 p-4"
                                                >
                                                    <div
                                                        class="flex items-center gap-2 text-sm font-medium text-brand"
                                                    >
                                                        <span
                                                            class="h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
                                                        />
                                                        {{
                                                            t(
                                                                "record.recognizing",
                                                            )
                                                        }}
                                                    </div>
                                                    <div
                                                        class="mt-3 h-2 overflow-hidden rounded-full bg-brand/15"
                                                    >
                                                        <div
                                                            class="recognizing-progress h-full w-1/3 rounded-full bg-brand"
                                                        />
                                                    </div>
                                                    <p
                                                        class="mt-2 text-xs text-muted-foreground"
                                                    >
                                                        {{
                                                            t(
                                                                "record.recognizingHint",
                                                            )
                                                        }}
                                                    </p>
                                                </div>
                                                <Skeleton class="h-6 w-2/3" />
                                                <Skeleton class="h-16 w-full" />
                                                <Skeleton class="h-16 w-full" />
                                            </div>
                                            <div
                                                v-else-if="analysis"
                                                class="space-y-3"
                                            >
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
                                                        <p
                                                            class="text-xs text-muted-foreground"
                                                        >
                                                            {{ item.calories }}
                                                            kcal · P
                                                            {{ item.protein }}g
                                                            · C
                                                            {{ item.carbs }}g ·
                                                            F {{ item.fat }}g ·
                                                            份量：{{
                                                                typeof item.weight ===
                                                                    "number" &&
                                                                Number.isFinite(
                                                                    item.weight,
                                                                )
                                                                    ? `${item.weight}g`
                                                                    : "-"
                                                            }}
                                                        </p>
                                                    </div>
                                                    <Button
                                                        size="sm"
                                                        variant="ghost"
                                                        >{{
                                                            t("common.edit")
                                                        }}</Button
                                                    >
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
                                        </Transition>
                                    </CardContent>
                                </Card>

                                <Card class="rounded-3xl bg-card/80 shadow-sm">
                                    <CardHeader>
                                        <CardTitle
                                            class="text-lg font-semibold text-foreground"
                                        >
                                            {{ t("record.confirm") }}
                                        </CardTitle>
                                        <CardDescription>
                                            {{ t("record.subtitle") }}
                                        </CardDescription>
                                    </CardHeader>
                                    <CardContent class="space-y-4">
                                        <div class="space-y-2 text-sm">
                                            <Label
                                                class="text-muted-foreground"
                                            >
                                                {{ t("record.mealType") }}
                                            </Label>
                                            <NativeSelect
                                                v-model="mealType"
                                                class="w-full"
                                            >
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
                                            <div
                                                class="mt-3 grid grid-cols-2 gap-3 text-sm"
                                            >
                                                <div>
                                                    <p
                                                        class="font-semibold text-foreground"
                                                    >
                                                        {{
                                                            formattedAnalysisTotals
                                                                ? `${formattedAnalysisTotals.calories} kcal`
                                                                : "--"
                                                        }}
                                                    </p>
                                                    <p
                                                        class="text-xs text-muted-foreground"
                                                    >
                                                        {{
                                                            t(
                                                                "dashboard.calories",
                                                            )
                                                        }}
                                                    </p>
                                                </div>
                                                <div>
                                                    <p
                                                        class="font-semibold text-foreground"
                                                    >
                                                        {{
                                                            formattedAnalysisTotals
                                                                ? `P ${formattedAnalysisTotals.protein}g`
                                                                : "--"
                                                        }}
                                                    </p>
                                                    <p
                                                        class="text-xs text-muted-foreground"
                                                    >
                                                        {{
                                                            t(
                                                                "dashboard.protein",
                                                            )
                                                        }}
                                                    </p>
                                                </div>
                                                <div>
                                                    <p
                                                        class="font-semibold text-foreground"
                                                    >
                                                        {{
                                                            formattedAnalysisTotals
                                                                ? `C ${formattedAnalysisTotals.carbs}g`
                                                                : "--"
                                                        }}
                                                    </p>
                                                    <p
                                                        class="text-xs text-muted-foreground"
                                                    >
                                                        {{
                                                            t("dashboard.carbs")
                                                        }}
                                                    </p>
                                                </div>
                                                <div>
                                                    <p
                                                        class="font-semibold text-foreground"
                                                    >
                                                        {{
                                                            formattedAnalysisTotals
                                                                ? `F ${formattedAnalysisTotals.fat}g`
                                                                : "--"
                                                        }}
                                                    </p>
                                                    <p
                                                        class="text-xs text-muted-foreground"
                                                    >
                                                        {{ t("dashboard.fat") }}
                                                    </p>
                                                </div>
                                            </div>
                                        </div>
                                    </CardContent>
                                </Card>
                            </div>
                            <Button
                                class="w-full"
                                :disabled="!analysis"
                                @click="confirmLog"
                            >
                                {{ t("record.confirm") }}
                            </Button>
                        </div>
                    </DialogContent>
                </Dialog>
            </CardHeader>

            <CardContent class="p-4 sm:p-6">
                <div class="grid grid-cols-7 gap-2">
                    <div
                        v-for="(label, idx) in weekdayLabels"
                        :key="`${label}-${idx}`"
                        class="text-center text-xs font-semibold text-muted-foreground py-2"
                    >
                        {{ label }}
                    </div>

                    <button
                        v-for="day in calendarDays"
                        :key="format(day, 'yyyy-MM-dd')"
                        type="button"
                        class="group relative flex aspect-square flex-col items-center justify-between rounded-xl border p-1 transition-all hover:shadow-md sm:rounded-3xl sm:p-2 cursor-pointer"
                        :class="[
                            !isSameMonth(day, monthCursor)
                                ? 'border-transparent bg-transparent opacity-30 hover:opacity-100 dark:hover:bg-muted/20'
                                : 'border-border bg-card/60 hover:border-brand/30 hover:bg-card',
                            isSameDay(day, selectedDate)
                                ? 'border-brand! bg-brand/5! ring-1 ring-brand'
                                : '',
                            isSameDay(day, new Date()) &&
                            !isSameDay(day, selectedDate)
                                ? 'border-brand/40 bg-brand/5'
                                : '',
                        ]"
                        @click="selectedDate = day"
                    >
                        <div class="flex w-full items-start justify-between">
                            <span
                                class="flex h-6 w-6 items-center justify-center rounded-full text-xs font-semibold transition-colors sm:h-7 sm:w-7 sm:text-sm"
                                :class="
                                    isSameDay(day, new Date())
                                        ? 'bg-brand text-white'
                                        : 'text-foreground'
                                "
                            >
                                {{ format(day, "d") }}
                            </span>
                            <span
                                v-if="getDaySummary(day).calories"
                                class="hidden text-[10px] font-medium text-muted-foreground sm:block"
                            >
                                {{ getDaySummary(day).calories }}
                            </span>
                        </div>

                        <div
                            class="mb-1 flex flex-wrap items-center justify-center gap-0.5 sm:gap-1"
                        >
                            <div
                                v-for="type in mealOrder"
                                :key="type"
                                class="h-1.5 w-1.5 rounded-full transition-transform sm:h-2 sm:w-2"
                                :class="[
                                    getDaySummary(day).types.has(type)
                                        ? ''
                                        : 'opacity-0 scale-0',
                                    type === 'breakfast'
                                        ? 'bg-amber-400'
                                        : type === 'lunch'
                                          ? 'bg-emerald-500'
                                          : type === 'dinner'
                                            ? 'bg-indigo-500'
                                            : 'bg-pink-400',
                                ]"
                            />
                        </div>
                    </button>
                </div>
            </CardContent>
        </Card>

        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-lg font-semibold text-foreground">
                    {{ format(selectedDate, "yyyy-MM-dd") }}
                </CardTitle>
                <CardDescription>
                    {{
                        selectedDayLogs.length
                            ? t("record.details")
                            : t("record.noLogsForDate")
                    }}
                </CardDescription>
            </CardHeader>
            <CardContent class="space-y-6 p-6">
                <div
                    v-if="selectedDayLogs.length"
                    class="grid grid-cols-2 gap-4 md:grid-cols-4"
                >
                    <div
                        class="flex flex-col gap-1 rounded-2xl border border-border/50 bg-card p-4 shadow-sm"
                    >
                        <div
                            class="flex items-center gap-2 text-muted-foreground"
                        >
                            <Flame class="h-4 w-4 text-orange-500" />
                            <span class="text-xs font-medium">{{
                                t("dashboard.calories")
                            }}</span>
                        </div>
                        <p class="text-xl font-bold text-foreground">
                            {{ selectedDayTotals.calories }}
                        </p>
                    </div>

                    <div
                        class="flex flex-col gap-1 rounded-2xl border border-border/50 bg-card p-4 shadow-sm"
                    >
                        <div
                            class="flex items-center gap-2 text-muted-foreground"
                        >
                            <Beef class="h-4 w-4 text-rose-500" />
                            <span class="text-xs font-medium">{{
                                t("dashboard.protein")
                            }}</span>
                        </div>
                        <p class="text-xl font-bold text-foreground">
                            {{ selectedDayTotals.protein }}g
                        </p>
                    </div>

                    <div
                        class="flex flex-col gap-1 rounded-2xl border border-border/50 bg-card p-4 shadow-sm"
                    >
                        <div
                            class="flex items-center gap-2 text-muted-foreground"
                        >
                            <Wheat class="h-4 w-4 text-amber-500" />
                            <span class="text-xs font-medium">{{
                                t("dashboard.carbs")
                            }}</span>
                        </div>
                        <p class="text-xl font-bold text-foreground">
                            {{ selectedDayTotals.carbs }}g
                        </p>
                    </div>

                    <div
                        class="flex flex-col gap-1 rounded-2xl border border-border/50 bg-card p-4 shadow-sm"
                    >
                        <div
                            class="flex items-center gap-2 text-muted-foreground"
                        >
                            <Droplet class="h-4 w-4 text-sky-500" />
                            <span class="text-xs font-medium">{{
                                t("dashboard.fat")
                            }}</span>
                        </div>
                        <p class="text-xl font-bold text-foreground">
                            {{ selectedDayTotals.fat }}g
                        </p>
                    </div>
                </div>

                <div v-if="selectedDayLogs.length" class="space-y-4">
                    <div
                        v-for="log in selectedDayLogs"
                        :key="log._id"
                        class="group flex items-center justify-between rounded-3xl border border-border bg-card/50 p-4 transition-all hover:bg-card hover:shadow-md"
                    >
                        <div class="flex items-center gap-4">
                            <div
                                class="flex h-12 w-12 items-center justify-center rounded-2xl"
                                :class="[
                                    log.type === 'breakfast'
                                        ? 'bg-amber-100 text-amber-600 dark:bg-amber-500/20'
                                        : log.type === 'lunch'
                                          ? 'bg-emerald-100 text-emerald-600 dark:bg-emerald-500/20'
                                          : log.type === 'dinner'
                                            ? 'bg-indigo-100 text-indigo-600 dark:bg-indigo-500/20'
                                            : 'bg-pink-100 text-pink-600 dark:bg-pink-500/20',
                                ]"
                            >
                                <component
                                    :is="getMealIcon(log.type)"
                                    class="h-6 w-6"
                                />
                            </div>
                            <div>
                                <h4 class="font-semibold text-foreground">
                                    {{ t(`meals.${log.type}`) }}
                                </h4>
                                <p class="text-sm text-muted-foreground">
                                    {{
                                        (log.items || [])
                                            .map((i) => i.name)
                                            .filter(Boolean)
                                            .join("、")
                                    }}
                                </p>
                            </div>
                        </div>

                        <div class="flex items-center gap-3">
                            <div class="text-right">
                                <p class="font-bold text-foreground">
                                    {{
                                        Math.round(
                                            log.totalNutrition?.calories || 0,
                                        )
                                    }}
                                    <span
                                        class="text-xs font-normal text-muted-foreground"
                                        >kcal</span
                                    >
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{
                                        new Date(
                                            log.loggedAt,
                                        ).toLocaleTimeString([], {
                                            hour: "2-digit",
                                            minute: "2-digit",
                                        })
                                    }}
                                </p>
                            </div>
                            <DropdownMenu>
                                <DropdownMenuTrigger as-child>
                                    <Button
                                        variant="ghost"
                                        size="icon"
                                        class="h-8 w-8 text-muted-foreground hover:text-foreground"
                                    >
                                        <MoreHorizontal class="size-4" />
                                        <span class="sr-only">Actions</span>
                                    </Button>
                                </DropdownMenuTrigger>
                                <DropdownMenuContent align="end">
                                    <DropdownMenuItem @click="openEditLog(log)">
                                        <Edit class="mr-2 size-4" />
                                        {{ t("common.edit") }}
                                    </DropdownMenuItem>
                                    <DropdownMenuItem
                                        class="text-destructive focus:text-destructive"
                                        @click="deleteLog(log._id)"
                                    >
                                        <Trash2 class="mr-2 size-4" />
                                        {{ t("history.delete") }}
                                    </DropdownMenuItem>
                                </DropdownMenuContent>
                            </DropdownMenu>
                        </div>
                    </div>
                </div>

                <div
                    v-else
                    class="rounded-2xl border border-dashed border-border p-8 text-center text-sm text-muted-foreground"
                >
                    {{ t("record.noLogsForDate") }}
                </div>
            </CardContent>
        </Card>

        <Dialog v-model:open="isEditOpen">
            <DialogContent class="max-w-3xl max-h-screen">
                <DialogHeader>
                    <DialogTitle>{{ t("history.editRecord") }}</DialogTitle>
                    <DialogDescription>
                        {{ format(selectedDate, "yyyy-MM-dd") }}
                    </DialogDescription>
                </DialogHeader>

                <div class="space-y-6 overflow-auto max-h-[calc(100vh-160px)]">
                    <div
                        class="grid gap-3 rounded-3xl border border-border bg-card/50 p-4 sm:grid-cols-2"
                    >
                        <div class="space-y-2">
                            <Label class="text-muted-foreground">
                                {{ t("record.logDate") }}
                            </Label>
                            <Popover v-slot="{ close }">
                                <PopoverTrigger as-child>
                                    <Button
                                        variant="outline"
                                        class="w-full justify-start text-left font-normal"
                                    >
                                        <CalendarIcon class="mr-2 h-4 w-4" />
                                        {{ editLogDate }}
                                    </Button>
                                </PopoverTrigger>
                                <PopoverContent
                                    class="w-auto p-0"
                                    align="start"
                                >
                                    <Calendar
                                        v-model="editDateValue"
                                        :default-placeholder="
                                            defaultPlaceholder
                                        "
                                        layout="month-and-year"
                                        initial-focus
                                        @update:model-value="close"
                                    />
                                </PopoverContent>
                            </Popover>
                        </div>
                        <div class="space-y-2">
                            <Label class="text-muted-foreground">
                                {{ t("record.logTime") }}
                            </Label>
                            <input
                                v-model="editLogTime"
                                type="time"
                                class="file:text-foreground placeholder:text-muted-foreground selection:bg-primary selection:text-primary-foreground dark:bg-input/30 border-input h-9 w-full min-w-0 rounded-md border bg-transparent px-3 py-1 text-base shadow-xs transition-[color,box-shadow] outline-none disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-50 md:text-sm focus-visible:border-ring focus-visible:ring-ring/50 focus-visible:ring-[3px] aria-invalid:ring-destructive/20 dark:aria-invalid:ring-destructive/40 aria-invalid:border-destructive"
                            />
                        </div>
                    </div>

                    <div class="space-y-2 text-sm">
                        <Label class="text-muted-foreground">
                            {{ t("record.mealType") }}
                        </Label>
                        <NativeSelect v-model="editMealType" class="w-full">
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
                        class="rounded-3xl border border-border bg-muted/20 p-4"
                    >
                        <div
                            class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between"
                        >
                            <div class="space-y-1">
                                <p
                                    class="text-sm font-semibold text-foreground"
                                >
                                    {{ t("record.editAiTitle") }}
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("record.editAiHint") }}
                                </p>
                            </div>
                            <Button
                                variant="outline"
                                class="h-11 shrink-0"
                                :disabled="
                                    !canRegenerateEdit || isRegeneratingEdit
                                "
                                @click="regenerateEditFromText"
                            >
                                <span
                                    v-if="isRegeneratingEdit"
                                    class="mr-2 h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
                                />
                                {{ t("record.editAiRegenerate") }}
                            </Button>
                        </div>

                        <textarea
                            v-model="editAiText"
                            rows="3"
                            class="mt-3 w-full resize-none rounded-2xl border border-input bg-background/60 px-3 py-2 text-sm text-foreground shadow-xs outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-2 focus-visible:ring-ring/30"
                            :placeholder="t('record.editAiPlaceholder')"
                        />

                        <div
                            v-if="editAiSuggestion"
                            class="mt-3 rounded-2xl border border-emerald-200/70 bg-emerald-50 p-4 text-sm text-emerald-900 dark:border-emerald-500/20 dark:bg-emerald-500/10 dark:text-emerald-100"
                        >
                            {{ editAiSuggestion }}
                        </div>
                    </div>

                    <div class="space-y-3">
                        <div
                            v-for="(item, idx) in editItems"
                            :key="`${item.name}-${idx}`"
                            class="rounded-2xl border border-border bg-card/50 p-4"
                        >
                            <div class="flex items-start justify-between gap-3">
                                <div class="w-full space-y-3">
                                    <div class="grid gap-3 sm:grid-cols-2">
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                {{ t("history.items") }}
                                            </Label>
                                            <Input
                                                :model-value="item.name"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.name = String(v))
                                                "
                                                placeholder="Food"
                                            />
                                        </div>
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                g
                                            </Label>
                                            <Input
                                                :model-value="item.weight ?? ''"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.weight =
                                                            v === ''
                                                                ? undefined
                                                                : Number(v))
                                                "
                                                type="number"
                                                inputmode="decimal"
                                                placeholder="100"
                                            />
                                        </div>
                                    </div>

                                    <div
                                        class="grid grid-cols-2 gap-3 sm:grid-cols-4"
                                    >
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                {{ t("dashboard.calories") }}
                                            </Label>
                                            <Input
                                                :model-value="item.calories"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.calories =
                                                            toNumberOrZero(v))
                                                "
                                                type="number"
                                                inputmode="decimal"
                                            />
                                        </div>
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                {{ t("dashboard.protein") }}
                                            </Label>
                                            <Input
                                                :model-value="item.protein"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.protein =
                                                            toNumberOrZero(v))
                                                "
                                                type="number"
                                                inputmode="decimal"
                                            />
                                        </div>
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                {{ t("dashboard.carbs") }}
                                            </Label>
                                            <Input
                                                :model-value="item.carbs"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.carbs =
                                                            toNumberOrZero(v))
                                                "
                                                type="number"
                                                inputmode="decimal"
                                            />
                                        </div>
                                        <div class="space-y-1.5">
                                            <Label
                                                class="text-xs text-muted-foreground"
                                            >
                                                {{ t("dashboard.fat") }}
                                            </Label>
                                            <Input
                                                :model-value="item.fat"
                                                @update:modelValue="
                                                    (v) =>
                                                        (item.fat =
                                                            toNumberOrZero(v))
                                                "
                                                type="number"
                                                inputmode="decimal"
                                            />
                                        </div>
                                    </div>
                                </div>

                                <Button
                                    variant="ghost"
                                    size="icon"
                                    class="shrink-0 text-muted-foreground transition-transform hover:text-destructive active:scale-90"
                                    @click="removeEditItem(idx)"
                                >
                                    <X class="size-4" />
                                </Button>
                            </div>
                        </div>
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
                                    {{ formattedEditTotals.calories }} kcal
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.calories") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    P {{ formattedEditTotals.protein }}g
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.protein") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    C {{ formattedEditTotals.carbs }}g
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.carbs") }}
                                </p>
                            </div>
                            <div>
                                <p class="font-semibold text-foreground">
                                    F {{ formattedEditTotals.fat }}g
                                </p>
                                <p class="text-xs text-muted-foreground">
                                    {{ t("dashboard.fat") }}
                                </p>
                            </div>
                        </div>
                    </div>

                    <div class="flex flex-col gap-3 sm:flex-row sm:justify-end">
                        <Button
                            variant="destructive"
                            class="sm:mr-auto"
                            :disabled="
                                isSavingEdit || isDeletingLog || !editingLogId
                            "
                            @click="editingLogId && deleteLog(editingLogId)"
                        >
                            {{ t("history.delete") }}
                        </Button>
                        <Button
                            variant="outline"
                            :disabled="isSavingEdit"
                            @click="closeEditLog"
                        >
                            {{ t("common.cancel") }}
                        </Button>
                        <Button :disabled="isSavingEdit" @click="saveEditLog">
                            <span
                                v-if="isSavingEdit"
                                class="mr-2 h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
                            />
                            {{ t("common.save") }}
                        </Button>
                    </div>
                </div>
            </DialogContent>
        </Dialog>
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

.recognizing-progress {
    animation: recognizing-slide 1.2s ease-in-out infinite;
}

@keyframes recognizing-slide {
    0% {
        transform: translateX(-130%);
    }
    100% {
        transform: translateX(330%);
    }
}
</style>
