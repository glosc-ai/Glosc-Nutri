import { createError, readBody } from "h3";
import User from "~~/server/models/User";
import { hashPassword } from "~~/server/utils/password";
import { sanitizeUser } from "~~/server/utils/auth";
import { signToken } from "~~/server/utils/jwt";

export default defineEventHandler(async (event) => {
    const body = await readBody(event);
    const email = String(body?.email || "")
        .trim()
        .toLowerCase();
    const password = String(body?.password || "").trim();
    const nickname = String(body?.nickname || "").trim();

    if (!email || !password) {
        throw createError({
            statusCode: 400,
            statusMessage: "Invalid payload",
        });
    }

    const existing = await User.findOne({ email });
    if (existing) {
        throw createError({
            statusCode: 400,
            statusMessage: "Email already exists",
        });
    }

    const username = nickname || email.split("@")[0];
    const user = await User.create({
        username,
        email,
        password: await hashPassword(password),
        profile: { nickname },
    });

    const token = signToken({ sub: user._id.toString() });

    return { token, user: sanitizeUser(user) };
});
