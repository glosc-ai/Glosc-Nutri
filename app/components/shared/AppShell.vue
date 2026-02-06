<script setup lang="ts">
import { Globe, Moon, Sun } from "lucide-vue-next";
import BottomNav from "@/components/shared/BottomNav.vue";

const route = useRoute();
const { t, locales, locale } = useI18n();
const runtimeConfig = useRuntimeConfig();
const { theme, toggleTheme } = useTheme();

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

const themeLabel = computed(() =>
    theme.value === "dark" ? t("app.themeLight") : t("app.themeDark"),
);
</script>

<template>
    <div
        class="relative min-h-screen flex flex-col bg-background selection:bg-brand/10"
    >
        <!-- Background Decoration -->
        <div class="fixed inset-0 -z-10 overflow-hidden pointer-events-none">
            <div
                class="absolute -top-[10%] -left-[10%] w-[40%] h-[40%] rounded-full bg-brand/5 blur-[120px]"
            />
            <div
                class="absolute top-[20%] -right-[10%] w-[35%] h-[35%] rounded-full bg-accent-strong/5 blur-[100px]"
            />
            <div
                class="absolute -bottom-[10%] left-[20%] w-[30%] h-[30%] rounded-full bg-brand/5 blur-[100px]"
            />
            <div
                class="absolute inset-0 bg-[radial-gradient(#e5e7eb_1px,transparent_1px)] [background-size:32px_32px] [mask-image:radial-gradient(ellipse_50%_50%_at_50%_50%,#000_70%,transparent_100%)] opacity-20 dark:bg-[radial-gradient(#1f2937_1px,transparent_1px)]"
            />
        </div>

        <header
            class="sticky top-0 z-50 w-full border-b border-border/40 bg-background/80 backdrop-blur-xl transition-all duration-300"
        >
            <div
                class="mx-auto flex h-20 max-w-7xl items-center justify-between px-6 md:px-10"
            >
                <div class="flex flex-col">
                    <nuxt-link
                        to="/"
                        class="text-sm font-medium text-muted-foreground hover:text-foreground"
                    >
                        <p
                            class="text-[10px] font-bold uppercase tracking-[0.3em] text-muted-foreground/80"
                        >
                            {{ t("app.tagline") }}
                        </p>
                        <h1
                            class="font-display -mt-0.5 text-2xl font-semibold tracking-tight text-foreground md:text-3xl"
                        >
                            {{ runtimeConfig.public.appName }}
                        </h1>
                    </nuxt-link>
                </div>

                <div class="flex items-center gap-2">
                    <div
                        class="flex h-10 items-center gap-1.5 rounded-full border border-border/50 bg-card/50 pl-3 pr-1 backdrop-blur-md transition-colors hover:bg-card"
                    >
                        <Globe class="size-3.5 text-muted-foreground" />
                        <NativeSelect v-model="locale" aria-label="Language">
                            <NativeSelectOption
                                v-for="item in localeOptions"
                                :key="item.code"
                                :value="item.code"
                            >
                                {{ item.name }}
                            </NativeSelectOption>
                        </NativeSelect>
                    </div>

                    <Button
                        type="button"
                        variant="ghost"
                        size="icon"
                        class="size-10 rounded-full border border-border/50 bg-card/50 backdrop-blur-md transition-colors hover:bg-card"
                        :aria-label="themeLabel"
                        @click="toggleTheme"
                    >
                        <Sun
                            v-if="theme === 'dark'"
                            class="size-[1.1rem] transition-all"
                        />
                        <Moon v-else class="size-[1.1rem] transition-all" />
                    </Button>
                </div>
            </div>
        </header>

        <main class="flex-1 px-6 pt-8 pb-32 md:px-10">
            <div class="mx-auto max-w-7xl">
                <Transition name="page" mode="out-in" appear>
                    <div :key="route.path">
                        <slot />
                    </div>
                </Transition>
            </div>
        </main>

        <BottomNav v-if="!hideNav" />
    </div>
</template>
