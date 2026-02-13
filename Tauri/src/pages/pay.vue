<script setup lang="ts">
import {
    Check,
    ShieldCheck,
    Sparkles,
    Star,
    Crown,
    CreditCard,
    QrCode,
    Smartphone,
} from "lucide-vue-next";

const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const isClient = typeof window !== "undefined";

const isDialogOpen = ref(false);
const selectedPlan = ref("trial3d");
const isCreating = ref(false);
const isChecking = ref(false);
const payUrl = ref("");
const qrDataUrl = ref("");
const orderStatus = ref("pending");
const outTradeNo = ref("");
const createError = ref("");
let pollTimer: ReturnType<typeof setInterval> | null = null;

const plans = computed(() => [
    // {
    //     id: "continuous",
    //     key: "continuous",
    //     icon: Zap,
    //     popular: true,
    // },
    {
        id: "trial3d",
        key: "trial3d",
        icon: CreditCard,
        popular: false,
    },
    {
        id: "monthly",
        key: "monthly",
        icon: Star,
        popular: false,
    },
    {
        id: "annual",
        key: "annual",
        icon: Crown,
        popular: true,
    },
]);

const features = computed(() => [
    "pay.feature1",
    "pay.feature2",
    "pay.feature3",
    "pay.feature4",
]);

const isMobileDevice = () => {
    if (!isClient) return false;
    return /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(
        navigator.userAgent,
    );
};

const isMobile = ref(false);

onMounted(() => {
    isMobile.value = isMobileDevice();
});

const paymentChannel = computed(() => (isMobileDevice() ? "wap" : "pc"));

const stopPolling = () => {
    if (pollTimer) {
        clearInterval(pollTimer);
        pollTimer = null;
    }
};

const pollStatus = async () => {
    if (!outTradeNo.value || !session.isAuthenticated) return;
    try {
        const res = await session.authFetch<{
            status: string;
        }>(
            `/api/pay/status?outTradeNo=${encodeURIComponent(outTradeNo.value)}`,
        );
        orderStatus.value = res.status || "pending";
        if (orderStatus.value === "paid") {
            stopPolling();
            // Refresh profile to get updated membership status
            await session.loadProfile();
            // Show success message or redirect
            if (isDialogOpen.value) {
                isDialogOpen.value = false;
            }
            await router.push("/success");
        }
    } catch {
        // Ignore transient status errors while polling.
    }
};

const checkPaidManually = async () => {
    if (isCreating.value || isChecking.value) return;
    if (!outTradeNo.value) return;
    isChecking.value = true;
    try {
        await pollStatus();
    } finally {
        isChecking.value = false;
    }
};

const startPolling = () => {
    stopPolling();
    pollTimer = setInterval(pollStatus, 4000);
};

const resetPaymentState = () => {
    isCreating.value = false;
    payUrl.value = "";
    qrDataUrl.value = "";
    outTradeNo.value = "";
    orderStatus.value = "pending";
    createError.value = "";
};

const createPayment = async () => {
    if (!session.isAuthenticated) {
        isDialogOpen.value = false;
        await router.push("/auth/login");
        return;
    }

    resetPaymentState();
    isCreating.value = true;

    try {
        const res = await session.authFetch<{
            outTradeNo: string;
            payUrl: string;
        }>("/api/pay/create", {
            method: "POST",
            body: {
                plan: selectedPlan.value,
                channel: paymentChannel.value,
            },
        });

        outTradeNo.value = res.outTradeNo;
        payUrl.value = res.payUrl;

        if (isClient && payUrl.value) {
            if (!isMobileDevice()) {
                qrDataUrl.value = payUrl.value;
            }
        }

        startPolling();
    } catch (err: any) {
        createError.value =
            err?.data?.statusMessage || err?.message || t("pay.createFailed");
    } finally {
        isCreating.value = false;
    }
};

// const openPayUrl = () => {
//     if (!process.client || !payUrl.value) return false;
//     const win = window.open(payUrl.value, "_blank", "noopener,noreferrer");
//     // 移动端 popup 很容易被拦截；这里不要 fallback 到当前窗口跳转，避免页面被替换导致无法轮询状态。
//     return Boolean(win);
// };

watch(isDialogOpen, (open) => {
    if (!open) {
        stopPolling();
    }
});

onBeforeUnmount(() => {
    stopPolling();
});

const handleResume = () => {
    // 从支付宝/浏览器切回时，立即拉一次状态，减少等待下一次 interval。
    void pollStatus();
};

onMounted(() => {
    if (!isClient) return;
    window.addEventListener("focus", handleResume);
    document.addEventListener("visibilitychange", handleResume);
});

