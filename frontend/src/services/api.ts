import { getAccessToken, setAccessToken, clearAccessToken } from '../lib/authToken'


import { getApiBaseUrl } from '../lib/api';
const API_BASE_URL = getApiBaseUrl();

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  name: string
  email: string
  password: string
}

// Backend returns access token + user data; refresh token is an HttpOnly cookie
export interface LoginResponse {
  accessToken: string
  expiresIn: number
  userId: string
  name: string
  email: string
  role: 'ADMIN' | 'EMPLOYEE'
}

export interface RegisterResponse {
  message: string
}

export interface ExpenseClaimResponse {
  id: string
  userId: string
  userName: string
  title: string
  expenseType: string
  amount: number
  description: string
  expenseDate: string
  receiptUrl: string | null
  status: string
  createdAt: string
  updatedAt?: string
  adminComment?: string
  reviewedBy?: string
  reviewedByName?: string
  reviewedAt?: string
  blocked?: boolean
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

export interface DayCount {
  day: string
  claims: number
}

export interface WeeklyClaimStatsResponse {
  data: DayCount[]
}

export interface DashboardStatsResponse {
  total: number
  pending: number
  approved: number
  rejected: number
  requestForReopening: number
  totalAmount: number
}

export interface UserProfileResponse {
  id: string
  name: string
  email: string
  role: 'ADMIN' | 'EMPLOYEE'
  createdAt?: string
}

export interface ClaimSummary {
  id: string
  title: string
  expenseType: string
  amount: number
  expenseDate: string
  status: string
  createdAt: string
  summary: string
}

export interface ClaimDetail {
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
  reviewedBy?: string | null
  reviewedByName?: string | null
  reviewedAt?: string | null
  blocked?: boolean
}

export interface MonthlyTotal {
  month: string
  totalAmount: number
}

export interface DashboardSummary {
  totalAmount: number
  pendingAmount: number
  approvedAmount: number
  rejectedAmount: number
  totalCount: number
  pendingCount: number
  approvedCount: number
  rejectedCount: number
  monthlyTotals: MonthlyTotal[]
}

export interface SendMessageRequest {
  recipientId?: string
  claimId: string
  message: string
}

export interface MessageResponse {
  id: string
  conversationId: string
  senderId: string
  senderName: string
  message: string
  createdAt: string
}

// --- Report types ---

export interface ReportSummary {
  totalClaims: number
  pendingClaims: number
  approvedClaims: number
  rejectedClaims: number
  reopenRequestedClaims: number
  totalAmount: number
  pendingAmount: number
  approvedAmount: number
  rejectedAmount: number
  avgApprovalTimeHours: number
  approvalRate: number
  rejectionRate: number
}

export interface TrendDataPoint {
  period: string
  claimCount: number
  totalAmount: number
  approvedCount: number
  rejectedCount: number
}

export interface CategoryBreakdown {
  category: string
  claimCount: number
  totalAmount: number
}

export interface TopClaimant {
  userId: string
  name: string
  email: string
  claimCount: number
  totalAmount: number
}

export interface ReportEmailRequest {
  email: string
  status?: string
  from?: string
  to?: string
}

export interface ReportEmailResponse {
  message: string
}

export interface ReportCsvResponse {
  blob: Blob
  filename?: string
}

export interface ApprovalTimeBucket {
  label: string
  count: number
  percent: number
}

export interface MonthComparison {
  currentCount: number
  currentAmount: number
  countDeltaPercent: number | null
  amountDeltaPercent: number | null
}

export interface AnalyticsResponse {
  pendingOver3Days: number
  pendingOver5Days: number
  pendingOver7Days: number
  oldestPendingDays: number
  approvalTimeDistribution: ApprovalTimeBucket[]
  reopenRatePercent: number
  reopenOpenOver5Days: number
  mostReopenedCategory: string
  mostReopenedCategoryCount: number
  topReopenEmployee: string
  topReopenEmployeeCount: number
  monthComparison: MonthComparison | null
}

function extractAccessToken(data: unknown): string | null {
  if (!data || typeof data !== 'object') {
    return null
  }
  const record = data as Record<string, unknown>
  const token = record.accessToken ?? record.token ?? record.access_token
  return typeof token === 'string' && token.length > 0 ? token : null
}

/**
 * Helper to parse error from backend response.
 * Backend uses ApiErrorResponse with { status, error, message, traceId, timestamp }
 * Handles empty responses gracefully (e.g., Spring Security 403 errors)
 */
async function parseErrorResponse(response: Response, fallbackMsg: string): Promise<never> {
  try {
    // Check if response has content
    const contentType = response.headers.get('content-type')
    if (!contentType?.includes('application/json')) {
      throw new Error(`${fallbackMsg} (status ${response.status})`)
    }

    const text = await response.text()
    if (!text || text.length === 0) {
      throw new Error(`${fallbackMsg} (status ${response.status})`)
    }

    const errorBody = JSON.parse(text)

    // If the backend returned field-level validation errors, build a detailed message
    if (errorBody.errors && Array.isArray(errorBody.errors) && errorBody.errors.length > 0) {
      const fieldMessages = errorBody.errors
        .map((e: { field?: string; message?: string }) => e.message || e.field)
        .filter(Boolean)
      if (fieldMessages.length > 0) {
        throw new Error(fieldMessages.join('. '))
      }
    }

    throw new Error(errorBody.message || fallbackMsg)
  } catch (e) {
    if (e instanceof Error && e.message !== fallbackMsg) {
      throw e // re-throw the parsed error message
    }
    throw new Error(`${fallbackMsg} (status ${response.status})`)
  }
}

class ApiService {
  private baseUrl: string
  private isRefreshing = false
  private refreshPromise: Promise<boolean> | null = null

