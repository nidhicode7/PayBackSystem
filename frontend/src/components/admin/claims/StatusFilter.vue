<script setup lang="ts">
import { cn } from '@/lib/utils'
import type { ClaimStatus } from '@/data/types'

const props = defineProps<{
  modelValue: ClaimStatus | 'all'
  counts: Record<string, number>
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: ClaimStatus | 'all'): void
}>()

const filters: { label: string; value: ClaimStatus | 'all' }[] = [
  { label: 'All', value: 'all' },
  { label: 'Pending', value: 'pending' },
  { label: 'Approved', value: 'approved' },
  { label: 'Rejected', value: 'rejected' },
  { label: 'Reopen Requested', value: 'request_for_reopening' },
]

const select = (value: ClaimStatus | 'all') => {
  emit('update:modelValue', value)
}
</script>

<template>
  <div class="flex items-center gap-1 rounded-full bg-secondary p-1 overflow-x-auto">
    <button
      v-for="filter in filters"
      :key="filter.value"
      type="button"
      @click="select(filter.value)"
      :class="
        cn(
          'relative flex items-center gap-1.5 whitespace-nowrap rounded-full px-4 py-2 text-sm font-medium transition-all duration-300',
          props.modelValue === filter.value
            ? 'bg-card text-foreground shadow-sm'
            : 'text-muted-foreground hover:text-foreground',
        )
      "
    >
      {{ filter.label }}
      <span
        :class="
          cn(
            'ml-0.5 rounded-full px-1.5 py-0.5 text-xs tabular-nums',
            props.modelValue === filter.value
              ? 'bg-primary/10 text-primary'
              : 'bg-muted text-muted-foreground',
          )
        "
      >
        {{ filter.value === 'all' ? props.counts.total : props.counts[filter.value] ?? 0 }}
      </span>
    </button>
  </div>
</template>
