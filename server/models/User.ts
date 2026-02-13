import { defineMongooseModel } from "#nuxt/mongoose";

const UserModel = defineMongooseModel({
    name: "User",
    schema: {
        username: { type: String, required: true, unique: true },
        email: { type: String, required: true, unique: true },
        emailVerified: { type: Boolean, default: false },
        emailVerifiedAt: { type: Date },
        status: {
            type: String,
            enum: ["active", "cancelled"],
            default: "active",
        },
        cancelledAt: { type: Date },
        password: { type: String, required: true },
        membership: {
            group: {
                type: String,
                enum: ["free", "pro"],
                default: "free",
            },
            expiresAt: { type: Date },
        },
        profile: {
            nickname: String,
            avatar: String,
            gender: { type: String, enum: ["male", "female", "other"] },
            birthday: String,
            age: Number,
            height: Number,
            weight: Number,
            activityLevel: {
                type: String,
                enum: ["sedentary", "light", "moderate", "active", "extreme"],
            },
            foodPreferences: [String],
        },
        goals: {
            dailyCalories: Number,
            proteinRatio: Number,
            fatRatio: Number,
            carbRatio: Number,
        },
        healthPoints: { type: Number, default: 100 },
        badges: [{ type: "ObjectId", ref: "Badge" }],
    } as any,
    options: { timestamps: true },
});

export default UserModel;
