import { createError, readBody } from "h3";
import User from "~~/server/models/User";
import { assertMongoConfigured } from "~~/server/utils/db";
import { verifyPassword } from "~~/server/utils/password";
import { sanitizeUser } from "~~/server/utils/auth";
import { signToken } from "~~/server/utils/jwt";

export default defineEventHandler(async (event) => {
    const body = await readBody(event);
    const email = String(body?.email || "")
        .trim()
        .toLowerCase();
    const password = String(body?.password || "").trim();

    if (!email || !password) {
        throw createError({
            statusCode: 400,
            statusMessage: "Invalid payload",
        });
    }

    await assertMongoConfigured();

    const user = await User.findOne({ email });
    if (!user) {
        throw createError({
            statusCode: 401,
            statusMessage: "Invalid credentials",
        });
    }

    if (user.status === "cancelled") {
        throw createError({
            statusCode: 403,
            statusMessage: "Account cancelled",
        });
    }

    const isValid = await verifyPassword(password, user.password);
    if (!isValid) {
        throw createError({
            statusCode: 401,
            statusMessage: "Invalid credentials",
        });
    }

    const token = signToken({ sub: user._id.toString() });

    return { token, user: sanitizeUser(user) };
});
