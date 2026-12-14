<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import {
  ArrowLeft,
  CheckCircle2,
  XCircle,
  ZoomIn,
  ZoomOut,
  ChevronLeft,
  ChevronRight,
  MessageCircle,
} from 'lucide-vue-next'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { categoryLabels, type Claim } from '@/data/types'
import { formatDate, formatMoney } from '@/lib/formatters'
import apiService from '@/services/api'

const router = useRouter()
const store = useStore()
const currentIdx = ref(0)
const note = ref('')
const zoomed = ref(false)
const transitioning = ref(false)
const reviewed = ref(0)
const isUpdating = ref(false)
const actionError = ref<string | null>(null)
const receiptBlobUrl = ref<string | null>(null)
const receiptContentType = ref<string | null>(null)
const receiptLoading = ref(false)
const isPdfReceipt = computed(() => receiptContentType.value?.includes('pdf') ?? false)
const isImageReceipt = computed(() => receiptContentType.value?.startsWith('image/') ?? false)

const pendingClaims = computed<Claim[]>(() => (store.getters['claims/pendingClaims'] as Claim[]) ?? [])
const totalPending = computed(() => pendingClaims.value.length + reviewed.value)
const claim = computed<Claim | undefined>(() => pendingClaims.value[currentIdx.value])

const handleAction = async (status: 'approved' | 'rejected') => {
  if (!claim.value || isUpdating.value) return
  isUpdating.value = true
  actionError.value = null
  try {
    await store.dispatch('claims/updateClaimStatus', {
      claimId: claim.value.id,
      status,
      note: note.value,
    })
    transitioning.value = true
    setTimeout(() => {
      note.value = ''
      zoomed.value = false
      reviewed.value += 1
      if (currentIdx.value >= pendingClaims.value.length - 1) {
        currentIdx.value = Math.max(0, pendingClaims.value.length - 2)
      }
      transitioning.value = false
    }, 400)
  } catch (error) {
    actionError.value = error instanceof Error ? error.message : 'Failed to update claim. Please try again.'
  } finally {
    isUpdating.value = false
  }
}

const onKey = (e: KeyboardEvent) => {
  if (e.target instanceof HTMLTextAreaElement) return
  if (e.key === 'ArrowRight' && currentIdx.value < pendingClaims.value.length - 1) {
    currentIdx.value += 1
    note.value = ''
  } else if (e.key === 'ArrowLeft' && currentIdx.value > 0) {
    currentIdx.value -= 1
    note.value = ''
  } else if (e.key === 'Escape') {
    router.push('/admin-dashboard/claims')
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKey)
  store.dispatch('claims/fetchAllPendingClaims')
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  if (receiptBlobUrl.value) {
    URL.revokeObjectURL(receiptBlobUrl.value)
  }
})

const fetchReceipt = async (url: string | undefined) => {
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
    console.warn('Failed to load receipt file:', err)
    receiptBlobUrl.value = null
    receiptContentType.value = null
  } finally {
    receiptLoading.value = false
  }
}

watch(
  () => claim.value?.receiptUrl,
  (url) => fetchReceipt(url),
  { immediate: true },
)

watch(
  () => claim.value?.id,
  () => {
    actionError.value = null
  },
)

const progress = computed(() => (totalPending.value > 0 ? (reviewed.value / totalPending.value) * 100 : 0))

const openConversation = () => {
  if (!claim.value) return
  router.push({
    name: 'AdminClaimConversation',
    params: { claimId: claim.value.id },
  })
}

const goPrev = () => {
  if (currentIdx.value > 0) {
    currentIdx.value -= 1
    note.value = ''
  }
}

const goNext = () => {
  if (currentIdx.value < pendingClaims.value.length - 1) {
    currentIdx.value += 1
    note.value = ''
  }
}
</script>

