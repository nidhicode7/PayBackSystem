<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Search,
  SlidersHorizontal,
  ArrowUpDown,
  Loader2,
  ChevronLeft,
  ChevronRight,
  CheckCheck,
  XCircle,
  Sparkles,
} from 'lucide-vue-next'
import AdminLayout from '@/components/admin/layout/AdminLayout.vue'
import StatusFilter from '@/components/admin/claims/StatusFilter.vue'
import ClaimCard from '@/components/admin/claims/ClaimCard.vue'
import ClaimDetailPanel from '@/components/admin/claims/ClaimDetailPanel.vue'
import AdminClaimsFilterPanel from '@/components/admin/claims/AdminClaimsFilterPanel.vue'
import type { AdminFilters } from '@/components/admin/claims/AdminClaimsFilterPanel.vue'
import { useToast } from '@/hooks/useToast'
import { useStore } from 'vuex'
import type { Claim, ClaimStatus } from '@/data/types'

const store = useStore()
const router = useRouter()
const { toast } = useToast()
const selectedClaim = ref<Claim | null>(null)
const isUpdating = ref(false)
const isBulkUpdating = ref(false)
const actionError = ref<string | null>(null)
const bulkActionError = ref<string | null>(null)
const showFilters = ref(false)
const showBulkActions = ref(false)
const selectedClaimIds = ref<string[]>([])
const bulkNote = ref('')
let searchDebounce: ReturnType<typeof setTimeout> | null = null

const claims = computed(() => store.state.claims.items as Claim[])
const totalPages = computed(() => store.state.claims.totalPages as number)
const totalElements = computed(() => store.state.claims.totalElements as number)
const currentPage = computed(() => store.state.claims.currentPage as number)
const pageSize = computed(() => store.state.claims.pageSize as number)
const loading = computed(() => store.state.claims.loading as boolean)
const sortBy = computed(() => store.state.claims.sortBy as string)
const sortOrder = computed(() => store.state.claims.sortOrder as 'asc' | 'desc')
const adminFilters = computed(() => store.state.claims.adminFilters as AdminFilters)

const filterStatus = computed({
  get: () => store.state.claims.filterStatus as 'all' | Claim['status'],
  set: (value) => store.dispatch('claims/setFilterStatus', value),
})

const searchQuery = ref(store.state.claims.searchQuery as string)

// Debounced search — fires server request 400ms after typing stops
watch(searchQuery, (val) => {
  if (searchDebounce) clearTimeout(searchDebounce)
  searchDebounce = setTimeout(() => {
    store.dispatch('claims/setSearchQuery', val)
  }, 400)
})

onMounted(() => {
  // Fetch the global dashboard stats first to seed all status counts
  store.dispatch('claims/fetchDashboardStats')
  // Then fetch the current page of claims
  store.dispatch('claims/fetchClaims')
})

watch(selectedClaim, () => {
  actionError.value = null
})

const isClaimBulkEligible = (claim: Claim) =>
  !claim.blocked && (claim.status === 'pending' || claim.status === 'request_for_reopening')

const selectedClaimIdSet = computed(() => new Set(selectedClaimIds.value))
const eligibleClaims = computed(() => claims.value.filter(isClaimBulkEligible))
const selectedEligibleClaims = computed(() =>
  claims.value.filter((claim) => selectedClaimIdSet.value.has(claim.id) && isClaimBulkEligible(claim)),
)
const allEligibleSelected = computed(
  () => eligibleClaims.value.length > 0 && selectedEligibleClaims.value.length === eligibleClaims.value.length,
)
const canBulkAct = computed(
  () => showBulkActions.value && selectedEligibleClaims.value.length > 0 && !isBulkUpdating.value,
)

watch(
  claims,
  (nextClaims) => {
    const idsOnPage = new Set(nextClaims.map((c) => c.id))
    selectedClaimIds.value = selectedClaimIds.value.filter((id) => idsOnPage.has(id))
    bulkActionError.value = null
  },
  { deep: true },
)

const toggleClaimSelection = (claim: Claim) => {
  if (!isClaimBulkEligible(claim)) return
  const exists = selectedClaimIdSet.value.has(claim.id)
  selectedClaimIds.value = exists
    ? selectedClaimIds.value.filter((id) => id !== claim.id)
    : [...selectedClaimIds.value, claim.id]
}

