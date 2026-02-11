<script setup lang="ts">
import { computed } from "vue";

interface Item {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
    weight?: number;
    basis?: "per100g" | "total";
}

interface Props {
    title: string;
    time: string;
    items: Item[];
}

const props = defineProps<Props>();

const multiplierFromWeight = (weight?: number) => {
    const hasWeight = typeof weight === "number" && Number.isFinite(weight);
    return hasWeight ? Math.max(0, weight) / 100 : 1;
};

const toTotalFromMaybePer100g = (value: number, item: Item) => {
    if (item?.basis === "total") return Number(value) || 0;
    // Backward compat: missing basis -> assume per100g when weight is present.
    return (Number(value) || 0) * multiplierFromWeight(item?.weight);
};

const displayItems = computed(() => {
    return (props.items || []).map((item) => {
        return {
            ...item,
            calories: toTotalFromMaybePer100g(item?.calories, item),
            protein: toTotalFromMaybePer100g(item?.protein, item),
            fat: toTotalFromMaybePer100g(item?.fat, item),
            carbs: toTotalFromMaybePer100g(item?.carbs, item),
        };
    });
});

const totalCalories = computed(() => {
    const total = displayItems.value.reduce((sum, item) => {
        return sum + (Number(item?.calories) || 0);
    }, 0);
    return Math.round(total);
});

const formattedTime = computed(() => {
    const d = new Date(props.time);
    return Number.isFinite(d.getTime()) ? d.toLocaleString() : props.time;
});
</script>

<template>
    <Card class="rounded-2xl py-0 shadow-sm">
        <CardContent class="px-4 py-4">
            <div class="flex items-center justify-between">
                <div>
                    <h3 class="text-base font-semibold text-foreground">
                        {{ title }}
                    </h3>
                    <p
                        class="text-xs uppercase tracking-[0.2em] text-muted-foreground"
                    >
                        {{ formattedTime }}
                    </p>
                </div>
                <span
                    class="text-sm font-semibold text-emerald-600 dark:text-emerald-300"
                >
                    {{ totalCalories }} kcal
                </span>
            </div>
            <div class="mt-3 space-y-2 max-h-50 overflow-y-auto">
                <div
                    v-for="item in displayItems"
                    :key="item.name"
                    class="flex items-center justify-between rounded-xl bg-muted/40 px-3 py-2 text-sm"
                >
                    <span class="font-medium text-foreground">{{
                        item.name
                    }}</span>
                    <span class="text-xs text-muted-foreground">
                        P {{ Math.round(item.protein * 10) / 10 }}g · C
                        {{ Math.round(item.carbs * 10) / 10 }}g · F
                        {{ Math.round(item.fat * 10) / 10 }}g ·
                        {{ item.weight ?? "-" }}g
                    </span>
                </div>
            </div>
        </CardContent>
    </Card>
</template>
