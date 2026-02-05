import mongoose from "mongoose";
import { createError } from "h3";

export function assertMongoConfigured() {
    const config = useRuntimeConfig();

    if (!config.mongoUri) {
        throw createError({
            statusCode: 503,
            statusMessage: "Database not configured",
            message:
                "Please set MONGO_URI (e.g. in .env) before using this endpoint.",
        });
    }

    if (mongoose.connection.readyState !== 1) {
        throw createError({
            statusCode: 503,
            statusMessage: "Database not connected",
            message:
                "MongoDB is not connected yet. Please check MONGO_URI and MongoDB availability.",
        });
    }
}
