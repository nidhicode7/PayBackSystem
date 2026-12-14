<script setup lang="ts">
import Button from "@/components/ui/button/Button.vue"
import Input from "@/components/ui/input/Input.vue"
import { Label } from "reka-ui"

import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover"
import { RangeCalendar } from "@/components/ui/range-calendar"

import { CalendarIcon, X, RotateCcw } from "lucide-vue-next"
import { ref, computed, watch } from "vue"
import { format } from "date-fns"
import { toDate } from "reka-ui/date"
import type { DateValue, RangeCalendarRootProps } from "reka-ui"
import type { Filters } from "@/data/types"

const props = defineProps<{ filters: Filters }>()
const emit = defineEmits(["update:filters", "close"])

const local = ref({ ...props.filters })
const dateOpen = ref(false)
const errors = ref<{ amount?: string; dateRange?: string }>({})

const calendarRange = computed<RangeCalendarRootProps["modelValue"]>({
  get: () => local.value.dateRange as RangeCalendarRootProps["modelValue"],
  set: (value) => {
    local.value.dateRange = (value ?? null) as Filters["dateRange"]
  },
})

watch(() => props.filters, (value) => {
  local.value = { ...value }
}, { deep: true })

watch(() => local.value.dateRange?.end, (end) => {
  if (end) dateOpen.value = false
})

function apply() {
  errors.value = {}

  const min = local.value.minAmount ? Number(local.value.minAmount) : undefined
  const max = local.value.maxAmount ? Number(local.value.maxAmount) : undefined

  if ((local.value.minAmount && Number.isNaN(min)) || (local.value.maxAmount && Number.isNaN(max))) {
    errors.value.amount = "Enter a valid amount."
  } else if (min !== undefined && min < 0) {
    errors.value.amount = "Minimum amount cannot be negative."
  } else if (max !== undefined && max < 0) {
    errors.value.amount = "Maximum amount cannot be negative."
  } else if (min !== undefined && max !== undefined && min > max) {
    errors.value.amount = "Minimum amount should be less than or equal to maximum."
  }

  if (local.value.dateRange?.start && !local.value.dateRange?.end) {
    errors.value.dateRange = "Please select an end date."
  }

  if (Object.keys(errors.value).length > 0) return

  emit("update:filters", local.value)
}

function reset() {
  local.value = {
    status: "all",
    expenseType: "all",
    dateRange: { start: null, end: null },
    minAmount: "",
    maxAmount: "",
  }
  dateOpen.value = false
  errors.value = {}
  emit("update:filters", local.value)
}

const dateLabel = computed(() => {
  if (!local.value.dateRange || !local.value.dateRange.start) return "Pick range"

  const start = new Date(toDate(local.value.dateRange.start as DateValue))
  const end = local.value.dateRange.end
    ? new Date(toDate(local.value.dateRange.end as DateValue))
    : null

  if (!end) return format(start, "MMM d, yyyy")
  return `${format(start, "MMM d, yyyy")} - ${format(end, "MMM d, yyyy")}`
})
</script>

<template>
  <div class="bg-card border border-border rounded-xl p-4 space-y-4">

    <div class="flex items-center justify-between">
      <h3 class="font-semibold">Filters</h3>
      <Button type="button" variant="ghost" size="sm" @click="emit('close')">
        <X class="h-4 w-4" />
      </Button>
    </div>


    <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
      <div class="space-y-2">
        <Label>Status</Label>
        <select
          v-model="local.status"
          class="h-9 w-full border rounded-md px-3 bg-background text-foreground"
        >
          <option value="all">All</option>
          <option value="APPROVED">Approved</option>
          <option value="PENDING">Pending</option>
          <option value="REJECTED">Rejected</option>
        </select>
      </div>

      <div class="space-y-2">
        <Label>Expense Type</Label>
        <select
          v-model="local.expenseType"
          class="h-9 w-full border rounded-md px-3 bg-background text-foreground"
        >
          <option value="all">All</option>
          <option value="TRAVEL">Travel</option>
          <option value="MEALS">Meals</option>
          <option value="SUPPLIES">Supplies</option>
        </select>
      </div>

      <div class="space-y-2">
        <Label>Expense Date Range</Label>
        <Popover v-model:open="dateOpen">
          <PopoverTrigger as-child>
            <Button type="button" variant="outline" class="w-full justify-start">
              <CalendarIcon class="mr-2 h-4 w-4" />
              <span class="truncate">{{ dateLabel }}</span>
            </Button>
          </PopoverTrigger>
          <PopoverContent class="p-0 w-auto max-w-[90vw]" align="start" side="bottom">
            <RangeCalendar
              v-model="calendarRange"
              :number-of-months="2"
              class="rounded-md border bg-popover p-2"
            />
          </PopoverContent>
        </Popover>
        <p v-if="errors.dateRange" class="text-xs text-destructive">
          {{ errors.dateRange }}
        </p>
      </div>

      <div class="space-y-2">
        <Label>Amount Range</Label>
        <div class="flex gap-2">
          <Input v-model="local.minAmount" type="number" placeholder="Min" />
          <Input v-model="local.maxAmount" type="number" placeholder="Max" />
        </div>
      </div>

      <div v-if="errors.amount" class="md:col-span-2 xl:col-span-4">
        <p class="text-xs text-destructive">{{ errors.amount }}</p>
      </div>
    </div>

    <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-end">
      <Button type="button" variant="outline" class="w-full sm:w-auto" @click="reset">
        <RotateCcw class="mr-2 h-4 w-4" />
        Reset
      </Button>
      <Button type="button" class="w-full sm:w-auto" @click="apply">
        Apply Filters
      </Button>
    </div>

  </div>
</template>
