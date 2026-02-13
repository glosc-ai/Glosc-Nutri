<script setup lang="ts">
import type { DateValue } from "@internationalized/date";
import { getLocalTimeZone, parseDate, today } from "@internationalized/date";
import {
    Activity,
    Calendar as CalendarIcon,
    CreditCard,
    Info,
    LogIn,
    LogOut,
    Ruler,
    User,
    UserPlus,
    Weight,
    Crown,
    Check,
    ChevronRight,
    Loader2,
    Tags,
    X,
} from "lucide-vue-next";
const { t, locale } = useI18n();
const session = useSessionStore();

const form = reactive<{
    nickname?: string;
    gender?: "male" | "female" | "other";
    birthday?: string;
    age?: number;
    height?: number;
    weight?: number;
    activityLevel?: "sedentary" | "light" | "moderate" | "active" | "extreme";
    foodPreferences: string[];
}>({
    nickname: "",
    gender: "other",
    birthday: "",
    age: 0,
    height: 0,
    weight: 0,
    activityLevel: "moderate",
    foodPreferences: [],
});

const isSaving = ref(false);
const autoSaveState = ref<"idle" | "saving" | "saved" | "error">("idle");
const foodPreferenceInput = ref("");
const autoSaveTimer = ref<ReturnType<typeof setTimeout> | null>(null);

const parseBirthday = (value?: string) => {
    const v = String(value || "").trim();
    if (!v) return null;
    const [y, m, d] = v.split("-").map((n) => Number(n));
    if (!y || !m || !d) return null;
    const date = new Date(y, m - 1, d);
    if (Number.isNaN(date.getTime())) return null;
    if (
        date.getFullYear() !== y ||
        date.getMonth() !== m - 1 ||
        date.getDate() !== d
    ) {
        return null;
    }
    return date;
};

const calculateAgeFromBirthday = (value?: string) => {
    const birthday = parseBirthday(value);
    if (!birthday) return null;
    const now = new Date();
    let age = now.getFullYear() - birthday.getFullYear();
    const notHadBirthdayYet =
        now.getMonth() < birthday.getMonth() ||
        (now.getMonth() === birthday.getMonth() &&
            now.getDate() < birthday.getDate());
    if (notHadBirthdayYet) age -= 1;
    if (age < 0 || age > 120) return null;
    return age;
};

const westernZodiacFromBirthday = (value?: string) => {
    const birthday = parseBirthday(value);
    if (!birthday) return "";
    const month = birthday.getMonth() + 1;
    const day = birthday.getDate();
    const isZh = locale.value.startsWith("zh");

    if ((month === 3 && day >= 21) || (month === 4 && day <= 19))
        return isZh ? "白羊座" : "Aries";
    if ((month === 4 && day >= 20) || (month === 5 && day <= 20))
        return isZh ? "金牛座" : "Taurus";
    if ((month === 5 && day >= 21) || (month === 6 && day <= 21))
        return isZh ? "双子座" : "Gemini";
    if ((month === 6 && day >= 22) || (month === 7 && day <= 22))
        return isZh ? "巨蟹座" : "Cancer";
    if ((month === 7 && day >= 23) || (month === 8 && day <= 22))
        return isZh ? "狮子座" : "Leo";
    if ((month === 8 && day >= 23) || (month === 9 && day <= 22))
        return isZh ? "处女座" : "Virgo";
    if ((month === 9 && day >= 23) || (month === 10 && day <= 23))
        return isZh ? "天秤座" : "Libra";
    if ((month === 10 && day >= 24) || (month === 11 && day <= 22))
        return isZh ? "天蝎座" : "Scorpio";
    if ((month === 11 && day >= 23) || (month === 12 && day <= 21))
        return isZh ? "射手座" : "Sagittarius";
    if ((month === 12 && day >= 22) || (month === 1 && day <= 19))
        return isZh ? "摩羯座" : "Capricorn";
    if ((month === 1 && day >= 20) || (month === 2 && day <= 18))
        return isZh ? "水瓶座" : "Aquarius";
    return isZh ? "双鱼座" : "Pisces";
};

