// export default defineEventHandler((event) => {
//     // Only enable wide CORS in development.
//     const isProd = process.env.NODE_ENV === "production";

//     const origin = getHeader(event, "origin");

//     // Allow local dev origins (Vite/Tauri dev server, etc.)
//     const isAllowedDevOrigin =
//         !!origin && /^http:\/\/(localhost|127\.0\.0\.1):\d+$/i.test(origin);

//     if (!isProd && isAllowedDevOrigin) {
//         setHeader(event, "access-control-allow-origin", origin);
//         setHeader(event, "vary", "Origin");
//         setHeader(event, "access-control-allow-credentials", "true");
//     }

//     // Always set these for /api preflight friendliness in dev.
//     // If you want to scope this to /api only, we can check event.path startsWith('/api').
//     if (!isProd) {
//         setHeader(
//             event,
//             "access-control-allow-methods",
//             "GET,POST,PUT,PATCH,DELETE,OPTIONS",
//         );

//         const reqHeaders = getHeader(event, "access-control-request-headers");
//         setHeader(
//             event,
//             "access-control-allow-headers",
//             reqHeaders || "Content-Type, Authorization",
//         );
//     }

//     // Handle preflight requests
//     if (!isProd && event.method === "OPTIONS") {
//         setResponseStatus(event, 204);
//         return "";
//     }
// });
