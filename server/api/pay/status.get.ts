import { createError, getQuery } from "h3";
import { requireUser } from "~~/server/utils/auth";
import { assertMongoConfigured } from "~~/server/utils/db";
import PaymentOrder from "~~/server/models/PaymentOrder";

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

    assertMongoConfigured();

    const order = await PaymentOrder.findOne({
        userId: user._id,
        outTradeNo,
    }).lean();

    if (!order) {
        throw createError({
            statusCode: 404,
            statusMessage: "Order not found",
        });
    }

    return {
        outTradeNo: order.outTradeNo,
        status: order.status,
        paidAt: order.paidAt,
    };
});
