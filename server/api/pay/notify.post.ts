import { readBody } from "h3";
import { assertMongoConfigured } from "~~/server/utils/db";
import PaymentOrder from "~~/server/models/PaymentOrder";
import { getAlipayConfig, verifyAlipaySignature } from "~~/server/utils/alipay";
import User from "~~/server/models/User";
import { computeNewExpiry } from "~~/server/utils/membership";

export default defineEventHandler(async (event) => {
    const body = (await readBody(event)) || {};
    const params: Record<string, string> = {};

    for (const [key, value] of Object.entries(body)) {
        params[key] = String(value ?? "");
    }

    const config = getAlipayConfig();
    const isValid = verifyAlipaySignature(params, config.publicKey);

    event.node.res.setHeader("content-type", "text/plain");

    if (!isValid) {
        return "fail";
    }

    const outTradeNo = String(params.out_trade_no || "").trim();
    const tradeStatus = String(params.trade_status || "").trim();
    const tradeNo = String(params.trade_no || "").trim();
    const totalAmount = Number(params.total_amount || 0);

    if (!outTradeNo) {
        return "fail";
    }

    await assertMongoConfigured();

    const order = await PaymentOrder.findOne({ outTradeNo });
    if (!order) {
        return "success";
    }

    const fulfillMembershipIfNeeded = async () => {
        if (order.fulfilledAt) return;
        const user = await User.findById(order.userId);
        if (!user) {
            order.fulfilledAt = new Date();
            await order.save();
            return;
        }

        const newExpiry = computeNewExpiry({
            currentExpiresAt: user.membership?.expiresAt,
            plan: order.plan,
        });

        if (newExpiry) {
            user.membership = {
                group: "pro",
                expiresAt: newExpiry,
            };
            await user.save();
        }

        order.fulfilledAt = new Date();
        await order.save();
    };

    if (Number.isFinite(totalAmount) && totalAmount > 0) {
        if (Math.abs(order.amount - totalAmount) > 0.01) {
            return "fail";
        }
    }

    if (tradeStatus === "TRADE_SUCCESS" || tradeStatus === "TRADE_FINISHED") {
        if (order.status !== "paid") {
            order.status = "paid";
            order.alipayTradeNo = tradeNo || order.alipayTradeNo;
            order.paidAt = order.paidAt || new Date();
            order.rawNotify = params;
            await order.save();
        }

        await fulfillMembershipIfNeeded();
        return "success";
    }

    if (tradeStatus === "TRADE_CLOSED") {
        order.status = "closed";
        order.rawNotify = params;
        await order.save();
        return "success";
    }

    return "success";
});
