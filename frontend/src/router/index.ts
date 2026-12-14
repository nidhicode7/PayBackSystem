/**
 * @author Nidhishaa
 */

import { createRouter, createWebHistory } from 'vue-router'
import store from '@/store'
import HomePage from '@/views/HomePage.vue'
import LoginPage from '@/views/LoginPage.vue'
import RegisterPage from '@/views/RegisterPage.vue'
import Dashboard from '@/views/Dashboard.vue'
import DashboardHome from '@/components/DashboardHome.vue'
import ExpenseForm from '@/components/ExpenseForm.vue'
import ClaimsTable from '@/components/ClaimsTable.vue'
import ReimbursementPolicy from '@/components/ReimbursementPolicy.vue'
import AdminDashboard from '@/views/AdminDashboard.vue'
import AdminClaims from '@/views/AdminClaims.vue'
import AdminFocusReview from '@/views/AdminFocusReview.vue'
import AdminReports from '@/views/AdminReports.vue'
import AdminClaimConversation from '@/views/AdminClaimConversation.vue'
import EmployeeClaimConversation from '@/views/EmployeeClaimConversation.vue'
import { getEnv } from '@/lib/env'

/**
 * @author Nidhishaa
 */

const appBaseUrl = getEnv('BASE_URL', '/')

const router = createRouter({
  history: createWebHistory(appBaseUrl),
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }

    if (to.hash) {
      return {
        el: to.hash,
        top: 96,
        behavior: 'smooth',
      }
    }

    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'Home',
      component: HomePage,
    },
    {
      path: '/login',
      name: 'Login',
      component: LoginPage,
      meta: { guest: true },
    },
    {
      path: '/register',
      name: 'Register',
      component: RegisterPage,
      meta: { guest: true },
    },
    {
      path: '/dashboard',
      component: Dashboard,
      meta: { requiresAuth: true, role: 'EMPLOYEE' },
      children: [
        {
          path: '',
          name: 'Dashboard',
          component: DashboardHome,
        },
        {
          path: 'expenses',
          name: 'DashboardExpenses',
          component: ExpenseForm,
        },
        {
          path: 'claims',
          name: 'DashboardClaims',
          component: ClaimsTable,
        },
        {
          path: 'policy',
          name: 'DashboardPolicy',
          component: ReimbursementPolicy,
        },
        {
          path: 'claims/:claimId/conversation',
          name: 'EmployeeClaimConversation',
          component: EmployeeClaimConversation,
        },
      ],
    },
    {
      path: '/admin-dashboard',
      name: 'AdminDashboard',
      component: AdminDashboard,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
    {
      path: '/admin-dashboard/claims',
      name: 'AdminClaims',
      component: AdminClaims,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
    {
      path: '/admin-dashboard/review',
      name: 'AdminFocusReview',
      component: AdminFocusReview,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
    {
      path: '/admin-dashboard/reports',
      name: 'AdminReports',
      component: AdminReports,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
    {
      path: '/admin-dashboard/claims/:claimId/conversation',
      name: 'AdminClaimConversation',
      component: AdminClaimConversation,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
  ],
})

// ---------------------------------------------------------------------------
// Navigation guard — enforces authentication & role-based access
// ---------------------------------------------------------------------------
router.beforeEach((to, _from, next) => {
  const isAuthenticated = store.getters['auth/isAuthenticated'] as boolean
  const user = store.state.auth.user

  // 1. If route requires auth and user is NOT logged in → redirect to Login
  if (to.meta.requiresAuth && !isAuthenticated) {
    return next({ name: 'Login' })
  }

  // 2. If authenticated user visits a guest-only page (login/register) → go to dashboard
  if (to.meta.guest && isAuthenticated) {
    return next(user?.role === 'ADMIN' ? { name: 'AdminDashboard' } : { name: 'Dashboard' })
  }

  // 3. Role-based access: prevent EMPLOYEE from accessing ADMIN routes & vice-versa
  if (to.meta.requiresAuth && to.meta.role && isAuthenticated) {
    if (to.meta.role === 'ADMIN' && user?.role !== 'ADMIN') {
      return next({ name: 'Dashboard' })
    }
    if (to.meta.role === 'EMPLOYEE' && user?.role === 'ADMIN') {
      return next({ name: 'AdminDashboard' })
    }
  }

  next()
})

export default router
