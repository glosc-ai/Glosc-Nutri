<script setup lang="ts">
import { CheckCircle2, Crown, Sparkles, ArrowRight } from "lucide-vue-next";

const { t } = useI18n();
const session = useSessionStore();

// Refresh profile to ensure membership status is up to date
onMounted(async () => {
    await session.loadProfile();
});
</script>

<template>
    <div
        class="min-h-[80vh] flex flex-col items-center justify-center p-4 text-center"
    >
        <div class="relative mb-8">
            <div
                class="absolute inset-0 bg-green-500/20 rounded-full blur-2xl animate-pulse"
            />
            <div
                class="relative h-24 w-24 bg-background rounded-full border-4 border-green-500 flex items-center justify-center shadow-xl"
            >
                <CheckCircle2 class="h-12 w-12 text-green-500" />
            </div>
            <div
                class="absolute -top-2 -right-2 bg-linear-to-br from-yellow-300 to-amber-500 p-2 rounded-full shadow-lg animate-bounce"
            >
                <Crown class="h-6 w-6 text-white" />
            </div>
        </div>

        <h1 class="text-3xl font-bold tracking-tight mb-2">
            {{ t("pay.successTitle") }}
        </h1>
        <p class="text-muted-foreground max-w-md mb-8 text-lg">
            {{ t("pay.successSubtitle") }}
        </p>

        <div
            v-if="session.user?.membership?.group === 'pro'"
            class="bg-card border border-border/50 rounded-2xl p-6 max-w-sm w-full shadow-sm mb-8"
        >
            <div class="flex items-center gap-3 mb-4">
                <div
                    class="h-10 w-10 rounded-full bg-brand/10 flex items-center justify-center"
                >
                    <Sparkles class="h-5 w-5 text-brand" />
                </div>
                <div class="text-left">
                    <div class="font-bold">{{ t("pay.statusPro") }}</div>
                    <div class="text-xs text-muted-foreground">Glosc Nutri</div>
                </div>
            </div>
            <div class="border-t border-border/50 my-3" />
            <div class="text-sm text-left flex justify-between items-center">
                <span class="text-muted-foreground">{{
                    t("pay.expiresAt").replace(
                        "{date}",
                        new Date(
                            session.user.membership.expiresAt,
                        ).toLocaleDateString(),
                    )
                }}</span>
                <span class="text-brand font-medium">
                    {{
                        new Date(
                            session.user.membership.expiresAt,
                        ).toLocaleString()
                    }}
                </span>
            </div>
        </div>

        <Button size="lg" class="group gap-2 rounded-full px-8" as-child>
            <RouterLink to="/profile">
                {{ t("pay.backToProfile") }}
                <ArrowRight
                    class="h-4 w-4 transition-transform group-hover:translate-x-1"
                />
            </RouterLink>
        </Button>
    </div>
</template>
