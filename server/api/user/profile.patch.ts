import { readBody } from "h3";
import User from "~~/server/models/User";
import { sanitizeUser, requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const body = await readBody(event);

    const profileUpdate = {
        nickname: body?.nickname,
        gender: body?.gender,
        age: body?.age,
        height: body?.height,
        weight: body?.weight,
        activityLevel: body?.activityLevel,
    };

    const updated = await User.findByIdAndUpdate(
        user._id,
        { profile: profileUpdate },
        { new: true },
    );

    return sanitizeUser(updated);
});
