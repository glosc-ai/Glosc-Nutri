import { defineMongooseModel } from "#nuxt/mongoose";

const PaymentOrderModel = defineMongooseModel({
    name: "PaymentOrder",
    schema: {
        userId: { type: "ObjectId", ref: "User", required: true },
        plan: {
            type: String,
            enum: ["monthly", "annual", "trial3d", "test"],
            required: true,
        },
        amount: { type: Number, required: true },
        currency: { type: String, default: "CNY" },
        outTradeNo: { type: String, required: true, unique: true },
        status: {
            type: String,
            enum: ["pending", "paid", "failed", "closed"],
            default: "pending",
        },
        channel: { type: String, enum: ["pc", "wap"], required: true },
        alipayTradeNo: String,
        payUrl: String,
        paidAt: Date,
        rawNotify: Object,
        rawQuery: Object,
        fulfilledAt: Date,
    },
    options: { timestamps: true },
});

export default PaymentOrderModel;
