import { defineMongooseModel } from "#nuxt/mongoose";

const FoodLogModel = defineMongooseModel({
    name: "FoodLog",
    schema: {
        userId: { type: "ObjectId", ref: "User", required: true },
        type: {
            type: String,
            enum: ["breakfast", "lunch", "dinner", "snack"],
            required: true,
        },
        imageUrl: String,
        items: [
            {
                name: String,
                servingSize: String,
                weight: Number,
                basis: {
                    type: String,
                    enum: ["per100g", "total"],
                    default: "per100g",
                },
                calories: Number,
                protein: Number,
                fat: Number,
                carbs: Number,
            },
        ],
        totalNutrition: {
            calories: Number,
            protein: Number,
            fat: Number,
            carbs: Number,
        },
        aiMetadata: {
            rawResponse: Object,
            confidence: Number,
        },
        healthScore: { type: Number, default: 0 },
        loggedAt: { type: Date, default: Date.now },
    },
    options: { timestamps: true },
});

export default FoodLogModel;
