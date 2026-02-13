import tailwindcss from "@tailwindcss/vite";

// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
    compatibilityDate: "2025-07-15",
    devtools: { enabled: true },
    css: ["~/assets/css/tailwind.css"],
    vite: {
        plugins: [tailwindcss()],
    },
    ssr: true,
    components: [{ path: "~/components/ui", pathPrefix: false }],
    modules: [
        "shadcn-nuxt",
        "@pinia/nuxt",
        "@nuxtjs/i18n",
        "@nuxtjs/seo",
        "nuxt-mongoose",
    ],
    mongoose: {
        uri: process.env.MONGODB_URI,
        options: {
            appName: "glosc-nutri",
            maxIdleTimeMS: 5000,
        },
        modelsDir: "models",
        devtools: true,
    },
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
        mongodbUri: process.env.MONGODB_URI || "",
        openaiApiKey: process.env.OPENAI_API_KEY || "",
        alipayAppId: process.env.ALIPAY_APP_ID || "",
        alipayPrivateKey: process.env.ALIPAY_PRIVATE_KEY || "",
        alipayPublicKey: process.env.ALIPAY_PUBLIC_KEY || "",
        alipayGateway:
            process.env.ALIPAY_GATEWAY ||
            "https://openapi.alipay.com/gateway.do",
        alipayNotifyUrl: process.env.ALIPAY_NOTIFY_URL || "",
        alipayReturnUrl: process.env.ALIPAY_RETURN_URL || "",
        smtpHost: process.env.SMTP_HOST || "",
        smtpPort: process.env.SMTP_PORT || "",
        smtpUser: process.env.SMTP_USER || "",
        smtpPass: process.env.SMTP_PASS || "",
        smtpFrom: process.env.SMTP_FROM || "",
        smtpSecure: process.env.SMTP_SECURE || "false",
        public: {
            appName: "Glosc Nutri",
        },
    },
    i18n: {
        bundle: {
            optimizeTranslationDirective: false,
        },
        lazy: true,
        langDir: "locales",
        defaultLocale: "zh",
        strategy: "prefix_except_default",
        locales: [
            { code: "zh", iso: "zh-CN", file: "zh-CN.json", name: "简体中文" },
            { code: "en", iso: "en-US", file: "en-US.json", name: "English" },
        ],
        vueI18n: "./i18n.config.ts",
    },
    nitro: {
        externals: {
            inline: ["unhead"],
        },
    },
    routeRules: {
        "/dashboard": { redirect: "/pay" },
        "/record": { redirect: "/pay" },
        "/recommend": { redirect: "/pay" },
        "/history": { redirect: "/pay" },
        "/profile": { redirect: "/pay" },
    },
    site: {
        url: "https://nutri.gloscai.com",
        name: "Glosc Nutri",
        description:
            "AI-powered personalized nutrition and diet planning assistant.",
        defaultLocale: "en-US",
        locales: {
            "en-US": {
                name: "Glosc Nutri",
                description:
                    "AI-powered personalized nutrition and diet planning assistant.",
            },
            "zh-CN": {
                name: "Glosc 营养助手",
                description: "AI 驱动的个性化营养与饮食规划助手。",
            },
        },
    },
});
