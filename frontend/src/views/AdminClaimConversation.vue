
<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import {
  ArrowLeft,
  Send,
  CheckCircle2,
  XCircle,
  Receipt,
  Clock,
  User,
  Tag,
  MessageSquare,
} from 'lucide-vue-next'
import { cn } from '@/lib/utils'
import { formatDate, formatDateTime, formatMoney } from '@/lib/formatters'
import { categoryLabels, type Claim, type ClaimMessage, type ClaimStatus } from '@/data/types'
import { Button } from '@/components/ui/button'
import apiService from '@/services/api'
import { useToast } from '@/hooks/useToast'

const route = useRoute()
const router = useRouter()
const store = useStore()
const { toast } = useToast()

const claimId = computed(() => String(route.params.claimId || ''))
const claim = computed(() => (store.state.claims.items as Claim[]).find((c) => c.id === claimId.value) ?? null)
const currentUser = computed(() => store.state.auth.user as { id: string; name: string; role: 'ADMIN' | 'EMPLOYEE' } | null)

const messages = ref<ClaimMessage[]>([])
const input = ref('')
const reviewNote = ref('')
const showActions = ref(false)
const isSending = ref(false)
const isUpdating = ref(false)
const isLoadingMessages = ref(false)

const receiptBlobUrl = ref<string | null>(null)
const receiptContentType = ref<string | null>(null)
const receiptLoading = ref(false)
const isPdfReceipt = computed(() => receiptContentType.value?.includes('pdf') ?? false)
const isImageReceipt = computed(() => receiptContentType.value?.startsWith('image/') ?? false)

const scrollContainerRef = ref<HTMLElement | null>(null)

const statusConfig: Record<ClaimStatus, { label: string; className: string }> = {
  pending: { label: 'Pending', className: 'bg-warning/10 text-warning border-warning/30' },
  approved: { label: 'Approved', className: 'bg-success/10 text-success border-success/30' },
  rejected: { label: 'Rejected', className: 'bg-destructive/10 text-destructive border-destructive/30' },
  request_for_reopening: { label: 'Reopen Requested', className: 'bg-primary/10 text-primary border-primary/30' },
}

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
  } catch (error) {
    console.warn('Failed to load receipt file:', error)
    receiptBlobUrl.value = null
    receiptContentType.value = null
  } finally {
    receiptLoading.value = false
  }
}

const fetchMessages = async (selectedClaim: Claim) => {
  isLoadingMessages.value = true
  try {
    const backendMessages = await apiService.getConversationMessages(selectedClaim.id)
    messages.value = backendMessages.map((msg) => {
      const isCurrentUser = msg.senderId === currentUser.value?.id
      return {
        id: msg.id,
        claimId: selectedClaim.id,
        sender: isCurrentUser ? (currentUser.value?.role === 'ADMIN' ? 'admin' : 'employee') : (currentUser.value?.role === 'ADMIN' ? 'employee' : 'admin'),
        senderName: msg.senderName,
        senderAvatar: msg.senderId === selectedClaim.employeeId
          ? selectedClaim.employeeAvatar
          : 'https://api.dicebear.com/7.x/initials/svg?seed=Admin&backgroundColor=c4b5fd&textColor=5b21b6',
        content: msg.message,
        timestamp: msg.createdAt,
      } as ClaimMessage
    })
  } catch (error) {
    console.warn('Failed to fetch conversation messages:', error)
    messages.value = []
  } finally {
    isLoadingMessages.value = false
  }
}

const scrollToBottom = async () => {
  await nextTick()
  if (scrollContainerRef.value) {
    scrollContainerRef.value.scrollTop = scrollContainerRef.value.scrollHeight
  }
}

watch(
  () => claim.value?.id,
  async (id) => {
    if (!id || !claim.value) {
      messages.value = []
      return
    }
    await fetchMessages(claim.value)
    reviewNote.value = ''
    showActions.value = false
    scrollToBottom()
  },
  { immediate: true },
)

watch(
  () => claim.value?.receiptUrl,
  (url) => fetchReceipt(url),
  { immediate: true },
)

watch(
  () => messages.value.length,
  () => scrollToBottom(),
)

