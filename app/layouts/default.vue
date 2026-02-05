<script setup lang="ts">
import AppShell from "@/components/shared/AppShell.vue";
</script>

<template>
    <div
        class="relative min-h-screen overflow-hidden bg-[radial-gradient(ellipse_at_top,_var(--tw-gradient-stops))] from-emerald-50 via-white to-orange-50 dark:from-slate-950 dark:via-slate-900 dark:to-slate-950"
    >
        <div
            class="pointer-events-none absolute -top-24 right-[-10%] h-72 w-72 rounded-full bg-emerald-200/40 blur-3xl dark:bg-emerald-500/10"
        />
        <div
            class="pointer-events-none absolute bottom-[-20%] left-[-10%] h-80 w-80 rounded-full bg-orange-200/30 blur-3xl dark:bg-orange-500/10"
        />
        <AppShell>
            <slot />
        </AppShell>
    </div>
</template>
