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

const BadgeModel =
    (mongoose.models.Badge as mongoose.Model<any> | undefined) ||
    mongoose.model("Badge", BadgeSchema);

export default BadgeModel;
