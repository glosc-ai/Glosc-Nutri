import { defineStore } from "pinia";

interface UserProfile {
    nickname?: string;
    avatar?: string;
    gender?: "male" | "female" | "other";
    age?: number;
    height?: number;
    weight?: number;
    activityLevel?: "sedentary" | "light" | "moderate" | "active" | "extreme";
}

interface User {
    id: string;
    email: string;
    username: string;
    profile: UserProfile;
    membership?: {
        group: "free" | "pro";
        expiresAt: string;
    };
}

interface AuthResponse {
    token: string;
    user: User;
}

export const useSessionStore = defineStore("session", () => {
    const token = useCookie<string | null>("auth_token", {
        sameSite: "lax",
    });
    const user = ref<User | null>(null);
    const isAuthenticated = computed(() => Boolean(token.value));

    const authFetch = async <T>(url: string, options: any = {}) => {
        const headers = {
            ...(options.headers || {}),
        };
        if (token.value) {
            headers.Authorization = `Bearer ${token.value}`;
        }
        return await $fetch<T>(url, { ...options, headers });
    };

    const login = async (payload: { email: string; password: string }) => {
        const res = await $fetch<AuthResponse>("/api/auth/login", {
            method: "POST",
            body: payload,
        });
        token.value = res.token;
        user.value = res.user;
    };

    const register = async (payload: {
        email: string;
        password: string;
        nickname: string;
        code: string;
    }) => {
        const res = await $fetch<AuthResponse>("/api/auth/register", {
            method: "POST",
            body: payload,
        });
        token.value = res.token;
        user.value = res.user;
    };

    const requestEmailCode = async (payload: { email: string }) => {
        return await $fetch("/api/auth/request-code", {
            method: "POST",
            body: payload,
        });
    };

    const loadProfile = async () => {
        if (!token.value) {
            user.value = null;
            return;
        }
        const res = await authFetch<User>("/api/user/profile");
        user.value = res;
    };

    const updateProfile = async (payload: UserProfile) => {
        const res = await authFetch<User>("/api/user/profile", {
            method: "PATCH",
            body: payload,
        });
        user.value = res;
    };

    const logout = () => {
        token.value = null;
        user.value = null;
    };

    return {
        token,
        user,
        isAuthenticated,
        authFetch,
        login,
        register,
        requestEmailCode,
        loadProfile,
        updateProfile,
        logout,
    };
});
