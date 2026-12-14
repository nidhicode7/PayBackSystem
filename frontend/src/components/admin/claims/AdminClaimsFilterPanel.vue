<script setup lang="ts">
import Button from "@/components/ui/button/Button.vue"
import Input from "@/components/ui/input/Input.vue"
import { Label } from "reka-ui"

import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover"
import { RangeCalendar } from "@/components/ui/range-calendar"

import { CalendarIcon, RotateCcw, SlidersHorizontal } from "lucide-vue-next"
import { ref, computed, watch } from "vue"
import { format } from "date-fns"
import { toDate } from "reka-ui/date"
import { CalendarDate } from "@internationalized/date"
import type { DateValue, RangeCalendarRootProps } from "reka-ui"

export interface AdminFilters {
  status: string
  expenseType: string
  minAmount: string
  maxAmount: string
  startDate: string
  endDate: string
}

const props = defineProps<{
  filters: AdminFilters
}>()

const emit = defineEmits<{
  (e: 'apply', filters: AdminFilters): void
  (e: 'reset'): void
}>()

const local = ref<AdminFilters>({ ...props.filters })
const dateOpen = ref(false)
const errors = ref<{ amount?: string; dateRange?: string }>({})

// Convert ISO date strings (yyyy-MM-dd) to CalendarDate for the range calendar
const calendarRange = computed<RangeCalendarRootProps["modelValue"]>({
  get: () => {
    const start = local.value.startDate ? parseISOToCalendarDate(local.value.startDate) : undefined
    const end = local.value.endDate ? parseISOToCalendarDate(local.value.endDate) : undefined
    return { start: start ?? null, end: end ?? null } as RangeCalendarRootProps["modelValue"]
  },
  set: (value) => {
    if (value && typeof value === 'object') {
      const range = value as { start?: DateValue | null; end?: DateValue | null }
      local.value.startDate = range.start ? formatDateValue(range.start) : ''
      local.value.endDate = range.end ? formatDateValue(range.end) : ''
    } else {
      local.value.startDate = ''
      local.value.endDate = ''
    }
  },
})

function parseISOToCalendarDate(iso: string): CalendarDate | undefined {
  if (!iso) return undefined
  const parts = iso.split('-')
  if (parts.length !== 3) return undefined
  return new CalendarDate(Number(parts[0]), Number(parts[1]), Number(parts[2]))
}

function formatDateValue(val: DateValue): string {
  const d = new Date(toDate(val))
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

watch(() => props.filters, (value) => {
  local.value = { ...value }
}, { deep: true })

watch(() => local.value.endDate, (end) => {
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
    errors.value.amount = "Minimum should be less than or equal to maximum."
  }

  if (local.value.startDate && !local.value.endDate) {
    errors.value.dateRange = "Please select an end date."
  }

  if (Object.keys(errors.value).length > 0) return

  emit('apply', { ...local.value })
}

function reset() {
  local.value = {
    status: 'all',
    expenseType: 'all',
    minAmount: '',
    maxAmount: '',
    startDate: '',
    endDate: '',
  }
  dateOpen.value = false
  errors.value = {}
  emit('reset')
}

const dateLabel = computed(() => {
  if (!local.value.startDate) return "Pick date range"

  const start = new Date(local.value.startDate + 'T00:00:00')
  if (!local.value.endDate) return format(start, "MMM d, yyyy")
  const end = new Date(local.value.endDate + 'T00:00:00')
  return `${format(start, "MMM d, yyyy")} – ${format(end, "MMM d, yyyy")}`
})

const hasActiveFilters = computed(() => {
  const f = local.value
  return (
    f.expenseType !== 'all' ||
    f.minAmount !== '' ||
    f.maxAmount !== '' ||
    f.startDate !== '' ||
    f.endDate !== ''
  )
})
</script>

<template>
  <div class="bg-card border border-border rounded-xl p-5 space-y-4 animate-fade-in">
    <div class="flex items-center gap-2">
      <SlidersHorizontal class="h-4 w-4 text-muted-foreground" />
      <h3 class="font-semibold text-sm">Advanced Filters</h3>
      <span
        v-if="hasActiveFilters"
        class="ml-auto text-xs bg-primary/10 text-primary px-2 py-0.5 rounded-full font-medium"
      >
        Active
      </span>
    </div>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
      <!-- Expense Type -->
      <div class="space-y-1.5">
        <Label class="text-xs font-medium text-muted-foreground">Category</Label>
        <select
          v-model="local.expenseType"
          class="h-9 w-full border border-border/50 rounded-lg px-3 bg-secondary/30 text-sm text-foreground focus:ring-2 focus:ring-primary/20 focus:border-primary transition-colors"
        >
          <option value="all">All Categories</option>
          <option value="TRAVEL">Travel</option>
          <option value="MEALS">Meals</option>
          <option value="SUPPLIES">Supplies</option>
        </select>
      </div>

      <!-- Date Range -->
      <div class="space-y-1.5">
        <Label class="text-xs font-medium text-muted-foreground">Expense Date Range</Label>
        <Popover v-model:open="dateOpen">
          <PopoverTrigger as-child>
            <Button
              type="button"
              variant="outline"
              class="w-full justify-start h-9 border-border/50 bg-secondary/30 text-sm font-normal"
            >
              <CalendarIcon class="mr-2 h-3.5 w-3.5 text-muted-foreground" />
              <span class="truncate" :class="{ 'text-muted-foreground': !local.startDate }">
                {{ dateLabel }}
              </span>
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

      <!-- Amount Range -->
      <div class="space-y-1.5 sm:col-span-2 xl:col-span-2">
        <Label class="text-xs font-medium text-muted-foreground">Amount Range</Label>
        <div class="flex gap-2">
          <Input
            v-model="local.minAmount"
            type="number"
            placeholder="Min"
            class="h-9 bg-secondary/30 border-border/50"
          />
          <span class="flex items-center text-muted-foreground text-xs">to</span>
          <Input
            v-model="local.maxAmount"
            type="number"
            placeholder="Max"
            class="h-9 bg-secondary/30 border-border/50"
          />
        </div>
        <p v-if="errors.amount" class="text-xs text-destructive">{{ errors.amount }}</p>
      </div>
    </div>

    <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-end pt-1">
      <Button
        type="button"
        variant="ghost"
        size="sm"
        class="text-muted-foreground hover:text-foreground"
        @click="reset"
      >
        <RotateCcw class="mr-1.5 h-3.5 w-3.5" />
        Reset
      </Button>
      <Button type="button" size="sm" @click="apply">
        Apply Filters
      </Button>
    </div>
  </div>
</template>
