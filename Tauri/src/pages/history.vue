<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import { MoreHorizontal } from "lucide-vue-next";
import { format } from "date-fns";
import { useI18n } from "vue-i18n";
import { useSessionStore } from "@/stores/useSessionStore";

import {
    Table,
    TableBody,
    TableCell,
    TableHead,
    TableHeader,
    TableRow,
} from "@/components/ui/table";
import {
    DropdownMenu,
    DropdownMenuContent,
    DropdownMenuItem,
    DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
    DialogFooter,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

const { t, locale } = useI18n();
const session = useSessionStore();

const logs = ref<any[]>([]);
const refresh = async () => {
    logs.value = await session.authFetch<any[]>("/api/logs/history", {
        headers: { "Accept-Language": locale.value },
    });
};

const editingLog = ref<any>(null);
const isDialogOpen = ref(false);

const multiplierFromWeight = (weight?: number) => {
    const hasWeight = typeof weight === "number" && Number.isFinite(weight);
    return hasWeight ? Math.max(0, weight) / 100 : 1;
};

const toTotalFromMaybePer100g = (value: number, item: any) => {
    if (item?.basis === "total") return Number(value) || 0;
    return (Number(value) || 0) * multiplierFromWeight(item?.weight);
};

const mealOptions = computed(() => [
    { value: "breakfast", label: t("meals.breakfast") },
    { value: "lunch", label: t("meals.lunch") },
    { value: "dinner", label: t("meals.dinner") },
    { value: "snack", label: t("meals.snack") },
]);

function onEdit(log: any) {
    // Deep copy to avoid mutating the list directly while editing
    const copied = JSON.parse(JSON.stringify(log));
    copied.items = Array.isArray(copied.items)
        ? copied.items.map((item: any) => ({
              ...item,
              calories: toTotalFromMaybePer100g(item?.calories, item),
              protein: toTotalFromMaybePer100g(item?.protein, item),
              fat: toTotalFromMaybePer100g(item?.fat, item),
              carbs: toTotalFromMaybePer100g(item?.carbs, item),
              basis: "total",
          }))
        : [];
    editingLog.value = copied;
    isDialogOpen.value = true;
}

async function onSave() {
    if (!editingLog.value) return;

    try {
        await session.authFetch(`/api/logs/${editingLog.value._id}`, {
            method: "PUT",
            body: {
                type: editingLog.value.type,
                loggedAt: editingLog.value.loggedAt,
                items: (editingLog.value.items || []).map((item: any) => ({
                    name: String(item?.name || ""),
                    servingSize: item?.servingSize
                        ? String(item.servingSize)
                        : undefined,
                    weight:
                        typeof item?.weight === "number" &&
                        Number.isFinite(item.weight)
                            ? item.weight
                            : undefined,
                    basis: "total",
                    calories: Number(item?.calories) || 0,
                    protein: Number(item?.protein) || 0,
                    fat: Number(item?.fat) || 0,
                    carbs: Number(item?.carbs) || 0,
                })),
            },
        });
        // Close dialog and refresh data
        isDialogOpen.value = false;
        await refresh();
    } catch (e) {
        console.error("Failed to save", e);
    }
}

async function onDelete(id: string) {
    if (!confirm(t("history.deleteConfirm"))) return;

    try {
        await session.authFetch(`/api/logs/${id}`, { method: "DELETE" });
        await refresh();
    } catch (e) {
        console.error("Failed to delete", e);
    }
}

function formatLogDate(dateStr: string) {
    return format(new Date(dateStr), "yyyy-MM-dd HH:mm");
}

watch(
    () => session.isAuthenticated,
    (ready) => {
        if (ready) {
            void refresh();
        } else {
            logs.value = [];
        }
    },
    { immediate: true },
);

onMounted(() => {
    if (session.isAuthenticated) void refresh();
});
</script>

<template>
    <div class="container py-10 mx-auto">
        <div class="flex items-center justify-between mb-6">
            <h1 class="text-3xl font-bold tracking-tight">
                {{ t("history.title") }}
            </h1>
        </div>

        <div class="rounded-md border bg-card">
            <Table>
                <TableHeader>
                    <TableRow>
                        <TableHead>{{ t("history.date") }}</TableHead>
                        <TableHead>{{ t("record.mealType") }}</TableHead>
                        <TableHead>{{ t("history.items") }}</TableHead>
                        <TableHead>{{ t("dashboard.calories") }}</TableHead>
                        <TableHead class="w-17.5"></TableHead>
                    </TableRow>
                </TableHeader>
                <TableBody>
                    <TableRow v-for="log in logs" :key="log._id">
                        <TableCell class="font-medium">
                            {{ formatLogDate(log.loggedAt) }}
                        </TableCell>
                        <TableCell class="capitalize">
                            {{ t("meals." + log.type) }}
                        </TableCell>
                        <TableCell>
                            <div class="flex flex-wrap gap-1">
                                <span
                                    v-for="(item, i) in log.items"
                                    :key="i"
                                    class="inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold transition-colors focus:outline-none focus:ring-2 focus:ring-ring focus:ring-offset-2 border-transparent bg-secondary text-secondary-foreground hover:bg-secondary/80"
                                >
                                    {{ item.name }}
                                </span>
                            </div>
                        </TableCell>
                        <TableCell>
                            {{ Math.round(log.totalNutrition?.calories || 0) }}
                        </TableCell>
                        <TableCell>
                            <DropdownMenu>
                                <DropdownMenuTrigger as-child>
                                    <Button variant="ghost" class="h-8 w-8 p-0">
                                        <span class="sr-only">Open menu</span>
                                        <MoreHorizontal class="h-4 w-4" />
                                    </Button>
                                </DropdownMenuTrigger>
                                <DropdownMenuContent align="end">
                                    <DropdownMenuItem @click="onEdit(log)">
                                        {{ t("common.edit") }}
                                    </DropdownMenuItem>
                                    <DropdownMenuItem
                                        @click="onDelete(log._id)"
                                        class="text-destructive focus:text-destructive"
                                    >
                                        {{ t("history.delete") }}
                                    </DropdownMenuItem>
                                </DropdownMenuContent>
                            </DropdownMenu>
                        </TableCell>
                    </TableRow>
                    <TableRow v-if="!logs || logs.length === 0">
                        <TableCell colspan="5" class="h-24 text-center">
                            {{ t("history.noRecords") }}
                        </TableCell>
                    </TableRow>
                </TableBody>
            </Table>
        </div>

        <Dialog :open="isDialogOpen" @update:open="isDialogOpen = $event">
            <DialogContent class="sm:max-w-125 max-h-[85vh] overflow-y-auto">
                <DialogHeader>
                    <DialogTitle>{{ t("history.editRecord") }}</DialogTitle>
                </DialogHeader>

                <div v-if="editingLog" class="grid gap-4 py-4">
                    <!-- Meal Type -->
                    <div class="grid grid-cols-4 items-center gap-4">
                        <Label for="type" class="text-right">{{
                            t("record.mealType")
                        }}</Label>
                        <div class="col-span-3">
                            <!-- Ideally a select, but input works for allowing modifications if not strict -->
                            <!-- <Input id="type" v-model="editingLog.type" /> -->
                            <NativeSelect
                                v-model="editingLog.type"
                                class="w-full"
                            >
                                <NativeSelectOption
                                    v-for="option in mealOptions"
                                    :key="option.value"
                                    :value="option.value"
                                >
                                    {{ option.label }}
                                </NativeSelectOption>
                            </NativeSelect>
                        </div>
                    </div>

                    <div class="border-t my-2"></div>
                    <h4 class="font-medium mb-2">{{ t("history.items") }}</h4>

                    <div
                        v-for="(item, index) in editingLog.items"
                        :key="index"
                        class="space-y-3 p-3 border rounded-md bg-muted/20"
                    >
                        <div class="grid grid-cols-4 items-center gap-4">
                            <Label class="text-right text-xs">Name</Label>
                            <Input v-model="item.name" class="col-span-3 h-8" />
                        </div>
                        <div class="grid grid-cols-4 items-center gap-4">
                            <Label class="text-right text-xs">{{
                                t("dashboard.calories")
                            }}</Label>
                            <Input
                                type="number"
                                v-model.number="item.calories"
                                class="col-span-3 h-8"
                            />
                        </div>
                        <div class="grid grid-cols-4 items-center gap-4">
                            <Label class="text-right text-xs"
                                >{{ t("dashboard.protein") }} (g)</Label
                            >
                            <Input
                                type="number"
                                v-model.number="item.protein"
                                class="col-span-3 h-8"
                            />
                        </div>
                        <div class="grid grid-cols-4 items-center gap-4">
                            <Label class="text-right text-xs"
                                >{{ t("dashboard.carbs") }} (g)</Label
                            >
                            <Input
                                type="number"
                                v-model.number="item.carbs"
                                class="col-span-3 h-8"
                            />
                        </div>
                        <div class="grid grid-cols-4 items-center gap-4">
                            <Label class="text-right text-xs"
                                >{{ t("dashboard.fat") }} (g)</Label
                            >
                            <Input
                                type="number"
                                v-model.number="item.fat"
                                class="col-span-3 h-8"
                            />
                        </div>
                    </div>
                </div>

                <DialogFooter>
                    <Button variant="outline" @click="isDialogOpen = false">{{
                        t("common.cancel")
                    }}</Button>
                    <Button @click="onSave">{{ t("common.save") }}</Button>
                </DialogFooter>
            </DialogContent>
        </Dialog>
    </div>
</template>
