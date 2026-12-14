<!-- /**
 *
 * Slide-in review panel for viewing and moderating a single claim.
 *
 * Features:
 * - Displays full claim details (employee, amount, category, description)
 * - Dynamically fetches and previews receipt (image / PDF / other file)
 * - Image zoom support with memory-safe blob URL handling
 * - Keyboard navigation (← → to navigate, Esc to close)
 * - Visual claim timeline with active + pulsing state
 * - Approve / Reject actions with optional review note
 * - Blocked-claim protection (prevents further status changes)
 */ -->
<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { X, CheckCircle2, XCircle, Clock, ZoomIn, ZoomOut } from 'lucide-vue-next'
import { cn } from '@/lib/utils'
import { formatDateTime, formatMoney } from '@/lib/formatters'
import { categoryLabels, type Claim, type ClaimStatus } from '@/data/types'
import { Button } from '@/components/ui/button'
import apiService from '@/services/api'

const props = defineProps<{
  claim: Claim | null
  actionError?: string | null
  isUpdating?: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'action', payload: { claimId: string; status: ClaimStatus; note: string }): void
  (e: 'navigate', direction: 'prev' | 'next'): void
}>()

const note = ref('')
const zoomed = ref(false)
const receiptBlobUrl = ref<string | null>(null)
const receiptContentType = ref<string | null>(null)
const receiptLoading = ref(false)
const isPdfReceipt = computed(() => receiptContentType.value?.includes('pdf') ?? false)
const isImageReceipt = computed(() => receiptContentType.value?.startsWith('image/') ?? false)

const fetchReceipt = async (url: string | undefined) => {
  // Revoke previous blob URL to free memory
  if (receiptBlobUrl.value) {
    URL.revokeObjectURL(receiptBlobUrl.value)
    receiptBlobUrl.value = null
  }
  receiptContentType.value = null
  if (!url) return

  receiptLoading.value = true
  try {
    const receipt = await apiService.getReceiptBlobUrl(url)
    receiptBlobUrl.value = receipt.url
    receiptContentType.value = receipt.contentType
  } catch (err) {
    console.warn('Failed to load receipt image:', err)
    receiptBlobUrl.value = null
    receiptContentType.value = null
  } finally {
    receiptLoading.value = false
  }
}

watch(
  () => props.claim?.id,
  () => {
    note.value = ''
    zoomed.value = false
  },
)

// Fetch receipt whenever the URL changes (includes claim switches)
watch(
  () => props.claim?.receiptUrl,
  (url) => fetchReceipt(url),
  { immediate: true },
)

onBeforeUnmount(() => {
  if (receiptBlobUrl.value) {
    URL.revokeObjectURL(receiptBlobUrl.value)
  }
  receiptContentType.value = null
})

const handleAction = (status: ClaimStatus) => {
  if (!props.claim || props.isUpdating) return
  emit('action', { claimId: props.claim.id, status, note: note.value })
}

const onKey = (e: KeyboardEvent) => {
  if (!props.claim) return
  if (e.target instanceof HTMLTextAreaElement) return
  if (e.key === 'ArrowDown' || e.key === 'ArrowRight') {
    e.preventDefault()
    emit('navigate', 'next')
  } else if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') {
    e.preventDefault()
    emit('navigate', 'prev')
  } else if (e.key === 'Escape') {
    emit('close')
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKey)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
})

const statusConfig = {
  pending: { label: 'Pending Review', icon: Clock, className: 'text-warning' },
  approved: { label: 'Approved', icon: CheckCircle2, className: 'text-success' },
  rejected: { label: 'Rejected', icon: XCircle, className: 'text-destructive' },
  request_for_reopening: { label: 'Reopen Requested', icon: Clock, className: 'text-primary' },
}

const timelineSteps = [
  { label: 'Submitted', key: 'submitted' },
  { label: 'Under Review', key: 'review' },
  { label: 'Decision', key: 'decision' },
]

const activeTimelineStepIndex = computed(() =>
  props.claim?.status === 'pending' ? 1 : 2,
)

const pulsingTimelineStepIndex = computed(() => {
  if (!props.claim) return -1
  if (props.claim.status === 'pending') return 1
  if (props.claim.status === 'request_for_reopening') return 2
  return -1
})
</script>

