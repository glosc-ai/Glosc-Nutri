import { createError } from "h3";
import EmailVerification from "~~/server/models/EmailVerification";
import { requireUser } from "~~/server/utils/auth";
import { assertMongoConfigured } from "~~/server/utils/db";
import { canSendEmail, sendMail } from "~~/server/utils/mailer";
import {
    generateVerificationCode,
    hashVerificationCode,
} from "~~/server/utils/verification";

const COOLDOWN_MS = 60 * 1000;
const EXPIRY_MINUTES = 10;

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const EmailVerificationModel = EmailVerification as any;

    await assertMongoConfigured();

    if (!canSendEmail()) {
        throw createError({
            statusCode: 503,
            statusMessage: "SMTP not configured",
            message:
                "Please set SMTP_HOST/SMTP_PORT/SMTP_FROM (and optionally SMTP_USER/SMTP_PASS/SMTP_SECURE) before requesting a verification code.",
        });
    }

    const email = String(user.email || "")
        .trim()
        .toLowerCase();

    const now = new Date();
    const recent = await EmailVerificationModel.findOne({
        email,
        scene: "cancel",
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

    await EmailVerificationModel.create({
        email,
        scene: "cancel",
        codeHash: hashVerificationCode(code),
        expiresAt,
    });

    await sendMail({
        to: email,
        subject: "Your Glosc Nutri account cancellation code",
        text: `Your cancellation verification code is ${code}. It expires in ${EXPIRY_MINUTES} minutes.`,
        html: `<p>Your cancellation verification code is <strong>${code}</strong>.</p><p>It expires in ${EXPIRY_MINUTES} minutes.</p>`,
    });

    return { success: true };
});
