<script setup lang="ts">
const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const form = reactive({
    nickname: "",
    email: "",
    password: "",
});

const isLoading = ref(false);

const submit = async () => {
    isLoading.value = true;
    try {
        await session.register({ ...form });
        await router.push("/profile");
    } finally {
        isLoading.value = false;
    }
};
</script>

<template>
    <section
        class="mx-auto max-w-md space-y-6 rounded-3xl border border-border bg-card/80 p-6 shadow-sm"
    >
        <h2 class="text-2xl font-semibold text-foreground">
            {{ t("auth.signUp") }}
        </h2>
        <label class="space-y-2 text-sm">
            <span class="text-muted-foreground">{{ t("auth.nickname") }}</span>
            <input
                v-model="form.nickname"
                class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
            />
        </label>
        <label class="space-y-2 text-sm">
            <span class="text-muted-foreground">{{ t("auth.email") }}</span>
            <input
                v-model="form.email"
                type="email"
                class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
            />
        </label>
        <label class="space-y-2 text-sm">
            <span class="text-muted-foreground">{{ t("auth.password") }}</span>
            <input
                v-model="form.password"
                type="password"
                class="w-full rounded-xl border border-border bg-transparent px-4 py-2"
            />
        </label>
        <Button class="w-full" :disabled="isLoading" @click="submit">{{
            t("auth.signUp")
        }}</Button>
        <p class="text-sm text-muted-foreground">
            {{ t("auth.haveAccount") }}
            <NuxtLink to="/auth/login" class="font-semibold text-emerald-600">
                {{ t("auth.signIn") }}
            </NuxtLink>
        </p>
    </section>
</template>