onMounted(async () => {
  if (!(store.state.claims.items as Claim[]).length) {
    await store.dispatch('claims/fetchClaims')
  }
})

const handleSend = async () => {
  if (!claim.value || !input.value.trim() || isSending.value) return
  if (!claim.value.employeeId) {
    toast({ variant: 'destructive', title: 'Cannot send message', description: 'Employee ID not found for this claim.' })
    return
  }

  const messageText = input.value.trim()
  isSending.value = true

  try {
    const response = await apiService.sendConversationMessage({
      recipientId: claim.value.employeeId,
      claimId: claim.value.id,
      message: messageText,
    })

    messages.value.push({
      id: response.id,
      claimId: claim.value.id,
      sender: currentUser.value?.role === 'ADMIN' ? 'admin' : 'employee',
      senderName: response.senderName || currentUser.value?.name || 'Admin',
      senderAvatar:
        currentUser.value?.role === 'ADMIN'
          ? 'https://api.dicebear.com/7.x/initials/svg?seed=Admin&backgroundColor=c4b5fd&textColor=5b21b6'
          : claim.value.employeeAvatar,
      content: response.message,
      timestamp: response.createdAt || new Date().toISOString(),
    })

    input.value = ''
  } catch (error) {
    toast({
      variant: 'destructive',
      title: 'Failed to send message',
      description: error instanceof Error ? error.message : 'Please try again.',
    })
  } finally {
    isSending.value = false
  }
}

const handleKeyDown = (event: KeyboardEvent) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    handleSend()
  }
}

const handleAction = async (status: 'approved' | 'rejected') => {
  if (!claim.value || isUpdating.value) return
  isUpdating.value = true

  try {
    await store.dispatch('claims/updateClaimStatus', {
      claimId: claim.value.id,
      status,
      note: reviewNote.value,
    })

    toast({
      variant: 'success',
      title: status === 'approved' ? 'Claim approved' : 'Claim rejected',
      description: `${claim.value.id} • ${claim.value.title}`,
    })

    showActions.value = false
    reviewNote.value = ''
  } catch (error) {
    toast({
      variant: 'destructive',
      title: 'Failed to update claim',
      description: error instanceof Error ? error.message : 'Please try again.',
    })
  } finally {
    isUpdating.value = false
  }
}

const isAdminMessage = (message: ClaimMessage) => message.sender === 'admin'
</script>

