import { createError, readBody } from "h3";
import EmailVerification from "~~/server/models/EmailVerification";
import User from "~~/server/models/User";
import { assertMongoConfigured } from "~~/server/utils/db";
import { canSendEmail, sendMail } from "~~/server/utils/mailer";
import {
    generateVerificationCode,
    hashVerificationCode,
} from "~~/server/utils/verification";

const COOLDOWN_MS = 60 * 1000;
const EXPIRY_MINUTES = 10;

export default defineEventHandler(async (event) => {
    const body = await readBody(event);
    const email = String(body?.email || "")
        .trim()
        .toLowerCase();

    if (!email) {
        throw createError({ statusCode: 400, statusMessage: "Email required" });
    }

    await assertMongoConfigured();

    if (!canSendEmail()) {
        throw createError({
            statusCode: 503,
            statusMessage: "SMTP not configured",
            message:
                "Please set SMTP_HOST/SMTP_PORT/SMTP_FROM (and optionally SMTP_USER/SMTP_PASS/SMTP_SECURE) before requesting a verification code.",
        });
    }

    const existing = await User.findOne({ email }).lean();
    if (existing) {
        throw createError({
            statusCode: 400,
            statusMessage: "Email already exists",
        });
    }

    const now = new Date();
    const recent = await EmailVerification.findOne({
        email,
        createdAt: { $gte: new Date(now.getTime() - COOLDOWN_MS) },
    }).lean();

    if (recent) {
        throw createError({
            statusCode: 429,
            statusMessage: "Please wait before requesting another code",
        });
    }

    const code = generateVerificationCode();
    const expiresAt = new Date(now.getTime() + EXPIRY_MINUTES * 60 * 1000);

    await EmailVerification.create({
        email,
        scene: "register",
        codeHash: hashVerificationCode(code),
        expiresAt,
    });

    await sendMail({
        to: email,
        subject: "Your Glosc Nutri verification code",
        text: `Your verification code is ${code}. It expires in ${EXPIRY_MINUTES} minutes.`,
        html: `<p>Your verification code is <strong>${code}</strong>.</p><p>It expires in ${EXPIRY_MINUTES} minutes.</p>`,
    });

    return { success: true };
});
