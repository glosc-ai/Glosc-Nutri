import mongoose, { Schema } from "mongoose";

const PaymentOrderSchema = new Schema(
    {
        userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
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
        rawNotify: Schema.Types.Mixed,
        rawQuery: Schema.Types.Mixed,
        fulfilledAt: Date,
    },
    { timestamps: true },
);

const PaymentOrderModel =
    (mongoose.models.PaymentOrder as mongoose.Model<any> | undefined) ||
    mongoose.model("PaymentOrder", PaymentOrderSchema);

export default PaymentOrderModel;
