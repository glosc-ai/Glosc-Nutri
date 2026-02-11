import { computed, onMounted, watch } from "vue";
import { useStorage } from "@vueuse/core";

type ThemeMode = "light" | "dark";

export const useTheme = () => {
    const theme = useStorage<ThemeMode>("theme", "dark");
    const hydrated = computed(() => typeof window !== "undefined");

    const applyTheme = (value: ThemeMode) => {
        if (typeof document === "undefined") return;
        document.documentElement.classList.toggle("dark", value === "dark");
    };

    const setTheme = (value: ThemeMode) => {
        theme.value = value;
    };

    const toggleTheme = () => {
        theme.value = theme.value === "dark" ? "light" : "dark";
    };

    onMounted(() => {
        const stored = theme.value;
        if (stored !== "dark" && stored !== "light") {
            const prefersDark = window.matchMedia(
                "(prefers-color-scheme: dark)",
            ).matches;
            theme.value = prefersDark ? "dark" : "light";
        }
        applyTheme(theme.value);
    });

    watch(theme, (value) => {
        if (!hydrated.value) return;
        applyTheme(value);
    });

    return {
        theme,
        setTheme,
        toggleTheme,
    };
};
