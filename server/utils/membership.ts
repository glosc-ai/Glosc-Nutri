export type MembershipGroup = "free" | "pro";

export const getPlanDurationMs = (plan: string) => {
    if (plan === "annual") return 365 * 24 * 60 * 60 * 1000;
    if (plan === "monthly") return 30 * 24 * 60 * 60 * 1000;
    if (plan === "trial3d") return 3 * 24 * 60 * 60 * 1000;
    if (plan === "test") return 3 * 24 * 60 * 60 * 1000;
    return 0;
};

export const computeNewExpiry = (args: {
    currentExpiresAt?: Date | null;
    plan: string;
    now?: Date;
}) => {
    const now = args.now ?? new Date();
    const durationMs = getPlanDurationMs(args.plan);
    if (!durationMs) return null;

    const current = args.currentExpiresAt
        ? new Date(args.currentExpiresAt)
        : null;
    const base = current && current.getTime() > now.getTime() ? current : now;
    return new Date(base.getTime() + durationMs);
};
