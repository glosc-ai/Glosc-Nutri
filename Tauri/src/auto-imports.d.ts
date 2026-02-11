// Minimal global typings for unplugin-auto-import usage.
// This file is intentionally hand-maintained (Nuxt-compat free).

export {};

declare global {
    const ref: typeof import("vue").ref;
    const reactive: typeof import("vue").reactive;
    const computed: typeof import("vue").computed;
    const watch: typeof import("vue").watch;
    const watchEffect: typeof import("vue").watchEffect;
    const onMounted: typeof import("vue").onMounted;
    const onBeforeUnmount: typeof import("vue").onBeforeUnmount;
    const onUnmounted: typeof import("vue").onUnmounted;

    const useRoute: typeof import("vue-router").useRoute;
    const useRouter: typeof import("vue-router").useRouter;

    const useI18n: typeof import("vue-i18n").useI18n;

    const useSessionStore: typeof import("@/stores/useSessionStore").useSessionStore;
    const useTheme: typeof import("@/composables/useTheme").useTheme;
}
