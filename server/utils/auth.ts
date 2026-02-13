import { createError, getCookie, getHeader } from "h3";
import User from "../models/User";
import { verifyToken } from "./jwt";

export const sanitizeUser = (user: any) => {
    const data = user.toObject ? user.toObject() : { ...user };
    delete data.password;
    data.id = data._id?.toString() || data.id;
    return data;
};

export const requireUser = async (event: any) => {
    const auth = getHeader(event, "authorization");
    const bearerToken = auth?.startsWith("Bearer ")
        ? auth.slice("Bearer ".length)
        : null;
    const cookieToken = getCookie(event, "auth_token") || null;
    const token = (bearerToken || cookieToken || "").trim();

    if (!token) {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }

    let payload: { sub: string };
    try {
        payload = verifyToken(token);
    } catch {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }

    if (!payload?.sub) {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }
    const user = await User.findById(payload.sub);
    if (!user) {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }
    if (user.status === "cancelled") {
        throw createError({
            statusCode: 403,
            statusMessage: "Account cancelled",
        });
    }
    event.context.user = user;
    return user;
};
