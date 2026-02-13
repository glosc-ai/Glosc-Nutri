import mongoose, { Schema } from "mongoose";

const EmailVerificationSchema = new Schema(
    {
        email: { type: String, required: true, index: true },
        scene: {
            type: String,
            enum: ["register", "cancel"],
            default: "register",
            index: true,
        },
        codeHash: { type: String, required: true },
        expiresAt: { type: Date, required: true },
        usedAt: { type: Date },
        attempts: { type: Number, default: 0 },
    },
    { timestamps: true },
);

EmailVerificationSchema.index({ expiresAt: 1 }, { expireAfterSeconds: 0 });

const EmailVerificationModel =
    (mongoose.models.EmailVerification as mongoose.Model<any> | undefined) ||
    mongoose.model("EmailVerification", EmailVerificationSchema);

export default EmailVerificationModel;
