import { assertMongoConfigured } from "~~/server/utils/db";

export default defineNitroPlugin(async () => {
    const config = useRuntimeConfig();
    if (!config.mongodbUri) {
        return;
    }
    await assertMongoConfigured();
});
