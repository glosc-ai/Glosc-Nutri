import { defineMongooseModel } from "#nuxt/mongoose";

const AiSummaryModel = defineMongooseModel({
    name: "AiSummary",
    schema: {
        userId: { type: "ObjectId", ref: "User", required: true },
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
    options: { timestamps: true },
    hooks(schema) {
        schema.index({ userId: 1, period: 1 });
    },
});

export default AiSummaryModel;
