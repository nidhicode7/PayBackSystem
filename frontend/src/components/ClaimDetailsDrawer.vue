<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch, nextTick } from "vue"
import { format } from "date-fns"
import { X, Maximize2, CalendarIcon } from "lucide-vue-next"
import { getLocalTimeZone, parseDate } from "@internationalized/date"
import type { DateValue } from "reka-ui"

import Button from "@/components/ui/button/Button.vue"
import Input from "@/components/ui/input/Input.vue"
import { Textarea } from "@/components/ui/textarea"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover"
import { Calendar } from "@/components/ui/calendar"
import StatusBadge from "@/components/StatusBadge.vue"
import apiService from "@/services/api"

import {
  Dialog,
  DialogContent,
  DialogTrigger,
  DialogClose,
  DialogTitle,
} from "@/components/ui/dialog"
import { buildApiUrl, getApiBaseUrl, getAuthHeaders } from "@/lib/api"
import { useToast } from "@/hooks/useToast"

type ClaimDetail = {
  id: string
  title: string
  expenseType: string
  amount: number
  expenseDate: string
  status: string
  createdAt: string
  description: string
  receiptUrl?: string | null
  adminComment?: string | null
  reviewedByName?: string | null
  reviewedAt?: string | null
  blocked?: boolean
}

const props = defineProps<{
  open: boolean
  claim: ClaimDetail | null
  loading?: boolean
  startEdit?: boolean
}>()

const emit = defineEmits<{
  (e: "close"): void
  (e: "updated", id: string): void
  (e: "edit-started"): void
}>()

const hasClaim = computed(() => !!props.claim)

const receiptBlobUrl = ref<string | null>(null)
const receiptContentType = ref<string | null>(null)
const receiptLoading = ref(false)
const zoomed = ref(false)
const showDialog = ref(false)
const { toast } = useToast()

const editMode = ref(false)
const editValues = ref<{ title: string; expenseType: string; amount: string; expenseDate: string; description: string } | null>(null)
const receiptFile = ref<File | null>(null)
const isSubmitting = ref(false)
const isReopenSubmitting = ref(false)
const isDateOpen = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)

const EXPENSE_TYPES = ["TRAVEL", "MEALS", "SUPPLIES"] as const

const canRequestReopen = computed(() => {
  if (editMode.value) return false
  if (!props.claim) return false
  return props.claim.status === 'REJECTED' && !props.claim.blocked
})

const isPdfReceipt = computed(() => receiptContentType.value?.includes('pdf') ?? false)
const isImageReceipt = computed(() => receiptContentType.value?.startsWith('image/') ?? false)

const API_BASE_URL = getApiBaseUrl()
const toJsDate = (value: DateValue) => value.toDate(getLocalTimeZone())

const fullReceiptUrl = computed(() => {
  if (!props.claim?.receiptUrl) return null
  const url = props.claim.receiptUrl
  return url.startsWith('http') ? url : `${API_BASE_URL}${url.startsWith('/') ? url : '/' + url}`
})

watch(() => props.startEdit, async (v) => {
  if (v && props.claim) {
    await nextTick()
    enterEditMode()
    emit('edit-started')
  }
})

const fetchReceipt = async (url: string | null) => {
  if (receiptBlobUrl.value) {
    URL.revokeObjectURL(receiptBlobUrl.value)
    receiptBlobUrl.value = null
  }
  receiptContentType.value = null
  zoomed.value = false
  if (!url) return

  receiptLoading.value = true
  try {
    const receipt = await apiService.getReceiptBlobUrl(url)
    receiptBlobUrl.value = receipt.url
    receiptContentType.value = receipt.contentType
  } catch {
    receiptBlobUrl.value = null
    receiptContentType.value = null
  } finally {
    receiptLoading.value = false
  }
}

watch(
  () => fullReceiptUrl.value,
  (url) => fetchReceipt(url),
  { immediate: true },
)

onBeforeUnmount(() => {
  if (receiptBlobUrl.value) {
    URL.revokeObjectURL(receiptBlobUrl.value)
  }
})

function close() {
  emit("close")
}

function enterEditMode() {
  if (!props.claim) return
  if (String(props.claim.status || '').toUpperCase() !== 'PENDING') {
    toast({
      variant: 'destructive',
      title: 'Edit not allowed',
      description: 'Only pending claims can be edited.',
    })
    return
  }

  editMode.value = true
  editValues.value = {
    title: props.claim.title || '',
    expenseType: props.claim.expenseType || '',
    amount: String(props.claim.amount ?? ''),
    expenseDate: props.claim.expenseDate ? props.claim.expenseDate.split('T')[0] : '',
    description: props.claim.description || '',
  }
  receiptFile.value = null
}

