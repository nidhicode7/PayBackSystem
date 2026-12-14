<script setup lang="ts">
import { computed } from 'vue'
import { MessageSquare, ChevronRight } from 'lucide-vue-next'
import { cn } from '@/lib/utils'
import { formatDate } from '@/lib/formatters'
import { categoryLabels, type Claim } from '@/data/types'

const props = defineProps<{
  claim: Claim
  isSelected?: boolean
  showBulkSelection?: boolean
  isBulkSelectable?: boolean
  isBulkSelected?: boolean
}>()

const emit = defineEmits<{
  (e: 'select'): void
  (e: 'conversation'): void
  (e: 'toggle-bulk-select'): void
}>()

const statusConfig = {
  pending: {
    label: 'Pending',
    className: 'bg-warning/10 text-warning border-warning/30 status-glow-pending',
  },
  approved: {
    label: 'Approved',
    className: 'bg-success/10 text-success border-success/30 status-glow-approved',
  },
  rejected: {
    label: 'Rejected',
    className: 'bg-destructive/10 text-destructive border-destructive/30 status-glow-rejected',
  },
  request_for_reopening: {
    label: 'Reopen Requested',
    className: 'bg-primary/10 text-primary border-primary/30',
  },
}

const status = computed(() => statusConfig[props.claim.status])
</script>

<template>
  <div
    role="button"
    tabindex="0"
    @click="emit('select')"
    @keydown.enter.prevent="emit('select')"
    @keydown.space.prevent="emit('select')"
    :class="
      cn(
        'group w-full text-left rounded-2xl border bg-card p-4 sm:p-5 transition-all duration-300 hover-lift',
        'flex items-center gap-4',
        props.isSelected && 'ring-2 ring-primary/40 border-primary/30 shadow-md',
      )
    "
  >
    <label
      v-if="props.showBulkSelection"
      class="flex shrink-0 items-center justify-center"
      @click.stop
    >
      <input
        type="checkbox"
        class="h-4 w-4 rounded border-border text-primary focus:ring-primary/30"
        :checked="props.isBulkSelected"
        :disabled="!props.isBulkSelectable"
        @change="emit('toggle-bulk-select')"
      />
    </label>

    <img
      :src="props.claim.employeeAvatar"
      :alt="props.claim.employeeName"
      class="h-10 w-10 shrink-0 rounded-full bg-secondary"
    />

    <div class="min-w-0 flex-1 space-y-1">
      <div class="flex items-center gap-2 flex-wrap">
        <span class="truncate font-semibold text-sm">{{ props.claim.title }}</span>
        <span
          :class="cn('shrink-0 text-[10px] px-2 py-0.5 rounded-full border', status.className)"
        >
          {{ status.label }}
        </span>
      </div>
      <div class="flex items-center gap-3 text-xs text-muted-foreground">
        <span>{{ props.claim.employeeName }}</span>
        <span class="hidden sm:inline">·</span>
        <span class="hidden sm:inline">{{ categoryLabels[props.claim.category] }}</span>
        <span class="hidden md:inline">·</span>
        <span class="hidden md:inline">{{ formatDate(props.claim.submittedAt) }}</span>
      </div>
    </div>

    <div class="shrink-0">
      <button
        type="button"
        class="inline-flex items-center gap-2 rounded-xl border px-3 py-2 text-xs font-medium hover:bg-secondary/70 transition-colors"
        @click.stop="emit('conversation')"
      >
        <MessageSquare class="h-4 w-4" />
        Open Conversation
      </button>
    </div>

    <ChevronRight class="h-4 w-4 shrink-0 text-muted-foreground/50 transition-transform group-hover:translate-x-0.5" />

  </div>
</template>
