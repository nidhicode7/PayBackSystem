import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import AdminReports from '@/views/AdminReports.vue'
import apiService from '@/services/api'

jest.mock('@/services/api', () => ({
  __esModule: true,
  default: {
    getReportSummary: jest.fn(),
    getReportTrends: jest.fn(),
    getReportCategoryBreakdown: jest.fn(),
    getReportTopClaimants: jest.fn(),
    getReportAnalytics: jest.fn(),
    exportReportCsv: jest.fn(),
    emailReportCsv: jest.fn(),
  },
}))

const flush = async () => {
  await Promise.resolve()
  await nextTick()
}

describe('AdminReports.vue', () => {
  const mockedApi = apiService as jest.Mocked<typeof apiService>

  beforeEach(() => {
    mockedApi.getReportSummary.mockResolvedValue({
      totalClaims: 20,
      pendingClaims: 4,
      approvedClaims: 12,
      rejectedClaims: 3,
      reopenRequestedClaims: 1,
      totalAmount: 120000,
      pendingAmount: 14000,
      approvedAmount: 93000,
      rejectedAmount: 13000,
      avgApprovalTimeHours: 31,
      approvalRate: 60,
      rejectionRate: 15,
    })
    mockedApi.getReportTrends.mockResolvedValue([
      { period: 'Jan 2026', claimCount: 3, totalAmount: 15000, approvedCount: 2, rejectedCount: 1 },
      { period: 'Feb 2026', claimCount: 4, totalAmount: 22000, approvedCount: 3, rejectedCount: 1 },
    ])
    mockedApi.getReportCategoryBreakdown.mockResolvedValue([
      { category: 'TRAVEL', claimCount: 4, totalAmount: 30000 },
    ])
    mockedApi.getReportTopClaimants.mockResolvedValue([
      { userId: 'u-1', name: 'Test User', email: 'test@company.com', claimCount: 2, totalAmount: 10000 },
    ])
    mockedApi.getReportAnalytics.mockResolvedValue({
      pendingOver3Days: 1,
      pendingOver5Days: 0,
      pendingOver7Days: 0,
      oldestPendingDays: 4,
      approvalTimeDistribution: [
        { label: '< 24h', count: 4, percent: 40 },
        { label: '1-3 days', count: 3, percent: 30 },
        { label: '3-7 days', count: 2, percent: 20 },
        { label: '> 7 days', count: 1, percent: 10 },
      ],
      reopenRatePercent: 5,
      reopenOpenOver5Days: 0,
      mostReopenedCategory: 'TRAVEL',
      mostReopenedCategoryCount: 1,
      topReopenEmployee: 'Test User',
      topReopenEmployeeCount: 1,
      monthComparison: null,
    })
  })

  afterEach(() => {
    jest.clearAllMocks()
  })

  it('loads all report datasets on mount', async () => {
    const wrapper = mount(AdminReports)
    await flush()

    expect(wrapper.exists()).toBe(true)
    expect(mockedApi.getReportSummary).toHaveBeenCalledTimes(1)
    expect(mockedApi.getReportTrends).toHaveBeenCalledWith(12)
    expect(mockedApi.getReportCategoryBreakdown).toHaveBeenCalledTimes(1)
    expect(mockedApi.getReportTopClaimants).toHaveBeenCalledWith(10)
    expect(mockedApi.getReportAnalytics).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('Comprehensive analytics & insights across all expense claims.')
  })

  it('refreshes trends when period selection changes', async () => {
    const wrapper = mount(AdminReports)
    await flush()

    const periodSelect = wrapper.findAll('select').find((select) =>
      select.text().includes('6 months') && select.text().includes('12 months'),
    )
    expect(periodSelect).toBeTruthy()

    await periodSelect!.setValue('6')
    await flush()

    expect(mockedApi.getReportTrends).toHaveBeenCalledWith(6)
  })
})
