import mongoose, { Schema } from "mongoose";

const FoodLogSchema = new Schema(
    {
        userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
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
    { timestamps: true },
);

const FoodLogModel =
    (mongoose.models.FoodLog as mongoose.Model<any> | undefined) ||
    mongoose.model("FoodLog", FoodLogSchema);

export default FoodLogModel;
