import crypto from "node:crypto";
import { createError } from "h3";

export type AlipayConfig = {
    appId: string;
    privateKey: string;
    publicKey: string;
    gateway: string;
    notifyUrl?: string;
    returnUrl?: string;
};

const normalizePem = (key: string, type: "PRIVATE KEY" | "PUBLIC KEY") => {
    const cleaned = key.replace(/\\n/g, "\n").trim();
    if (cleaned.includes("BEGIN")) {
        return cleaned;
    }
    return `-----BEGIN ${type}-----\n${cleaned}\n-----END ${type}-----`;
};

export const getAlipayConfig = (): AlipayConfig => {
    const config = useRuntimeConfig();

    const appId = String(config.alipayAppId || "").trim();
    const privateKeyRaw = String(config.alipayPrivateKey || "").trim();
    const publicKeyRaw = String(config.alipayPublicKey || "").trim();
    const gateway = String(
        config.alipayGateway || "https://openapi.alipay.com/gateway.do",
    ).trim();
    const notifyUrl = String(config.alipayNotifyUrl || "").trim();
    const returnUrl = String(config.alipayReturnUrl || "").trim();

    if (!appId || !privateKeyRaw || !publicKeyRaw) {
        throw createError({
            statusCode: 503,
            statusMessage: "Alipay not configured",
            message:
                "Please set ALIPAY_APP_ID, ALIPAY_PRIVATE_KEY, and ALIPAY_PUBLIC_KEY in env.",
        });
    }

    return {
        appId,
        privateKey: normalizePem(privateKeyRaw, "PRIVATE KEY"),
        publicKey: normalizePem(publicKeyRaw, "PUBLIC KEY"),
        gateway,
        notifyUrl: notifyUrl || undefined,
        returnUrl: returnUrl || undefined,
    };
};

const formatTimestamp = (date = new Date()) => {
    const pad = (value: number) => String(value).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(
        date.getDate(),
    )} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(
        date.getSeconds(),
    )}`;
};

const sortParams = (params: Record<string, string>) => {
    return Object.keys(params)
        .filter((key) => params[key] !== undefined && params[key] !== "")
        .sort()
        .map((key) => `${key}=${params[key]}`)
        .join("&");
};

const signParams = (params: Record<string, string>, privateKey: string) => {
    const content = sortParams(params);
    const signer = crypto.createSign("RSA-SHA256");
    signer.update(content, "utf8");
    return signer.sign(privateKey, "base64");
};

export const buildSignedRequest = (args: {
    method: string;
    bizContent: Record<string, any>;
    notifyUrl?: string;
    returnUrl?: string;
}) => {
    const config = getAlipayConfig();
    const params: Record<string, string> = {
        app_id: config.appId,
        method: args.method,
        format: "JSON",
        charset: "utf-8",
        sign_type: "RSA2",
        timestamp: formatTimestamp(),
        version: "1.0",
        biz_content: JSON.stringify(args.bizContent),
    };

    if (args.notifyUrl || config.notifyUrl) {
        params.notify_url = args.notifyUrl || config.notifyUrl || "";
    }

    if (args.returnUrl || config.returnUrl) {
        params.return_url = args.returnUrl || config.returnUrl || "";
    }

    const sign = signParams(params, config.privateKey);
    const query = Object.keys(params)
        .sort()
        .map((key) => {
            const value = params[key];
            return `${encodeURIComponent(key)}=${encodeURIComponent(value || "")}`;
        })
        .concat(`sign=${encodeURIComponent(sign)}`)
        .join("&");

    return {
        url: `${config.gateway}?${query}`,
        params: { ...params, sign },
    };
};

export const verifyAlipaySignature = (
    params: Record<string, string>,
    publicKey: string,
) => {
    const signature = params.sign || "";
    if (!signature) return false;

    const payload: Record<string, string> = {};
    for (const [key, value] of Object.entries(params)) {
        if (key === "sign" || key === "sign_type") continue;
        payload[key] = String(value ?? "");
    }

    const content = sortParams(payload);
    const verifier = crypto.createVerify("RSA-SHA256");
    verifier.update(content, "utf8");
    return verifier.verify(publicKey, signature, "base64");
};

export const generateOutTradeNo = () => {
    const timestamp = Date.now();
    const random = Math.floor(Math.random() * 1000000)
        .toString()
        .padStart(6, "0");
    return `GLSC${timestamp}${random}`;
};

export const queryAlipayTrade = async (args: { outTradeNo: string }) => {
    const outTradeNo = String(args.outTradeNo || "").trim();
    if (!outTradeNo) {
        throw createError({
            statusCode: 400,
            statusMessage: "Missing outTradeNo",
        });
    }

    const { url } = buildSignedRequest({
        method: "alipay.trade.query",
        bizContent: { out_trade_no: outTradeNo },
    });

    const res = await fetch(url, { method: "GET" });
    if (!res.ok) {
        throw createError({
            statusCode: 502,
            statusMessage: "Alipay query failed",
        });
    }

    const json: any = await res.json().catch(() => null);
    const payload = json?.alipay_trade_query_response;

    return {
        raw: json,
        code: String(payload?.code || ""),
        msg: String(payload?.msg || ""),
        subCode: String(payload?.sub_code || ""),
        subMsg: String(payload?.sub_msg || ""),
        outTradeNo: String(payload?.out_trade_no || ""),
        tradeNo: String(payload?.trade_no || ""),
        tradeStatus: String(payload?.trade_status || ""),
        totalAmount: Number(payload?.total_amount || 0),
    };
};