const chineseZodiacFromBirthday = (value?: string) => {
    const birthday = parseBirthday(value);
    if (!birthday) return "";
    const isZh = locale.value.startsWith("zh");
    const animalsZh = [
        "鼠",
        "牛",
        "虎",
        "兔",
        "龙",
        "蛇",
        "马",
        "羊",
        "猴",
        "鸡",
        "狗",
        "猪",
    ];
    const animalsEn = [
        "Rat",
        "Ox",
        "Tiger",
        "Rabbit",
        "Dragon",
        "Snake",
        "Horse",
        "Goat",
        "Monkey",
        "Rooster",
        "Dog",
        "Pig",
    ];
    const year = birthday.getFullYear();
    const index = (((year - 4) % 12) + 12) % 12;
    return isZh ? animalsZh[index] : animalsEn[index];
};

const defaultBirthdayPlaceholder = today(getLocalTimeZone());

const birthdayDateValue = computed<DateValue | undefined>({
    get() {
        const value = (form.birthday || "").trim();
        return value ? parseDate(value) : undefined;
    },
    set(v) {
        form.birthday = v ? v.toString() : "";
    },
});

const ageFromBirthday = computed(() => calculateAgeFromBirthday(form.birthday));
const starSign = computed(() => westernZodiacFromBirthday(form.birthday));
const chineseZodiac = computed(() => chineseZodiacFromBirthday(form.birthday));

watch(
    ageFromBirthday,
    (age) => {
        form.age = age ?? 0;
    },
    { immediate: true },
);

const buildProfilePayload = () => ({
    nickname: form.nickname,
    gender: form.gender,
    birthday: form.birthday,
    age: form.age,
    height: form.height,
    weight: form.weight,
    activityLevel: form.activityLevel,
    foodPreferences: form.foodPreferences.filter((item) => item.trim()),
});

const hydratedPayloadSignature = ref("");

watch(
    () => session.user,
    (value) => {
        if (!value) return;
        form.nickname = value.profile?.nickname || "";
        form.gender = value.profile?.gender || "other";
        form.birthday = value.profile?.birthday || "";
        form.age =
            calculateAgeFromBirthday(form.birthday) ??
            (value.profile?.age || 0);
        form.height = value.profile?.height || 0;
        form.weight = value.profile?.weight || 0;
        form.activityLevel = value.profile?.activityLevel || "moderate";
        form.foodPreferences = (value.profile?.foodPreferences || []).filter(
            (item): item is string =>
                typeof item === "string" && Boolean(item.trim()),
        );
        hydratedPayloadSignature.value = JSON.stringify(buildProfilePayload());
        autoSaveState.value = "idle";
    },
    { immediate: true },
);

const addFoodPreference = () => {
    const normalized = foodPreferenceInput.value.trim();
    if (!normalized) return;
    if (form.foodPreferences.includes(normalized)) {
        foodPreferenceInput.value = "";
        return;
    }
    form.foodPreferences.push(normalized);
    foodPreferenceInput.value = "";
};

const removeFoodPreference = (item: string) => {
    form.foodPreferences = form.foodPreferences.filter((it) => it !== item);
};

const foodInputRef = ref<any>(null);

const editFoodPreference = (item: string) => {
    foodPreferenceInput.value = item;
    removeFoodPreference(item);
    nextTick(() => {
        foodInputRef.value?.$el?.focus?.() ?? foodInputRef.value?.focus?.();
    });
};

watch(
    () => JSON.stringify(buildProfilePayload()),
    (signature) => {
        if (!session.isAuthenticated) return;
        if (!hydratedPayloadSignature.value) return;
        if (signature === hydratedPayloadSignature.value) return;

        autoSaveState.value = "saving";

        if (autoSaveTimer.value) {
            clearTimeout(autoSaveTimer.value);
        }

        autoSaveTimer.value = setTimeout(async () => {
            isSaving.value = true;
            try {
                await session.updateProfile(buildProfilePayload());
                hydratedPayloadSignature.value = JSON.stringify(
                    buildProfilePayload(),
                );
                autoSaveState.value = "saved";
                setTimeout(() => {
                    if (autoSaveState.value === "saved") {
                        autoSaveState.value = "idle";
                    }
                }, 1200);
            } catch {
                autoSaveState.value = "error";
            } finally {
                isSaving.value = false;
            }
        }, 700);
    },
);

onMounted(() => {
    session.loadProfile();
});

onBeforeUnmount(() => {
    if (autoSaveTimer.value) {
        clearTimeout(autoSaveTimer.value);
    }
});

const userInitials = computed(() => {
    const name = form.nickname || session.user?.username || "U";
    return name.substring(0, 2).toUpperCase();
});

