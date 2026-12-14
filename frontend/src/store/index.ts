import { createStore } from 'vuex'
import apiService, { type ExpenseClaimResponse } from '../services/api'
import { getAccessToken, setAccessToken, clearAccessToken } from '../lib/authToken'
import { startRefreshTimer, stopRefreshTimer } from '../lib/tokenRefreshManager'
import { getApiBaseUrl } from '../lib/api'
import { type Claim, type ClaimStatus } from '../data/types'

export interface User {
  id: string
  name: string
  email: string
  role: 'ADMIN' | 'EMPLOYEE'
}

interface AuthState {
  token: string | null
  user: User | null
  selectedRole: 'ADMIN' | 'EMPLOYEE'
  profileLoaded: boolean
}

interface DashboardStats {
  total: number
  pending: number
  approved: number
  rejected: number
  request_for_reopening?: number
  totalAmount: number
}

interface AdminFilters {
  status: ClaimStatus | 'all'
  expenseType: string
  minAmount: string
  maxAmount: string
  startDate: string
  endDate: string
}

interface StatusCounts {
  total: number
  pending: number
  approved: number
  rejected: number
  request_for_reopening: number
}

interface ClaimsState {
  items: Claim[]
  filterStatus: ClaimStatus | 'all'
  searchQuery: string
  currentPage: number
  pageSize: number
  totalElements: number
  totalPages: number
  sortBy: string
  sortOrder: 'asc' | 'desc'
  adminFilters: AdminFilters
  /** Tracks the count shown on each status pill — updated per-status on every fetch */
  statusCounts: StatusCounts
  selectedClaimId: string | null
  weekOffset: number
  weeklyStatsData: { day: string; claims: number }[] | null
  dashboardStats: DashboardStats | null
  loading: boolean
}

export interface RootState {
  auth: AuthState
  claims: ClaimsState
}

const authModule = {
  namespaced: true,
  state: (): AuthState => ({
    token: getAccessToken(),
    user: localStorage.getItem('user') ? JSON.parse(localStorage.getItem('user') || '{}') : null,
    selectedRole: 'EMPLOYEE',
    profileLoaded: false,
  }),
  getters: {
    isAuthenticated: (state: AuthState) => !!state.token && !!state.user,
    role: (state: AuthState) => state.user?.role ?? null,
    profileLoaded: (state: AuthState) => state.profileLoaded,
  },
  mutations: {
    SET_AUTH(state: AuthState, payload: { token: string; user: User }) {
      state.token = payload.token
      state.user = payload.user
      // Start proactive token refresh when auth is set
      startRefreshTimer(payload.token)
    },
    CLEAR_AUTH(state: AuthState) {
      state.token = null
      state.user = null
      state.selectedRole = 'EMPLOYEE'
      state.profileLoaded = false
      // Stop refresh timer on logout
      stopRefreshTimer()
    },
    SET_PROFILE(state: AuthState, profile: User) {
      state.user = profile
      state.profileLoaded = true
      localStorage.setItem('user', JSON.stringify(profile))
    },
    SET_SELECTED_ROLE(state: AuthState, role: 'ADMIN' | 'EMPLOYEE') {
      state.selectedRole = role
    },
  },
  actions: {
    async login(
      { commit, state }: { commit: (type: string, payload?: unknown) => void; state: AuthState },
      payload: { email: string; password: string; role?: 'ADMIN' | 'EMPLOYEE' },
    ) {
      const role = payload.role ?? state.selectedRole
      const response =
        role === 'ADMIN'
          ? await apiService.adminLogin({ email: payload.email, password: payload.password })
          : await apiService.login({ email: payload.email, password: payload.password })

      const user: User = {
        id: response.userId,
        name: response.name,
        email: response.email,
        role: response.role,
      }

      setAccessToken(response.accessToken)
      localStorage.setItem('user', JSON.stringify(user))
      commit('SET_AUTH', { token: response.accessToken, user })
      return user
    },
    setAuth(
      { commit }: { commit: (type: string, payload?: unknown) => void },
      payload: { token: string; user: User },
    ) {
      setAccessToken(payload.token)
      localStorage.setItem('user', JSON.stringify(payload.user))
      commit('SET_AUTH', payload)
    },
    async logout({ commit }: { commit: (type: string, payload?: unknown) => void }) {
      await apiService.logout()
      clearAccessToken()
      localStorage.removeItem('user')
      commit('CLEAR_AUTH')
    },
    setSelectedRole(
      { commit }: { commit: (type: string, payload?: unknown) => void },
      role: 'ADMIN' | 'EMPLOYEE',
    ) {
      commit('SET_SELECTED_ROLE', role)
    },
    async fetchProfile(
      { commit, state }: { commit: (type: string, payload?: unknown) => void; state: AuthState },
    ) {
      // Skip if already loaded in this session
      if (state.profileLoaded) return
      try {
        const profile = await apiService.getProfile()
        commit('SET_PROFILE', {
          id: profile.id,
          name: profile.name,
          email: profile.email,
          role: profile.role,
        })
      } catch (error) {
        console.warn('Failed to fetch user profile.', error)
      }
    },
  },
}

