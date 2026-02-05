import nodemailer, { type Transporter } from "nodemailer";

export type SendMailInput = {
    to: string;
    subject: string;
    text: string;
    html?: string;
};

type MailerConfig = {
    host: string;
    port: number;
    user?: string;
    pass?: string;
    secure: boolean;
    from: string;
};

const getMailerConfig = (): MailerConfig | null => {
    const config = useRuntimeConfig();

    const host = (config.smtpHost || process.env.SMTP_HOST || "").trim();
    const portRaw = (config.smtpPort || process.env.SMTP_PORT || "").trim();
    const from = (config.smtpFrom || process.env.SMTP_FROM || "").trim();

    if (!host || !portRaw || !from) return null;

    const port = Number(portRaw);
    if (!Number.isFinite(port) || port <= 0) return null;

    const secureRaw = String(
        config.smtpSecure ?? process.env.SMTP_SECURE ?? "false",
    ).toLowerCase();

    const secure = secureRaw === "true" || secureRaw === "1";

    const user = (config.smtpUser || process.env.SMTP_USER || "").trim();
    const pass = (config.smtpPass || process.env.SMTP_PASS || "").trim();

    return {
        host,
        port,
        secure,
        from,
        user: user || undefined,
        pass: pass || undefined,
    };
};

type MailerCache = {
    transporter: Transporter | null;
    key: string | null;
};

const globalForMailer = globalThis as unknown as {
    __gloscMailerCache?: MailerCache;
};

const cache: MailerCache = (globalForMailer.__gloscMailerCache ??= {
    transporter: null,
    key: null,
});

const getTransporter = (cfg: MailerConfig): Transporter => {
    const key = `${cfg.host}:${cfg.port}:${cfg.secure}:${cfg.user || ""}`;
    if (cache.transporter && cache.key === key) return cache.transporter;

    cache.transporter = nodemailer.createTransport({
        host: cfg.host,
        port: cfg.port,
        secure: cfg.secure,
        auth:
            cfg.user && cfg.pass
                ? { user: cfg.user, pass: cfg.pass }
                : undefined,
    });
    cache.key = key;
    return cache.transporter;
};

export const canSendEmail = () => {
    return getMailerConfig() !== null;
};

export async function sendMail(input: SendMailInput) {
    const cfg = getMailerConfig();
    if (!cfg) {
        throw new Error(
            "SMTP not configured. Please set SMTP_HOST/SMTP_PORT/SMTP_FROM (and optionally SMTP_USER/SMTP_PASS/SMTP_SECURE).",
        );
    }

    const transporter = getTransporter(cfg);

    await transporter.sendMail({
        from: cfg.from,
        to: input.to,
        subject: input.subject,
        text: input.text,
        html: input.html,
    });
}
