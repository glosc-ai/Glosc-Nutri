<script setup lang="ts">
interface Item {
    name: string;
    calories: number;
    protein: number;
    fat: number;
    carbs: number;
    weight?: number;
}

interface Props {
    title: string;
    time: string;
    items: Item[];
}

defineProps<Props>();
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
                        {{ time }}
                    </p>
                </div>
                <span
                    class="text-sm font-semibold text-emerald-600 dark:text-emerald-300"
                >
                    {{ items.reduce((sum, item) => sum + item.calories, 0) }}
                    kcal
                </span>
            </div>
            <div class="mt-3 space-y-2 max-h-50 overflow-y-auto">
                <div
                    v-for="item in items"
                    :key="item.name"
                    class="flex items-center justify-between rounded-xl bg-muted/40 px-3 py-2 text-sm"
                >
                    <span class="font-medium text-foreground">{{
                        item.name
                    }}</span>
                    <span class="text-xs text-muted-foreground">
                        P {{ item.protein }}g · C {{ item.carbs }}g · F
                        {{ item.fat }}g · {{ item.weight ?? 100 }}g
                    </span>
                </div>
            </div>
        </CardContent>
    </Card>
</template>