  constructor() {
    this.baseUrl = API_BASE_URL
  }

  async login(request: LoginRequest): Promise<LoginResponse> {
    const data = await this.request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(request),
    }, false)
    const token = extractAccessToken(data)
    if (!token) {
      throw new Error('Login response missing access token')
    }
    return { ...data, accessToken: token }
  }

  async register(request: RegisterRequest): Promise<RegisterResponse> {
    return this.request<RegisterResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(request),
    }, false)
  }

  async adminLogin(request: LoginRequest): Promise<LoginResponse> {
    const data = await this.request<LoginResponse>('/auth/admin/login', {
      method: 'POST',
      body: JSON.stringify(request),
    }, false)
    const token = extractAccessToken(data)
    if (!token) {
      throw new Error('Login response missing access token')
    }
    return { ...data, accessToken: token }
  }

  async logout(): Promise<void> {
    try {
      await this.request<void>('/auth/logout', { method: 'POST' }, false)
    } catch {
      // Ignore logout errors - we clear local state anyway
    } finally {
      clearAccessToken()
    }
  }

  /**
   * Generic POST method for making POST requests
   */
  async post<T>(endpoint: string, body?: unknown, requireAuth = true): Promise<T> {
    return this.request<T>(endpoint, {
      method: 'POST',
      body: body ? JSON.stringify(body) : undefined,
    }, requireAuth)
  }

  async getAdminClaims(params?: {
    status?: string
    expenseType?: string
    search?: string
    minAmount?: number
    maxAmount?: number
    startDate?: string
    endDate?: string
    sortBy?: string
    sortOrder?: string
    page?: number
    size?: number
  }): Promise<PageResponse<ExpenseClaimResponse>> {
    const searchParams = new URLSearchParams()
    if (params?.status) searchParams.set('status', params.status)
    if (params?.expenseType) searchParams.set('expenseType', params.expenseType)
    if (params?.search) searchParams.set('search', params.search)
    if (params?.minAmount !== undefined && params.minAmount !== null) searchParams.set('minAmount', String(params.minAmount))
    if (params?.maxAmount !== undefined && params.maxAmount !== null) searchParams.set('maxAmount', String(params.maxAmount))
    if (params?.startDate) searchParams.set('startDate', params.startDate)
    if (params?.endDate) searchParams.set('endDate', params.endDate)
    if (params?.sortBy) searchParams.set('sortBy', params.sortBy)
    if (params?.sortOrder) searchParams.set('sortOrder', params.sortOrder)
    if (params?.page !== undefined) searchParams.set('page', String(params.page))
    if (params?.size !== undefined) searchParams.set('size', String(params.size))
    const query = searchParams.toString()
    return this.request<PageResponse<ExpenseClaimResponse>>(`/admin/claims${query ? `?${query}` : ''}`, {
      method: 'GET',
    })
  }

  async getWeeklyStats(weekOffset: number = 0): Promise<WeeklyClaimStatsResponse> {
    return this.request<WeeklyClaimStatsResponse>(`/admin/claims/weekly-stats?weekOffset=${weekOffset}`, {
      method: 'GET',
    })
  }

  async getDashboardStats(): Promise<DashboardStatsResponse> {
    return this.request<DashboardStatsResponse>('/admin/claims/stats', {
      method: 'GET',
    })
  }

  async getProfile(): Promise<UserProfileResponse> {
    return this.request<UserProfileResponse>('/users/me', {
      method: 'GET',
    })
  }

  async reviewClaim(claimId: string, payload: { status: string; adminComment?: string }): Promise<ExpenseClaimResponse> {
    return this.request<ExpenseClaimResponse>(`/admin/claims/${claimId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  }

  async sendConversationMessage(payload: SendMessageRequest): Promise<MessageResponse> {
    return this.request<MessageResponse>('/conversations/messages', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  }

  async getConversationMessages(claimId: string): Promise<MessageResponse[]> {
    return this.request<MessageResponse[]>(`/conversations/claims/${claimId}/messages`)
  }

  /**
   * Fetches my claims with pagination, sorting, and filtering
   */
  async getMyClaims(queryParams: URLSearchParams): Promise<PageResponse<ClaimSummary>> {
    return this.request<PageResponse<ClaimSummary>>(`/claims/my?${queryParams.toString()}`, {
      method: 'GET',
    })
  }

  /**
   * Fetches a single claim detail by ID
   */
  async getMyClaimById(claimId: string, etag?: string): Promise<{ data: ClaimDetail; etag?: string; status: number }> {
    const headers: Record<string, string> = {}
    if (etag) {
      headers['If-None-Match'] = etag
    }

    const token = getAccessToken()
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }

    const response = await fetch(`${this.baseUrl}/claims/my/${claimId}`, {
      headers: {
        Accept: 'application/json',
        ...headers,
      },
      credentials: 'include',
    })

    if (response.status === 304) {
      return { data: {} as ClaimDetail, etag, status: 304 }
    }

    if (!response.ok) {
      throw new Error(`Failed to fetch claim (${response.status})`)
    }

    const data = await response.json()
    const newEtag = response.headers.get('ETag') || undefined

    return { data, etag: newEtag, status: response.status }
  }

  /**
   * Fetches dashboard summary for the current user
   */
  async getMyDashboardSummary(): Promise<DashboardSummary> {
    return this.request<DashboardSummary>('/claims/my/summary', {
      method: 'GET',
    })
  }

  /**
   * Fetches recent claims for dashboard
   */
  async getMyRecentClaims(page: number = 0, size: number = 10): Promise<PageResponse<ClaimSummary>> {
    const params = new URLSearchParams()
    params.set('page', String(page))
    params.set('size', String(size))
    params.append('sortBy', 'createdAt')
    params.append('sortOrder', 'desc')

    return this.request<PageResponse<ClaimSummary>>(`/claims/my?${params.toString()}`, {
      method: 'GET',
    })
  }

  /**
   * Requests reopening of a REJECTED claim. Only the owning employee
   * can call this. Sets status to REQUEST_FOR_REOPENING.
   */
  async requestReopenClaim(claimId: string): Promise<ExpenseClaimResponse> {
    return this.request<ExpenseClaimResponse>(`/claims/my/${claimId}/request-reopen`, {
      method: 'PUT',
    })
  }

  /**
   * Exports employee's claims as CSV/Excel and sends it to their registered email.
   * Supports filtering by status, category, amount range, date range, and search term.
   */
  async exportMyClaims(params?: {
    search?: string
    status?: string
    expenseType?: string
    minAmount?: string
    maxAmount?: string
    startDate?: string
    endDate?: string
  }): Promise<{ message: string }> {
    const searchParams = new URLSearchParams()
    if (params?.search) {
      searchParams.set('search', params.search)
    }
    if (params?.status) {
      searchParams.set('status', params.status)
    }
    if (params?.expenseType) {
      searchParams.set('expenseType', params.expenseType)
    }
    if (params?.minAmount) {
      searchParams.set('minAmount', params.minAmount)
    }
    if (params?.maxAmount) {
      searchParams.set('maxAmount', params.maxAmount)
    }
    if (params?.startDate) {
      searchParams.set('startDate', params.startDate)
    }
    if (params?.endDate) {
      searchParams.set('endDate', params.endDate)
    }

    const queryString = searchParams.toString()
    const endpoint = queryString ? `/claims/my/export?${queryString}` : '/claims/my/export'

    return this.request<{ message: string }>(endpoint, {
      method: 'POST',
    })
  }

  /**
   * Fetches a receipt file as a blob URL (with JWT auth).
   * Returns an object URL + detected content type (image/pdf/etc).
   * The caller is responsible for revoking the URL via `URL.revokeObjectURL()`.
   */
  async getReceiptBlobUrl(receiptApiUrl: string): Promise<{ url: string; contentType: string }> {
    const token = getAccessToken()
    const response = await fetch(receiptApiUrl, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      credentials: 'include',
    })
    if (!response.ok) {
      throw new Error(`Failed to fetch receipt (status ${response.status})`)
    }
    const blob = await response.blob()
    const contentType = response.headers.get('content-type') || blob.type || 'application/octet-stream'
    return { url: URL.createObjectURL(blob), contentType }
  }

  // ------------------------------------------------------------------
  // Report endpoints
  // ------------------------------------------------------------------

  async getReportSummary(): Promise<ReportSummary> {
    return this.request<ReportSummary>('/admin/reports/summary', { method: 'GET' })
  }

  async getReportAnalytics(): Promise<AnalyticsResponse> {
    return this.request<AnalyticsResponse>('/admin/reports/analytics', { method: 'GET' })
  }

  async getReportTrends(months = 12): Promise<TrendDataPoint[]> {
    return this.request<TrendDataPoint[]>(`/admin/reports/trends?months=${months}`, { method: 'GET' })
  }

  async getReportCategoryBreakdown(from?: string, to?: string): Promise<CategoryBreakdown[]> {
    const params = new URLSearchParams()
    if (from) params.set('from', from)
    if (to) params.set('to', to)
    const qs = params.toString()
    return this.request<CategoryBreakdown[]>(`/admin/reports/category-breakdown${qs ? `?${qs}` : ''}`, { method: 'GET' })
  }

  async getReportTopClaimants(limit = 10, from?: string, to?: string): Promise<TopClaimant[]> {
    const params = new URLSearchParams()
    params.set('limit', String(limit))
    if (from) params.set('from', from)
    if (to) params.set('to', to)
    return this.request<TopClaimant[]>(`/admin/reports/top-claimants?${params.toString()}`, { method: 'GET' })
  }

  async exportReportCsv(status?: string, from?: string, to?: string): Promise<ReportCsvResponse> {
    const params = new URLSearchParams()
    if (status) params.set('status', status)
    if (from) params.set('from', from)
    if (to) params.set('to', to)
    const qs = params.toString()
    const { blob, headers } = await this.requestBlob(`/admin/reports/export/csv${qs ? `?${qs}` : ''}`, {
      method: 'GET',
      headers: { Accept: 'text/csv' },
    })

    const disposition = headers.get('content-disposition') || ''
    const match = disposition.match(/filename="?([^";]+)"?/i)
    return {
      blob,
      filename: match?.[1],
    }
  }

  async emailReportCsv(payload: ReportEmailRequest): Promise<ReportEmailResponse> {
    return this.request<ReportEmailResponse>('/admin/reports/email', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  }

  // ------------------------------------------------------------------
  // Universal request/refresh logic
  // ------------------------------------------------------------------

  private async request<T>(
    path: string,
    options: RequestInit = {},
    requireAuth = true,
    retry = true
  ): Promise<T> {
    const headers = new Headers(options.headers || {})

    if (!headers.has('Content-Type') && options.body) {
      headers.set('Content-Type', 'application/json')
    }

    if (requireAuth) {
      const token = getAccessToken()
      if (token) {
        headers.set('Authorization', `Bearer ${token}`)
      }
    }

    const response = await fetch(`${this.baseUrl}${path}`, {
      ...options,
      headers,
      credentials: 'include',
    })

    if ((response.status === 401 || response.status === 403) && requireAuth && retry) {
      const refreshed = await this.refreshAccessToken()
      if (refreshed) {
        return this.request<T>(path, options, requireAuth, false)
      }
      // Refresh failed — redirect to login
      clearAccessToken()
      localStorage.removeItem('user')
      window.dispatchEvent(new CustomEvent('auth:expired'))
    }

    if (!response.ok) {
      await parseErrorResponse(response, 'Request failed')
    }

    if (response.status === 204) {
      return undefined as T
    }

    return await response.json()
  }

  private async requestBlob(
    path: string,
    options: RequestInit = {},
    requireAuth = true,
    retry = true,
  ): Promise<{ blob: Blob; headers: Headers }> {
    const headers = new Headers(options.headers || {})

    if (requireAuth) {
      const token = getAccessToken()
      if (token) {
        headers.set('Authorization', `Bearer ${token}`)
      }
    }

    const response = await fetch(`${this.baseUrl}${path}`, {
      ...options,
      headers,
      credentials: 'include',
    })

    if ((response.status === 401 || response.status === 403) && requireAuth && retry) {
      const refreshed = await this.refreshAccessToken()
      if (refreshed) {
        return this.requestBlob(path, options, requireAuth, false)
      }
      clearAccessToken()
      localStorage.removeItem('user')
      window.dispatchEvent(new CustomEvent('auth:expired'))
    }

    if (!response.ok) {
      await parseErrorResponse(response, 'Request failed')
    }

    return {
      blob: await response.blob(),
      headers: response.headers,
    }
  }

  /**
   * Refreshes the access token using the HttpOnly refresh cookie.
   * Uses a mutex so that concurrent 401 responses share a single
   * refresh call instead of firing multiple /auth/refresh requests.
   */
  private async refreshAccessToken(): Promise<boolean> {
    // If a refresh is already in-flight, wait for the same result
    if (this.isRefreshing && this.refreshPromise) {
      return this.refreshPromise
    }

    this.isRefreshing = true
    this.refreshPromise = this.doRefresh()

    try {
      return await this.refreshPromise
    } finally {
      this.isRefreshing = false
      this.refreshPromise = null
    }
  }

  private async doRefresh(): Promise<boolean> {
    try {
      const response = await fetch(`${this.baseUrl}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
      })

      if (!response.ok) {
        clearAccessToken()
        localStorage.removeItem('user')
        return false
      }

      const data = (await response.json()) as LoginResponse
      const token = extractAccessToken(data)
      if (token) {
        setAccessToken(token)
        // Keep stored user data in sync after token refresh
        if (data.userId && data.role) {
          const userData = {
            id: data.userId,
            name: data.name,
            email: data.email,
            role: data.role,
          }
          localStorage.setItem('user', JSON.stringify(userData))
          // Notify the Vuex store so reactive state stays in sync
          window.dispatchEvent(new CustomEvent('auth:refreshed', {
            detail: { token, user: userData },
          }))
        }
        return true
      }

      clearAccessToken()
      localStorage.removeItem('user')
      return false
    } catch {
      clearAccessToken()
      localStorage.removeItem('user')
      return false
    }
  }

  // All requests use credentials: 'include' to send HttpOnly refresh cookie
}

export default new ApiService()
