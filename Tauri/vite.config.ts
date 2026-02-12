import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import tailwindcss from "@tailwindcss/vite";
import AutoImport from "unplugin-auto-import/vite";
import Components from "unplugin-vue-components/vite";
import { fileURLToPath, URL } from "node:url";

const host = process.env.TAURI_DEV_HOST;

// https://vite.dev/config/
export default defineConfig(async () => ({
    plugins: [
        vue(),
        tailwindcss(),
        AutoImport({
            imports: [
                "vue",
                "vue-router",
                "vue-i18n",
                {
                    "@vueuse/core": ["useStorage"],
                    "@/stores/useSessionStore": ["useSessionStore"],
                    "@/composables/useTheme": ["useTheme"],
                },
            ],
            dts: "./src/auto-imports.gen.d.ts",
            vueTemplate: true,
        }),
        Components({
            dirs: ["src/components", "src/ui"],
            dts: "./src/components.d.ts",
        }),
    ],

    resolve: {
        alias: {
            "@": fileURLToPath(new URL("./src", import.meta.url)),
        },
    },

    // Vite options tailored for Tauri development and only applied in `tauri dev` or `tauri build`
    //
    // 1. prevent Vite from obscuring rust errors
    clearScreen: false,
    // 2. tauri expects a fixed port, fail if that port is not available
    server: {
        port: 1420,
        strictPort: true,
        host: host || false,
        // proxy: {
        //     // Avoid CORS in dev by proxying API calls through the Vite dev server.
        //     // Frontend should call relative URLs like `/api/...`.
        //     "/api": {
        //         target:
        //             process.env.VITE_API_BASE_URL || "http://localhost:3000",
        //         changeOrigin: true,
        //         secure: false,
        //     },
        // },
        hmr: host
            ? {
                  protocol: "ws",
                  host,
                  port: 1421,
              }
            : undefined,
        watch: {
            // 3. tell Vite to ignore watching `src-tauri`
            ignored: ["**/src-tauri/**"],
        },
    },
}));
