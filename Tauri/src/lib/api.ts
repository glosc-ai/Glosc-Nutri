import { ofetch } from "ofetch";

const baseURL = (
    (import.meta.env.VITE_API_BASE_URL as string | undefined) || ""
).trim();

export const apiFetch = ofetch.create({
    baseURL: baseURL || undefined,
});
