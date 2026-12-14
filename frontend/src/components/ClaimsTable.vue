<script setup lang="ts">
import { ref, computed, watch, onBeforeUnmount } from "vue"
import { useRouter } from "vue-router"
import { format } from "date-fns"
import { toDate } from "reka-ui/date"

import Button from "@/components/ui/button/Button.vue"
import Input from "@/components/ui/input/Input.vue"

import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"

import DataTablePagination from "@/components/DataTablePagination.vue"
import ClaimsFilterPanel from "./ClaimsFilterPanel.vue"
import StatusBadge from "@/components/StatusBadge.vue"

import {
  Search,
  Filter,
  Eye,
  MessageSquare,
  Pencil,
  Trash2,
  ChevronUp,
  ChevronDown,
  ChevronsUpDown,
  Download,
} from "lucide-vue-next"
import { buildApiUrl, getAuthHeaders } from "@/lib/api"
import { buildQueryParams, type SortKey } from "@/lib/utils"
import type { Filters, CacheEntry } from "@/data/types"
import type { ClaimSummary, ClaimDetail } from "@/services/api"
import apiService from "@/services/api"
import { useToast } from "@/hooks/useToast"
import { useStore } from "vuex"
import ClaimDetailsDrawer from "@/components/ClaimDetailsDrawer.vue"
import type { DateValue } from "reka-ui"

