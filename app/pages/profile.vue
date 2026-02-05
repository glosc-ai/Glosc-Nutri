<script setup lang="ts">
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
    <section class="space-y-6">
        <div class="rounded-3xl border border-border bg-card/80 p-6 shadow-sm">
            <h2 class="text-2xl font-semibold text-foreground">
                {{ t("profile.title") }}
            </h2>
            <p class="mt-2 text-sm text-muted-foreground">
                {{ t("profile.bodyProfile") }}
            </p>
            <div
                v-if="!session.isAuthenticated"
                class="mt-6 flex flex-col gap-3 md:flex-row"
            >
                <NuxtLink
                    to="/auth/login"
                    class="inline-flex items-center justify-center rounded-xl bg-foreground px-6 py-3 text-sm font-semibold text-background"
                >
                    {{ t("profile.login") }}
                </NuxtLink>
                <NuxtLink
                    to="/auth/register"
                    class="inline-flex items-center justify-center rounded-xl border border-border px-6 py-3 text-sm font-semibold text-foreground"
                >
                    {{ t("profile.register") }}
                </NuxtLink>
            </div>

            <div v-else class="mt-6 grid gap-4 md:grid-cols-2">
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground">{{
                        t("auth.nickname")
                    }}</span>
                    <input
                        v-model="form.nickname"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    />
                </label>
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground">{{
                        t("profile.gender")
                    }}</span>
                    <select
                        v-model="form.gender"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    >
                        <option value="male">Male</option>
                        <option value="female">Female</option>
                        <option value="other">Other</option>
                    </select>
                </label>
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground">{{
                        t("profile.age")
                    }}</span>
                    <input
                        v-model.number="form.age"
                        type="number"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    />
                </label>
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground"
                        >{{ t("profile.height") }} (cm)</span
                    >
                    <input
                        v-model.number="form.height"
                        type="number"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    />
                </label>
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground"
                        >{{ t("profile.weight") }} (kg)</span
                    >
                    <input
                        v-model.number="form.weight"
                        type="number"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    />
                </label>
                <label class="space-y-2 text-sm">
                    <span class="text-muted-foreground">{{
                        t("profile.activity")
                    }}</span>
                    <select
                        v-model="form.activityLevel"
                        class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
                    >
                        <option value="sedentary">Sedentary</option>
                        <option value="light">Light</option>
                        <option value="moderate">Moderate</option>
                        <option value="active">Active</option>
                        <option value="extreme">Extreme</option>
                    </select>
                </label>
            </div>

            <div
                v-if="session.isAuthenticated"
                class="mt-6 flex flex-wrap gap-3"
            >
                <Button @click="saveProfile">{{ t("common.save") }}</Button>
                <Button variant="outline" @click="session.logout">{{
                    t("profile.logout")
                }}</Button>
            </div>
        </div>
    </section>
</template>
