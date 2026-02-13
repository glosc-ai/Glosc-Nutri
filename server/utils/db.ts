import { createError } from "h3";

function getMongoDbUri() {
    const config = useRuntimeConfig();
    const mongodbUri = String(config.mongodbUri || "").trim();

    if (!mongodbUri) {
        throw createError({
            statusCode: 503,
            statusMessage: "Database not configured",
            message:
                "Please set MONGODB_URI (e.g. in .env) before using this endpoint.",
        });
    }

    return mongodbUri;
}

export async function assertMongoConfigured() {
    getMongoDbUri();
}
