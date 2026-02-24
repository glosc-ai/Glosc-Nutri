<script lang="ts" setup>
import type { CalendarRootEmits, CalendarRootProps, DateValue } from "reka-ui";
import type { HTMLAttributes, Ref } from "vue";
import type { LayoutTypes } from ".";
import { getLocalTimeZone, today } from "@internationalized/date";
import { createReusableTemplate, reactiveOmit, useVModel } from "@vueuse/core";
import { CalendarRoot, useForwardPropsEmits } from "reka-ui";
import { createYear, createYearRange, toDate } from "reka-ui/date";
import { computed, toRaw, watch } from "vue";
import { useI18n } from "vue-i18n";
import { cn } from "@/lib/utils";
import {
    NativeSelect,
    NativeSelectOption,
} from "@/components/ui/native-select";
import {
    CalendarCell,
    CalendarCellTrigger,
    CalendarGrid,
    CalendarGridBody,
    CalendarGridHead,
    CalendarGridRow,
    CalendarHeadCell,
    CalendarHeader,
    CalendarHeading,
    CalendarNextButton,
    CalendarPrevButton,
} from ".";

const props = withDefaults(
    defineProps<
        CalendarRootProps & {
            class?: HTMLAttributes["class"];
            layout?: LayoutTypes;
            yearRange?: DateValue[];
        }
    >(),
    {
        modelValue: undefined,
        layout: undefined,
    },
);
const emits = defineEmits<CalendarRootEmits>();

const delegatedProps = reactiveOmit(props, "class", "layout", "placeholder");

const { locale } = useI18n({ useScope: "global" });

const calendarLocale = computed(() => {
    const sourceLocale = props.locale ?? locale.value ?? "en";
    if (sourceLocale === "zh") return "zh-CN";
    if (sourceLocale === "en") return "en-US";
    return sourceLocale;
});

const selectedDate = computed<DateValue | undefined>(() => {
    const modelValue = toRaw(props.modelValue);
    if (Array.isArray(modelValue)) return modelValue[0];
    return modelValue as DateValue | undefined;
});

const fallbackDate = () =>
    selectedDate.value ?? props.defaultPlaceholder ?? today(getLocalTimeZone());

const placeholder = useVModel(props, "placeholder", emits, {
    passive: true,
    defaultValue: toRaw(props.placeholder) ?? fallbackDate(),
}) as Ref<DateValue>;

watch(
    selectedDate,
    (date) => {
        if (date) placeholder.value = date;
    },
    { immediate: true },
);

const formatByLocale = (date: Date, options: Intl.DateTimeFormatOptions) => {
    return new Intl.DateTimeFormat(calendarLocale.value, options).format(date);
};

const formatMonth = (date: DateValue) => {
    return formatByLocale(toDate(date), { month: "short" });
};

const formatYear = (date: DateValue) => {
    return formatByLocale(toDate(date), { year: "numeric" });
};

const yearRange = computed(() => {
    const baseDate =
        selectedDate.value ??
        toRaw(props.placeholder) ??
        placeholder.value ??
        fallbackDate();

    return (
        props.yearRange ??
        createYearRange({
            start: props?.minValue ?? baseDate.cycle("year", -100),
            end: props?.maxValue ?? baseDate.cycle("year", 10),
        })
    );
});

const [DefineMonthTemplate, ReuseMonthTemplate] = createReusableTemplate<{
    date: DateValue;
}>();
const [DefineYearTemplate, ReuseYearTemplate] = createReusableTemplate<{
    date: DateValue;
}>();

const forwarded = useForwardPropsEmits(delegatedProps, emits);
</script>

