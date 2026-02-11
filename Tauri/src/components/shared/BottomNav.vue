<script setup lang="ts">
import { Camera, Home, Sparkles, User, CreditCard } from "lucide-vue-next";

const props = defineProps<{ class?: string }>();

const { t } = useI18n();
const route = useRoute();

const navItems = computed(() => [
    { label: t("nav.dashboard"), to: "/dashboard", icon: Home },
    { label: t("nav.record"), to: "/record", icon: Camera },
    { label: t("nav.recommend"), to: "/recommend", icon: Sparkles },
    { label: t("nav.profile"), to: "/profile", icon: User },
    { label: t("nav.pay"), to: "/pay", icon: CreditCard, emphasis: true },
]);

// Include parent path matching for sub-pages if necessary
const isActive = (path: string) => {
    if (path === "/dashboard") {
        return route.path.startsWith("/dashboard");
    }
    return route.path.startsWith(path);
};
</script>

<template>
    <nav
        class="mx-auto w-full max-w-sm rounded-4xl border border-border/40 bg-background/70 p-1.5 shadow-sm backdrop-blur-md ring-1 ring-white/10 dark:ring-black/10 dark:bg-card/60"
        :class="props.class"
    >
        <ul class="grid grid-cols-5 items-center relative">
            <li v-for="item in navItems" :key="item.to" class="relative z-10">
                <RouterLink
                    :to="item.to"
                    class="group flex flex-col items-center justify-center gap-1 rounded-3xl py-2.5 transition-all duration-300"
                    :class="[
                        isActive(item.to)
                            ? 'text-foreground'
                            : 'text-muted-foreground hover:text-foreground/70',
                    ]"
                >
                    <!-- Icon Container -->
                    <div
                        class="relative flex items-center justify-center transition-all duration-300"
                        :class="[
                            isActive(item.to)
                                ? '-translate-y-0.5'
                                : 'group-hover:scale-110',
                        ]"
                    >
                        <component
                            :is="item.icon"
                            class="size-5 transition-colors duration-300"
                            :class="[
                                isActive(item.to) && item.emphasis
                                    ? 'text-brand fill-brand/20'
                                    : '',
                                !isActive(item.to) && item.emphasis
                                    ? 'text-brand/80'
                                    : '',
                            ]"
                            :stroke-width="isActive(item.to) ? 2.5 : 2"
                        />

                        <!-- Notification Dot Example (Optional) -->
                        <span
                            v-if="item.emphasis"
                            class="absolute -right-1 -top-0.5 h-2 w-2 rounded-full border-2 border-background bg-brand"
                        />
                    </div>

                    <!-- Label -->
                    <span
                        class="text-[10px] font-bold leading-none tracking-wide transition-all duration-300"
                        :class="[
                            isActive(item.to)
                                ? 'opacity-100 translate-y-0'
                                : 'opacity-0 translate-y-1 h-0 overflow-hidden',
                        ]"
                    >
                        {{ item.label }}
                    </span>

                    <!-- Active Background Indicator -->
                    <div
                        v-if="isActive(item.to)"
                        class="absolute inset-0 -z-10 rounded-[1.2rem] bg-background shadow-[0_2px_8px_-2px_rgba(0,0,0,0.1)] ring-1 ring-black/5 dark:bg-muted/60 dark:ring-white/5 transition-all"
                    />
                </RouterLink>
            </li>
        </ul>
    </nav>
</template>