<template>
  <Teleport to="body">
    <div v-if="props.claim">
      <div
        class="fixed inset-0 z-40 bg-foreground/10 backdrop-blur-sm transition-opacity"
        @click="emit('close')"
      />

      <div class="fixed inset-y-0 right-0 z-50 w-full max-w-lg animate-slide-in-right overflow-y-auto bg-card border-l shadow-2xl">
        <div class="sticky top-0 z-10 flex items-center justify-between border-b bg-card/95 backdrop-blur-sm px-6 py-4">
          <div class="flex items-center gap-2">
            <component :is="statusConfig[props.claim.status].icon" :class="cn('h-4 w-4', statusConfig[props.claim.status].className)" />
            <span class="text-sm font-semibold">{{ statusConfig[props.claim.status].label }}</span>
          </div>
          <button type="button" @click="emit('close')" class="rounded-full p-2 hover:bg-secondary transition-colors">
            <X class="h-4 w-4" />
          </button>
        </div>

        <div class="space-y-6 p-6">
          <div class="relative overflow-hidden rounded-2xl bg-secondary/40 border">
            <!-- Loading state -->
            <div v-if="receiptLoading" class="w-full min-h-[200px] flex items-center justify-center bg-muted/50">
              <div class="animate-spin h-6 w-6 border-2 border-primary border-t-transparent rounded-full" />
            </div>
            <!-- No receipt -->
            <div v-else-if="!receiptBlobUrl" class="w-full min-h-[200px] flex items-center justify-center bg-muted/50 text-muted-foreground text-sm">
              No receipt available
            </div>
            <!-- Receipt PDF -->
            <div v-else-if="receiptBlobUrl && isPdfReceipt" :class="cn('w-full', zoomed ? 'h-96' : 'h-48')">
              <iframe
                :src="receiptBlobUrl"
                title="Receipt PDF"
                class="h-full w-full rounded-b-2xl"
              />
            </div>
            <!-- Receipt image -->
            <div
              v-else-if="receiptBlobUrl && isImageReceipt"
              class="w-full flex items-center justify-center bg-muted/40 p-2"
              :class="zoomed ? 'min-h-[280px]' : 'min-h-[200px]'"
            >
              <img
                :src="receiptBlobUrl"
                alt="Receipt"
                :class="
                  cn(
                    'max-w-full object-contain rounded transition-all duration-500',
                    zoomed ? 'max-h-[500px] cursor-zoom-out' : 'max-h-[250px] cursor-zoom-in',
                  )
                "
                @click="zoomed = !zoomed"
              />
            </div>
            <!-- Other file type -->
            <div
              v-else-if="receiptBlobUrl"
              class="w-full min-h-[200px] flex items-center justify-center bg-muted/50 text-muted-foreground text-sm"
            >
              Receipt file available.
              <a
                :href="receiptBlobUrl"
                target="_blank"
                rel="noreferrer"
                class="ml-2 underline"
              >
                Download
              </a>
            </div>
            <button
              v-if="receiptBlobUrl && isImageReceipt && !receiptLoading"
              type="button"
              @click="zoomed = !zoomed"
              class="absolute top-3 right-3 rounded-full bg-card/80 backdrop-blur-sm p-2 shadow-sm hover:bg-card transition-colors"
            >
              <component :is="zoomed ? ZoomOut : ZoomIn" class="h-4 w-4" />
            </button>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="col-span-2 space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Title</p>
              <p class="text-sm font-semibold text-foreground">{{ props.claim.title }}</p>
            </div>
            <div class="space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Employee</p>
              <div class="flex items-center gap-2">
                <img :src="props.claim.employeeAvatar" alt="" class="h-6 w-6 rounded-full" />
                <span class="text-sm font-medium">{{ props.claim.employeeName }}</span>
              </div>
            </div>
            <div class="space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Amount</p>
              <p class="text-xl font-bold tabular-nums">
                {{ formatMoney(props.claim.amount) }}
              </p>
            </div>
            <div class="space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Category</p>
              <span class="text-xs rounded-full bg-secondary px-3 py-1">{{ categoryLabels[props.claim.category] }}</span>
            </div>
            <div class="space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Submitted</p>
              <p class="text-sm">{{ formatDateTime(props.claim.submittedAt) }}</p>
            </div>
            <div class="col-span-2 space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Description</p>
              <p class="text-sm text-foreground/90 leading-relaxed whitespace-pre-wrap rounded-lg border border-border/50 bg-secondary/30 px-3 py-2">
                {{ props.claim.description }}
              </p>
            </div>
          </div>

          <div class="space-y-2">
            <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Timeline</p>
            <div class="flex items-center gap-0">
              <div
                v-for="(step, i) in timelineSteps"
                :key="step.key"
                class="flex items-center flex-1"
              >
                <div class="flex flex-col items-center gap-1 flex-1">
                  <div
                    :class="
                      cn(
                        'h-2.5 w-2.5 rounded-full transition-all',
                        i < activeTimelineStepIndex
                          ? 'bg-primary'
                          : i === activeTimelineStepIndex
                          ? i === pulsingTimelineStepIndex
                            ? 'bg-primary animate-pulse-subtle'
                            : 'bg-primary'
                          : 'bg-border',
                      )
                    "
                  />
                  <span
                    :class="
                      cn(
                        'text-[10px] font-medium',
                        i <= activeTimelineStepIndex
                          ? 'text-foreground'
                          : 'text-muted-foreground/50',
                      )
                    "
                  >
                    {{ step.label }}
                  </span>
                </div>
                <div
                  v-if="i < timelineSteps.length - 1"
                  :class="
                    cn(
                      'h-px flex-1 -mt-4 -mx-1',
                      i < activeTimelineStepIndex ? 'bg-primary' : 'bg-border',
                    )
                  "
                />
              </div>
            </div>
          </div>

          <div v-if="props.claim.reviewNote" class="rounded-xl bg-secondary/50 p-4 space-y-1">
            <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Review Note</p>
            <p class="text-sm">{{ props.claim.reviewNote }}</p>
            <p v-if="props.claim.reviewedAt" class="text-xs text-muted-foreground">
              {{ formatDateTime(props.claim.reviewedAt) }}
            </p>
          </div>

          <!-- Blocked indicator -->
          <div v-if="props.claim.blocked" class="rounded-xl bg-destructive/10 border border-destructive/30 p-4 space-y-1">
            <p class="text-sm font-semibold text-destructive">🚫 This claim is blocked</p>
            <p class="text-xs text-destructive/80">This claim was rejected after a reopen request and can no longer have its status changed.</p>
          </div>

          <div v-if="(props.claim.status === 'pending' || props.claim.status === 'request_for_reopening') && !props.claim.blocked" class="space-y-3 pt-2">
            <textarea
              v-model="note"
              placeholder="Add a note (optional)..."
              :class="
                cn(
                  'resize-none w-full rounded-xl border border-border/50 bg-secondary/30 px-3 py-2 text-sm leading-relaxed text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/20 transition-all duration-300 min-h-[80px]',
                )
              "
              :disabled="props.isUpdating"
            />
            <div class="flex gap-3">
              <Button
                class="flex-1 gap-2 rounded-xl bg-success hover:bg-success/90 text-success-foreground h-12 font-semibold shadow-sm transition-all active:scale-[0.97] cursor-pointer hover:shadow-md"
                @click="handleAction('approved')"
                :disabled="props.isUpdating"
              >
                <CheckCircle2 class="h-4 w-4" />
                Approve
              </Button>
              <Button
                variant="destructive"
                class="flex-1 gap-2 rounded-xl h-12 font-semibold shadow-sm transition-all active:scale-[0.97] cursor-pointer hover:shadow-md"
                @click="handleAction('rejected')"
                :disabled="props.isUpdating"
              >
                <XCircle class="h-4 w-4" />
                Reject
              </Button>
            </div>
            <p v-if="props.actionError" class="text-xs text-destructive text-center">
              {{ props.actionError }}
            </p>
            <p class="text-center text-[10px] text-muted-foreground/60">← → to navigate · Esc to close</p>
          </div>
        </div>
      </div>
    </div>
  </Teleport>
</template>
