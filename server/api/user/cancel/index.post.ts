import { createError, readBody } from "h3";
import EmailVerification from "~~/server/models/EmailVerification";
import User from "~~/server/models/User";
import { requireUser } from "~~/server/utils/auth";
import { assertMongoConfigured } from "~~/server/utils/db";
import { hashVerificationCode } from "~~/server/utils/verification";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const EmailVerificationModel = EmailVerification as any;
    const UserModel = User as any;
    const body = await readBody(event);
    const code = String(body?.code || "").trim();

    if (!code) {
        throw createError({
            statusCode: 400,
            statusMessage: "Verification code required",
        });
    }

    await assertMongoConfigured();

    const email = String(user.email || "")
        .trim()
        .toLowerCase();
    const now = new Date();

    const verification = await EmailVerificationModel.findOne({
        email,
        scene: "cancel",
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
        await EmailVerificationModel.updateOne(
            { _id: verification._id },
            { $inc: { attempts: 1 } },
        );
        throw createError({
            statusCode: 400,
            statusMessage: "Invalid verification code",
        });
    }

    await EmailVerificationModel.updateOne(
        { _id: verification._id },
        { usedAt: now },
    );

    await UserModel.updateOne(
        { _id: user._id },
        {
            $set: {
                status: "cancelled",
                cancelledAt: now,
            },
        },
    );

    return { success: true };
});
