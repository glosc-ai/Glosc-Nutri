interface NutritionItem {
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
}

export const summarizeItems = (items: NutritionItem[]) => {
    return items.reduce(
        (acc, item) => {
            acc.calories += item.calories || 0;
            acc.protein += item.protein || 0;
            acc.fat += item.fat || 0;
            acc.carbs += item.carbs || 0;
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
