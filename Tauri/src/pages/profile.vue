<script setup lang="ts">
import {
    Activity,
    Calendar,
    CreditCard,
    Info,
    LogIn,
    LogOut,
    Ruler,
    Save,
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
const { t } = useI18n();
const session = useSessionStore();

const form = reactive<{
    nickname?: string;
    gender?: "male" | "female" | "other";
    age?: number;
    height?: number;
    weight?: number;
    activityLevel?: "sedentary" | "light" | "moderate" | "active" | "extreme";
    foodPreferences: string[];
}>({
    nickname: "",
    gender: "other",
    age: 0,
    height: 0,
    weight: 0,
    activityLevel: "moderate",
    foodPreferences: [],
});

const isSaving = ref(false);
const foodPreferenceInput = ref("");

watch(
    () => session.user,
    (value) => {
        if (!value) return;
        form.nickname = value.profile?.nickname || "";
        form.gender = value.profile?.gender || "other";
        form.age = value.profile?.age || 0;
        form.height = value.profile?.height || 0;
        form.weight = value.profile?.weight || 0;
        form.activityLevel = value.profile?.activityLevel || "moderate";
        form.foodPreferences = (value.profile?.foodPreferences || []).filter(
            (item): item is string =>
                typeof item === "string" && Boolean(item.trim()),
        );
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

const saveProfile = async () => {
    isSaving.value = true;
    try {
        await session.updateProfile({
            ...form,
            foodPreferences: form.foodPreferences.filter((item) => item.trim()),
        });
    } finally {
        setTimeout(() => {
            isSaving.value = false;
        }, 500);
    }
};

onMounted(() => {
    session.loadProfile();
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
                            <div class="space-y-3">
                                <Label
                                    class="text-sm font-medium text-foreground/80"
                                >
                                    {{ t("auth.nickname") }}
                                </Label>
                                <Input
                                    v-model="form.nickname"
                                    class="h-11 bg-muted/30 focus:bg-background transition-colors"
                                    :placeholder="
                                        t('profile.nicknamePlaceholder')
                                    "
                                />
                            </div>
                            <div class="space-y-3">
                                <Label
                                    class="text-sm font-medium text-foreground/80"
                                >
                                    {{ t("auth.email") }}
                                </Label>
                                <Input
                                    :model-value="session.user?.email"
                                    readonly
                                    disabled
                                    class="h-11 bg-muted/50 text-muted-foreground cursor-not-allowed"
                                />
                            </div>
                        </div>

                        <Separator class="bg-border/60" />

                        <!-- Gender Selector -->
                        <div class="space-y-3">
                            <Label
                                class="text-sm font-medium text-foreground/80"
                            >
                                {{ t("profile.gender") }}
                            </Label>
                            <div class="grid grid-cols-3 gap-4">
                                <div
                                    v-for="option in genderOptions"
                                    :key="option.value"
                                    class="relative flex cursor-pointer flex-col items-center gap-3 rounded-xl border-2 px-4 py-4 transition-all hover:bg-muted/50"
                                    :class="
                                        form.gender === option.value
                                            ? 'border-primary bg-primary/5'
                                            : 'border-transparent bg-muted/30'
                                    "
                                    @click="form.gender = option.value"
                                >
                                    <div
                                        class="flex size-10 items-center justify-center rounded-full transition-colors"
                                        :class="
                                            form.gender === option.value
                                                ? 'bg-primary text-primary-foreground'
                                                : 'bg-background text-muted-foreground'
                                        "
                                    >
                                        <component
                                            :is="option.icon"
                                            class="size-5"
                                        />
                                    </div>
                                    <span
                                        class="text-sm font-semibold"
                                        :class="
                                            form.gender === option.value
                                                ? 'text-primary'
                                                : 'text-muted-foreground'
                                        "
                                    >
                                        {{ t(option.label) }}
                                    </span>

                                    <div
                                        v-if="form.gender === option.value"
                                        class="absolute right-2 top-2 rounded-full bg-primary p-0.5 text-primary-foreground"
                                    >
                                        <Check class="size-3" />
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- Metrics Grid -->
                        <div class="grid grid-cols-1 gap-6 md:grid-cols-3">
                            <div class="space-y-3">
                                <Label
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <Calendar
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.age") }}
                                </Label>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.age"
                                        type="number"
                                        class="h-11 bg-muted/30 pl-3 pr-10 text-lg tabular-nums focus:bg-background transition-colors"
                                    />
                                    <span
                                        class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-muted-foreground font-medium"
                                    >
                                        {{ t("profile.ageUnit") }}
                                    </span>
                                </div>
                            </div>
                            <div class="space-y-3">
                                <Label
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <Ruler
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.height") }}
                                </Label>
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
                            </div>
                            <div class="space-y-3">
                                <Label
                                    class="flex items-center gap-2 text-sm font-medium text-foreground/80"
                                >
                                    <Weight
                                        class="size-4 text-muted-foreground"
                                    />
                                    {{ t("profile.weight") }}
                                </Label>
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
                        <Button
                            class="w-full gap-2 text-base font-semibold shadow-lg shadow-primary/20 transition-all hover:shadow-primary/30 hover:-translate-y-0.5"
                            size="lg"
                            :disabled="isSaving"
                            @click="saveProfile"
                        >
                            <Loader2
                                v-if="isSaving"
                                class="size-4 animate-spin"
                            />
                            <Save v-else class="size-4" />
                            {{
                                isSaving
                                    ? t("common.loading")
                                    : t("common.save")
                            }}
                        </Button>

                        <Button
                            variant="outline"
                            class="w-full justify-start gap-2 border-destructive/20 text-destructive hover:bg-destructive/10 hover:text-destructive hover:border-destructive/30"
                            @click="session.logout"
                        >
                            <LogOut class="size-4" />
                            {{ t("profile.logout") }}
                        </Button>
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