const toggleSelectAllEligible = () => {
  if (allEligibleSelected.value) {
    selectedClaimIds.value = selectedClaimIds.value.filter(
      (id) => !eligibleClaims.value.some((c) => c.id === id),
    )
    return
  }
  const next = new Set(selectedClaimIds.value)
  eligibleClaims.value.forEach((claim) => next.add(claim.id))
  selectedClaimIds.value = Array.from(next)
}

const clearBulkSelection = () => {
  selectedClaimIds.value = []
  bulkActionError.value = null
}

const toggleBulkActions = () => {
  showBulkActions.value = !showBulkActions.value
  if (!showBulkActions.value) {
    clearBulkSelection()
    bulkNote.value = ''
  }
}

// Counts for each status pill — the active tab always shows the live
// totalElements from the latest server response; other tabs show their
// last-known values (seeded from dashboard stats, then updated whenever
// the user switches to that tab).
const counts = computed(() => store.state.claims.statusCounts)

// Count of active advanced filters for the badge
const activeFilterCount = computed(() => {
  const f = adminFilters.value
  let count = 0
  if (f.expenseType && f.expenseType !== 'all') count++
  if (f.minAmount || f.maxAmount) count++
  if (f.startDate || f.endDate) count++
  return count
})

const handleNavigate = (direction: 'prev' | 'next') => {
  if (!selectedClaim.value) return
  const idx = claims.value.findIndex((c) => c.id === selectedClaim.value?.id)
  const next = direction === 'next' ? idx + 1 : idx - 1
  if (next >= 0 && next < claims.value.length) {
    selectedClaim.value = claims.value[next]
  }
}

const handleAction = async (payload: { claimId: string; status: ClaimStatus; note: string }) => {
  if (payload.status !== 'approved' && payload.status !== 'rejected') return
  if (isUpdating.value) return
  isUpdating.value = true
  actionError.value = null
  try {
    await store.dispatch('claims/updateClaimStatus', payload)
    const pendingIdx = claims.value.findIndex(
      (c) => c.id !== payload.claimId && c.status === 'pending',
    )
    if (pendingIdx >= 0) {
      selectedClaim.value = claims.value[pendingIdx]
    } else {
      selectedClaim.value = null
    }
  } catch (error) {
    actionError.value = error instanceof Error ? error.message : 'Failed to update claim. Please try again.'
  } finally {
    isUpdating.value = false
  }
}

const handleBulkAction = async (status: Extract<ClaimStatus, 'approved' | 'rejected'>) => {
  if (!canBulkAct.value) return

  const claimIds = selectedEligibleClaims.value.map((c) => c.id)
  isBulkUpdating.value = true
  bulkActionError.value = null

  try {
    const result = (await store.dispatch('claims/bulkUpdateClaimStatus', {
      claimIds,
      status,
      note: bulkNote.value,
    })) as {
      successCount: number
      failedCount: number
    }

    if (result.successCount > 0) {
      toast({
        variant: 'success',
        title: `${result.successCount} claim${result.successCount > 1 ? 's' : ''} ${status}`,
        description: status === 'approved' ? 'Bulk approval completed.' : 'Bulk rejection completed.',
      })
    }

    if (result.failedCount > 0) {
      bulkActionError.value = `${result.failedCount} claim${result.failedCount > 1 ? 's' : ''} could not be updated.`
      toast({
        variant: 'warning',
        title: 'Some claims could not be updated',
        description: 'Please try again for the failed items.',
      })
    }

    if (result.successCount > 0) {
      clearBulkSelection()
      bulkNote.value = ''
    }
  } catch (error) {
    bulkActionError.value = error instanceof Error ? error.message : 'Bulk action failed. Please try again.'
  } finally {
    isBulkUpdating.value = false
  }
}

const handleOpenConversation = (claim: Claim) => {
  router.push({
    name: 'AdminClaimConversation',
    params: { claimId: claim.id },
  })
}

const handleApplyFilters = (filters: AdminFilters) => {
  store.dispatch('claims/applyAdminFilters', filters)
}

