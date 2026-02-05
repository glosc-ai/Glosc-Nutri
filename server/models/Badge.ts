import mongoose, { Schema } from "mongoose";

const BadgeSchema = new Schema(
    {
        name: String,
        description: String,
        image: String,
        criteria: String,
    },
    { timestamps: true },
);

export default mongoose.models.Badge || mongoose.model("Badge", BadgeSchema);