<template>
  <div v-if="pendingClaims.length === 0" class="min-h-screen bg-background flex flex-col items-center justify-center gap-6 p-6">
    <div class="h-20 w-20 rounded-full bg-success/10 flex items-center justify-center animate-scale-in">
      <CheckCircle2 class="h-10 w-10 text-success" />
    </div>
    <div class="text-center space-y-2 animate-fade-in" style="animation-delay: 0.15s">
      <h1 class="text-2xl font-bold">All caught up! 🎉</h1>
      <p class="text-muted-foreground">
        You've reviewed all {{ reviewed > 0 ? reviewed : '' }} pending/reopen-requested claims.
      </p>
    </div>
    <Button
      variant="outline"
      class="rounded-full gap-2 animate-fade-in"
      style="animation-delay: 0.3s"
      @click="router.push('/admin-dashboard/claims')"
    >
      <ArrowLeft class="h-4 w-4" />
      Back to Claims
    </Button>
  </div>

  <div v-else class="min-h-screen bg-background flex flex-col">
    <div class="sticky top-0 z-40 border-b bg-card/95 backdrop-blur-sm px-4 py-3 sm:px-6">
      <div class="mx-auto flex max-w-6xl items-center justify-between gap-4">
        <Button variant="ghost" class="gap-2 rounded-full" @click="router.push('/admin-dashboard/claims')">
          <ArrowLeft class="h-4 w-4" />
          <span class="hidden sm:inline">Exit Focus Mode</span>
        </Button>

        <div class="flex-1 max-w-md space-y-1">
          <div class="flex items-center justify-between text-xs text-muted-foreground">
            <span>{{ reviewed }} of {{ totalPending }} reviewed</span>
            <span>{{ Math.round(progress) }}%</span>
          </div>
          <div class="h-1.5 w-full rounded-full bg-secondary">
            <div class="h-full rounded-full bg-primary transition-all" :style="{ width: `${progress}%` }" />
          </div>
        </div>

        <div class="flex items-center gap-2">
          <Button
            variant="outline"
            size="icon-sm"
            class="rounded-full h-8 w-8"
            :disabled="currentIdx === 0"
            @click="goPrev"
          >
            <ChevronLeft class="h-4 w-4" />
          </Button>
          <span class="text-sm tabular-nums text-muted-foreground min-w-[4ch] text-center">
            {{ currentIdx + 1 }}/{{ pendingClaims.length }}
          </span>
          <Button
            variant="outline"
            size="icon-sm"
            class="rounded-full h-8 w-8"
            :disabled="currentIdx >= pendingClaims.length - 1"
            @click="goNext"
          >
            <ChevronRight class="h-4 w-4" />
          </Button>
        </div>
      </div>
    </div>

    <div
      :class="
        cn(
          'flex-1 mx-auto w-full max-w-6xl px-4 py-8 sm:px-6 transition-all duration-[400ms]',
          transitioning ? 'opacity-0 scale-[0.97]' : 'opacity-100 scale-100',
        )
      "
    >
      <div class="grid gap-8 lg:grid-cols-2 h-full">
        <div class="flex flex-col">
          <div class="relative flex-1 overflow-hidden rounded-2xl bg-secondary/40 border">
            <div v-if="receiptLoading" class="flex h-full min-h-[300px] items-center justify-center bg-muted/50">
              <div class="animate-spin h-6 w-6 border-2 border-primary border-t-transparent rounded-full" />
            </div>
            <div v-else-if="!receiptBlobUrl" class="flex h-full min-h-[300px] items-center justify-center bg-muted/50 text-muted-foreground text-sm">
              No receipt available
            </div>
            <div v-else-if="receiptBlobUrl && isPdfReceipt" class="h-full min-h-[300px]">
              <iframe
                :src="receiptBlobUrl"
                title="Receipt PDF"
                class="h-full w-full"
              />
            </div>
            <div
              v-else-if="receiptBlobUrl && isImageReceipt"
              class="flex h-full min-h-[300px] items-center justify-center bg-muted/40 p-4"
            >
              <img
                :src="receiptBlobUrl"
                alt="Receipt"
                :class="
                  cn(
                    'max-w-full object-contain rounded transition-all duration-500',
                    zoomed ? 'max-h-[80vh] cursor-zoom-out' : 'max-h-[60vh] cursor-zoom-in',
                  )
                "
                @click="zoomed = !zoomed"
              />
            </div>
            <div v-else class="flex h-full min-h-[300px] items-center justify-center bg-muted/50 text-muted-foreground text-sm">
              Receipt file available.
              <a :href="receiptBlobUrl" target="_blank" rel="noreferrer" class="ml-2 underline">Download</a>
            </div>
            <button
              v-if="receiptBlobUrl && isImageReceipt && !receiptLoading"
              type="button"
              @click="zoomed = !zoomed"
              class="absolute top-3 right-3 rounded-full bg-card/80 backdrop-blur-sm p-2.5 shadow-sm hover:bg-card transition-colors"
            >
              <component :is="zoomed ? ZoomOut : ZoomIn" class="h-4 w-4" />
            </button>
          </div>
        </div>

        <div class="flex flex-col gap-6">
          <div class="space-y-4 animate-fade-in">
            <div>
              <h2 class="text-2xl font-bold mt-1">{{ claim?.title || (claim ? categoryLabels[claim.category] : '') }}</h2>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="space-y-1">
                <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Employee</p>
                <div class="flex items-center gap-2">
                  <img :src="claim?.employeeAvatar" alt="" class="h-7 w-7 rounded-full" />
                  <div>
                    <p class="text-sm font-medium">{{ claim?.employeeName }}</p>
                    <p class="text-[11px] text-muted-foreground">{{ claim?.employeeEmail }}</p>
                  </div>
                </div>
              </div>
              <div class="space-y-1">
                <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Amount</p>
                <p class="text-3xl font-bold tabular-nums">{{ claim ? formatMoney(claim.amount) : '' }}</p>
              </div>
              <div class="space-y-1">
                <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Category</p>
                <span class="text-xs rounded-full bg-secondary px-3 py-1">{{ claim ? categoryLabels[claim.category] : '' }}</span>
              </div>
              <div class="space-y-1">
                <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Submitted</p>
                <p class="text-sm">{{ claim ? formatDate(claim.submittedAt) : '' }}</p>
              </div>
            </div>

            <div class="space-y-1">
              <p class="text-xs font-medium text-muted-foreground uppercase tracking-wider">Description</p>
              <p class="text-sm text-muted-foreground leading-relaxed">{{ claim?.description }}</p>
            </div>
          </div>

          <div class="flex-1" />

          <div class="space-y-3">
            <div v-if="claim?.blocked" class="rounded-xl bg-destructive/10 border border-destructive/30 p-4 space-y-1">
              <p class="text-sm font-semibold text-destructive">🚫 This claim is blocked</p>
              <p class="text-xs text-destructive/80">This claim was rejected after a reopen request and can no longer have its status changed.</p>
            </div>
            <template v-else>
            <div class="flex items-center justify-end">
              <Button
                variant="outline"
                class="gap-2 rounded-xl"
                :disabled="!claim"
                @click="openConversation"
              >
                <MessageCircle class="h-4 w-4" />
                Open Conversation
              </Button>
            </div>
            <textarea
              v-model="note"
              placeholder="Add a note (optional)..."
              class="resize-none rounded-xl border border-border/50 bg-secondary/30 min-h-[80px] px-3 py-2 text-sm"
              :disabled="isUpdating"
            />
            <div class="flex gap-3">
              <Button
                class="flex-1 gap-2 rounded-xl bg-success hover:bg-success/90 text-success-foreground h-14 text-base font-semibold shadow-sm transition-all active:scale-[0.97]"
                :disabled="isUpdating"
                @click="handleAction('approved')"
              >
                <CheckCircle2 class="h-5 w-5" />
                Approve
              </Button>
              <Button
                variant="destructive"
                class="flex-1 gap-2 rounded-xl h-14 text-base font-semibold shadow-sm transition-all active:scale-[0.97]"
                :disabled="isUpdating"
                @click="handleAction('rejected')"
              >
                <XCircle class="h-5 w-5" />
                Reject
              </Button>
            </div>
            <p v-if="actionError" class="text-xs text-destructive text-center">
              {{ actionError }}
            </p>
            <p class="text-center text-[10px] text-muted-foreground/60">← → to navigate · Esc to exit</p>
            </template>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
