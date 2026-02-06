interface NutritionItem {
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
    weight?: number;
}

export const summarizeItems = (items: NutritionItem[]) => {
    return items.reduce(
        (acc, item) => {
            const rawWeight = (item as any)?.weight;
            const hasWeight =
                typeof rawWeight === "number" && Number.isFinite(rawWeight);
            // Assumption: per-item nutrition values are per 100g when weight is present.
            // Backward compatible: if weight is missing, use multiplier=1.
            const multiplier = hasWeight ? Math.max(0, rawWeight) / 100 : 1;

            acc.calories += (item.calories || 0) * multiplier;
            acc.protein += (item.protein || 0) * multiplier;
            acc.fat += (item.fat || 0) * multiplier;
            acc.carbs += (item.carbs || 0) * multiplier;
            return acc;
        },
        { calories: 0, protein: 0, fat: 0, carbs: 0 },
    );
};

export const computeHealthScore = (totals: NutritionItem) => {
    let score = 80;
    if (totals.calories < 1200 || totals.calories > 2600) {
        score -= 15;
    }
    if (totals.protein < 40) {
        score -= 10;
    }
    if (totals.carbs > 300) {
        score -= 8;
    }
    if (totals.fat > 90) {
        score -= 7;
    }
    return Math.max(0, Math.min(100, Math.round(score)));
};