<template>
  <div v-if="!claim" class="min-h-screen bg-background flex items-center justify-center">
    <div class="text-center space-y-4 animate-fade-in">
      <div class="h-16 w-16 mx-auto rounded-full bg-destructive/10 flex items-center justify-center">
        <XCircle class="h-8 w-8 text-destructive" />
      </div>
      <h2 class="text-xl font-bold">Claim not found</h2>
      <Button variant="outline" class="rounded-full gap-2" @click="router.push('/admin-dashboard/claims')">
        <ArrowLeft class="h-4 w-4" /> Back to Claims
      </Button>
    </div>
  </div>

  <div v-else class="min-h-screen bg-background flex flex-col">
    <header class="sticky top-0 z-40 border-b bg-card/95 backdrop-blur-sm">
      <div class="mx-auto flex max-w-6xl items-center justify-between px-4 py-3 sm:px-6">
        <div class="flex items-center gap-3">
          <Button
            variant="ghost"
            size="icon"
            class="rounded-full"
            @click="router.push('/admin-dashboard/claims')"
          >
            <ArrowLeft class="h-4 w-4" />
          </Button>
          <div class="flex items-center gap-2">
            <MessageSquare class="h-4 w-4 text-muted-foreground" />
            <span class="font-semibold text-sm">{{ claim.title }}</span>
            <span
              :class="cn('text-[10px] px-2 py-0.5 rounded-full border', statusConfig[claim.status].className)"
            >
              {{ statusConfig[claim.status].label }}
            </span>
          </div>
        </div>

        <Button
          :variant="showActions ? 'secondary' : 'default'"
          size="sm"
          class="rounded-full gap-2"
          @click="showActions = !showActions"
        >
          <CheckCircle2 class="h-3.5 w-3.5" />
          Review & Decide
        </Button>
      </div>
    </header>

    <div class="flex-1 mx-auto w-full max-w-6xl flex flex-col lg:flex-row">
      <aside class="lg:w-80 border-b lg:border-b-0 lg:border-r bg-secondary/20 shrink-0">
        <div class="p-5 space-y-5">
          <div class="overflow-hidden rounded-xl border bg-card shadow-sm">
            <div v-if="receiptLoading" class="min-h-[144px] w-full flex items-center justify-center bg-muted/50">
              <div class="animate-spin h-5 w-5 border-2 border-primary border-t-transparent rounded-full" />
            </div>
            <div
              v-else-if="receiptBlobUrl && isImageReceipt"
              class="w-full min-h-[120px] flex items-center justify-center bg-muted/40 p-2"
            >
              <img
                :src="receiptBlobUrl"
                alt="Receipt"
                class="max-w-full max-h-[200px] object-contain rounded"
              />
            </div>
            <iframe
              v-else-if="receiptBlobUrl && isPdfReceipt"
              :src="receiptBlobUrl"
              title="Receipt PDF"
              class="w-full min-h-[144px]"
            />
            <div v-else class="min-h-[100px] w-full flex items-center justify-center text-sm text-muted-foreground bg-muted/30">
              No receipt preview
            </div>
          </div>

          <div>
            <h2 class="font-bold text-base">{{ claim.title }}</h2>
            <p class="text-xs text-muted-foreground mt-1 leading-relaxed">{{ claim.description }}</p>
          </div>

          <div class="h-px bg-border" />

          <div class="space-y-3">
            <div class="flex items-center gap-3">
              <div class="h-8 w-8 rounded-lg bg-secondary flex items-center justify-center">
                <User class="h-4 w-4 text-muted-foreground" />
              </div>
              <div>
                <p class="text-xs text-muted-foreground">Employee</p>
                <div class="flex items-center gap-2">
                  <img :src="claim.employeeAvatar" alt="" class="h-5 w-5 rounded-full" />
                  <span class="text-sm font-medium">{{ claim.employeeName }}</span>
                </div>
              </div>
            </div>

            <div class="flex items-center gap-3">
              <div class="h-8 w-8 rounded-lg bg-secondary flex items-center justify-center">
                <Tag class="h-4 w-4 text-muted-foreground" />
              </div>
              <div>
                <p class="text-xs text-muted-foreground">Category</p>
                <span class="text-xs rounded-full bg-secondary px-3 py-1 mt-1 inline-block">
                  {{ categoryLabels[claim.category] }}
                </span>
              </div>
            </div>

            <div class="flex items-center gap-3">
              <div class="h-8 w-8 rounded-lg bg-secondary flex items-center justify-center">
                <Clock class="h-4 w-4 text-muted-foreground" />
              </div>
              <div>
                <p class="text-xs text-muted-foreground">Submitted</p>
                <p class="text-sm">{{ formatDate(claim.submittedAt) }}</p>
              </div>
            </div>

            <div class="flex items-center gap-3">
              <div class="h-8 w-8 rounded-lg bg-secondary flex items-center justify-center">
                <Receipt class="h-4 w-4 text-muted-foreground" />
              </div>
              <div>
                <p class="text-xs text-muted-foreground">Receipt</p>
                <p class="text-sm">Submitted file</p>
              </div>
            </div>

            <div>
              <p class="text-xs text-muted-foreground">Amount</p>
              <p class="text-lg font-bold tabular-nums">{{ formatMoney(claim.amount) }}</p>
            </div>
          </div>
        </div>
      </aside>

      <div class="flex-1 flex flex-col min-h-0">
        <div ref="scrollContainerRef" class="flex-1 p-5 overflow-y-auto">
          <div class="space-y-5 pb-4">
            <div class="flex items-center gap-3 py-3">
              <div class="h-px bg-border flex-1" />
              <span class="text-[10px] text-muted-foreground/60 font-medium uppercase tracking-widest shrink-0">
                Conversation started
              </span>
              <div class="h-px bg-border flex-1" />
            </div>

            <div v-if="isLoadingMessages" class="flex flex-col items-center justify-center py-16 text-center animate-fade-in">
              <div class="h-14 w-14 rounded-full bg-secondary flex items-center justify-center mb-3 animate-pulse">
                <MessageSquare class="h-6 w-6 text-muted-foreground/50" />
              </div>
              <p class="text-sm text-muted-foreground">Loading messages…</p>
            </div>

            <div v-else-if="messages.length === 0" class="flex flex-col items-center justify-center py-16 text-center animate-fade-in">
              <div class="h-14 w-14 rounded-full bg-secondary flex items-center justify-center mb-3">
                <MessageSquare class="h-6 w-6 text-muted-foreground/50" />
              </div>
              <p class="text-sm text-muted-foreground">No messages yet. Start the conversation below.</p>
            </div>

            <div
              v-for="message in messages"
              :key="message.id"
              :class="cn('flex gap-3 max-w-[85%] animate-fade-in', isAdminMessage(message) ? 'ml-auto flex-row-reverse' : '')"
            >
              <img
                :src="message.senderAvatar"
                :alt="message.senderName"
                class="h-8 w-8 rounded-full shrink-0 mt-1 ring-2 ring-background shadow-sm"
              />
              <div :class="cn('space-y-1', isAdminMessage(message) ? 'items-end' : '')">
                <div class="flex items-center gap-2">
                  <span :class="cn('text-xs font-semibold', isAdminMessage(message) ? 'text-primary' : 'text-foreground')">
                    {{ message.senderName }}
                  </span>
                  <span class="text-[10px] text-muted-foreground">{{ formatDateTime(message.timestamp) }}</span>
                </div>
                <div
                  :class="
                    cn(
                      'rounded-2xl px-4 py-3 text-sm leading-relaxed shadow-sm',
                      isAdminMessage(message)
                        ? 'bg-primary text-primary-foreground rounded-tr-md'
                        : 'bg-secondary/80 text-foreground rounded-tl-md border border-border/40',
                    )
                  "
                >
                  {{ message.content }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div
          v-if="showActions && (claim.status === 'pending' || claim.status === 'request_for_reopening') && !claim.blocked"
          class="border-t bg-card/50 backdrop-blur-sm px-5 py-4 animate-fade-in space-y-3"
        >
          <p class="text-xs font-semibold text-muted-foreground uppercase tracking-wider">Review Decision</p>
          <textarea
            v-model="reviewNote"
            placeholder="Add a review note (optional)..."
            class="resize-none rounded-xl border border-border/50 bg-secondary/30 min-h-[60px] w-full px-3 py-2 text-sm"
            :disabled="isUpdating"
          />
          <div class="flex gap-3">
            <Button
              @click="handleAction('approved')"
              class="flex-1 gap-2 rounded-xl bg-success hover:bg-success/90 text-success-foreground h-11 font-semibold shadow-sm transition-all active:scale-[0.97]"
              :disabled="isUpdating"
            >
              <CheckCircle2 class="h-4 w-4" />
              Approve
            </Button>
            <Button
              @click="handleAction('rejected')"
              variant="destructive"
              class="flex-1 gap-2 rounded-xl h-11 font-semibold shadow-sm transition-all active:scale-[0.97]"
              :disabled="isUpdating"
            >
              <XCircle class="h-4 w-4" />
              Reject
            </Button>
          </div>
        </div>

        <div class="border-t bg-card px-4 py-3 sm:px-5">
          <div class="flex items-end gap-3">
            <textarea
              v-model="input"
              placeholder="Type a message..."
              class="resize-none rounded-xl border border-border/50 bg-secondary/30 min-h-[44px] max-h-[120px] w-full px-3 py-2 text-sm"
              rows="1"
              @keydown="handleKeyDown"
              :disabled="isSending"
            />
            <Button
              @click="handleSend"
              :disabled="!input.trim() || isSending"
              size="icon"
              class="rounded-xl h-11 w-11 shrink-0 shadow-sm transition-all active:scale-95"
            >
              <Send class="h-4 w-4" />
            </Button>
          </div>
          <p class="text-[10px] text-muted-foreground/50 mt-2 text-center">
            Enter to send · Shift+Enter for new line
          </p>
        </div>
      </div>
    </div>
  </div>
</template>
