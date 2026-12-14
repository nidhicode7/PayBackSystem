<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import {
  ArrowLeft,
  Send,
  Receipt,
  Clock,
  User,
  Tag,
  MessageSquare,
  XCircle,
} from 'lucide-vue-next'
import { cn } from '@/lib/utils'
import { formatDate, formatDateTime, formatMoney } from '@/lib/formatters'
import type { ClaimMessage, ClaimStatus } from '@/data/types'
import { getApiBaseUrl } from '@/lib/api'
import { Button } from '@/components/ui/button'
import apiService, { type ClaimDetail } from '@/services/api'
import { useToast } from '@/hooks/useToast'

const route = useRoute()
const router = useRouter()
const store = useStore()
const { toast } = useToast()

const claimId = computed(() => String(route.params.claimId || ''))
const currentUser = computed(() => store.state.auth.user as { id: string; name: string; role: 'ADMIN' | 'EMPLOYEE' } | null)

const claim = ref<ClaimDetail | null>(null)
const isLoadingClaim = ref(false)

const API_BASE_URL = getApiBaseUrl()

const messages = ref<ClaimMessage[]>([])
const input = ref('')
const isSending = ref(false)
const isLoadingMessages = ref(false)

const receiptBlobUrl = ref<string | null>(null)
const receiptContentType = ref<string | null>(null)
const receiptLoading = ref(false)
const isPdfReceipt = computed(() => receiptContentType.value?.includes('pdf') ?? false)
const isImageReceipt = computed(() => receiptContentType.value?.startsWith('image/') ?? false)

const scrollContainerRef = ref<HTMLElement | null>(null)

const otherParticipantId = ref<string | null>(null)
const recipientId = computed(() => claim.value?.reviewedBy || otherParticipantId.value || null)

const receiptUrl = computed(() => {
  if (!claim.value?.receiptUrl) return null
  return claim.value.receiptUrl.startsWith('http')
    ? claim.value.receiptUrl
    : `${API_BASE_URL}${claim.value.receiptUrl}`
})

const statusConfig: Record<ClaimStatus, { label: string; className: string }> = {
  pending: { label: 'Pending', className: 'bg-warning/10 text-warning border-warning/30' },
  approved: { label: 'Approved', className: 'bg-success/10 text-success border-success/30' },
  rejected: { label: 'Rejected', className: 'bg-destructive/10 text-destructive border-destructive/30' },
  request_for_reopening: { label: 'Reopen Requested', className: 'bg-primary/10 text-primary border-primary/30' },
}

const normalizedStatus = computed<ClaimStatus | null>(() => {
  if (!claim.value?.status) return null
  return claim.value.status.toLowerCase() as ClaimStatus
})

const statusBadge = computed(() => {
  if (!normalizedStatus.value) return null
  return statusConfig[normalizedStatus.value]
})

const employeeAvatar = computed(() => {
  const seed = currentUser.value?.name?.trim() || 'Employee'
  return `https://api.dicebear.com/7.x/initials/svg?seed=${encodeURIComponent(seed)}&backgroundColor=c7d2fe&textColor=1e1b4b`
})