function cancelEdit() {
  editMode.value = false
  editValues.value = null
  receiptFile.value = null
}

function onFileChange(e: Event) {
  const t = e.target as HTMLInputElement
  const f = t.files?.[0] ?? null
  if (f && f.size > 5 * 1024 * 1024) {
    toast({ variant: 'destructive', title: 'File too large', description: 'Receipt must be ≤ 5MB' })
    if (t) t.value = ''
    receiptFile.value = null
    return
  }
  receiptFile.value = f
}

async function updateClaim() {
  if (!props.claim || !editValues.value) return
  isSubmitting.value = true
  try {
    const payload = {
      title: editValues.value.title,
      expenseType: editValues.value.expenseType,
      amount: Number(editValues.value.amount),
      expenseDate: editValues.value.expenseDate,
      description: editValues.value.description,
    }

    const formData = new FormData()
    formData.append('claim', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    if (receiptFile.value) formData.append('receipt', receiptFile.value)

    const res = await fetch(buildApiUrl(`/claims/my/${props.claim.id}`), {
      method: 'PUT',
      headers: {
        ...getAuthHeaders(),
      } as Record<string,string>,
      body: formData,
    })

    if (!res.ok) {
      const err = await res.json().catch(() => null)
      throw new Error(err?.message || `Update failed (${res.status})`)
    }

    const updated = await res.json()

    toast({ title: 'Claim updated', variant: 'success' })

    // 🔹 Immediately refresh receipt preview if new file uploaded
    if (updated.receiptUrl) {
      const url = updated.receiptUrl
      const fullUrl = url.startsWith('http') ? url : `${API_BASE_URL}${url.startsWith('/') ? url : '/' + url}`
      await fetchReceipt(fullUrl)
    }

    // 🔹 Update local claim instantly (live UI update)
    Object.assign(props.claim!, updated)

    editMode.value = false

    emit('updated', updated.id)

  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : String(err)
    toast({ variant: 'destructive', title: 'Update failed', description: message })
  } finally {
    isSubmitting.value = false
  }
}

async function requestReopen() {
  if (!props.claim || isReopenSubmitting.value) return
  isReopenSubmitting.value = true
  try {
    const updated = await apiService.requestReopenClaim(props.claim.id)
    toast({ title: 'Reopen requested', variant: 'success', description: 'Your request has been sent for review.' })
    emit('updated', updated.id)
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : String(err)
    toast({ variant: 'destructive', title: 'Request reopen failed', description: message })
  } finally {
    isReopenSubmitting.value = false
  }
}
</script>

<template>
  <Teleport to="body">
    <transition name="fade">
      <div v-if="open" class="fixed inset-0 z-40 bg-background/80 backdrop-blur-sm" @click.self="close" />
    </transition>

    <transition name="slide">
      <aside
        v-if="open"
        class="fixed inset-y-0 right-0 z-50 w-full max-w-xl overflow-y-auto border-l border-border bg-card shadow-xl"
      >
        <div class="p-6 space-y-6">
          <div class="flex items-start justify-between gap-4">
            <div>
              <p class="text-sm text-muted-foreground">Claim Details</p>
            </div>
            <div class="flex items-center gap-2">
              <template v-if="editMode">
                <Button variant="outline" size="sm" @click="cancelEdit">Cancel</Button>
                <Button variant="default" size="sm" :disabled="isSubmitting" @click="updateClaim">{{ isSubmitting ? 'Saving...' : 'Save' }}</Button>
              </template>
              <template v-else>
                <Button
                  v-if="canRequestReopen"
                  variant="outline"
                  size="sm"
                  :disabled="isReopenSubmitting"
                  @click="requestReopen"
                >
                  {{ isReopenSubmitting ? 'Requesting...' : 'Request Reopen' }}
                </Button>
                <div
                  v-else-if="claim?.status === 'REJECTED' && claim?.blocked"
                  class="rounded-md border border-destructive/30 bg-destructive/10 px-3 py-1.5 text-xs text-destructive"
                >
                  This claim is blocked from reopening.
                </div>
              </template>
              <Button variant="ghost" size="sm" @click="close">
                <X class="h-8 w-8" />
              </Button>
            </div>
          </div>

          <div v-if="loading" class="text-sm text-muted-foreground">
            Loading claim details...
          </div>

          <div v-else-if="hasClaim" class="space-y-6">
            <div v-if="editMode" class="space-y-6">
              <!-- Edit Form -->
              <div class="space-y-2">
                <label class="text-sm font-medium">Title</label>
                <Input
                  type="text"
                  v-model="editValues!.title"
                  placeholder="Enter a title for this expense"
                />
              </div>

              <div class="grid gap-4 sm:grid-cols-2">
                <div class="space-y-2">
                  <label class="text-sm font-medium">Expense Type</label>
                  <Select v-model="editValues!.expenseType">
                    <SelectTrigger>
                      <SelectValue placeholder="Choose expense type" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem v-for="t in EXPENSE_TYPES" :key="t" :value="t">
                        {{ t }}
                      </SelectItem>
                    </SelectContent>
                  </Select>
                </div>

                <div class="space-y-2">
                  <label class="text-sm font-medium">Amount</label>
                  <Input
                    type="number"
                    v-model="editValues!.amount"
                    placeholder="Enter amount"
                  />
                </div>

                <div class="space-y-2">
                  <label class="text-sm font-medium">Expense Date</label>
                  <Popover v-model:open="isDateOpen">
                    <PopoverTrigger as-child>
                      <Button
                        variant="outline"
                        class="w-full justify-start text-left font-normal"
                      >
                        <CalendarIcon class="mr-2 h-4 w-4" />
                        {{
                          editValues!.expenseDate
                            ? format(new Date(`${editValues!.expenseDate}T00:00:00`), "PPP")
                            : "Pick a date"
                        }}
                      </Button>
                    </PopoverTrigger>
                    <PopoverContent class="w-auto p-0">
                      <Calendar
                        :model-value="editValues!.expenseDate ? parseDate(editValues!.expenseDate) : undefined"
                        @update:modelValue="(d: DateValue | undefined) => {
                          editValues!.expenseDate = d ? format(toJsDate(d), 'yyyy-MM-dd') : ''
                          isDateOpen = false
                        }"
                        :isDateDisabled="(date) => {
                          const jsDate = toJsDate(date)
                          const today = new Date()
                          today.setHours(0, 0, 0, 0)
                          return jsDate > today
                        }"
                      />
                    </PopoverContent>
                  </Popover>
                </div>
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium">Description</label>
                <Textarea
                  v-model="editValues!.description"
                  placeholder="Describe the expense..."
                  rows="4"
                />
                <div class="flex justify-between text-xs text-muted-foreground">
                  <span></span>
                  <span>{{ editValues!.description?.length ?? 0 }}/1000</span>
                </div>
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium">Replace Receipt (optional)</label>
                <div class="border-2 border-dashed rounded-xl p-4 text-sm text-muted-foreground">
                  <Input
                    ref="fileInputRef"
                    type="file"
                    accept=".pdf,image/*"
                    @change="onFileChange"
                  />
                  <p v-if="receiptFile" class="text-xs text-foreground mt-2">
                    Selected: {{ receiptFile.name }}
                  </p>
                  <p v-else class="text-xs text-muted-foreground mt-2">
                    PDF, JPG, PNG — max 5MB
                  </p>
                </div>
              </div>
            </div>

            <!-- View Mode -->
            <div v-else>
              <div>
                <p class="text-sm text-muted-foreground">Title</p>
                <p class="text-lg font-semibold text-foreground">{{ claim?.title || '—' }}</p>
              </div>

              <div class="grid gap-4 sm:grid-cols-2 mt-6">
                <div>
                  <p class="text-sm text-muted-foreground">Expense Type</p>
                  <p class="font-medium text-foreground">{{ claim?.expenseType }}</p>
                </div>
                <div>
                  <p class="text-sm text-muted-foreground">Amount</p>
                  <p class="font-medium text-foreground">
                    {{ claim?.amount.toLocaleString("en-IN", { style: "currency", currency: "INR" }) }}
                  </p>
                </div>
                <div>
                  <p class="text-sm text-muted-foreground">Expense Date</p>
                  <p class="font-medium text-foreground">
                    {{ claim ? format(new Date(claim.expenseDate), "MMM d, yyyy") : "—" }}
                  </p>
                </div>
                <div>
                  <p class="text-sm text-muted-foreground">Created</p>
                  <p class="font-medium text-foreground">
                    {{ claim ? format(new Date(claim.createdAt), "MMM d, yyyy") : "—" }}
                  </p>
                </div>
                <div>
                  <p class="text-sm text-muted-foreground">Status</p>
                  <StatusBadge v-if="claim" :status="claim.status" />
                </div>
                <div v-if="claim?.reviewedByName">
                  <p class="text-sm text-muted-foreground">Reviewed By</p>
                  <p class="font-medium text-foreground">{{ claim.reviewedByName }}</p>
                </div>
                <div v-if="claim?.reviewedAt">
                  <p class="text-sm text-muted-foreground">Reviewed At</p>
                  <p class="font-medium text-foreground">
                    {{ format(new Date(claim.reviewedAt), "MMM d, yyyy") }}
                  </p>
                </div>
              </div>

              <div class="mt-4">
                <p class="text-sm text-muted-foreground">Description</p>
                <p class="font-medium text-foreground whitespace-pre-line">
                  {{ claim?.description }}
                </p>
              </div>
            </div>

            <div v-if="claim?.adminComment">
              <p class="text-sm text-muted-foreground">Admin Comment</p>
              <p class="font-medium text-foreground whitespace-pre-line">
                {{ claim.adminComment }}
              </p>
            </div>

            <div v-if="claim?.receiptUrl">
              <p class="text-sm text-muted-foreground mb-2">Receipt</p>
              <div class="relative overflow-hidden rounded-xl border bg-secondary/40">
                <div v-if="receiptLoading" class="w-full min-h-[150px] flex items-center justify-center bg-muted/50">
                  <div class="animate-spin h-6 w-6 border-2 border-primary border-t-transparent rounded-full" />
                </div>
                <template v-else>
                  <Dialog v-model:open="showDialog">
                    <DialogTrigger as-child>
                      <button type="button" class="absolute top-3 right-3 rounded-full bg-card/80 backdrop-blur-sm p-2 shadow-sm hover:bg-card transition-colors z-10">
                        <Maximize2 class="h-5 w-5" />
                      </button>
                    </DialogTrigger>
                    <DialogContent class="max-w-5xl h-[90vh] p-0 flex flex-col gap-0 overflow-hidden z-[100]">
                      <div class="flex items-center justify-between p-4 border-b bg-background z-10">
                        <DialogTitle class="font-semibold text-lg">Receipt Preview</DialogTitle>
                        <DialogClose as-child>
                          <Button variant="ghost" size="icon" class="h-8 w-8 rounded-full">
                            <X class="h-5 w-5" />
                            <span class="sr-only">Close</span>
                          </Button>
                        </DialogClose>
                      </div>
                      <div class="flex-1 w-full bg-muted/20 overflow-auto flex items-center justify-center p-4">
                        <template v-if="isPdfReceipt">
                          <iframe
                            :src="receiptBlobUrl || undefined"
                            title="Receipt PDF"
                            class="w-full h-full border-0 bg-white rounded-lg shadow-sm"
                          />
                        </template>
                        <template v-else-if="isImageReceipt">
                          <img
                            :src="receiptBlobUrl || undefined"
                            alt="Receipt"
                            class="max-w-full max-h-full object-contain rounded-lg shadow-lg"
                          />
                        </template>
                        <template v-else-if="receiptBlobUrl">
                          <iframe
                            :src="receiptBlobUrl || undefined"
                            title="Receipt File"
                            class="w-full h-full border-0 bg-white rounded-lg shadow-sm"
                          />
                        </template>
                        <template v-else>
                          <div class="flex flex-col items-center justify-center text-muted-foreground p-8">
                            <p>Failed to load receipt.</p>
                          </div>
                        </template>
                      </div>
                    </DialogContent>
                  </Dialog>
                  <div class="w-full min-h-[180px] flex items-center justify-center cursor-pointer bg-muted/40 p-2" @click="showDialog = true">
                    <template v-if="isPdfReceipt">
                      <iframe :src="receiptBlobUrl || undefined" title="Receipt PDF" class="h-48 w-full border-0 pointer-events-none" />
                    </template>
                    <template v-else-if="isImageReceipt">
                      <img :src="receiptBlobUrl || undefined" alt="Receipt" class="max-h-[250px] max-w-full object-contain rounded" />
                    </template>
                    <template v-else-if="receiptBlobUrl">
                      <iframe :src="receiptBlobUrl || undefined" title="Receipt File" class="h-48 w-full border-0 pointer-events-none" />
                    </template>
                    <template v-else>
                      <div class="w-full h-48 flex items-center justify-center bg-muted/50 text-muted-foreground text-sm">
                        Failed to load receipt
                      </div>
                    </template>
                  </div>
                </template>
              </div>
            </div>
          </div>
        </div>
      </aside>
    </transition>
  </Teleport>
</template>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: transform 0.25s ease;
}
.slide-enter-from,
.slide-leave-to {
  transform: translateX(100%);
}

@media (max-width: 640px) {
  .drawer-content {
    width: 100vw !important;
    max-width: 100vw !important;
  }
}
</style>
