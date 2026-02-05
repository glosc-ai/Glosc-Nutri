type ThemeMode = "light" | "dark";

export const useTheme = () => {
    const theme = useState<ThemeMode>("theme", () => "light");
    const hydrated = ref(false);

    const applyTheme = (value: ThemeMode) => {
        if (!process.client) return;
        document.documentElement.classList.toggle("dark", value === "dark");
    };

    const setTheme = (value: ThemeMode) => {
        theme.value = value;
    };

    const toggleTheme = () => {
        theme.value = theme.value === "dark" ? "light" : "dark";
    };

    onMounted(() => {
        hydrated.value = true;
        const stored = localStorage.getItem("theme");
        const prefersDark = window.matchMedia(
            "(prefers-color-scheme: dark)",
        ).matches;
        const initial =
            stored === "dark" || stored === "light"
                ? (stored as ThemeMode)
                : prefersDark
                  ? "dark"
                  : "light";
        theme.value = initial;
        applyTheme(initial);
    });

    watch(theme, (value) => {
        if (!hydrated.value || !process.client) return;
        localStorage.setItem("theme", value);
        applyTheme(value);
    });

    return {
        theme,
        setTheme,
        toggleTheme,
    };
};