const mapExpenseTypeToCategory = (value: string): Claim['category'] => {
  const normalized = value.toLowerCase()
  if (normalized.includes('travel')) return 'travel'
  if (normalized.includes('meal')) return 'meals'
  if (normalized.includes('supply')) return 'supplies'
  if (normalized.includes('software')) return 'software'
  if (normalized.includes('equip')) return 'equipment'
  if (normalized.includes('training')) return 'training'
  return 'other'
}

const avatarFromName = (name: string) =>
  `https://api.dicebear.com/7.x/initials/svg?seed=${encodeURIComponent(name)}&backgroundColor=e0e7ff&textColor=3730a3`

const mapAdminClaim = (dto: ExpenseClaimResponse): Claim => ({
  id: dto.id,
  employeeId: dto.userId,
  employeeName: dto.userName,
  employeeAvatar: avatarFromName(dto.userName || 'User'),
  employeeEmail: '',
  title: dto.title || dto.expenseType,
  description: dto.description,
  category: mapExpenseTypeToCategory(dto.expenseType),
  amount: Number(dto.amount),
  currency: 'USD',
  status: dto.status.toLowerCase() as ClaimStatus,
  submittedAt: dto.createdAt,
  reviewedAt: dto.reviewedAt,
  reviewNote: dto.adminComment,
  receiptUrl: dto.receiptUrl ? `${getApiBaseUrl()}${dto.receiptUrl}` : '',
  blocked: dto.blocked ?? false,
})

