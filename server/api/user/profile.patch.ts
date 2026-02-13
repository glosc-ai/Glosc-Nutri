import { readBody } from "h3";
import User from "~~/server/models/User";
import { sanitizeUser, requireUser } from "~~/server/utils/auth";

export default defineEventHandler(async (event) => {
    const user = await requireUser(event);
    const body = await readBody(event);

    const profileUpdate = {
        nickname: body?.nickname,
        gender: body?.gender,
        birthday: body?.birthday,
        age: body?.age,
        height: body?.height,
        weight: body?.weight,
        activityLevel: body?.activityLevel,
        foodPreferences: Array.isArray(body?.foodPreferences)
            ? body.foodPreferences
                  .filter(
                      (item: unknown): item is string =>
                          typeof item === "string",
                  )
                  .map((item: string) => item.trim())
                  .filter(Boolean)
            : [],
    };

    const updated = await User.findByIdAndUpdate(
        user._id,
        { profile: profileUpdate },
        { new: true },
    );

    return sanitizeUser(updated);
});
