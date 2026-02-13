import mongoose from "mongoose";
import { createError } from "h3";

let connectPromise: Promise<typeof mongoose> | null = null;

function getMongoUri() {
    const config = useRuntimeConfig();
    const mongoUri = String(config.mongoUri || "").trim();

    if (!mongoUri) {
        throw createError({
            statusCode: 503,
            statusMessage: "Database not configured",
            message:
                "Please set MONGO_URI (e.g. in .env) before using this endpoint.",
        });
    }

    return mongoUri;
}

async function connectMongo() {
    if (mongoose.connection.readyState === 1) {
        return;
    }

    const mongoUri = getMongoUri();

    if (!connectPromise) {
        connectPromise = mongoose
            .connect(mongoUri, {
                appName: "glosc-nutri",
                maxIdleTimeMS: 5000,
            })
            .finally(() => {
                connectPromise = null;
            });
    }

    try {
        await connectPromise;
    } catch (error: any) {
        throw createError({
            statusCode: 503,
            statusMessage: "Database connection failed",
            message: error?.message || "Failed to connect to MongoDB.",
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

export async function assertMongoConfigured() {
    await connectMongo();
}
