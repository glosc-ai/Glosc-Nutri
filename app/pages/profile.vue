<script setup lang="ts">
definePageMeta({
    middleware: "auth",
});
import {
    Activity,
    Calendar,
    CreditCard,
    Dna,
    LogIn,
    LogOut,
    Ruler,
    Save,
    User,
    UserPlus,
    Weight,
    Crown,
    Sparkles,
    Settings,
    Shield,
} from "lucide-vue-next";

const { t } = useI18n();
const session = useSessionStore();

const form = reactive<{
    nickname?: string;
    avatar?: string;
    gender?: "male" | "female" | "other";
    age?: number;
    height?: number;
    weight?: number;
    activityLevel?: "sedentary" | "light" | "moderate" | "active" | "extreme";
}>({
    nickname: "",
    gender: "other",
    age: 0,
    height: 0,
    weight: 0,
    activityLevel: "moderate",
});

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
    },
    { immediate: true },
);

const saveProfile = async () => {
    await session.updateProfile({ ...form });
};

onMounted(() => {
    session.loadProfile();
});
</script>

<template>
    <div class="mx-auto max-w-4xl py-6">
        <div
            class="mb-8 flex flex-col gap-2 md:flex-row md:items-center md:justify-between"
        >
            <div class="space-y-1">
                <h2 class="text-3xl font-bold tracking-tight text-foreground">
                    {{ t("profile.title") }}
                </h2>
                <p class="text-muted-foreground">
                    {{ t("profile.bodyProfile") }}
                </p>
            </div>
            <div
                v-if="session.isAuthenticated && form.nickname"
                class="hidden md:block"
            >
                <div
                    class="flex items-center gap-3 rounded-full border border-border bg-card px-4 py-2 shadow-sm transition-all hover:shadow-md"
                    :class="{
                        'border-amber-200 bg-amber-50/50 dark:bg-amber-900/10 dark:border-amber-700/50':
                            session.user?.membership?.group === 'pro',
                    }"
                >
                    <div
                        class="flex size-8 items-center justify-center rounded-full"
                        :class="
                            session.user?.membership?.group === 'pro'
                                ? 'bg-gradient-to-br from-amber-300 to-yellow-500 text-white shadow-sm'
                                : 'bg-brand/10 text-brand'
                        "
                    >
                        <Crown
                            v-if="session.user?.membership?.group === 'pro'"
                            class="size-4"
                        />
                        <User v-else class="size-4" />
                    </div>
                    <div class="flex flex-col">
                        <span class="text-sm font-medium leading-none">{{
                            form.nickname
                        }}</span>
                        <span
                            v-if="session.user?.membership?.group === 'pro'"
                            class="text-[10px] font-bold text-amber-600 dark:text-amber-400 uppercase tracking-wider"
                        >
                            Pro Member
                        </span>
                    </div>
                </div>
            </div>
        </div>
        <div class="grid gap-6">
            <div
                v-if="!session.isAuthenticated"
                class="grid gap-6 md:grid-cols-2"
            >
                <Card
                    class="relative overflow-hidden border-dashed bg-muted/50 transition-colors hover:border-brand/50 hover:bg-muted/80"
                >
                    <CardHeader>
                        <div
                            class="mb-4 flex size-12 items-center justify-center rounded-2xl bg-brand/10 text-brand"
                        >
                            <LogIn class="size-6" />
                        </div>
                        <CardTitle>{{ t("profile.login") }}</CardTitle>
                        <CardDescription>
                            {{ t("profile.loginDescription") }}
                        </CardDescription>
                    </CardHeader>
                    <CardContent>
                        <Button as-child class="w-full gap-2" size="lg">
                            <NuxtLink to="/auth/login">
                                {{ t("profile.login") }}
                                <LogIn class="size-4 opacity-50" />
                            </NuxtLink>
                        </Button>
                    </CardContent>
                </Card>

                <Card
                    class="relative overflow-hidden border-dashed bg-muted/50 transition-colors hover:border-brand/50 hover:bg-muted/80"
                >
                    <CardHeader>
                        <div
                            class="mb-4 flex size-12 items-center justify-center rounded-2xl bg-secondary text-secondary-foreground"
                        >
                            <UserPlus class="size-6" />
                        </div>
                        <CardTitle>{{ t("profile.register") }}</CardTitle>
                        <CardDescription>
                            {{ t("profile.registerDescription") }}
                        </CardDescription>
                    </CardHeader>
                    <CardContent>
                        <Button
                            as-child
                            variant="outline"
                            class="w-full gap-2"
                            size="lg"
                        >
                            <NuxtLink to="/auth/register">
                                {{ t("profile.register") }}
                                <UserPlus class="size-4 opacity-50" />
                            </NuxtLink>
                        </Button>
                    </CardContent>
                </Card>
            </div>

            <div v-else class="grid gap-8 lg:grid-cols-3">
                <!-- Profile Settings -->
                <Card
                    class="border-border/50 bg-card/50 shadow-sm backdrop-blur-sm lg:col-span-2"
                >
                    <CardHeader>
                        <CardTitle>{{ t("profile.personalInfo") }}</CardTitle>
                        <CardDescription>
                            {{ t("profile.personalInfoDesc") }}
                        </CardDescription>
                    </CardHeader>
                    <CardContent class="space-y-6">
                        <!-- Identity Group -->
                        <div class="grid gap-4 md:grid-cols-2">
                            <div class="space-y-2.5">
                                <Label
                                    class="flex items-center gap-2 text-muted-foreground"
                                >
                                    <User class="size-3.5" />
                                    {{ t("auth.nickname") }}
                                </Label>
                                <Input
                                    v-model="form.nickname"
                                    class="bg-card transition-all focus:ring-2 focus:ring-brand/20"
                                    :placeholder="
                                        t('profile.nicknamePlaceholder')
                                    "
                                />
                            </div>
                            <div class="space-y-2.5">
                                <Label
                                    class="flex items-center gap-2 text-muted-foreground"
                                >
                                    <Dna class="size-3.5" />
                                    {{ t("profile.gender") }}
                                </Label>
                                <NativeSelect
                                    v-model="form.gender"
                                    class="w-full bg-card"
                                >
                                    <NativeSelectOption value="male">
                                        {{ t("profile.genders.male") }}
                                    </NativeSelectOption>
                                    <NativeSelectOption value="female">
                                        {{ t("profile.genders.female") }}
                                    </NativeSelectOption>
                                    <NativeSelectOption value="other">
                                        {{ t("profile.genders.other") }}
                                    </NativeSelectOption>
                                </NativeSelect>
                            </div>
                        </div>

                        <div class="h-px bg-border/50" />

                        <!-- Metrics Group -->
                        <div class="grid gap-4 md:grid-cols-3">
                            <div class="space-y-2.5">
                                <Label
                                    class="flex items-center gap-2 text-muted-foreground"
                                >
                                    <Calendar class="size-3.5" />
                                    {{ t("profile.age") }}
                                </Label>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.age"
                                        type="number"
                                        class="peer bg-card pl-9"
                                    />
                                    <span
                                        class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-xs text-muted-foreground font-medium"
                                    >
                                        {{ t("profile.ageUnit") }}
                                    </span>
                                </div>
                            </div>
                            <div class="space-y-2.5">
                                <Label
                                    class="flex items-center gap-2 text-muted-foreground"
                                >
                                    <Ruler class="size-3.5" />
                                    {{ t("profile.height") }}
                                </Label>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.height"
                                        type="number"
                                        class="bg-card pr-12"
                                    />
                                    <span
                                        class="pointer-events-none absolute inset-y-0 right-3 flex items-center text-sm text-muted-foreground"
                                    >
                                        {{ t("profile.heightUnit") }}
                                    </span>
                                </div>
                            </div>
                            <div class="space-y-2.5">
                                <Label
                                    class="flex items-center gap-2 text-muted-foreground"
                                >
                                    <Weight class="size-3.5" />
                                    {{ t("profile.weight") }}
                                </Label>
                                <div class="relative">
                                    <Input
                                        v-model.number="form.weight"
                                        type="number"
                                        class="bg-card pr-12"
                                    />
                                    <span
                                        class="pointer-events-none absolute inset-y-0 right-3 flex items-center text-sm text-muted-foreground"
                                    >
                                        {{ t("profile.weightUnit") }}
                                    </span>
                                </div>
                            </div>
                        </div>

                        <div class="h-px bg-border/50" />

                        <!-- Activity Group -->
                        <div class="space-y-2.5">
                            <Label
                                class="flex items-center gap-2 text-muted-foreground"
                            >
                                <Activity class="size-3.5" />
                                {{ t("profile.activity") }}
                            </Label>
                            <NativeSelect
                                v-model="form.activityLevel"
                                class="w-full bg-card"
                            >
                                <NativeSelectOption value="sedentary">
                                    {{ t("profile.activityLevels.sedentary") }}
                                </NativeSelectOption>
                                <NativeSelectOption value="light">
                                    {{ t("profile.activityLevels.light") }}
                                </NativeSelectOption>
                                <NativeSelectOption value="moderate">
                                    {{ t("profile.activityLevels.moderate") }}
                                </NativeSelectOption>
                                <NativeSelectOption value="active">
                                    {{ t("profile.activityLevels.active") }}
                                </NativeSelectOption>
                                <NativeSelectOption value="extreme">
                                    {{ t("profile.activityLevels.extreme") }}
                                </NativeSelectOption>
                            </NativeSelect>
                        </div>
                    </CardContent>
                </Card>

                <!-- Actions Card -->
                <div class="space-y-6">
                    <Card class="border-border/50 bg-card/50 shadow-sm">
                        <CardHeader>
                            <CardTitle class="flex items-center gap-2">
                                <CreditCard class="size-4 text-brand" />
                                {{ t("profile.billing") }}
                            </CardTitle>
                            <CardDescription>
                                {{ t("profile.billingDesc") }}
                            </CardDescription>
                        </CardHeader>
                        <CardContent class="grid gap-3">
                            <Button as-child class="w-full" size="lg">
                                <NuxtLink to="/pay">
                                    {{ t("profile.billingCta") }}
                                </NuxtLink>
                            </Button>
                            <span
                                variant="outline"
                                class="text-[12px] cursor-pointer text-destructive text-right hover:underline"
                            >
                                {{ t("profile.billingUnsubscribe") }}
                            </span>
                        </CardContent>
                    </Card>

                    <Card
                        class="border-border/50 bg-brand/5 shadow-none border-0"
                    >
                        <CardHeader>
                            <CardTitle class="text-brand">{{
                                t("profile.accountStatus")
                            }}</CardTitle>
                            <CardDescription>{{
                                t("profile.accountStatusDesc")
                            }}</CardDescription>
                        </CardHeader>
                        <CardContent class="grid gap-3">
                            <Button
                                class="w-full gap-2 font-semibold shadow-lg shadow-brand/20"
                                size="lg"
                                @click="saveProfile"
                            >
                                <Save class="size-4" />
                                {{ t("common.save") }}
                            </Button>
                            <Button
                                variant="outline"
                                class="w-full gap-2 border-destructive/20 text-destructive hover:bg-destructive/10 hover:text-destructive"
                                @click="session.logout"
                            >
                                <LogOut class="size-4" />
                                {{ t("profile.logout") }}
                            </Button>
                        </CardContent>
                    </Card>

                    <div class="rounded-xl bg-muted/30 p-4">
                        <div class="flex items-start gap-3">
                            <div
                                class="mt-0.5 rounded-full bg-blue-500/10 p-1.5 text-blue-500"
                            >
                                <Activity class="size-4" />
                            </div>
                            <div class="text-sm">
                                <p class="font-medium text-foreground">
                                    {{ t("profile.proTip") }}
                                </p>
                                <p class="mt-1 text-muted-foreground">
                                    {{ t("profile.proTipDesc") }}
                                </p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>
