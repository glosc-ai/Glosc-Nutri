import { useSessionStore } from "~/stores/useSessionStore";

export default defineNuxtRouteMiddleware((to, from) => {
    const sessionStore = useSessionStore();

    if (!sessionStore.isAuthenticated) {
        // You can also pass the original 'to.fullPath' as a redirect query parameter if you want
        return navigateTo("/auth/login");
    }
});
