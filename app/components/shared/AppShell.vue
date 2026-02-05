<script setup lang="ts">
import { Globe } from "lucide-vue-next";
import BottomNav from "@/components/shared/BottomNav.vue";

const route = useRoute();
const { t, locales, locale } = useI18n();
const runtimeConfig = useRuntimeConfig();

const hideNav = computed(() => route.path.startsWith("/record"));

const localeOptions = computed(() => {
    const items = locales.value || [];
    return items.map((item) => {
        if (typeof item === "string") {
            return { code: item, name: item };
        }
        return { code: item.code, name: item.name || item.code };
    });
});

const setLocale = (event: Event) => {
    const target = event.target as HTMLSelectElement;
    locale.value = target.value;
};
</script>

<template>
    <div class="relative z-10 flex min-h-screen flex-col">
        <header class="px-6 pt-6 pb-4 md:px-10">
            <div class="flex items-center justify-between gap-4">
                <div>
                    <p
                        class="text-sm font-medium uppercase tracking-[0.2em] text-muted-foreground"
                    >
                        {{ t("app.tagline") }}
                    </p>
                    <h1
                        class="mt-2 text-3xl font-semibold tracking-tight text-foreground md:text-4xl"
                    >
                        {{ runtimeConfig.public.appName }}
                    </h1>
                </div>
                <label
                    class="flex items-center gap-2 rounded-full border border-border bg-card px-3 py-2 text-xs uppercase tracking-[0.2em] text-muted-foreground"
                >
                    <Globe class="size-4" />
                    <select
                        class="bg-transparent text-xs font-semibold text-foreground outline-none"
                        :value="locale"
                        @change="setLocale"
                    >
                        <option
                            v-for="item in localeOptions"
                            :key="item.code"
                            :value="item.code"
                        >
                            {{ item.name }}
                        </option>
                    </select>
                </label>
            </div>
        </header>

        <main class="flex-1 px-6 pb-24 md:px-10">
            <slot />
        </main>

        <BottomNav v-if="!hideNav" />
    </div>
</template>