type ClaimsPage = {
  content: ClaimSummary[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

const STALE_MS = 30_000

const claims = ref<ClaimSummary[]>([])
const totalElements = ref(0)
const totalPages = ref(0)
const page = ref(1)
const size = ref(10)

const searchTerm = ref("")
const debouncedSearch = ref("")
const filterPanelOpen = ref(false)

type SortEntry = { key: SortKey; order: 'asc' | 'desc' }
const sortPriority = ref<SortEntry[]>([])

const filters = ref<Filters>({
  status: "all",
  expenseType: "all",
  dateRange: { start: null, end: null },
  minAmount: "",
  maxAmount: "",
})

const isLoading = ref(true)
const isRefreshing = ref(false)

const selectedClaim = ref<ClaimDetail | null>(null)
const isDetailLoading = ref(false)
const startEdit = ref(false)
const store = useStore()
const { toast } = useToast()
const router = useRouter()

const pageCache = new Map<string, CacheEntry<ClaimsPage>>()
const detailCache = new Map<string, CacheEntry<ClaimDetail>>()

let searchDebounceTimer: number | undefined
let activeListController: AbortController | null = null
let activeDetailController: AbortController | null = null

function updateFilters(v: Filters) {
  filters.value = v
}

const normalizedStatus = computed(() => {
  if (!filters.value.status || filters.value.status === "all") return ""
  return String(filters.value.status).toUpperCase()
})

const normalizedExpenseType = computed(() => {
  if (!filters.value.expenseType || filters.value.expenseType === "all") return ""
  return String(filters.value.expenseType).toUpperCase()
})

const dateRange = computed(() => {
  if (!filters.value.dateRange || !filters.value.dateRange.start) {
    return { start: "", end: "" }
  }

  const startDate = new Date(toDate(filters.value.dateRange.start as DateValue))
  const endDate = filters.value.dateRange.end
    ? new Date(toDate(filters.value.dateRange.end as DateValue))
    : startDate

  return {
    start: format(startDate, "yyyy-MM-dd"),
    end: format(endDate, "yyyy-MM-dd"),
  }
})

const queryState = computed(() => ({
  page: page.value - 1,
  size: size.value,
  sortPriority: [...sortPriority.value],
  search: debouncedSearch.value,
  status: normalizedStatus.value,
  expenseType: normalizedExpenseType.value,
  minAmount: filters.value.minAmount,
  maxAmount: filters.value.maxAmount,
  startDate: dateRange.value.start,
  endDate: dateRange.value.end,
}))

function toggleSort(key: SortKey) {
  const idx = sortPriority.value.findIndex((e) => e.key === key)
  if (idx === -1) {
    sortPriority.value = [...sortPriority.value, { key, order: 'asc' }]
  } else {
    const current = sortPriority.value[idx].order
    if (current === 'asc') {
      const next = [...sortPriority.value]
      next[idx] = { key, order: 'desc' }
      sortPriority.value = next
    } else {
      sortPriority.value = sortPriority.value.filter((_, i) => i !== idx)
    }
  }
  page.value = 1
}

function getSortIcon(key: SortKey) {
  const entry = sortPriority.value.find((e) => e.key === key)
  if (!entry) return ChevronsUpDown
  return entry.order === 'asc' ? ChevronUp : ChevronDown
}

function getSortPosition(key: SortKey): number | null {
  if (sortPriority.value.length <= 1) return null
  const idx = sortPriority.value.findIndex((e) => e.key === key)
  return idx === -1 ? null : idx + 1
}

function applyPageData(data: ClaimsPage) {
  claims.value = data.content
  totalElements.value = data.totalElements
  totalPages.value = data.totalPages
  page.value = data.number + 1
  size.value = data.size
}

async function fetchClaims({ targetPage = page.value, prefetch = false } = {}) {
  const state = { ...queryState.value, page: targetPage - 1 }
  const cacheKey = JSON.stringify(state)
  const cached = pageCache.get(cacheKey)
  const isStale = !cached || Date.now() - cached.fetchedAt > STALE_MS

  if (cached && !prefetch) {
    applyPageData(cached.data)
  }

  if (!isStale) return

  if (!prefetch) {
    if (claims.value.length === 0) {
      isLoading.value = true
    } else {
      isRefreshing.value = true
    }
  }

  activeListController?.abort()
  activeListController = new AbortController()

  try {
    const params = buildQueryParams(state)
    const data = await apiService.getMyClaims(params)

    pageCache.set(cacheKey, {
      data,
      fetchedAt: Date.now(),
    })

    if (!prefetch) {
      applyPageData(data)

      if (data.number + 1 < data.totalPages) {
        fetchClaims({ targetPage: data.number + 2, prefetch: true })
      }
    }
  } catch (error) {
    if (!prefetch && (error as Error).name !== "AbortError") {
      const message =
        error instanceof Error ? error.message : "Failed to load claims"
      toast({
        variant: "destructive",
        title: "Failed to load claims",
        description: message,
      })
    }
  } finally {
    if (!prefetch) {
      isLoading.value = false
      isRefreshing.value = false
    }
  }
}

async function fetchClaimDetail(claimId: string) {
  const cached = detailCache.get(claimId)
  const isStale = !cached || Date.now() - cached.fetchedAt > STALE_MS

  if (cached) {
    selectedClaim.value = cached.data
  }

  if (!isStale) return

  isDetailLoading.value = true

  activeDetailController?.abort()
  activeDetailController = new AbortController()

  try {
    const result = await apiService.getMyClaimById(claimId, cached?.etag)

    if (result.status === 304 && cached) {
      detailCache.set(claimId, { ...cached, fetchedAt: Date.now() })
      return
    }

    detailCache.set(claimId, {
      data: result.data,
      etag: result.etag,
      fetchedAt: Date.now(),
    })

    selectedClaim.value = result.data
  } catch (error) {
    if ((error as Error).name !== "AbortError") {
      const message =
        error instanceof Error ? error.message : "Failed to load claim"
      toast({
        variant: "destructive",
        title: "Failed to load claim",
        description: message,
      })
      selectedClaim.value = null
    }
  } finally {
    isDetailLoading.value = false
  }
}


function handleView(claim: ClaimSummary) {
  fetchClaimDetail(claim.id)
}

function isPendingClaim(claim: ClaimSummary) {
  return String(claim.status || '').toUpperCase() === 'PENDING'
}

async function handleEdit(claim: ClaimSummary) {
  if (!isPendingClaim(claim)) {
    toast({
      variant: 'destructive',
      title: 'Edit not allowed',
      description: 'Only pending claims can be edited.',
    })
    return
  }

  await fetchClaimDetail(claim.id)
  startEdit.value = true
}

function handleOpenConversation(claim: ClaimSummary) {
  router.push({ name: 'EmployeeClaimConversation', params: { claimId: claim.id } })
}

function onEditStarted() {
  startEdit.value = false
}

async function updateTableRowLive(claimId: string) {
  try {
    const res = await fetch(buildApiUrl(`/claims/my/${claimId}`), {
      headers: {
        Accept: "application/json",
        ...getAuthHeaders(),
      },
    })

    if (!res.ok) throw new Error('Failed to fetch updated claim')

    const updatedClaim = await res.json()
    detailCache.set(claimId, {
      data: updatedClaim,
      fetchedAt: Date.now(),
    })


    const index = claims.value.findIndex(c => c.id === claimId)
    if (index !== -1) {
      claims.value[index] = {
        ...claims.value[index],
        title: updatedClaim.title,
        expenseType: updatedClaim.expenseType,
        amount: updatedClaim.amount,
        expenseDate: updatedClaim.expenseDate,
        status: updatedClaim.status,
        summary: updatedClaim.description,
      }
    }

    if (selectedClaim.value?.id === claimId) {
      selectedClaim.value = updatedClaim
    }
  } catch (err) {
    console.error('Failed to update table row:', err)
  }
}

async function handleDelete(claim: ClaimSummary) {
  if (!confirm('Delete this claim? This action cannot be undone.')) return
  try {
    const res = await fetch(buildApiUrl(`/claims/my/${claim.id}`), {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeaders(),
      },
    })

    console.log('Delete response status:', res.status)

    if (!res.ok && res.status !== 204) {
      const errorText = await res.text()
      console.error('Delete failed response:', errorText)

      let errorMessage
      try {
        const errorObj = JSON.parse(errorText)
        errorMessage = errorObj?.message || errorObj?.error || `Delete failed (${res.status})`
      } catch {
        errorMessage = `Delete failed (${res.status}): ${errorText}`
      }

      throw new Error(errorMessage)
    }

    toast({ title: 'Claim deleted', variant: 'success' })
    fetchClaims()
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : String(err)
    toast({ variant: 'destructive', title: 'Delete failed', description: message })
  }
}

function closeDetails() {
  selectedClaim.value = null
}

async function handleExport() {
  try {
    toast({
      title: "Export Started",
      description: "Building your expenses sheet ...",
    })

    const exportParams = {
      search: debouncedSearch.value || undefined,
      status: normalizedStatus.value || undefined,
      expenseType: normalizedExpenseType.value || undefined,
      minAmount: filters.value.minAmount || undefined,
      maxAmount: filters.value.maxAmount || undefined,
      startDate: dateRange.value.start || undefined,
      endDate: dateRange.value.end || undefined,
    }

    const result = await apiService.exportMyClaims(exportParams)

    toast({
      title: "Export Requested",
      variant: "success",
      description: result.message || "Your expense report will be sent to your email shortly",
    })
  } catch (error) {
    const message =
      error instanceof Error ? error.message : "Failed to export claims"
    toast({
      variant: "destructive",
      title: "Export Failed",
      description: message,
    })
  }
}

watch(
  () => searchTerm.value,
  (value) => {
    window.clearTimeout(searchDebounceTimer)
    searchDebounceTimer = window.setTimeout(() => {
      debouncedSearch.value = value.trim()
    }, 400)
  }
)

watch([debouncedSearch, filters], () => {
  page.value = 1
}, { deep: true })

watch(queryState, () => {
  fetchClaims()
}, { deep: true, immediate: true })
// Watch for selected claim ID from store
watch(() => store.state.claims.selectedClaimId as string | null, (claimId) => {
  if (claimId) {
    handleView({ id: claimId } as ClaimSummary)
    // Clear the selected claim ID after opening
    store.dispatch('claims/setSelectedClaimId', null)
  }
}, { immediate: true })


onBeforeUnmount(() => {
  window.clearTimeout(searchDebounceTimer)
  activeListController?.abort()
  activeDetailController?.abort()
})
</script>

<template>
  <div class="space-y-6">

      <!-- Header -->
      <div>
        <h1 class="text-2xl font-semibold">My Claims</h1>
        <p class="text-muted-foreground">
          View and track your submitted expenses
        </p>
      </div>

      <!-- Controls -->
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div class="relative w-full max-w-full sm:max-w-md flex-1">
          <Search
            class="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground"
          />
          <Input
            v-model="searchTerm"
            placeholder="Search by ID or description..."
            class="pl-9"
          />
        </div>

        <div class="flex w-full items-center justify-end gap-2 sm:w-auto">
          <Button variant="outline" @click="handleExport">
            <Download class="h-4 w-4 mr-2" />
            Export
          </Button>
          <Button variant="outline" @click="filterPanelOpen = !filterPanelOpen">
            <Filter class="h-4 w-4 mr-2" />
            Filters
          </Button>
        </div>
      </div>

      <ClaimsFilterPanel
        v-if="filterPanelOpen"
        :filters="filters"
        @update:filters="updateFilters"
        @close="filterPanelOpen = false"
      />


      <ClaimDetailsDrawer
        :open="!!selectedClaim || isDetailLoading"
        :claim="selectedClaim"
        :loading="isDetailLoading"
        :start-edit="startEdit"
        @edit-started="onEditStarted"
        @updated="(id) => { updateTableRowLive(id); closeDetails() }"
        @close="closeDetails"
      />

      <!-- Table -->
      <div class="data-table overflow-x-auto rounded-xl border border-border bg-card">
        <Table class="min-w-225">
          <TableHeader>
            <TableRow class="bg-muted/50">
              <TableHead class="w-20">#</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>
                <button
                  class="inline-flex items-center gap-1 text-sm font-medium"
                  @click="toggleSort('expenseType')"
                >
                  Expense Type
                  <component :is="getSortIcon('expenseType')" class="h-3.5 w-3.5 text-muted-foreground" />
                  <span v-if="getSortPosition('expenseType')" class="ml-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-primary/15 text-[10px] font-semibold text-primary">
                    {{ getSortPosition('expenseType') }}
                  </span>
                </button>
              </TableHead>
              <TableHead class="text-right">
                <button
                  class="inline-flex items-center justify-end gap-1 text-sm font-medium"
                  @click="toggleSort('amount')"
                >
                  Amount
                  <component :is="getSortIcon('amount')" class="h-3.5 w-3.5 text-muted-foreground" />
                  <span v-if="getSortPosition('amount')" class="ml-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-primary/15 text-[10px] font-semibold text-primary">
                    {{ getSortPosition('amount') }}
                  </span>
                </button>
              </TableHead>
              <TableHead class="text-right">
                <button
                  class="inline-flex items-center justify-end gap-1 text-sm font-medium"
                  @click="toggleSort('expenseDate')"
                >
                  Expense Date
                  <component :is="getSortIcon('expenseDate')" class="h-3.5 w-3.5 text-muted-foreground" />
                  <span v-if="getSortPosition('expenseDate')" class="ml-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-primary/15 text-[10px] font-semibold text-primary">
                    {{ getSortPosition('expenseDate') }}
                  </span>
                </button>
              </TableHead>
              <TableHead>
                <button
                  class="inline-flex items-center gap-1 text-sm font-medium"
                  @click="toggleSort('status')"
                >
                  Status
                  <component :is="getSortIcon('status')" class="h-3.5 w-3.5 text-muted-foreground" />
                  <span v-if="getSortPosition('status')" class="ml-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-primary/15 text-[10px] font-semibold text-primary">
                    {{ getSortPosition('status') }}
                  </span>
                </button>
              </TableHead>
              <TableHead class="text-right">
                <button
                  class="inline-flex items-center justify-end gap-1 text-sm font-medium"
                  @click="toggleSort('createdAt')"
                >
                  Created At
                  <component :is="getSortIcon('createdAt')" class="h-3.5 w-3.5 text-muted-foreground" />
                  <span v-if="getSortPosition('createdAt')" class="ml-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-primary/15 text-[10px] font-semibold text-primary">
                    {{ getSortPosition('createdAt') }}
                  </span>
                </button>
              </TableHead>
              <TableHead class="text-right pr-6">Actions</TableHead>
            </TableRow>
          </TableHeader>

          <TableBody>
            <template v-if="isLoading && claims.length === 0">
              <TableRow v-for="n in 5" :key="`skeleton-${n}`">
                <TableCell colspan="8" class="py-4">
                  <div class="h-4 w-full rounded bg-muted/60 animate-pulse" />
                </TableCell>
              </TableRow>
            </template>

            <TableRow v-else-if="!isLoading && claims.length === 0">
              <TableCell colspan="8" class="h-24 text-center text-muted-foreground">
                No claims found.
              </TableCell>
            </TableRow>

            <TableRow v-for="(claim, index) in claims" :key="claim.id">
              <TableCell class="text-muted-foreground">
                {{ (page - 1) * size + index + 1 }}
              </TableCell>
              <TableCell class="font-medium text-foreground">
                {{ claim.title || '—' }}
              </TableCell>
              <TableCell class="font-medium text-foreground">
                {{ claim.expenseType }}
              </TableCell>
              <TableCell class="text-right tabular-nums whitespace-nowrap">
                {{ claim.amount.toLocaleString("en-IN", { style: "currency", currency: "INR" }) }}
              </TableCell>
              <TableCell class="text-right whitespace-nowrap text-muted-foreground">
                {{ format(new Date(claim.expenseDate), "MMM d, yyyy") }}
              </TableCell>
              <TableCell>
                <StatusBadge :status="claim.status" />
              </TableCell>
              <TableCell class="text-right whitespace-nowrap text-muted-foreground">
                {{ format(new Date(claim.createdAt), "MMM d, yyyy") }}
              </TableCell>
              <TableCell class="text-right">
                <div class="flex justify-end gap-1">
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-8 w-8 p-0"
                    title="View"
                    @click="handleView(claim)"
                  >
                    <Eye class="h-4 w-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-8 w-8 p-0"
                    :disabled="!isPendingClaim(claim)"
                    :title="isPendingClaim(claim) ? 'Edit' : 'Only pending claims can be edited'"
                    @click="handleEdit(claim)"
                  >
                    <Pencil class="h-4 w-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-8 w-8 p-0"
                    title="Open conversation"
                    @click="handleOpenConversation(claim)"
                  >
                    <MessageSquare class="h-4 w-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-8 w-8 p-0 text-destructive"
                    title="Delete"
                    @click="handleDelete(claim)"
                  >
                    <Trash2 class="h-4 w-4" />
                  </Button>
                 </div>
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>

        <DataTablePagination
          v-if="totalElements > 0"
          :current-page="page"
          :total-pages="totalPages"
          :total-items="totalElements"
          :items-per-page="size"
          @page-change="(p) => (page = p)"
        />
      </div>

  </div>
</template>