const fetchReceipt = async (url: string | undefined | null) => {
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

const fetchClaim = async () => {
  if (!claimId.value) return
  isLoadingClaim.value = true
  try {
    const result = await apiService.getMyClaimById(claimId.value)
    claim.value = result.data
  } catch (error) {
    claim.value = null
    toast({
      variant: 'destructive',
      title: 'Failed to load claim',
      description: error instanceof Error ? error.message : 'Please try again.',
    })
  } finally {
    isLoadingClaim.value = false
  }
}

const fetchMessages = async () => {
  if (!claimId.value) return
  isLoadingMessages.value = true
  try {
    const backendMessages = await apiService.getConversationMessages(claimId.value)
    messages.value = backendMessages.map((msg) => {
      const isCurrentUser = msg.senderId === currentUser.value?.id
      if (!isCurrentUser && !otherParticipantId.value) {
        otherParticipantId.value = msg.senderId
      }
      return {
        id: msg.id,
        claimId: claimId.value,
        sender: isCurrentUser ? 'employee' : 'admin',
        senderName: msg.senderName,
        senderAvatar: isCurrentUser
          ? employeeAvatar.value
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
  () => claimId.value,
  async () => {
    otherParticipantId.value = null
    await fetchClaim()
    await fetchMessages()
    await fetchReceipt(receiptUrl.value)
    scrollToBottom()
  },
  { immediate: true },
)

watch(
  () => messages.value.length,
  () => scrollToBottom(),
)

const handleSend = async () => {
  if (!claimId.value || !input.value.trim() || isSending.value) return

  const messageText = input.value.trim()
  isSending.value = true

  try {
    const payload: { claimId: string; message: string; recipientId?: string } = {
      claimId: claimId.value,
      message: messageText,
    }

    // Attach recipientId if we know the admin, otherwise let backend auto-resolve
    const resolvedRecipientId = recipientId.value
    if (resolvedRecipientId) {
      payload.recipientId = resolvedRecipientId
    }

    const response = await apiService.sendConversationMessage(payload)

    messages.value.push({
      id: response.id,
      claimId: claimId.value,
      sender: 'employee',
      senderName: response.senderName || currentUser.value?.name || 'Employee',
      senderAvatar: employeeAvatar.value,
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

const isAdminMessage = (message: ClaimMessage) => message.sender === 'admin'

onMounted(async () => {
  if (!currentUser.value) {
    await store.dispatch('auth/fetchProfile')
  }
})
</script>

<template>
  <div v-if="!claim && !isLoadingClaim" class="min-h-screen bg-background flex items-center justify-center">
    <div class="text-center space-y-4 animate-fade-in">
      <div class="h-16 w-16 mx-auto rounded-full bg-destructive/10 flex items-center justify-center">
        <XCircle class="h-8 w-8 text-destructive" />
      </div>
      <h2 class="text-xl font-bold">Claim not found</h2>
      <Button variant="outline" class="rounded-full gap-2" @click="router.push('/dashboard/claims')">
        <ArrowLeft class="h-4 w-4" /> Back to Claims
      </Button>
    </div>
  </div>

  <div v-else class="min-h-screen bg-background flex flex-col">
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
            <h2 class="font-bold text-base">{{ claim?.title }}</h2>
            <p class="text-xs text-muted-foreground mt-1 leading-relaxed">{{ claim?.description }}</p>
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
                  <img :src="employeeAvatar" alt="" class="h-5 w-5 rounded-full" />
                  <span class="text-sm font-medium">{{ currentUser?.name || 'Employee' }}</span>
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
                  {{ claim?.expenseType || '—' }}
                </span>
              </div>
            </div>

            <div class="flex items-center gap-3">
              <div class="h-8 w-8 rounded-lg bg-secondary flex items-center justify-center">
                <Clock class="h-4 w-4 text-muted-foreground" />
              </div>
              <div>
                <p class="text-xs text-muted-foreground">Submitted</p>
                <p class="text-sm">{{ claim?.createdAt ? formatDate(claim.createdAt) : '—' }}</p>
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
              <p class="text-lg font-bold tabular-nums">{{ claim ? formatMoney(claim.amount) : '' }}</p>
            </div>
          </div>
        </div>
      </aside>

      <div class="flex-1 flex flex-col min-h-0">
        <div class="px-5 pt-4 sm:px-6">
          <div class="flex items-center gap-2 text-sm text-muted-foreground">
            <button
              type="button"
              class="inline-flex items-center gap-2 rounded-full px-2 py-1 text-muted-foreground hover:text-foreground"
              @click="router.push('/dashboard/claims')"
            >
              <ArrowLeft class="h-4 w-4" />
              Back to Claims
            </button>
            <span class="text-muted-foreground/40">/</span>
            <MessageSquare class="h-4 w-4" />
            <span class="font-semibold text-foreground">{{ claim?.title || 'Claim conversation' }}</span>
            <span
              v-if="statusBadge"
              :class="cn('text-[10px] px-2 py-0.5 rounded-full border', statusBadge.className)"
            >
              {{ statusBadge.label }}
            </span>
          </div>
        </div>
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
              :class="cn('flex gap-3 max-w-[85%] animate-fade-in', isAdminMessage(message) ? '' : 'ml-auto flex-row-reverse')"
            >
              <img
                :src="message.senderAvatar"
                :alt="message.senderName"
                class="h-8 w-8 rounded-full shrink-0 mt-1 ring-2 ring-background shadow-sm"
              />
              <div :class="cn('space-y-1', isAdminMessage(message) ? '' : 'items-end')">
                <div class="flex items-center gap-2">
                  <span :class="cn('text-xs font-semibold', isAdminMessage(message) ? 'text-foreground' : 'text-primary')">
                    {{ message.senderName }}
                  </span>
                  <span class="text-[10px] text-muted-foreground">{{ formatDateTime(message.timestamp) }}</span>
                </div>
                <div
                  :class="
                    cn(
                      'rounded-2xl px-4 py-3 text-sm leading-relaxed shadow-sm',
                      isAdminMessage(message)
                        ? 'bg-secondary/80 text-foreground rounded-tl-md border border-border/40'
                        : 'bg-primary text-primary-foreground rounded-tr-md',
                    )
                  "
                >
                  {{ message.content }}
                </div>
              </div>
            </div>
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
