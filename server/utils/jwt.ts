import jwt from "jsonwebtoken";

interface TokenPayload {
    sub: string;
}

export const signToken = (payload: TokenPayload) => {
    const config = useRuntimeConfig();
    return jwt.sign(payload, config.jwtSecret, { expiresIn: "7d" });
};

export const verifyToken = (token: string) => {
    const config = useRuntimeConfig();
    return jwt.verify(token, config.jwtSecret) as TokenPayload;
};