<template>
    <DefineMonthTemplate v-slot="{ date }">
        <div class="**:data-[slot=native-select-icon]:right-1">
            <div class="relative">
                <div
                    class="absolute inset-0 flex h-full items-center text-sm pl-2 pointer-events-none"
                >
                    {{ formatMonth(date) }}
                </div>
                <NativeSelect
                    :model-value="date.month"
                    class="text-xs h-8 pr-6 pl-2 text-transparent relative"
                    @change="
                        (e: Event) => {
                            placeholder = placeholder.set({
                                month: Number((e?.target as any)?.value),
                            });
                        }
                    "
                >
                    <NativeSelectOption
                        v-for="month in createYear({ dateObj: date })"
                        :key="month.toString()"
                        :value="month.month"
                    >
                        {{ formatMonth(month) }}
                    </NativeSelectOption>
                </NativeSelect>
            </div>
        </div>
    </DefineMonthTemplate>

    <DefineYearTemplate v-slot="{ date }">
        <div class="**:data-[slot=native-select-icon]:right-1">
            <div class="relative">
                <div
                    class="absolute inset-0 flex h-full items-center text-sm pl-2 pointer-events-none"
                >
                    {{ formatYear(date) }}
                </div>
                <NativeSelect
                    :model-value="date.year"
                    class="text-xs h-8 pr-6 pl-2 text-transparent relative"
                    @change="
                        (e: Event) => {
                            placeholder = placeholder.set({
                                year: Number((e?.target as any)?.value),
                            });
                        }
                    "
                >
                    <NativeSelectOption
                        v-for="year in yearRange"
                        :key="year.toString()"
                        :value="year.year"
                    >
                        {{ formatYear(year) }}
                    </NativeSelectOption>
                </NativeSelect>
            </div>
        </div>
    </DefineYearTemplate>

    <CalendarRoot
        v-slot="{ grid, weekDays, date }"
        v-bind="forwarded"
        v-model:placeholder="placeholder"
        :locale="calendarLocale"
        data-slot="calendar"
        :class="cn('p-3', props.class)"
    >
        <CalendarHeader class="pt-0">
            <nav
                class="flex items-center gap-1 absolute top-0 inset-x-0 justify-between"
            >
                <CalendarPrevButton>
                    <slot name="calendar-prev-icon" />
                </CalendarPrevButton>
                <CalendarNextButton>
                    <slot name="calendar-next-icon" />
                </CalendarNextButton>
            </nav>

            <slot
                name="calendar-heading"
                :date="date"
                :month="ReuseMonthTemplate"
                :year="ReuseYearTemplate"
            >
                <template v-if="layout === 'month-and-year'">
                    <div class="flex items-center justify-center gap-1">
                        <ReuseMonthTemplate :date="date" />
                        <ReuseYearTemplate :date="date" />
                    </div>
                </template>
                <template v-else-if="layout === 'month-only'">
                    <div class="flex items-center justify-center gap-1">
                        <ReuseMonthTemplate :date="date" />
                        {{ formatYear(date) }}
                    </div>
                </template>
                <template v-else-if="layout === 'year-only'">
                    <div class="flex items-center justify-center gap-1">
                        {{ formatMonth(date) }}
                        <ReuseYearTemplate :date="date" />
                    </div>
                </template>
                <template v-else>
                    <CalendarHeading />
                </template>
            </slot>
        </CalendarHeader>

        <div
            class="flex flex-col gap-y-4 mt-4 sm:flex-row sm:gap-x-4 sm:gap-y-0"
        >
            <CalendarGrid v-for="month in grid" :key="month.value.toString()">
                <CalendarGridHead>
                    <CalendarGridRow>
                        <CalendarHeadCell v-for="day in weekDays" :key="day">
                            {{ day }}
                        </CalendarHeadCell>
                    </CalendarGridRow>
                </CalendarGridHead>
                <CalendarGridBody>
                    <CalendarGridRow
                        v-for="(weekDates, index) in month.rows"
                        :key="`weekDate-${index}`"
                        class="mt-2 w-full"
                    >
                        <CalendarCell
                            v-for="weekDate in weekDates"
                            :key="weekDate.toString()"
                            :date="weekDate"
                        >
                            <CalendarCellTrigger
                                :day="weekDate"
                                :month="month.value"
                            />
                        </CalendarCell>
                    </CalendarGridRow>
                </CalendarGridBody>
            </CalendarGrid>
        </div>
    </CalendarRoot>
</template>
