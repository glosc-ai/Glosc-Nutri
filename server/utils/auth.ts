import { createError, getHeader } from "h3";
import User from "../models/User";
import { verifyToken } from "./jwt";

export const sanitizeUser = (user: any) => {
    const data = user.toObject ? user.toObject() : { ...user };
    delete data.password;
    data.id = data._id?.toString() || data.id;
    return data;
};

export const requireUser = async (event: any) => {
    const auth = getHeader(event, "authorization");
    if (!auth?.startsWith("Bearer ")) {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }
    const token = auth.replace("Bearer ", "");
    const payload = verifyToken(token);
    const user = await User.findById(payload.sub);
    if (!user) {
        throw createError({ statusCode: 401, statusMessage: "Unauthorized" });
    }
    event.context.user = user;
    return user;
};
