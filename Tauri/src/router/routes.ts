import type { RouteRecordRaw } from "vue-router";

const routes: RouteRecordRaw[] = [
    {
        path: "/",
        name: "index",
        component: () => import("../pages/index.vue"),
    },
    // {
    //     path: "/dashboard",
    //     name: "dashboard",
    //     component: () => import("../pages/dashboard.vue"),
    //     meta: { requiresAuth: true },
    // },
    {
        path: "/history",
        name: "history",
        component: () => import("../pages/history.vue"),
    },
    {
        path: "/record",
        name: "record",
        component: () => import("../pages/record.vue"),
        meta: { requiresAuth: true, requiresPro: true },
    },
    {
        path: "/recommend",
        name: "recommend",
        component: () => import("../pages/recommend.vue"),
        meta: { requiresAuth: true, requiresPro: true },
    },
    {
        path: "/profile",
        name: "profile",
        component: () => import("../pages/profile.vue"),
        meta: { requiresAuth: true },
    },
    {
        path: "/pay",
        name: "pay",
        component: () => import("../pages/pay.vue"),
    },
    {
        path: "/success",
        name: "success",
        component: () => import("../pages/success.vue"),
        meta: { requiresAuth: true },
    },
    {
        path: "/auth/login",
        name: "login",
        component: () => import("../pages/auth/login.vue"),
    },
    {
        path: "/auth/register",
        name: "register",
        component: () => import("../pages/auth/register.vue"),
    },
    {
        path: "/auth/cancel",
        name: "cancel",
        component: () => import("../pages/auth/cancel.vue"),
        meta: { requiresAuth: true },
    },
];

export default routes;
