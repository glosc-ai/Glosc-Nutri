<script setup lang="ts">
interface Props {
    label: string;
    value: string | number;
    unit?: string;
    tone?: "neutral" | "brand" | "accent";
}

const props = withDefaults(defineProps<Props>(), {
    unit: "",
    tone: "neutral",
});

const toneClasses = computed(() => {
    if (props.tone === "brand") {
        return "border-emerald-200/80 bg-emerald-50 text-emerald-950 dark:border-emerald-400/20 dark:bg-emerald-500/10 dark:text-emerald-100";
    }
    if (props.tone === "accent") {
        return "border-orange-200/80 bg-orange-50 text-orange-950 dark:border-orange-400/20 dark:bg-orange-500/10 dark:text-orange-100";
    }
    return "border-border bg-card text-foreground";
});
</script>

<template>
    <Card class="rounded-2xl py-0 shadow-sm" :class="toneClasses">
        <CardContent class="px-4 py-4">
            <p class="text-xs uppercase tracking-[0.3em] text-muted-foreground">
                {{ label }}
            </p>
            <div class="mt-3 flex items-baseline gap-2">
                <span class="text-2xl font-semibold">
                    {{ value }}
                </span>
                <span v-if="unit" class="text-xs text-muted-foreground">
                    {{ unit }}
                </span>
            </div>
        </CardContent>
    </Card>
</template>
