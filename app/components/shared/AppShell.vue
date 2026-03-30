<script setup lang="ts">
import { Download, LogIn, Moon, Sun } from "lucide-vue-next";
import { useSessionStore } from "@/stores/useSessionStore";
import BottomNav from "@/components/shared/BottomNav.vue";
import SecurityIcon from "~~/public/icons/SecurityIcon.png";
import logo from "~~/public/logo.png";

type FriendLink = {
    name: string;
    url: string;
};

const route = useRoute();
const sessionStore = useSessionStore();
const { t, locales, locale } = useI18n();
const runtimeConfig = useRuntimeConfig();
const { theme, toggleTheme } = useTheme();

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

const year = new Date().getFullYear();
const friendLinks = ref<FriendLink[]>([]);
const pending = ref(true);
const failed = ref(false);

async function loadFriendLinks() {
    try {
        const response = await fetch("https://api.aoe.top/api/friendly/links");
        if (!response.ok) {
            throw new Error(`Failed to load links: ${response.status}`);
        }

        const data = await response.json();
        friendLinks.value = Array.isArray(data) ? data : [];
    } catch (error) {
        console.error(error);
        failed.value = true;
    } finally {
        pending.value = false;
    }
}

onMounted(loadFriendLinks);
</script>

<template>
    <div
        class="relative min-h-screen flex flex-col bg-background selection:bg-brand/20 selection:text-brand-foreground"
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
                class="absolute inset-0 bg-[radial-gradient(#e5e7eb_1px,transparent_1px)] bg-size-[32px_32px] mask-[radial-gradient(ellipse_60%_60%_at_50%_50%,#000_70%,transparent_100%)] opacity-20 dark:bg-[radial-gradient(#1f2937_1px,transparent_1px)]"
            />
        </div>

        <header
            class="sticky top-0 z-50 w-full border-b border-border/40 bg-background/80 backdrop-blur-xl transition-all duration-300"
        >
            <div
                class="mx-auto flex h-16 max-w-7xl items-center justify-between px-6 md:px-10"
            >
                <div class="flex flex-col justify-center">
                    <nuxt-link
                        to="/"
                        class="group flex flex-col transition-opacity hover:opacity-80"
                    >
                        <h1
                            class="font-display -mt-0.5 text-xl font-bold tracking-tight text-foreground md:text-2xl flex items-center"
                        >
                            <img
                                :src="logo"
                                alt="Logo"
                                class="h-8 inline-block mr-1 rounded-md"
                            />
                            <!-- 移动端隐藏 -->
                            <span class="hidden md:inline">
                                {{ runtimeConfig.public.appName }}
                            </span>
                        </h1>
                    </nuxt-link>
                </div>

                <div class="flex items-center gap-2">
                    <div
                        class="flex h-9 items-center gap-1.5 rounded-full border border-border/50 bg-card/40 pl-3 pr-1 backdrop-blur-md transition-colors hover:bg-card/60 hover:border-border/80"
                    >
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
                        class="size-9 rounded-full border border-border/50 bg-card/40 backdrop-blur-md transition-all hover:bg-card/60 hover:border-border/80"
                        :aria-label="themeLabel"
                        @click="toggleTheme"
                    >
                        <Sun
                            v-if="theme === 'dark'"
                            class="size-4 transition-all"
                        />
                        <Moon v-else class="size-4 transition-all" />
                    </Button>

                    <div class="pl-2 flex items-center gap-2">
                        <nuxt-link to="/auth/login">
                            <Button
                                v-if="!sessionStore.isAuthenticated"
                                size="sm"
                                variant="outline"
                                class="rounded-full px-4 gap-2 h-9"
                            >
                                <LogIn class="size-4" />
                                <span class="hidden sm:inline">{{
                                    t("common.login")
                                }}</span>
                            </Button>
                        </nuxt-link>

                        <nuxt-link to="/download">
                            <Button
                                size="sm"
                                class="rounded-full px-4 gap-2 h-9"
                            >
                                <Download class="size-4" />
                                <span>{{ t("nav.download") }}</span>
                            </Button>
                        </nuxt-link>
                    </div>
                </div>
            </div>

            <!-- Navigation Bar Container -->
            <div class="w-full border-t border-border/20 bg-background/40">
                <div class="mx-auto max-w-7xl px-4 py-2 md:px-10">
                    <BottomNav />
                    <!-- <div v-else class="flex items-center justify-center gap-8">
                        <NuxtLink
                            to="/auth/login"
                            class="group flex flex-col items-center justify-center gap-1 rounded-3xl py-2.5 transition-all duration-300 text-muted-foreground hover:text-foreground/70"
                        >
                            <div
                                class="relative flex items-center justify-center transition-all duration-300 group-hover:scale-110"
                            >
                                <component
                                    :is="LogIn"
                                    class="size-5 transition-colors duration-300"
                                    :stroke-width="2"
                                />
                            </div>
                        </NuxtLink>
                        <NuxtLink
                            to="/pay"
                            class="group flex flex-col items-center justify-center gap-1 rounded-3xl py-2.5 transition-all duration-300 text-muted-foreground hover:text-foreground/70"
                        >
                            <div
                                class="relative flex items-center justify-center transition-all duration-300 group-hover:scale-110"
                            >
                                <component
                                    :is="CreditCard"
                                    class="size-5 transition-colors duration-300"
                                    :stroke-width="2"
                                />
                            </div>
                        </NuxtLink>
                    </div> -->
                </div>
            </div>
        </header>

        <main class="flex-1 px-4 pt-6 pb-16 md:px-10">
            <div class="mx-auto max-w-7xl">
                <Transition name="page" mode="out-in" appear>
                    <div :key="route.path">
                        <slot />
                    </div>
                </Transition>
            </div>
        </main>

        <footer class="border-t border-border/40 py-12 bg-background/40">
            <div
                class="mx-auto max-w-7xl px-6 md:px-10 flex flex-col items-center gap-6"
            >
                <!-- Logo Grayscale -->
                <div
                    class="opacity-50 grayscale hover:grayscale-0 transition-all duration-500"
                >
                    <h1 class="font-display text-xl font-bold tracking-tight">
                        {{ runtimeConfig.public.appName }}
                    </h1>
                </div>

                <div
                    class="text-center text-sm text-muted-foreground flex flex-col sm:flex-row items-center gap-2 sm:gap-6"
                >
                    <span>© 2026-{{ year }} Glosc AI. 保留所有权利。</span>
                </div>
                <div class="w-full rounded-[2rem] border border-border/60 bg-card/60 p-5 shadow-sm">
                    <p class="text-sm font-semibold tracking-[0.24em] text-primary uppercase">友情链接</p>
                    <p class="mt-2 text-sm text-muted-foreground">实时同步站群最新友链，为 Nutri 页脚补齐统一入口。</p>

                    <div v-if="pending" class="mt-4 rounded-2xl border border-border/50 bg-background/70 px-4 py-3 text-sm text-muted-foreground">
                        友链加载中...
                    </div>
                    <div v-else-if="failed" class="mt-4 rounded-2xl border border-border/50 bg-background/70 px-4 py-3 text-sm text-muted-foreground">
                        友链加载失败，请稍后重试。
                    </div>
                    <div v-else class="mt-4 flex flex-wrap gap-3">
                        <a
                            v-for="link in friendLinks"
                            :key="link.url"
                            :href="link.url"
                            target="_blank"
                            rel="noopener noreferrer"
                            class="rounded-full border border-border/70 bg-background px-4 py-2 text-sm text-foreground/80 transition hover:-translate-y-0.5 hover:border-primary/50 hover:text-primary"
                        >
                            {{ link.name }}
                        </a>
                    </div>
                </div>
                <div class="flex items-center justify-center">
                    <a
                        href="https://beian.miit.gov.cn/"
                        target="_blank"
                        rel="noopener noreferrer"
                        class="group flex items-center justify-center gap-2 text-xs text-muted-foreground hover:text-foreground transition-colors rounded-full border border-transparent hover:border-border/50 px-3 py-1.5 hover:bg-card/50"
                        >沪ICP备2026003781号-1</a
                    >
                    <div
                        class="hidden sm:block h-3 w-px bg-border ml-1 mr-1"
                    ></div>

                    <a
                        href="https://beian.mps.gov.cn/#/query/webSearch?code=31011202022083"
                        rel="noopener noreferrer"
                        target="_blank"
                        class="group flex items-center justify-center gap-2 text-xs text-muted-foreground hover:text-foreground transition-colors rounded-full border border-transparent hover:border-border/50 px-3 py-1.5 hover:bg-card/50"
                    >
                        <img
                            class="w-4 h-4 opacity-70 group-hover:opacity-100 transition-opacity"
                            :src="SecurityIcon"
                            alt=""
                        />
                        <span>沪公网安备31011202022083号</span>
                    </a>
                </div>
            </div>
        </footer>
    </div>
</template>
