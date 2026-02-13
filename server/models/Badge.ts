import { defineMongooseModel } from "#nuxt/mongoose";

const BadgeModel = defineMongooseModel({
    name: "Badge",
    schema: {
        name: String,
        description: String,
        image: String,
        criteria: String,
    },
    options: { timestamps: true },
});

export default BadgeModel;
