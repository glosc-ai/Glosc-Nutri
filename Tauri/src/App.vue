<script setup lang="ts">
// 移动端壳应用入口：后续会迁移 /app 的 AppShell、BottomNav 等。
</script>

<template>
    <div
        class="relative min-h-screen overflow-hidden bg-[radial-gradient(ellipse_at_top,var(--tw-gradient-stops))] from-emerald-50 via-white to-orange-50 dark:from-slate-950 dark:via-slate-900 dark:to-slate-950"
    >
        <div
            class="pointer-events-none absolute -top-24 right-[-10%] h-72 w-72 rounded-full bg-emerald-200/40 blur-3xl dark:bg-emerald-500/10"
        />
        <div
            class="pointer-events-none absolute bottom-[-20%] left-[-10%] h-80 w-80 rounded-full bg-orange-200/30 blur-3xl dark:bg-orange-500/10"
        />
        <AppShell>
            <RouterView />
        </AppShell>
    </div>
</template>

<style scoped>
/* 迁移阶段：样式主要由 Tailwind 提供 */
</style>