const genderOptions = [
    { value: "male", icon: User, label: "profile.genders.male" },
    { value: "female", icon: User, label: "profile.genders.female" },
    { value: "other", icon: User, label: "profile.genders.other" },
] as const;

const activityOptions = [
    { value: "sedentary", label: "profile.activityLevels.sedentary" },
    { value: "light", label: "profile.activityLevels.light" },
    { value: "moderate", label: "profile.activityLevels.moderate" },
    { value: "active", label: "profile.activityLevels.active" },
    { value: "extreme", label: "profile.activityLevels.extreme" },
] as const;

const profileMetrics = computed(() => {
    const age = Number(form.age || 0);
    const heightCm = Number(form.height || 0);
    const weightKg = Number(form.weight || 0);

    if (
        !Number.isFinite(age) ||
        !Number.isFinite(heightCm) ||
        !Number.isFinite(weightKg) ||
        age <= 0 ||
        heightCm <= 0 ||
        weightKg <= 0
    ) {
        return {
            bmi: null as number | null,
            bodyFatPercent: null as number | null,
        };
    }

    const heightM = heightCm / 100;
    const bmi = weightKg / (heightM * heightM);

    if (!Number.isFinite(bmi)) {
        return {
            bmi: null as number | null,
            bodyFatPercent: null as number | null,
        };
    }

    if (form.gender !== "male" && form.gender !== "female") {
        return {
            bmi: Math.round(bmi * 10) / 10,
            bodyFatPercent: null as number | null,
        };
    }

    const sex = form.gender === "male" ? 1 : 0;
    const bodyFat = 1.2 * bmi + 0.23 * age - 10.8 * sex - 5.4;

    return {
        bmi: Math.round(bmi * 10) / 10,
        bodyFatPercent: Number.isFinite(bodyFat)
            ? Math.round(Math.max(0, bodyFat) * 10) / 10
            : null,
    };
});

const bmiStatus = computed(() => {
    const bmi = profileMetrics.value.bmi;
    if (bmi == null) return null;

    if (bmi < 16) {
        return {
            label: "过瘦",
            className:
                "border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-500/30 dark:bg-blue-500/10 dark:text-blue-300",
        };
    }

    if (bmi < 18.5) {
        return {
            label: "偏瘦",
            className:
                "border-cyan-200 bg-cyan-50 text-cyan-700 dark:border-cyan-500/30 dark:bg-cyan-500/10 dark:text-cyan-300",
        };
    }

    if (bmi < 24) {
        return {
            label: "正常",
            className:
                "border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300",
        };
    }

    if (bmi < 28) {
        return {
            label: "偏胖",
            className:
                "border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-300",
        };
    }

    return {
        label: "过胖",
        className:
            "border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300",
    };
});
</script>

