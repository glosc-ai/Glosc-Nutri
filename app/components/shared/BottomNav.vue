<script setup lang="ts">
import { Camera, Home, Sparkles, User } from "lucide-vue-next";

const { t } = useI18n();
const route = useRoute();

const navItems = computed(() => [
    { label: t("nav.dashboard"), to: "/", icon: Home },
    { label: t("nav.record"), to: "/record", icon: Camera, emphasis: true },
    { label: t("nav.recommend"), to: "/recommend", icon: Sparkles },
    { label: t("nav.profile"), to: "/profile", icon: User },
]);

const isActive = (path: string) => {
    if (path === "/") {
        return route.path === "/";
    }
    return route.path.startsWith(path);
};
</script>

<template>
    <nav
        class="fixed inset-x-0 bottom-4 z-20 mx-auto w-[min(540px,92vw)] rounded-2xl border border-border bg-card/90 px-4 py-3 shadow-xl backdrop-blur"
    >
        <ul class="grid grid-cols-4 gap-2 text-center text-xs font-medium">
            <li v-for="item in navItems" :key="item.to">
                <NuxtLink
                    :to="item.to"
                    class="flex flex-col items-center gap-1 rounded-xl px-2 py-2 transition"
                    :class="[
                        isActive(item.to)
                            ? 'bg-foreground text-background'
                            : 'text-muted-foreground hover:bg-muted/60',
                        item.emphasis
                            ? 'shadow-[0_0_0_2px_rgba(16,185,129,0.2)]'
                            : '',
                    ]"
                >
                    <component :is="item.icon" class="size-4" />
                    <span class="text-[0.65rem] uppercase tracking-[0.2em]">
                        {{ item.label }}
                    </span>
                </NuxtLink>
            </li>
        </ul>
    </nav>
</template>
