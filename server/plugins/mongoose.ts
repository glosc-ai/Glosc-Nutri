import mongoose from "mongoose";

export default defineNitroPlugin(async () => {
    const config = useRuntimeConfig();
    if (!config.mongoUri) {
        return;
    }
    if (mongoose.connection.readyState === 1) {
        return;
    }
    await mongoose.connect(config.mongoUri);
});