<template>
    <div class="container max-w-6xl py-8">
        <!-- Header Section -->
        <div
            class="mb-10 flex flex-col gap-4 md:flex-row md:items-center md:justify-between"
        >
            <div>
                <h1 class="text-3xl font-bold tracking-tight text-foreground">
                    {{ t("profile.title") }}
                </h1>
                <p class="text-muted-foreground mt-1">
                    {{ t("profile.bodyProfile") }}
                </p>
            </div>

            <!-- User Status Badge (Authenticated) -->
            <div
                v-if="session.isAuthenticated"
                class="hidden md:flex items-center gap-4 rounded-xl border bg-card p-2 pr-6 shadow-sm ring-1 ring-black/5 dark:ring-white/10"
            >
                <div
                    class="flex size-10 items-center justify-center rounded-lg bg-primary/10 text-primary font-bold text-lg"
                >
                    {{ userInitials }}
                </div>
                <div class="flex flex-col">
                    <span class="text-sm font-semibold">{{
                        form.nickname || session.user?.username
                    }}</span>
                    <span class="text-xs text-muted-foreground">{{
                        session.user?.email
                    }}</span>
                </div>
            </div>
        </div>

        <!-- Unauthenticated View -->
        <div
            v-if="!session.isAuthenticated"
            class="grid gap-8 md:grid-cols-2 max-w-4xl mx-auto"
        >
            <Card
                class="group relative overflow-hidden border-dashed transition-all hover:border-primary/50 hover:shadow-lg"
            >
                <div
                    class="absolute inset-0 bg-linear-to-br from-primary/5 via-transparent to-transparent opacity-0 transition-opacity group-hover:opacity-100"
                />
                <CardHeader>
                    <div
                        class="mb-4 flex size-12 items-center justify-center rounded-2xl bg-primary/10 text-primary transition-transform group-hover:scale-110"
                    >
                        <LogIn class="size-6" />
                    </div>
                    <CardTitle class="text-xl">{{
                        t("profile.login")
                    }}</CardTitle>
                    <CardDescription>{{
                        t("profile.loginDescription")
                    }}</CardDescription>
                </CardHeader>
                <CardContent>
                    <Button
                        as-child
                        class="w-full gap-2 font-semibold"
                        size="lg"
                    >
                        <RouterLink to="/auth/login">
                            {{ t("profile.login") }}
                            <ChevronRight class="size-4 opacity-50" />
                        </RouterLink>
                    </Button>
                </CardContent>
            </Card>

            <Card
                class="group relative overflow-hidden border-dashed transition-all hover:border-primary/50 hover:shadow-lg"
            >
                <div
                    class="absolute inset-0 bg-linear-to-br from-secondary/30 via-transparent to-transparent opacity-0 transition-opacity group-hover:opacity-100"
                />
                <CardHeader>
                    <div
                        class="mb-4 flex size-12 items-center justify-center rounded-2xl bg-secondary text-secondary-foreground transition-transform group-hover:scale-110"
                    >
                        <UserPlus class="size-6" />
                    </div>
                    <CardTitle class="text-xl">{{
                        t("profile.register")
                    }}</CardTitle>
                    <CardDescription>{{
                        t("profile.registerDescription")
                    }}</CardDescription>
                </CardHeader>
                <CardContent>
                    <Button
                        as-child
                        variant="outline"
                        class="w-full gap-2 font-semibold"
                        size="lg"
                    >
                        <RouterLink to="/auth/register">
                            {{ t("profile.register") }}
                            <ChevronRight class="size-4 opacity-50" />
                        </RouterLink>
                    </Button>
                </CardContent>
            </Card>
        </div>

        <!-- Authenticated View -->
        <div v-else class="grid gap-8 lg:grid-cols-12 items-start">
            <!-- Left Column: Settings Form -->
            <div class="lg:col-span-8 space-y-8">
                <!-- Personal Info Card -->
                <Card
                    class="shadow-sm border-2 border-transparent hover:border-border/50 transition-colors"
                >
                    <CardHeader>
                        <CardTitle class="flex items-center gap-2 text-xl">
                            <User class="size-5 text-primary" />
                            {{ t("profile.personalInfo") }}
                        </CardTitle>
                        <CardDescription>{{
                            t("profile.personalInfoDesc")
                        }}</CardDescription>
                    </CardHeader>

                    <CardContent class="grid gap-8">
                        <!-- Identity Inputs -->
                        <div class="grid gap-6 md:grid-cols-2">
                            <Field>
                                <FieldLabel
                                    class="text-sm font-medium text-foreground/80"
                                >
                                    {{ t("auth.nickname") }}
                                </FieldLabel>
                                <Input
                                    v-model="form.nickname"
                                    class="h-11 bg-muted/30 focus:bg-background transition-colors"
                                    :placeholder="
                                        t('profile.nicknamePlaceholder')
                                    "
                                />
                            </Field>
                            <Field>
                                <FieldLabel
                                    class="text-sm font-medium text-foreground/80"
                                >
                                    {{ t("auth.email") }}
                                </FieldLabel>
                                <Input
                                    :model-value="session.user?.email"
                                    readonly
                                    disabled
                                    class="h-11 bg-muted/50 text-muted-foreground cursor-not-allowed"
                                />
                            </Field>
                        </div>

                        <Separator class="bg-border/60" />

                        <!-- Gender Selector -->
                        <Field>
                            <FieldLabel
                                class="text-sm font-medium text-foreground/80"
                            >
                                {{ t("profile.gender") }}
                            </FieldLabel>
                            <NativeSelect
                                v-model="form.gender"
                                class="h-11 w-full bg-muted/30"
                            >
                                <NativeSelectOption
                                    v-for="option in genderOptions"
                                    :key="option.value"
                                    :value="option.value"
                                >
                                    {{ t(option.label) }}
                                </NativeSelectOption>
                            </NativeSelect>
                        </Field>

                        <!-- Metrics Grid -->
                        <div class="grid grid-cols-1 gap-6 md:grid-cols-3">
                            <Field>
                                <FieldLabel
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <CalendarIcon
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.birthday") }}
                                </FieldLabel>
                                <Popover v-slot="{ close }">
                                    <PopoverTrigger as-child>
                                        <Button
                                            variant="outline"
                                            class="h-11 w-full justify-start bg-muted/30 text-left font-normal"
                                        >
                                            <CalendarIcon
                                                class="mr-2 h-4 w-4"
                                            />
                                            {{
                                                form.birthday ||
                                                t("profile.birthdayPlaceholder")
                                            }}
                                        </Button>
                                    </PopoverTrigger>
                                    <PopoverContent
                                        class="w-auto p-0"
                                        align="start"
                                    >
                                        <Calendar
                                            v-model="birthdayDateValue"
                                            :default-placeholder="
                                                defaultBirthdayPlaceholder
                                            "
                                            layout="month-and-year"
                                            initial-focus
                                            @update:model-value="close"
                                        />
                                    </PopoverContent>
                                </Popover>
                            </Field>
                            <Field>
                                <FieldLabel
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <CalendarIcon
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.age") }}
                                </FieldLabel>
                                <div class="relative">
                                    <Input
                                        :model-value="form.age || ''"
                                        type="number"
                                        readonly
                                        disabled
                                        class="h-11 cursor-not-allowed bg-muted/50 pl-3 pr-10 text-lg tabular-nums text-muted-foreground"
                                    />
                                    <span
                                        class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-muted-foreground font-medium"
                                    >
                                        {{ t("profile.ageUnit") }}
                                    </span>
                                </div>
                            </Field>
                            <Field>
                                <FieldLabel
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <Ruler
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.height") }}
                                </FieldLabel>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.height"
                                        type="number"
                                        class="h-11 bg-muted/30 pl-3 pr-10 text-lg tabular-nums focus:bg-background transition-colors"
                                    />
                                    <span
                                        class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-muted-foreground font-medium"
                                    >
                                        {{ t("profile.heightUnit") }}
                                    </span>
                                </div>
                            </Field>
                            <Field>
                                <FieldLabel
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <Weight
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.weight") }}
                                </FieldLabel>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.weight"
                                        type="number"
                                        class="h-11 bg-muted/30 pl-3 pr-10 text-lg tabular-nums focus:bg-background transition-colors"
                                    />
                                    <span
                                        class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-muted-foreground font-medium"
                                    >
                                        {{ t("profile.weightUnit") }}
                                    </span>
                                </div>
                            </Field>
                        </div>

                        <div class="grid grid-cols-1 gap-4 md:grid-cols-3">
                            <div
                                class="rounded-xl border border-border bg-muted/30 px-4 py-3"
                            >
                                <p class="text-xs text-muted-foreground">BMI</p>
                                <div class="mt-1 flex items-center gap-2">
                                    <p
                                        class="text-xl font-semibold text-foreground"
                                    >
                                        {{ profileMetrics.bmi ?? "--" }}
                                    </p>
                                    <span
                                        v-if="bmiStatus"
                                        class="inline-flex items-center rounded-full border px-2 py-0.5 text-xs font-medium"
                                        :class="bmiStatus.className"
                                    >
                                        {{ bmiStatus.label }}
                                    </span>
                                </div>
                            </div>
                            <div
                                class="rounded-xl border border-border bg-muted/30 px-4 py-3"
                            >
                                <p class="text-xs text-muted-foreground">
                                    Estimated Body Fat
                                </p>
                                <p
                                    class="mt-1 text-xl font-semibold text-foreground"
                                >
                                    {{
                                        profileMetrics.bodyFatPercent == null
                                            ? "--"
                                            : `${profileMetrics.bodyFatPercent}%`
                                    }}
                                </p>
                            </div>
                            <div
                                class="rounded-xl border border-border bg-muted/30 px-4 py-3"
                            >
                                <p class="text-xs text-muted-foreground">
                                    {{ t("profile.starSign") }} /
                                    {{ t("profile.chineseZodiac") }}
                                </p>
                                <p
                                    class="mt-1 text-base font-semibold text-foreground"
                                >
                                    {{ starSign || "--" }}
                                    <span class="mx-1 text-muted-foreground"
                                        >·</span
                                    >
                                    {{ chineseZodiac || "--" }}
                                </p>
                            </div>
                        </div>
                    </CardContent>
                </Card>

                <Card
                    class="shadow-sm border-2 border-transparent hover:border-border/50 transition-colors"
                >
                    <CardHeader>
                        <CardTitle class="flex items-center gap-2 text-xl">
                            <Tags class="size-5 text-primary" />
                            {{ t("profile.foodPreferences") }}
                        </CardTitle>
                        <CardDescription>
                            {{ t("profile.foodPreferencesDesc") }}
                        </CardDescription>
                    </CardHeader>
                    <CardContent class="space-y-4">
                        <div class="flex gap-3">
                            <Input
                                ref="foodInputRef"
                                v-model="foodPreferenceInput"
                                class="h-11 bg-muted/30 focus:bg-background transition-colors"
                                :placeholder="
                                    t('profile.foodPreferencePlaceholder')
                                "
                                @keydown.enter.prevent="addFoodPreference"
                            />
                            <Button
                                variant="outline"
                                class="h-11"
                                @click="addFoodPreference"
                            >
                                {{ t("profile.addPreference") }}
                            </Button>
                        </div>

                        <div
                            v-if="form.foodPreferences.length"
                            class="flex flex-wrap gap-2"
                        >
                            <div
                                v-for="item in form.foodPreferences"
                                :key="item"
                                class="inline-flex items-center gap-1 rounded-full border bg-muted/40 px-3 py-1 text-sm"
                            >
                                <span>{{ item }}</span>
                                <button
                                    type="button"
                                    class="rounded-full text-muted-foreground hover:text-foreground"
                                    @click="removeFoodPreference(item)"
                                >
                                    <X class="size-3.5" />
                                </button>
                            </div>
                        </div>
                        <p v-else class="text-sm text-muted-foreground">
                            {{ t("profile.foodPreferencesEmpty") }}
                        </p>
                    </CardContent>
                </Card>

                <!-- Activity Card -->
                <Card
                    class="shadow-sm border-2 border-transparent hover:border-border/50 transition-colors"
                >
                    <CardHeader>
                        <CardTitle class="flex items-center gap-2 text-xl">
                            <Activity class="size-5 text-brand" />
                            {{ t("profile.activity") }}
                        </CardTitle>
                        <CardDescription>{{
                            t("profile.activityDesc")
                        }}</CardDescription>
                    </CardHeader>
                    <CardContent>
                        <div class="grid gap-3">
                            <div
                                v-for="level in activityOptions"
                                :key="level.value"
                                class="relative flex cursor-pointer items-start gap-4 rounded-xl border p-4 transition-all hover:bg-muted/40 hover:shadow-sm"
                                :class="
                                    form.activityLevel === level.value
                                        ? 'border-brand bg-brand/5 ring-1 ring-brand/20'
                                        : 'border-border bg-card'
                                "
                                @click="form.activityLevel = level.value"
                            >
                                <div
                                    class="mt-0.5 flex size-5 shrink-0 items-center justify-center rounded-full border transition-colors"
                                    :class="
                                        form.activityLevel === level.value
                                            ? 'border-brand bg-brand text-primary-foreground'
                                            : 'border-muted-foreground'
                                    "
                                >
                                    <div
                                        v-if="
                                            form.activityLevel === level.value
                                        "
                                        class="size-2.5 rounded-full bg-white"
                                    />
                                </div>
                                <div class="flex-1 space-y-1">
                                    <p
                                        class="font-medium leading-none"
                                        :class="
                                            form.activityLevel === level.value
                                                ? 'text-brand'
                                                : 'text-foreground'
                                        "
                                    >
                                        {{
                                            t(level.label).split("(")[0]?.trim()
                                        }}
                                    </p>
                                    <p class="text-sm text-muted-foreground">
                                        {{
                                            t(level.label).includes("(")
                                                ? "(" +
                                                  t(level.label).split("(")[1]
                                                : ""
                                        }}
                                    </p>
                                </div>
                            </div>
                        </div>
                    </CardContent>
                </Card>
            </div>

            <!-- Right Column: Sidebar -->
            <div class="lg:col-span-4 space-y-6 lg:sticky lg:top-24">
                <!-- Actions -->
                <Card class="bg-primary/5 border-primary/20 shadow-none">
                    <CardHeader class="pb-2">
                        <CardTitle class="text-lg text-primary">{{
                            t("profile.accountStatus")
                        }}</CardTitle>
                    </CardHeader>
                    <CardContent class="grid gap-3">
                        <div
                            class="flex items-center gap-2 rounded-xl border border-border bg-background/70 px-3 py-2 text-sm"
                        >
                            <Loader2
                                v-if="autoSaveState === 'saving'"
                                class="size-4 animate-spin"
                            />
                            <Check
                                v-else-if="
                                    autoSaveState === 'saved' ||
                                    autoSaveState === 'idle'
                                "
                                class="size-4 text-emerald-500"
                            />
                            <X v-else class="size-4 text-destructive" />
                            <span class="text-muted-foreground">
                                {{ t("profile.autoSaveEnabled") }}
                            </span>
                            <span
                                class="ml-auto text-xs"
                                :class="
                                    autoSaveState === 'error'
                                        ? 'text-destructive'
                                        : 'text-muted-foreground'
                                "
                            >
                                {{
                                    autoSaveState === "saving"
                                        ? t("profile.autoSaving")
                                        : autoSaveState === "saved"
                                          ? t("profile.autoSaved")
                                          : autoSaveState === "error"
                                            ? t("profile.autoSaveFailed")
                                            : t("profile.autoSaved")
                                }}
                            </span>
                        </div>

                        <div class="flex items-center justify-between">
                            <RouterLink
                                to="/auth/cancel"
                                class="flex text-[12px] text-red-500"
                            >
                                <Info class="size-4" />
                                申请注销账号
                            </RouterLink>

                            <Button
                                variant="outline"
                                class="justify-start gap-2 border-destructive/20 text-destructive hover:bg-destructive/10 hover:text-destructive hover:border-destructive/30"
                                @click="session.logout"
                            >
                                <LogOut class="size-4" />
                                {{ t("profile.logout") }}
                            </Button>
                        </div>
                    </CardContent>
                </Card>

                <!-- Membership -->
                <Card
                    class="overflow-hidden border-border/50 shadow-sm transition-shadow hover:shadow-md"
                >
                    <div
                        class="bg-linear-to-r from-amber-100 to-yellow-50 dark:from-amber-950/40 dark:to-yellow-950/20 px-6 py-4"
                    >
                        <div class="flex items-center justify-between">
                            <span
                                class="font-semibold text-amber-700 dark:text-amber-400"
                            >
                                {{ t("profile.proMembership") }}
                            </span>
                            <Crown
                                class="size-5 text-amber-600 dark:text-amber-400"
                            />
                        </div>
                    </div>
                    <CardContent class="pt-6">
                        <div class="mb-4">
                            <div
                                v-if="session.user?.membership?.group === 'pro'"
                                class="flex items-center gap-2 text-amber-600 dark:text-amber-400"
                            >
                                <Check class="size-4" />
                                <span class="text-sm font-medium">
                                    {{ t("profile.activeUntil") }}
                                    {{
                                        new Date(
                                            session.user?.membership
                                                ?.expiresAt || Date.now(),
                                        ).toLocaleDateString()
                                    }}
                                </span>
                            </div>
                            <p v-else class="text-sm text-muted-foreground">
                                {{ t("profile.billingDesc") }}
                            </p>
                        </div>
                        <Button
                            as-child
                            variant="outline"
                            class="w-full"
                            :class="
                                session.user?.membership?.group === 'pro'
                                    ? 'border-amber-200 hover:bg-amber-50 dark:border-amber-800 dark:hover:bg-amber-900/20'
                                    : ''
                            "
                        >
                            <RouterLink to="/pay">
                                {{
                                    session.user?.membership?.group === "pro"
                                        ? t("profile.manageSubscription")
                                        : t("profile.billingCta")
                                }}
                            </RouterLink>
                        </Button>
                    </CardContent>
                </Card>

                <!-- Tips -->
                <div class="rounded-xl border bg-card p-5 shadow-sm">
                    <div class="flex items-start gap-4">
                        <div
                            class="mt-1 rounded-full bg-blue-100 p-2 text-blue-600 dark:bg-blue-900/30 dark:text-blue-400"
                        >
                            <Info class="size-4" />
                        </div>
                        <div class="space-y-1">
                            <p class="font-medium leading-none">
                                {{ t("profile.proTip") }}
                            </p>
                            <p class="text-sm text-muted-foreground">
                                {{ t("profile.proTipDesc") }}
                            </p>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>
