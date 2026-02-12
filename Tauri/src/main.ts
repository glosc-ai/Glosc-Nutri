import { createApp } from "vue";
import { createPinia } from "pinia";
import { createRouter, createWebHashHistory } from "vue-router";
import App from "./App.vue";
import routes from "./router/routes";
import { i18n } from "./i18n";
import { useSessionStore } from "./stores/useSessionStore";

import "./assets/css/tailwind.css";

const app = createApp(App);

const pinia = createPinia();
app.use(pinia);
app.use(i18n);

const router = createRouter({
    history: createWebHashHistory(),
    routes,
});

const session = useSessionStore(pinia);
if (session.token) {
    session.loadProfile().catch(() => {
        // ignore on startup
    });
}

router.beforeEach(async (to) => {
    if (to.meta?.requiresAuth && !session.isAuthenticated) {
        return { path: "/auth/login" };
    }

    if (to.meta?.requiresPro) {
        if (!session.isAuthenticated) {
            return { path: "/auth/login" };
        }

        if (!session.user) {
            try {
                await session.loadProfile();
            } catch {
                return { path: "/auth/login" };
            }
        }

        if (!session.isProMember) {
            return {
                path: "/pay",
                query: { redirect: to.fullPath },
            };
        }
    }

    return true;
});
app.use(router);

app.mount("#app");