const handleResetFilters = () => {
  store.dispatch('claims/applyAdminFilters', {
    status: 'all',
    expenseType: 'all',
    minAmount: '',
    maxAmount: '',
    startDate: '',
    endDate: '',
  })
}

const toggleSort = (field: string) => {
  if (sortBy.value === field) {
    store.dispatch('claims/setSort', {
      sortBy: field,
      sortOrder: sortOrder.value === 'asc' ? 'desc' : 'asc',
    })
  } else {
    store.dispatch('claims/setSort', { sortBy: field, sortOrder: 'desc' })
  }
}

const sortFields = [
  { label: 'Date', value: 'createdAt' },
  { label: 'Amount', value: 'amount' },
  { label: 'Expense Date', value: 'expenseDate' },
  { label: 'Title', value: 'title' },
]

// Pagination helpers
const pageNumbers = computed(() => {
  const pages: number[] = []
  const total = totalPages.value
  const current = currentPage.value

  if (total <= 7) {
    for (let i = 1; i <= total; i++) pages.push(i)
  } else {
    pages.push(1)
    if (current > 3) pages.push(-1) // ellipsis
    for (let i = Math.max(2, current - 1); i <= Math.min(total - 1, current + 1); i++) {
      pages.push(i)
    }
    if (current < total - 2) pages.push(-1) // ellipsis
    pages.push(total)
  }
  return pages
})

const goToPage = (page: number) => {
  if (page < 1 || page > totalPages.value) return
  store.dispatch('claims/setCurrentPage', page)
}
</script>

