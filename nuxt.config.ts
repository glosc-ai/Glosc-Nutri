import tailwindcss from "@tailwindcss/vite";

// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
    compatibilityDate: "2025-07-15",
    devtools: { enabled: true },
    css: ["~/assets/css/tailwind.css"],
    vite: {
        plugins: [tailwindcss()],
    },
    modules: ["shadcn-nuxt", "@pinia/nuxt", "@nuxtjs/i18n"],
    shadcn: {
        /**
         * Prefix for all the imported component.
         * @default "Ui"
         */
        prefix: "",
        /**
         * Directory that the component lives in.
         * Will respect the Nuxt aliases.
         * @link https://nuxt.com/docs/api/nuxt-config#alias
         * @default "@/components/ui"
         */
        componentDir: "@/components/ui",
    },
    runtimeConfig: {
        jwtSecret: process.env.JWT_SECRET || "dev-secret",
        mongoUri: process.env.MONGO_URI || "",
        openaiApiKey: process.env.OPENAI_API_KEY || "",
        public: {
            appName: "Glosc Nutri",
        },
    },
    i18n: {
        lazy: true,
        langDir: "locales",
        defaultLocale: "zh",
        strategy: "prefix_except_default",
        locales: [
            { code: "zh", iso: "zh-CN", file: "zh-CN.json", name: "简体中文" },
            { code: "en", iso: "en-US", file: "en-US.json", name: "English" },
        ],
        vueI18n: "./i18n/i18n.config.ts",
    },
});
