import { createError, getQuery } from "h3";
import { requireUser } from "~~/server/utils/auth";
import { assertMongoConfigured } from "~~/server/utils/db";
import PaymentOrder from "~~/server/models/PaymentOrder";
import User from "~~/server/models/User";
import { computeNewExpiry } from "~~/server/utils/membership";
import { queryAlipayTrade } from "~~/server/utils/alipay";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const query = getQuery(event);
    const outTradeNo = String(query.outTradeNo || "").trim();

    if (!outTradeNo) {
        throw createError({
            statusCode: 400,
            statusMessage: "Missing outTradeNo",
        });
    }

    await assertMongoConfigured();

    const order = await PaymentOrder.findOne({
        userId: user._id,
        outTradeNo,
    });

    if (!order) {
        throw createError({
            statusCode: 404,
            statusMessage: "Order not found",
        });
    }

    const fulfillMembershipIfNeeded = async () => {
        if (order.fulfilledAt) return;
        const userDoc = await User.findById(order.userId);
        if (!userDoc) {
            order.fulfilledAt = new Date();
            await order.save();
            return;
        }

        const newExpiry = computeNewExpiry({
            currentExpiresAt: userDoc.membership?.expiresAt,
            plan: order.plan,
        });

        if (newExpiry) {
            userDoc.membership = { group: "pro", expiresAt: newExpiry };
            await userDoc.save();
        }

        order.fulfilledAt = new Date();
        await order.save();
    };

    const syncFromAlipayIfNeeded = async () => {
        if (order.status === "paid" || order.status === "closed") return;

        try {
            const queried = await queryAlipayTrade({
                outTradeNo: order.outTradeNo,
            });
            order.rawQuery = queried.raw;

            if (
                Number.isFinite(queried.totalAmount) &&
                queried.totalAmount > 0
            ) {
                if (Math.abs(order.amount - queried.totalAmount) > 0.01) {
                    return;
                }
            }

            if (
                queried.tradeStatus === "TRADE_SUCCESS" ||
                queried.tradeStatus === "TRADE_FINISHED"
            ) {
                order.status = "paid";
                order.alipayTradeNo = queried.tradeNo || order.alipayTradeNo;
                order.paidAt = order.paidAt || new Date();
                await order.save();
                return;
            }

            if (queried.tradeStatus === "TRADE_CLOSED") {
                order.status = "closed";
                await order.save();
            }
        } catch {
            // Ignore transient Alipay query errors; fall back to DB status.
        }
    };

    await syncFromAlipayIfNeeded();
    if (order.status === "paid") {
        await fulfillMembershipIfNeeded();
    }

    return {
        outTradeNo: order.outTradeNo,
        status: order.status,
        paidAt: order.paidAt,
    };
});
