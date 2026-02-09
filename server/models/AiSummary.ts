import mongoose, { Schema } from "mongoose";

const AiSummarySchema = new Schema(
    {
        userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
        period: { type: String, enum: ["week", "month"], required: true },
        // Stored for reference only; cache key does NOT distinguish locale.
        locale: { type: String, enum: ["zh", "en"] },
        nutritionBalance: { type: String, required: true },
        nextMeal: {
            title: { type: String, required: true },
            items: [
                {
                    name: { type: String, required: true },
                    serving: { type: String },
                },
            ],
            reason: { type: String, required: true },
        },
        suggestions: [{ type: String, required: true }],
    },
    { timestamps: true },
);

AiSummarySchema.index({ userId: 1, period: 1 });

const AiSummaryModel =
    (mongoose.models.AiSummary as mongoose.Model<any> | undefined) ||
    mongoose.model("AiSummary", AiSummarySchema);

export default AiSummaryModel;
