import { createError, readBody } from "h3";
import { requireUser } from "~~/server/utils/auth";
import { assertMongoConfigured } from "~~/server/utils/db";
import PaymentOrder from "~~/server/models/PaymentOrder";
import { buildSignedRequest, generateOutTradeNo } from "~~/server/utils/alipay";

const PLAN_CATALOG: Record<
    string,
    { amount: number; subject: string; body: string }
> = {
    monthly: {
        amount: 30,
        subject: "Glosc Nutri Pro Monthly",
        body: "Glosc Nutri Pro monthly subscription",
    },
    annual: {
        amount: 280,
        subject: "Glosc Nutri Pro Annual",
        body: "Glosc Nutri Pro annual subscription",
    },
    trial3d: {
        amount: 3,
        subject: "Glosc Nutri Pro 3-Day Trial",
        body: "Glosc Nutri Pro 3-day trial",
    },
    test: {
        amount: 3,
        subject: "Glosc Nutri Pro 3-Day Trial",
        body: "Glosc Nutri Pro 3-day trial",
    },
};

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const body = await readBody(event);

    const plan = String(body?.plan || "").trim();
    const channel = body?.channel === "wap" ? "wap" : "pc";
    const planConfig = PLAN_CATALOG[plan];

    if (!planConfig) {
        throw createError({ statusCode: 400, statusMessage: "Invalid plan" });
    }

    await assertMongoConfigured();

    const outTradeNo = generateOutTradeNo();

    const bizContent: Record<string, any> = {
        out_trade_no: outTradeNo,
        total_amount: planConfig.amount.toFixed(2),
        subject: planConfig.subject,
        body: planConfig.body,
        product_code:
            channel === "wap" ? "QUICK_WAP_WAY" : "FAST_INSTANT_TRADE_PAY",
    };

    if (channel === "pc") {
        bizContent.qr_pay_mode = "4";
        bizContent.qrcode_width = 200;
    }

    const method =
        channel === "wap" ? "alipay.trade.wap.pay" : "alipay.trade.page.pay";

    const { url, params } = buildSignedRequest({
        method,
        bizContent,
    });

    await PaymentOrder.create({
        userId: user._id,
        plan,
        amount: planConfig.amount,
        outTradeNo,
        status: "pending",
        channel,
        payUrl: url,
    });

    return { outTradeNo, payUrl: url, params };
});