onBeforeUnmount(() => {
    if (!isClient) return;
    window.removeEventListener("focus", handleResume);
    document.removeEventListener("visibilitychange", handleResume);
});
</script>

<template>
    <div class="mx-auto max-w-6xl py-12 px-4 sm:px-6 lg:py-16">
        <!-- Header -->
        <div class="mb-16 text-center space-y-4">
            <div
                class="inline-flex items-center justify-center rounded-full bg-brand/10 px-3 py-1 text-xs font-medium text-brand ring-1 ring-inset ring-brand/20"
            >
                <Sparkles class="mr-1.5 size-3.5" />
                Pro Membership
            </div>
            <h2
                class="text-4xl font-bold tracking-tight text-foreground sm:text-5xl"
            >
                {{ t("pay.title") }}
            </h2>
            <p class="text-lg text-muted-foreground max-w-2xl mx-auto">
                {{ t("pay.subtitle") }}
            </p>
        </div>

        <!-- Pricing Cards -->
        <div class="grid gap-8 lg:grid-cols-3 items-stretch relative mb-16">
            <template v-for="plan in plans" :key="plan.id">
                <Card
                    class="relative flex flex-col overflow-hidden border-2 transition-all duration-300 cursor-pointer hover:shadow-xl group"
                    :class="[
                        selectedPlan === plan.id
                            ? 'border-brand bg-brand/5 shadow-brand/10 scale-105 z-10'
                            : 'border-border/50 bg-card/50 hover:border-brand/50 hover:bg-card',
                    ]"
                    @click="selectedPlan = plan.id"
                >
                    <!-- Popular Badge -->
                    <div
                        v-if="plan.popular"
                        class="absolute top-0 inset-x-0 h-1 bg-linear-to-r from-transparent via-brand to-transparent"
                    />
                    <div v-if="plan.popular" class="absolute top-4 right-4">
                        <span
                            class="inline-flex items-center rounded-full bg-brand/10 px-2.5 py-0.5 text-xs font-medium text-brand ring-1 ring-inset ring-brand/20"
                        >
                            更省
                        </span>
                    </div>

                    <CardHeader>
                        <div
                            class="mb-4 flex size-12 items-center justify-center rounded-2xl transition-colors"
                            :class="
                                selectedPlan === plan.id
                                    ? 'bg-brand text-brand-foreground shadow-lg shadow-brand/20'
                                    : 'bg-muted text-muted-foreground group-hover:bg-brand/10 group-hover:text-brand'
                            "
                        >
                            <component :is="plan.icon" class="size-6" />
                        </div>
                        <CardTitle class="text-xl">
                            {{ t(`pay.${plan.key}.title`) }}
                        </CardTitle>
                        <CardDescription>
                            {{ t(`pay.${plan.key}.desc`) }}
                        </CardDescription>
                    </CardHeader>

                    <CardContent class="flex-1">
                        <div class="flex items-baseline gap-1 mt-2 mb-6">
                            <span
                                class="text-4xl font-bold tracking-tight text-foreground"
                            >
                                {{ t(`pay.${plan.key}.price`) }}
                            </span>
                            <span
                                class="text-sm font-semibold text-muted-foreground"
                            >
                                {{ t(`pay.${plan.key}.period`) }}
                            </span>
                        </div>
                    </CardContent>

                    <CardFooter>
                        <Button
                            class="w-full h-12 text-base font-semibold rounded-xl transition-all"
                            :variant="
                                selectedPlan === plan.id ? 'default' : 'outline'
                            "
                            :class="
                                selectedPlan === plan.id
                                    ? 'shadow-lg shadow-brand/20'
                                    : ''
                            "
                            @click.stop="
                                selectedPlan = plan.id;
                                isDialogOpen = true;
                                void createPayment();
                            "
                        >
                            {{
                                selectedPlan === plan.id
                                    ? t("pay.cta")
                                    : "选择计划"
                            }}
                        </Button>
                    </CardFooter>
                </Card>
            </template>
        </div>

        <!-- Features & Trust -->
        <div class="grid lg:grid-cols-2 gap-12 items-center">
            <Card class="bg-muted/30 border-none shadow-none">
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Sparkles class="size-5 text-brand" />
                        {{ t("pay.featureTitle") }}
                    </CardTitle>
                </CardHeader>
                <CardContent>
                    <ul class="grid gap-4 sm:grid-cols-2">
                        <li
                            v-for="feature in features"
                            :key="feature"
                            class="flex items-start gap-3 text-sm"
                        >
                            <div
                                class="mt-0.5 flex size-5 shrink-0 items-center justify-center rounded-full bg-green-500/10 text-green-600"
                            >
                                <Check class="size-3" />
                            </div>
                            <span class="text-foreground/80">{{
                                t(feature)
                            }}</span>
                        </li>
                    </ul>
                </CardContent>
            </Card>

            <div class="space-y-6 text-center lg:text-left px-4">
                <div
                    class="flex items-center justify-center lg:justify-start gap-2 text-brand font-medium"
                >
                    <ShieldCheck class="size-5" />
                    <span>{{ t("pay.secureBadge") }}</span>
                </div>
                <h3 class="text-2xl font-bold">{{ t("pay.trialTitle") }}</h3>
                <p class="text-muted-foreground">
                    {{ t("pay.trialDesc") }}
                </p>
                <Button
                    variant="link"
                    class="px-0 text-muted-foreground hover:text-foreground"
                    as-child
                >
                    <RouterLink to="/profile">{{ t("pay.back") }}</RouterLink>
                </Button>
            </div>
        </div>

        <!-- Payment Dialog -->
        <Dialog :open="isDialogOpen" @update:open="isDialogOpen = $event">
            <DialogContent class="sm:max-w-md p-0 overflow-hidden gap-0">
                <DialogHeader class="p-6 pb-2">
                    <DialogTitle class="text-xl text-center">{{
                        t("pay.paymentTitle")
                    }}</DialogTitle>
                </DialogHeader>

                <div
                    class="px-6 py-4 flex flex-col items-center border-b border-border/50"
                >
                    <span class="text-sm text-muted-foreground">{{
                        t("pay.total")
                    }}</span>
                    <div class="flex items-baseline gap-1 mt-1">
                        <span class="text-3xl font-bold text-foreground">
                            {{ t(`pay.${selectedPlan}.price`) }}
                        </span>
                    </div>
                </div>

                <div class="p-6 space-y-6">
                    <div
                        v-if="createError"
                        class="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
                    >
                        {{ createError }}
                    </div>

                    <!-- Payment Methods -->
                    <div class="flex gap-3">
                        <div
                            class="flex-1 flex items-center justify-center gap-2 p-3 rounded-lg border-2 border-[#1677FF] text-[#1677FF] cursor-pointer transition-all relative"
                        >
                            <span class="font-bold">{{ t("pay.alipay") }}</span>
                            <!-- Recommended Badge -->
                            <div
                                class="absolute -top-2.5 -right-2.5 bg-[#FF5722] text-white text-[10px] px-1.5 py-0.5 rounded-full shadow-sm"
                            >
                                Hot
                            </div>
                        </div>
                        <!-- <div
                            class="flex-1 flex items-center justify-center gap-2 p-3 rounded-lg border border-border/50 bg-muted/50 text-muted-foreground/50 cursor-not-allowed"
                        >
                            <span class="font-medium">{{
                                t("pay.wechat")
                            }}</span>
                        </div> -->
                    </div>

                    <!-- QR Code Area -->
                    <div
                        class="flex flex-col items-center justify-center p-6 rounded-xl shadow-sm border border-border/50"
                    >
                        <div class="relative group cursor-none">
                            <!-- QR Container -->
                            <iframe
                                v-if="qrDataUrl && !isMobile"
                                :src="qrDataUrl"
                                class="size-full w-51 h-51 overflow-hidden"
                            />
                            <QrCode
                                v-else
                                class="size-full text-foreground/80"
                                :stroke-width="1"
                            />
                        </div>
                        <div
                            class="mt-4 flex items-center gap-2 text-sm text-muted-foreground"
                        >
                            <Smartphone class="size-4" />
                            <span>
                                {{
                                    isCreating
                                        ? t("pay.creating")
                                        : isChecking
                                          ? t("pay.checkingStatus")
                                          : orderStatus === "paid"
                                            ? t("pay.statusPaid")
                                            : isMobile
                                              ? t("pay.openInAlipay")
                                              : t("pay.scanToPay")
                                }}
                            </span>
                        </div>
                        <Button
                            v-if="payUrl"
                            variant="outline"
                            class="mt-4 w-full"
                            as-child
                        >
                            <a
                                :href="payUrl"
                                target="_blank"
                                rel="noopener noreferrer"
                            >
                                {{ t("pay.openInAlipay") }}
                            </a>
                        </Button>

                        <Button
                            v-if="isMobile && outTradeNo"
                            class="mt-3 w-full"
                            :disabled="isCreating || isChecking"
                            @click="void checkPaidManually()"
                        >
                            {{ t("pay.iPaid") }}
                        </Button>
                    </div>

                    <div
                        class="flex items-center justify-center gap-2 text-xs text-muted-foreground"
                    >
                        <ShieldCheck class="size-3 text-green-500" />
                        <span>{{ t("pay.secure") }}</span>
                    </div>
                </div>
            </DialogContent>
        </Dialog>
    </div>
</template>
