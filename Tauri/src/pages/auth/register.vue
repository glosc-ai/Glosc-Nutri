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

const submit = async () => {
    isLoading.value = true;
    try {
        await session.register({ ...form });
        await router.push("/profile");
    } finally {
        isLoading.value = false;
    }
};

const sendCode = async () => {
    if (!form.email || isSending.value || cooldown.value > 0) return;
    isSending.value = true;
    try {
        await session.requestEmailCode({ email: form.email });
        startCooldown(60);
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
                    <RouterLink
                        to="/auth/login"
                        class="font-semibold text-emerald-600"
                    >
                        {{ t("auth.signIn") }}
                    </RouterLink>
                </p>
            </CardContent>
        </Card>
    </section>
</template>
