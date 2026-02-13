<script setup lang="ts">
definePageMeta({
    middleware: "auth",
});

const session = useSessionStore();
const router = useRouter();

const code = ref("");
const isSending = ref(false);
const isSubmitting = ref(false);
const cooldown = ref(0);
const errorMessage = ref("");

let cooldownTimer: ReturnType<typeof setInterval> | null = null;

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

const getErrorMessage = (err: any) => {
    const statusCode = err?.statusCode ?? err?.data?.statusCode;
    const statusMessage = err?.data?.statusMessage ?? err?.statusMessage;

    if (statusCode === 429) return "请求过于频繁，请稍后再试";
    if (statusCode === 401) return "登录状态已失效，请重新登录";
    if (statusCode === 403 && statusMessage === "Account cancelled") {
        return "账号已注销，无法继续操作";
    }
    if (statusMessage === "Verification code required")
        return "请输入邮箱验证码";
    if (statusMessage === "Verification code expired")
        return "验证码已过期，请重新获取";
    if (statusMessage === "Invalid verification code") return "验证码错误";

    return (
        statusMessage ||
        err?.data?.message ||
        err?.message ||
        "操作失败，请重试"
    );
};

const sendCode = async () => {
    if (isSending.value || cooldown.value > 0) return;
    isSending.value = true;
    errorMessage.value = "";
    try {
        await session.requestCancelCode();
        startCooldown(60);
    } catch (err: any) {
        errorMessage.value = getErrorMessage(err);
    } finally {
        isSending.value = false;
    }
};

const submitCancel = async () => {
    if (!code.value.trim() || isSubmitting.value) return;

    const confirmed = window.confirm(
        "账号注销不可逆，且注销后邮箱不能注册新账号。确认继续注销吗？",
    );
    if (!confirmed) return;

    isSubmitting.value = true;
    errorMessage.value = "";

    try {
        await session.cancelAccount({ code: code.value.trim() });
        session.logout();
        await router.replace("/auth/login");
    } catch (err: any) {
        errorMessage.value = getErrorMessage(err);
    } finally {
        isSubmitting.value = false;
    }
};

onMounted(() => {
    session.loadProfile();
});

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
                    申请注销账号
                </CardTitle>
            </CardHeader>
            <CardContent class="space-y-6">
                <div
                    class="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
                >
                    账号注销不可逆，且注销后邮箱不能注册新账号
                </div>

                <div
                    v-if="errorMessage"
                    class="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
                >
                    {{ errorMessage }}
                </div>

                <div class="space-y-2">
                    <Label class="text-muted-foreground">注册邮箱</Label>
                    <Input
                        :model-value="session.user?.email"
                        readonly
                        disabled
                    />
                </div>

                <div class="space-y-2">
                    <Label class="text-muted-foreground">邮箱验证码</Label>
                    <div class="flex gap-2">
                        <Input
                            v-model="code"
                            inputmode="numeric"
                            autocomplete="one-time-code"
                            class="flex-1"
                        />
                        <Button
                            type="button"
                            variant="outline"
                            :disabled="isSending || cooldown > 0"
                            @click="sendCode"
                        >
                            <span v-if="cooldown > 0">{{ cooldown }}s</span>
                            <span v-else>发送验证码</span>
                        </Button>
                    </div>
                </div>

                <Button
                    class="w-full"
                    variant="destructive"
                    :disabled="!code || isSubmitting"
                    @click="submitCancel"
                >
                    确认注销账号
                </Button>
            </CardContent>
        </Card>
    </section>
</template>
