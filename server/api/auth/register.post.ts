import { createError, readBody } from "h3";
import User from "~~/server/models/User";
import EmailVerification from "~~/server/models/EmailVerification";
import { assertMongoConfigured } from "~~/server/utils/db";
import { hashPassword } from "~~/server/utils/password";
import { sanitizeUser } from "~~/server/utils/auth";
import { signToken } from "~~/server/utils/jwt";
import { hashVerificationCode } from "~~/server/utils/verification";

export default defineEventHandler(async (event) => {
    const body = await readBody(event);
    const email = String(body?.email || "")
        .trim()
        .toLowerCase();
    const password = String(body?.password || "").trim();
    const nickname = String(body?.nickname || "").trim();
    const code = String(body?.code || "").trim();

    if (!email || !password || !code) {
        throw createError({
            statusCode: 400,
            statusMessage: "Invalid payload",
        });
    }

    await assertMongoConfigured();

    const existing = await User.findOne({ email });
    if (existing) {
        throw createError({
            statusCode: 400,
            statusMessage: "Email already exists",
        });
    }

    const now = new Date();
    const verification = await EmailVerification.findOne({
        email,
        scene: "register",
        usedAt: { $exists: false },
        expiresAt: { $gt: now },
    })
        .sort({ createdAt: -1 })
        .lean();

    if (!verification) {
        throw createError({
            statusCode: 400,
            statusMessage: "Verification code expired",
        });
    }

    const hashed = hashVerificationCode(code);
    if (verification.codeHash !== hashed) {
        await EmailVerification.updateOne(
            { _id: verification._id },
            { $inc: { attempts: 1 } },
        );
        throw createError({
            statusCode: 400,
            statusMessage: "Invalid verification code",
        });
    }

    await EmailVerification.updateOne(
        { _id: verification._id },
        { usedAt: now },
    );

    const username = nickname || email.split("@")[0];
    const user = await User.create({
        username,
        email,
        emailVerified: true,
        emailVerifiedAt: now,
        password: await hashPassword(password),
        profile: { nickname },
    });

    const token = signToken({ sub: user._id.toString() });

    return { token, user: sanitizeUser(user) };
});
