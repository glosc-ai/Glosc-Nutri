import { assertMongoConfigured } from "~~/server/utils/db";

export default defineNitroPlugin(async () => {
    const config = useRuntimeConfig();
    if (!config.mongoUri) {
        return;
    }
    await assertMongoConfigured();
});
