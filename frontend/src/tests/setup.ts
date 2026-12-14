class MockIntersectionObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

globalThis.IntersectionObserver = MockIntersectionObserver as unknown as typeof IntersectionObserver

const mockRoute = {
  path: '/',
  fullPath: '/',
  name: 'Dashboard',
  params: {},
  query: {},
  hash: '',
}

const mockRouter = {
  push: jest.fn(),
  replace: jest.fn(),
  back: jest.fn(),
  currentRoute: { value: mockRoute },
}

const mockStore = {
  state: {
    auth: {
      user: {
        id: 'u-1',
        name: 'Test User',
        role: 'EMPLOYEE',
      },
    },
    claims: {
      items: [],
      pendingClaims: [],
      totalPages: 1,
      totalElements: 0,
      currentPage: 0,
      pageSize: 10,
      loading: false,
      sortBy: 'submittedAt',
      sortOrder: 'desc',
      adminFilters: {
        expenseType: 'all',
        minAmount: '',
        maxAmount: '',
        startDate: '',
        endDate: '',
      },
      filterStatus: 'all',
      searchQuery: '',
      statusCounts: {
        total: 0,
        pending: 0,
        approved: 0,
        rejected: 0,
        request_for_reopening: 0,
      },
      weekOffset: 0,
      adminSummary: {
        total: 0,
        pending: 0,
        approved: 0,
        rejected: 0,
        request_for_reopening: 0,
      },
    },
  },
  getters: {
    'auth/isAuthenticated': true,
    'claims/pendingClaims': [],
    'claims/stats': {
      total: 0,
      pending: 0,
      approved: 0,
      rejected: 0,
      request_for_reopening: 0,
      totalAmount: 0,
    },
    'claims/sparklineData': [],
  },
  dispatch: jest.fn().mockResolvedValue(undefined),
  commit: jest.fn(),
}

jest.mock('vue-router', () => ({
  useRouter: () => mockRouter,
  useRoute: () => mockRoute,
  RouterLink: {
    name: 'RouterLink',
    props: ['to'],
    template: '<a><slot /></a>',
  },
  RouterView: {
    name: 'RouterView',
    template: '<div><slot /></div>',
  },
}))

jest.mock('vuex', () => {
  const actual = jest.requireActual('vuex')
  return {
    ...actual,
    useStore: () => mockStore,
  }
})


Object.defineProperty(global, 'import', {
  value: {
    meta: {
      env: {
        VITE_API_URL: 'http://localhost:8080/api'
      }
    }
  }
})