<template>
  <AdminLayout>
    <div class="space-y-5">
      <!-- Header -->
      <div class="animate-fade-in">
        <h1 class="text-3xl font-bold tracking-tight">All Claims</h1>
        <p class="text-muted-foreground mt-1">
          <template v-if="loading">Loading claims...</template>
          <template v-else>
            {{ totalElements }} claim{{ totalElements !== 1 ? 's' : '' }} found
          </template>
        </p>
      </div>

      <!-- Status Filter + Search + Sort + Filter Toggle -->
      <div
        class="flex flex-col gap-3 animate-fade-in"
        style="animation-delay: 0.1s"
      >
        <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <StatusFilter
            v-model="filterStatus"
            :counts="counts"
          />
          <div class="flex items-center gap-2">
            <!-- Search -->
            <div class="relative max-w-xs w-full">
              <Search class="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <input
                v-model="searchQuery"
                placeholder="Search claims..."
                class="pl-9 rounded-full border border-border/50 bg-secondary/30 h-10 w-full text-sm focus:ring-2 focus:ring-primary/20 focus:border-primary transition-colors"
              />
            </div>

            <!-- Filter Toggle -->
            <button
              type="button"
              class="relative h-10 w-10 rounded-full border border-border/50 bg-secondary/30 flex items-center justify-center hover:bg-secondary transition-colors"
              :class="{ 'border-primary bg-primary/5': showFilters || activeFilterCount > 0 }"
              @click="showFilters = !showFilters"
              title="Toggle advanced filters"
            >
              <SlidersHorizontal class="h-4 w-4" :class="activeFilterCount > 0 ? 'text-primary' : 'text-muted-foreground'" />
              <span
                v-if="activeFilterCount > 0"
                class="absolute -top-1 -right-1 h-4 w-4 rounded-full bg-primary text-[10px] text-primary-foreground flex items-center justify-center font-bold"
              >
                {{ activeFilterCount }}
              </span>
            </button>
          </div>
        </div>

        <!-- Advanced Filters Panel -->
        <AdminClaimsFilterPanel
          v-if="showFilters"
          :filters="adminFilters"
          @apply="handleApplyFilters"
          @reset="handleResetFilters"
        />

        <!-- Sort Controls -->
        <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div class="flex items-center gap-2 text-sm">
            <ArrowUpDown class="h-3.5 w-3.5 text-muted-foreground" />
            <span class="text-muted-foreground text-xs">Sort:</span>
            <button
              v-for="sf in sortFields"
              :key="sf.value"
              type="button"
              class="px-2.5 py-1 rounded-full text-xs font-medium transition-all"
              :class="sortBy === sf.value
                ? 'bg-primary/10 text-primary border border-primary/20'
                : 'text-muted-foreground hover:text-foreground hover:bg-secondary'"
              @click="toggleSort(sf.value)"
            >
              {{ sf.label }}
              <span v-if="sortBy === sf.value" class="ml-0.5">
                {{ sortOrder === 'asc' ? '↑' : '↓' }}
              </span>
            </button>
          </div>

          <button
            v-if="claims.length > 0"
            type="button"
            class="inline-flex h-9 items-center gap-2 rounded-full border px-3 text-xs font-semibold transition-all"
            :class="showBulkActions
              ? 'border-primary/40 bg-primary/10 text-primary'
              : 'border-border/60 bg-secondary/40 text-muted-foreground hover:text-foreground hover:bg-secondary'"
            @click="toggleBulkActions"
          >
            <Sparkles class="h-3.5 w-3.5" />
            {{ showBulkActions ? 'Hide bulk actions' : 'Show bulk actions' }}
          </button>
        </div>
      </div>

      <!-- Loading State -->
      <div v-if="loading" class="flex items-center justify-center py-20">
        <Loader2 class="h-8 w-8 animate-spin text-primary" />
      </div>

      <!-- Claims List -->
      <div v-else class="space-y-3">
        <div
          v-if="claims.length > 0 && showBulkActions"
          class="rounded-2xl border border-primary/20 bg-gradient-to-r from-primary/5 via-card to-card p-4 sm:p-5 animate-fade-in"
        >
          <div class="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
            <div class="flex items-start gap-3">
              <div class="mt-0.5 rounded-xl bg-primary/10 p-2 text-primary">
                <Sparkles class="h-4 w-4" />
              </div>
              <div class="space-y-1">
                <div class="flex flex-wrap items-center gap-2">
                  <h3 class="text-sm font-semibold">Bulk actions</h3>
                  <span class="rounded-full border border-border/60 bg-secondary/50 px-2 py-0.5 text-[11px] text-muted-foreground">
                    {{ selectedEligibleClaims.length }} selected
                  </span>
                  <span class="rounded-full border border-border/60 bg-secondary/50 px-2 py-0.5 text-[11px] text-muted-foreground">
                    {{ eligibleClaims.length }} eligible on this page
                  </span>
                </div>
                <p class="text-xs text-muted-foreground">
                  You can bulk update only pending or reopen-requested claims.
                </p>
              </div>
            </div>

            <div class="flex flex-wrap items-center gap-2">
              <button
                type="button"
                class="h-9 rounded-lg border border-border/60 bg-secondary/40 px-3 text-xs font-medium hover:bg-secondary transition-colors"
                @click="toggleSelectAllEligible"
              >
                {{ allEligibleSelected ? 'Unselect eligible' : 'Select eligible' }}
              </button>
              <button
                type="button"
                class="h-9 rounded-lg border border-border/60 bg-secondary/40 px-3 text-xs font-medium hover:bg-secondary transition-colors"
                @click="clearBulkSelection"
                :disabled="selectedClaimIds.length === 0"
              >
                Clear selection
              </button>
            </div>
          </div>

          <div class="mt-4 flex flex-col gap-3 xl:flex-row xl:items-center">
            <textarea
              v-model="bulkNote"
              class="min-h-[44px] w-full xl:flex-1 resize-none rounded-xl border border-border/60 bg-card/80 px-3 py-2 text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/20"
              placeholder="Optional note for all selected claims..."
              :disabled="isBulkUpdating"
            />
            <div class="flex items-center gap-2">
              <button
                type="button"
                class="inline-flex h-11 items-center gap-2 rounded-xl bg-success px-4 text-sm font-semibold text-success-foreground shadow-sm transition-all hover:bg-success/90 disabled:pointer-events-none disabled:opacity-60"
                :disabled="!canBulkAct"
                @click="handleBulkAction('approved')"
              >
                <CheckCheck class="h-4 w-4" />
                <span>{{ isBulkUpdating ? 'Updating...' : 'Approve selected' }}</span>
              </button>
              <button
                type="button"
                class="inline-flex h-11 items-center gap-2 rounded-xl bg-destructive px-4 text-sm font-semibold text-white shadow-sm transition-all hover:bg-destructive/90 disabled:pointer-events-none disabled:opacity-60"
                :disabled="!canBulkAct"
                @click="handleBulkAction('rejected')"
              >
                <XCircle class="h-4 w-4" />
                <span>{{ isBulkUpdating ? 'Updating...' : 'Reject selected' }}</span>
              </button>
            </div>
          </div>

          <p v-if="bulkActionError" class="mt-2 text-xs text-destructive">
            {{ bulkActionError }}
          </p>
        </div>

        <div v-if="claims.length === 0" class="flex flex-col items-center justify-center py-20 text-center animate-fade-in">
          <div class="h-16 w-16 rounded-full bg-secondary flex items-center justify-center mb-4">
            <Search class="h-6 w-6 text-muted-foreground" />
          </div>
          <h3 class="font-semibold text-lg">No claims found</h3>
          <p class="text-muted-foreground text-sm mt-1">Try adjusting your filters or search query.</p>
        </div>
        <ClaimCard
          v-else
          v-for="(claim, i) in claims"
          :key="claim.id"
          :claim="claim"
          :is-selected="selectedClaim?.id === claim.id"
          :show-bulk-selection="showBulkActions"
          :is-bulk-selectable="isClaimBulkEligible(claim)"
          :is-bulk-selected="selectedClaimIdSet.has(claim.id)"
          @select="selectedClaim = claim"
          @toggle-bulk-select="toggleClaimSelection(claim)"
          @conversation="handleOpenConversation(claim)"
          :style="{ animationDelay: `${i * 0.05}s` }"
        />
      </div>

      <!-- Pagination -->
      <div v-if="!loading && totalPages > 1" class="animate-fade-in" style="animation-delay: 0.3s">
        <div class="flex items-center justify-between">
          <!-- Page info -->
          <p class="text-sm text-muted-foreground">
            Page {{ currentPage }} of {{ totalPages }}
            <span class="hidden sm:inline">
              · {{ totalElements }} total
            </span>
          </p>

          <!-- Page controls -->
          <div class="flex items-center gap-1">
            <button
              type="button"
              class="h-9 w-9 rounded-full flex items-center justify-center border text-sm transition-colors"
              :class="currentPage === 1 ? 'pointer-events-none opacity-40' : 'hover:bg-secondary'"
              @click="goToPage(currentPage - 1)"
            >
              <ChevronLeft class="h-4 w-4" />
            </button>

            <template v-for="(page, idx) in pageNumbers" :key="idx">
              <span v-if="page === -1" class="px-1 text-muted-foreground">…</span>
              <button
                v-else
                type="button"
                class="h-9 w-9 rounded-full text-sm font-medium transition-colors"
                :class="page === currentPage ? 'bg-primary text-primary-foreground' : 'hover:bg-secondary'"
                @click="goToPage(page)"
              >
                {{ page }}
              </button>
            </template>

            <button
              type="button"
              class="h-9 w-9 rounded-full flex items-center justify-center border text-sm transition-colors"
              :class="currentPage === totalPages ? 'pointer-events-none opacity-40' : 'hover:bg-secondary'"
              @click="goToPage(currentPage + 1)"
            >
              <ChevronRight class="h-4 w-4" />
            </button>
          </div>

          <!-- Page size -->
          <div class="flex items-center gap-2">
            <span class="text-xs text-muted-foreground hidden sm:inline">Per page:</span>
            <select
              :value="pageSize"
              @change="store.dispatch('claims/setPageSize', Number(($event.target as HTMLSelectElement).value))"
              class="h-8 border border-border/50 rounded-lg px-2 bg-secondary/30 text-xs text-foreground"
            >
              <option :value="6">6</option>
              <option :value="10">10</option>
              <option :value="20">20</option>
              <option :value="50">50</option>
            </select>
          </div>
        </div>
      </div>
    </div>

    <ClaimDetailPanel
      :claim="selectedClaim"
      :is-updating="isUpdating"
      :action-error="actionError"
      @close="selectedClaim = null"
      @action="handleAction"
      @navigate="handleNavigate"
    />
  </AdminLayout>
</template>