const claimsModule = {
  namespaced: true,
  state: (): ClaimsState => ({
    items: [],
    filterStatus: 'all',
    searchQuery: '',
    currentPage: 1,
    pageSize: 10,
    totalElements: 0,
    totalPages: 1,
    sortBy: 'createdAt',
    sortOrder: 'desc',
    adminFilters: {
      status: 'all',
      expenseType: 'all',
      minAmount: '',
      maxAmount: '',
      startDate: '',
      endDate: '',
    },
    statusCounts: {
      total: 0,
      pending: 0,
      approved: 0,
      rejected: 0,
      request_for_reopening: 0,
    },
    selectedClaimId: null,
    weekOffset: 0,
    weeklyStatsData: null,
    dashboardStats: null,
    loading: false,
  }),
  getters: {
    filteredClaims: (state: ClaimsState) => {
      // Server-side filtering — items already come filtered from the API
      return state.items
    },
    totalPages: (state: ClaimsState) => state.totalPages,
    paginatedClaims: (state: ClaimsState) => {
      // Server-side pagination — items are already the current page
      return state.items
    },
    pendingClaims: (state: ClaimsState) =>
      state.items.filter((c) => c.status === 'pending' || c.status === 'request_for_reopening'),
    stats: (state: ClaimsState) => {
      // Prefer API-sourced dashboard stats when available
      if (state.dashboardStats) {
        return state.dashboardStats
      }
      // Client-side fallback from loaded items
      return {
        total: state.items.length,
        pending: state.items.filter((c) => c.status === 'pending').length,
        approved: state.items.filter((c) => c.status === 'approved').length,
        rejected: state.items.filter((c) => c.status === 'rejected').length,
        request_for_reopening: state.items.filter((c) => c.status === 'request_for_reopening').length,
        totalAmount: state.items.reduce((sum, c) => sum + c.amount, 0),
      }
    },
    sparklineData: (state: ClaimsState) => {
      // Prefer API-sourced weekly stats when available
      if (state.weeklyStatsData) {
        return state.weeklyStatsData
      }
      // Client-side fallback
      const days = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
      const now = new Date()
      const startOfWeek = (date: Date) => {
        const d = new Date(date)
        const day = (d.getDay() + 6) % 7
        d.setDate(d.getDate() - day)
        d.setHours(0, 0, 0, 0)
        return d
      }
      const weekStart = startOfWeek(now)
      if (state.weekOffset > 0) {
        weekStart.setDate(weekStart.getDate() - state.weekOffset * 7)
      }
      const weekEnd = new Date(weekStart)
      weekEnd.setDate(weekEnd.getDate() + 7)

      const buckets = days.map(() => 0)
      state.items.forEach((claim) => {
        const date = new Date(claim.submittedAt)
        if (date >= weekStart && date < weekEnd) {
          const index = (date.getDay() + 6) % 7
          buckets[index] += 1
        }
      })

      return days.map((day, i) => ({ day, claims: buckets[i] }))
    },
  },
  mutations: {
    SET_CLAIMS(state: ClaimsState, payload: { claims: Claim[]; totalElements: number; totalPages: number }) {
      state.items = payload.claims
      state.totalElements = payload.totalElements
      state.totalPages = Math.max(1, payload.totalPages)
    },
    SET_LOADING(state: ClaimsState, loading: boolean) {
      state.loading = loading
    },
    UPDATE_CLAIM_STATUS(
      state: ClaimsState,
      payload: { claimId: string; status: ClaimStatus; note: string; reviewedAt?: string },
    ) {
      state.items = state.items.map((c) =>
        c.id === payload.claimId
          ? {
              ...c,
              status: payload.status,
              reviewedAt: payload.reviewedAt ?? new Date().toISOString(),
              reviewNote: payload.note,
            }
          : c,
      )
    },
    UPDATE_CLAIMS_STATUS_BULK(
      state: ClaimsState,
      payload: { claimIds: string[]; status: ClaimStatus; note: string; reviewedAt?: string },
    ) {
      const claimIdSet = new Set(payload.claimIds)
      const reviewedAt = payload.reviewedAt ?? new Date().toISOString()
      state.items = state.items.map((c) =>
        claimIdSet.has(c.id)
          ? {
              ...c,
              status: payload.status,
              reviewedAt,
              reviewNote: payload.note,
            }
          : c,
      )
    },
    SET_FILTER_STATUS(state: ClaimsState, status: ClaimStatus | 'all') {
      state.filterStatus = status
    },
    SET_SEARCH_QUERY(state: ClaimsState, query: string) {
      state.searchQuery = query
    },
    SET_CURRENT_PAGE(state: ClaimsState, page: number) {
      state.currentPage = page
    },
    SET_SELECTED_CLAIM_ID(state: ClaimsState, claimId: string | null) {
      state.selectedClaimId = claimId
    },
    SET_SORT(state: ClaimsState, payload: { sortBy: string; sortOrder: 'asc' | 'desc' }) {
      state.sortBy = payload.sortBy
      state.sortOrder = payload.sortOrder
    },
    SET_ADMIN_FILTERS(state: ClaimsState, filters: AdminFilters) {
      state.adminFilters = filters
    },
    SET_PAGE_SIZE(state: ClaimsState, size: number) {
      state.pageSize = size
    },
    SET_STATUS_COUNT(state: ClaimsState, payload: { key: keyof StatusCounts; count: number }) {
      state.statusCounts[payload.key] = payload.count
    },
    SET_ALL_STATUS_COUNTS(state: ClaimsState, counts: StatusCounts) {
      state.statusCounts = counts
    },
    SET_WEEK_OFFSET(state: ClaimsState, offset: number) {
      state.weekOffset = offset
      state.weeklyStatsData = null // clear cached API data so it re-fetches
    },
    SET_SPARKLINE_DATA(state: ClaimsState, data: { day: string; claims: number }[]) {
      state.weeklyStatsData = data
    },
    SET_DASHBOARD_STATS(state: ClaimsState, stats: DashboardStats) {
      state.dashboardStats = stats
    },
  },
  actions: {
    async fetchClaims({ commit, state }: { commit: (type: string, payload?: unknown) => void; state: ClaimsState }) {
      commit('SET_LOADING', true)
      try {
        const params: Record<string, unknown> = {
          page: state.currentPage - 1, // backend is 0-indexed
          size: state.pageSize,
          sortBy: state.sortBy,
          sortOrder: state.sortOrder,
        }

        // Status filter
        if (state.filterStatus !== 'all') {
          params.status = state.filterStatus.toUpperCase()
        }

        // Search
        if (state.searchQuery.trim()) {
          params.search = state.searchQuery.trim()
        }

        // Advanced filters
        const af = state.adminFilters
        if (af.expenseType && af.expenseType !== 'all') {
          params.expenseType = af.expenseType
        }
        if (af.minAmount && !isNaN(Number(af.minAmount))) {
          params.minAmount = Number(af.minAmount)
        }
        if (af.maxAmount && !isNaN(Number(af.maxAmount))) {
          params.maxAmount = Number(af.maxAmount)
        }
        if (af.startDate) {
          params.startDate = af.startDate
        }
        if (af.endDate) {
          params.endDate = af.endDate
        }

        const response = await apiService.getAdminClaims(params as Parameters<typeof apiService.getAdminClaims>[0])
        const claims = response.content.map(mapAdminClaim)
        commit('SET_CLAIMS', {
          claims,
          totalElements: response.totalElements,
          totalPages: response.totalPages,
        })

        // Update the count badge for the currently active status tab
        const countKey: keyof StatusCounts = state.filterStatus === 'all' ? 'total' : state.filterStatus
        commit('SET_STATUS_COUNT', { key: countKey, count: response.totalElements })
      } catch (error) {
        console.warn('Failed to fetch claims.', error)
      } finally {
        commit('SET_LOADING', false)
      }
    },
    /**
     * Fetches ALL pending + reopen-requested claims in one shot for Focus Review mode.
     * Uses a large page size so the admin can review every pending claim without pagination.
     */
    async fetchAllPendingClaims({ commit }: { commit: (type: string, payload?: unknown) => void }) {
      commit('SET_LOADING', true)
      try {
        const response = await apiService.getAdminClaims({
          status: 'PENDING',
          page: 0,
          size: 100,
          sortBy: 'createdAt',
          sortOrder: 'ASC',
        })
        // Also fetch reopen-requested claims
        const reopenResponse = await apiService.getAdminClaims({
          status: 'REQUEST_FOR_REOPENING',
          page: 0,
          size: 100,
          sortBy: 'createdAt',
          sortOrder: 'ASC',
        })
        const allClaims = [
          ...response.content.map(mapAdminClaim),
          ...reopenResponse.content.map(mapAdminClaim),
        ]
        commit('SET_CLAIMS', {
          claims: allClaims,
          totalElements: allClaims.length,
          totalPages: 1,
        })
      } catch (error) {
        console.warn('Failed to fetch pending claims for focus review.', error)
      } finally {
        commit('SET_LOADING', false)
      }
    },
    async fetchWeeklyStats(
      { commit, state }: { commit: (type: string, payload?: unknown) => void; state: ClaimsState },
    ) {
      try {
        const response = await apiService.getWeeklyStats(state.weekOffset)
        commit('SET_SPARKLINE_DATA', response.data)
      } catch (error) {
        console.warn('Failed to fetch weekly stats, using client-side fallback.', error)
      }
    },
    async fetchDashboardStats({ commit }: { commit: (type: string, payload?: unknown) => void }) {
      try {
        const response = await apiService.getDashboardStats()
        commit('SET_DASHBOARD_STATS', {
          total: response.total,
          pending: response.pending,
          approved: response.approved,
          rejected: response.rejected,
          request_for_reopening: response.requestForReopening,
          totalAmount: response.totalAmount,
        })
        // Seed the status pill counts from the global dashboard stats
        commit('SET_ALL_STATUS_COUNTS', {
          total: response.total,
          pending: response.pending,
          approved: response.approved,
          rejected: response.rejected,
          request_for_reopening: response.requestForReopening,
        })
      } catch (error) {
        console.warn('Failed to fetch dashboard stats, using client-side fallback.', error)
      }
    },
    async updateClaimStatus(
      {
        commit,
        dispatch,
      }: {
        commit: (type: string, payload?: unknown) => void
        dispatch: (type: string, payload?: unknown) => Promise<unknown>
      },
      payload: { claimId: string; status: ClaimStatus; note: string },
    ) {
      try {
        const updated = await apiService.reviewClaim(payload.claimId, {
          status: payload.status.toUpperCase(),
          adminComment: payload.note,
        })
        commit('UPDATE_CLAIM_STATUS', {
          claimId: payload.claimId,
          status: updated.status.toLowerCase() as ClaimStatus,
          note: updated.adminComment ?? payload.note,
          reviewedAt: updated.reviewedAt,
        })
        // Refresh dashboard stats so numbers reflect the latest decision
        dispatch('fetchDashboardStats').catch((error) => {
          console.warn('Failed to refresh dashboard stats.', error)
        })
        dispatch('fetchWeeklyStats').catch((error) => {
          console.warn('Failed to refresh weekly stats.', error)
        })
        // Re-fetch the current page so the active tab's count stays accurate
        dispatch('fetchClaims').catch((error) => {
          console.warn('Failed to refresh claims list.', error)
        })
        return updated
      } catch (error) {
        console.warn('Failed to update claim status.', error)
        throw error
      }
    },
    async bulkUpdateClaimStatus(
      {
        commit,
        dispatch,
      }: {
        commit: (type: string, payload?: unknown) => void
        dispatch: (type: string, payload?: unknown) => Promise<unknown>
      },
      payload: { claimIds: string[]; status: ClaimStatus; note: string },
    ) {
      const claimIds = payload.claimIds.filter(Boolean)
      if (claimIds.length === 0) {
        return { successCount: 0, failedCount: 0, failures: [] as { claimId: string; error: unknown }[] }
      }

      const reviewPromises = claimIds.map((claimId) =>
        apiService.reviewClaim(claimId, {
          status: payload.status.toUpperCase(),
          adminComment: payload.note,
        }),
      )
      const settledResults = await Promise.allSettled(reviewPromises)

      const failures: { claimId: string; error: unknown }[] = []
      const updatedClaims: ExpenseClaimResponse[] = []

      settledResults.forEach((result, index) => {
        if (result.status === 'fulfilled') {
          updatedClaims.push(result.value)
          return
        }
        failures.push({ claimId: claimIds[index], error: result.reason })
      })

      const succeededClaimIds = updatedClaims.map((c) => c.id)
      if (succeededClaimIds.length > 0) {
        const reviewedAt = updatedClaims[0]?.reviewedAt
        commit('UPDATE_CLAIMS_STATUS_BULK', {
          claimIds: succeededClaimIds,
          status: payload.status,
          note: payload.note,
          reviewedAt,
        })
      }

      // Refresh all cards/counters once after the batch, not per claim
      dispatch('fetchDashboardStats').catch((error) => {
        console.warn('Failed to refresh dashboard stats.', error)
      })
      dispatch('fetchWeeklyStats').catch((error) => {
        console.warn('Failed to refresh weekly stats.', error)
      })
      dispatch('fetchClaims').catch((error) => {
        console.warn('Failed to refresh claims list.', error)
      })

      return {
        successCount: succeededClaimIds.length,
        failedCount: failures.length,
        failures,
      }
    },
    setFilterStatus(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      status: ClaimStatus | 'all',
    ) {
      commit('SET_FILTER_STATUS', status)
      commit('SET_CURRENT_PAGE', 1)
      dispatch('fetchClaims')
    },
    setSearchQuery(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      query: string,
    ) {
      commit('SET_SEARCH_QUERY', query)
      commit('SET_CURRENT_PAGE', 1)
      dispatch('fetchClaims')
    },
    setCurrentPage(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      page: number,
    ) {
      commit('SET_CURRENT_PAGE', page)
      dispatch('fetchClaims')
    },
    setSelectedClaimId(
      { commit }: { commit: (type: string, payload?: unknown) => void },
      claimId: string | null,
    ) {
      commit('SET_SELECTED_CLAIM_ID', claimId)
    },
    setWeekOffset(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      offset: number,
    ) {
      commit('SET_WEEK_OFFSET', offset)
      dispatch('fetchWeeklyStats')
    },
    applyAdminFilters(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      filters: AdminFilters,
    ) {
      commit('SET_ADMIN_FILTERS', filters)
      commit('SET_CURRENT_PAGE', 1)
      dispatch('fetchClaims')
    },
    setSort(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      payload: { sortBy: string; sortOrder: 'asc' | 'desc' },
    ) {
      commit('SET_SORT', payload)
      commit('SET_CURRENT_PAGE', 1)
      dispatch('fetchClaims')
    },
    setPageSize(
      { commit, dispatch }: { commit: (type: string, payload?: unknown) => void; dispatch: (type: string, payload?: unknown) => Promise<unknown> },
      size: number,
    ) {
      commit('SET_PAGE_SIZE', size)
      commit('SET_CURRENT_PAGE', 1)
      dispatch('fetchClaims')
    },
  },
}

const store = createStore<RootState>({
  modules: {
    auth: authModule,
    claims: claimsModule,
  },
})

// ---------------------------------------------------------------------------
// Listen for silent token refresh / expiry events from ApiService
// ---------------------------------------------------------------------------
window.addEventListener('auth:refreshed', ((event: CustomEvent) => {
  const { token, user } = event.detail as { token: string; user: User }
  setAccessToken(token)
  store.commit('auth/SET_AUTH', { token, user })
}) as EventListener)

window.addEventListener('auth:expired', (() => {
  clearAccessToken()
  localStorage.removeItem('user')
  store.commit('auth/CLEAR_AUTH')
  // Navigate to login — use replace so user can't "back" into an expired page
  const currentPath = window.location.pathname
  if (currentPath !== '/login' && currentPath !== '/register' && currentPath !== '/') {
    window.location.href = '/login'
  }
}) as EventListener)

export default store
