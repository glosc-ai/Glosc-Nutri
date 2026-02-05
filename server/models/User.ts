import mongoose, { Schema } from "mongoose";

const UserSchema = new Schema(
    {
        username: { type: String, required: true, unique: true },
        email: { type: String, required: true, unique: true },
        password: { type: String, required: true },
        profile: {
            nickname: String,
            avatar: String,
            gender: { type: String, enum: ["male", "female", "other"] },
            age: Number,
            height: Number,
            weight: Number,
            activityLevel: {
                type: String,
                enum: ["sedentary", "light", "moderate", "active", "extreme"],
            },
        },
        goals: {
            dailyCalories: Number,
            proteinRatio: Number,
            fatRatio: Number,
            carbRatio: Number,
        },
        healthPoints: { type: Number, default: 100 },
        badges: [{ type: Schema.Types.ObjectId, ref: "Badge" }],
    },
    { timestamps: true },
);

export default mongoose.models.User || mongoose.model("User", UserSchema);
