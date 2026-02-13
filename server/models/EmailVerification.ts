import { defineMongooseModel } from "#nuxt/mongoose";

const EmailVerificationModel = defineMongooseModel({
    name: "EmailVerification",
    schema: {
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
    options: { timestamps: true },
    hooks(schema) {
        schema.index({ expiresAt: 1 }, { expireAfterSeconds: 0 });
    },
});

export default EmailVerificationModel;
