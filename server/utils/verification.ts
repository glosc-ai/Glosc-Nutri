import crypto from "node:crypto";

export const generateVerificationCode = () => {
    const value = crypto.randomInt(0, 1000000);
    return value.toString().padStart(6, "0");
};

export const hashVerificationCode = (code: string) => {
    return crypto.createHash("sha256").update(code).digest("hex");
};
