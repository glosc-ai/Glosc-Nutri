module.exports = {
    apps: [
        {
            name: "closc-nutri",
            port: "3000",
            exec_mode: "cluster",
            instances: "max",
            script: "./.output/server/index.mjs",
        },
    ],
};
