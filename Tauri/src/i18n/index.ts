import { createI18n } from "vue-i18n";

import zh from "../locales/zh-CN.json";
import en from "../locales/en-US.json";

export const i18n = createI18n({
    legacy: false,
    locale: (import.meta.env.VITE_LOCALE as string | undefined) || "zh",
    fallbackLocale: "en",
    messages: {
        zh,
        en,
    },
});
