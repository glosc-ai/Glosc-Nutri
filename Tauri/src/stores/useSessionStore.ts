import { defineStore } from "pinia";
import { computed, ref } from "vue";
import { useStorage } from "@vueuse/core";
import { apiFetch } from "@/lib/api";

interface UserProfile {
    nickname?: string;
    avatar?: string;
    gender?: "male" | "female" | "other";
    birthday?: string;
    age?: number;
    height?: number;
    weight?: number;
    activityLevel?: "sedentary" | "light" | "moderate" | "active" | "extreme";
    foodPreferences?: string[];
}

interface User {
    id: string;
    email: string;
    username: string;
    status?: "active" | "cancelled";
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
    const token = useStorage<string | null>("auth_token", null);
    const user = ref<User | null>(null);
    const isAuthenticated = computed(() => Boolean(token.value));
    const isProMember = computed(() => user.value?.membership?.group === "pro");

    const authFetch = async <T>(url: string, options: any = {}) => {
        const headers = {
            ...(options.headers || {}),
        } as Record<string, string>;
        if (token.value) {
            headers.Authorization = `Bearer ${token.value}`;
        }
        try {
            return await apiFetch<T>(url, { ...options, headers });
        } catch (err: any) {
            const statusCode = err?.statusCode ?? err?.data?.statusCode;
            const statusMessage =
                err?.data?.statusMessage ?? err?.statusMessage;

            if (
                statusCode === 401 ||
                (statusCode === 403 && statusMessage === "Account cancelled")
            ) {
                logout();
            }
            throw err;
        }
    };

    const login = async (payload: { email: string; password: string }) => {
        const res = await apiFetch<AuthResponse>("/api/auth/login", {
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
        const res = await apiFetch<AuthResponse>("/api/auth/register", {
            method: "POST",
            body: payload,
        });
        token.value = res.token;
        user.value = res.user;
    };

    const requestEmailCode = async (payload: { email: string }) => {
        return await apiFetch("/api/auth/request-code", {
            method: "POST",
            body: payload,
        });
    };

    const requestCancelCode = async () => {
        return await authFetch("/api/user/cancel/request-code", {
            method: "POST",
        });
    };

    const cancelAccount = async (payload: { code: string }) => {
        return await authFetch("/api/user/cancel", {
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
        isProMember,
        authFetch,
        login,
        register,
        requestEmailCode,
        requestCancelCode,
        cancelAccount,
        loadProfile,
        updateProfile,
        logout,
    };
});
