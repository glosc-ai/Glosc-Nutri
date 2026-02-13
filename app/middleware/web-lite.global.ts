const deprecatedClientPaths = [
    "/dashboard",
    "/record",
    "/recommend",
    "/history",
    "/profile",
];

export default defineNuxtRouteMiddleware((to) => {
    const needRedirect = deprecatedClientPaths.some(
        (path) => to.path === path || to.path.startsWith(`${path}/`),
    );

    if (needRedirect) {
        return navigateTo("/pay");
    }
});
