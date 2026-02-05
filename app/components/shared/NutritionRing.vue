<script setup lang="ts">
interface Props {
    value: number;
}

const { t } = useI18n();
const props = defineProps<Props>();

const progress = computed(() => Math.min(100, Math.max(0, props.value)));
</script>

<template>
    <div class="relative flex h-28 w-28 items-center justify-center">
        <svg class="h-full w-full -rotate-90" viewBox="0 0 120 120">
            <circle
                cx="60"
                cy="60"
                r="50"
                class="fill-none stroke-muted/30"
                stroke-width="12"
            />
            <circle
                cx="60"
                cy="60"
                r="50"
                class="fill-none stroke-[color:var(--brand)]"
                stroke-width="12"
                stroke-linecap="round"
                :stroke-dasharray="2 * Math.PI * 50"
                :stroke-dashoffset="2 * Math.PI * 50 * (1 - progress / 100)"
            />
        </svg>
        <div class="absolute text-center">
            <p class="text-2xl font-semibold text-foreground">{{ progress }}</p>
            <p
                class="text-xs uppercase tracking-[0.25em] text-muted-foreground"
            >
                {{ t("dashboard.healthScore") }}
            </p>
        </div>
    </div>
</template>
