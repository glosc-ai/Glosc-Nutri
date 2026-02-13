<script setup lang="ts">
const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const form = reactive({
    email: "",
    password: "",
});

const isLoading = ref(false);
const loginError = ref("");

const getLoginErrorMessage = (err: any) => {
    const statusCode = err?.statusCode ?? err?.data?.statusCode;
    const statusMessage = err?.data?.statusMessage ?? err?.statusMessage;
    const fallbackMessage =
        err?.data?.message || err?.message || t("auth.loginFailed");

    if (statusCode === 401) return t("auth.invalidCredentials");
    if (statusCode === 403 && statusMessage === "Account cancelled") {
        return "账号已注销，无法登录";
    }
    if (statusMessage === "Invalid credentials")
        return t("auth.invalidCredentials");

    return statusMessage || fallbackMessage;
};

const submit = async () => {
    isLoading.value = true;
    loginError.value = "";
    try {
        await session.login({ ...form });
        await router.push("/pay");
    } catch (err: any) {
        loginError.value = getLoginErrorMessage(err);
    } finally {
        isLoading.value = false;
    }
};
</script>

<template>
    <section class="mx-auto max-w-md">
        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-2xl font-semibold text-foreground">
                    {{ t("auth.signIn") }}
                </CardTitle>
            </CardHeader>
            <CardContent class="space-y-6">
                <div
                    v-if="loginError"
                    class="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
                >
                    {{ loginError }}
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.email") }}
                    </Label>
                    <Input v-model="form.email" type="email" />
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.password") }}
                    </Label>
                    <Input v-model="form.password" type="password" />
                </div>
                <Button class="w-full" :disabled="isLoading" @click="submit">
                    {{ t("auth.signIn") }}
                </Button>
                <p class="text-sm text-muted-foreground">
                    {{ t("auth.noAccount") }}
                    <NuxtLink
                        to="/auth/register"
                        class="font-semibold text-emerald-600"
                    >
                        {{ t("auth.signUp") }}
                    </NuxtLink>
                </p>
            </CardContent>
        </Card>
    </section>
</template>
