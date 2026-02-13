<script setup lang="ts">
const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const form = reactive({
    nickname: "",
    email: "",
    password: "",
    code: "",
});

const isLoading = ref(false);
const isSending = ref(false);
const cooldown = ref(0);
const registerError = ref("");
const sendCodeError = ref("");
let cooldownTimer: ReturnType<typeof setInterval> | null = null;

const getRegisterErrorMessage = (err: any) => {
    const statusCode = err?.statusCode ?? err?.data?.statusCode;
    const statusMessage = err?.data?.statusMessage ?? err?.statusMessage;
    const fallbackMessage =
        err?.data?.message || err?.message || "注册失败，请稍后再试";

    if (statusCode === 400 && statusMessage === "Invalid payload") {
        return "请完整填写注册信息";
    }
    if (statusCode === 400 && statusMessage === "Email already exists") {
        return "该邮箱已注册";
    }
    if (
        statusCode === 400 &&
        (statusMessage === "Invalid verification code" ||
            statusMessage === "Verification code expired")
    ) {
        return "验证码无效或已过期";
    }

    return statusMessage || fallbackMessage;
};

const getSendCodeErrorMessage = (err: any) => {
    const statusCode = err?.statusCode ?? err?.data?.statusCode;
    const statusMessage = err?.data?.statusMessage ?? err?.statusMessage;
    const fallbackMessage =
        err?.data?.message || err?.message || "验证码发送失败，请稍后重试";

    if (statusCode === 400 && statusMessage === "Invalid payload") {
        return "请输入有效邮箱";
    }

    return statusMessage || fallbackMessage;
};

const startCooldown = (seconds: number) => {
    cooldown.value = seconds;
    if (cooldownTimer) {
        clearInterval(cooldownTimer);
    }
    cooldownTimer = setInterval(() => {
        cooldown.value = Math.max(0, cooldown.value - 1);
        if (cooldown.value === 0 && cooldownTimer) {
            clearInterval(cooldownTimer);
            cooldownTimer = null;
        }
    }, 1000);
};

const submit = async () => {
    isLoading.value = true;
    registerError.value = "";
    try {
        await session.register({ ...form });
        await router.push("/pay");
    } catch (err: any) {
        registerError.value = getRegisterErrorMessage(err);
    } finally {
        isLoading.value = false;
    }
};

const sendCode = async () => {
    if (!form.email || isSending.value || cooldown.value > 0) return;
    isSending.value = true;
    sendCodeError.value = "";
    try {
        await session.requestEmailCode({ email: form.email });
        startCooldown(60);
    } catch (err: any) {
        sendCodeError.value = getSendCodeErrorMessage(err);
    } finally {
        isSending.value = false;
    }
};

onUnmounted(() => {
    if (cooldownTimer) {
        clearInterval(cooldownTimer);
    }
});
</script>

<template>
    <section class="mx-auto max-w-md">
        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-2xl font-semibold text-foreground">
                    {{ t("auth.signUp") }}
                </CardTitle>
            </CardHeader>
            <CardContent class="space-y-6">
                <div
                    v-if="registerError"
                    class="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
                >
                    {{ registerError }}
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.nickname") }}
                    </Label>
                    <Input v-model="form.nickname" />
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.email") }}
                    </Label>
                    <Input v-model="form.email" type="email" />
                    <p v-if="sendCodeError" class="text-sm text-destructive">
                        {{ sendCodeError }}
                    </p>
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.code") }}
                    </Label>
                    <div class="flex gap-2">
                        <Input
                            v-model="form.code"
                            inputmode="numeric"
                            autocomplete="one-time-code"
                            class="flex-1"
                        />
                        <Button
                            type="button"
                            variant="outline"
                            :disabled="!form.email || isSending || cooldown > 0"
                            @click="sendCode"
                        >
                            <span v-if="cooldown > 0"> {{ cooldown }}s </span>
                            <span v-else>
                                {{ t("auth.sendCode") }}
                            </span>
                        </Button>
                    </div>
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.password") }}
                    </Label>
                    <Input v-model="form.password" type="password" />
                </div>
                <Button class="w-full" :disabled="isLoading" @click="submit">
                    {{ t("auth.signUp") }}
                </Button>
                <p class="text-sm text-muted-foreground">
                    {{ t("auth.haveAccount") }}
                    <NuxtLink
                        to="/auth/login"
                        class="font-semibold text-emerald-600"
                    >
                        {{ t("auth.signIn") }}
                    </NuxtLink>
                </p>
            </CardContent>
        </Card>
    </section>
</template>
