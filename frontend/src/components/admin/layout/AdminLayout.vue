<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { LayoutDashboard, FileText, Focus, ChevronDown, LogOut, BarChart3, Menu, X } from 'lucide-vue-next'
import { useStore } from 'vuex'
import { cn } from '@/lib/utils'
import { useProfileOnMount } from '@/hooks/useProfileOnMount'

const route = useRoute()
const router = useRouter()
const store = useStore()

useProfileOnMount()

const dropdownOpen = ref(false)
const dropdownRef = ref<HTMLElement | null>(null)
const mobileNavOpen = ref(false)

const user = computed(() => store.state.auth.user)
const userInitials = computed(() => {
  const name = user.value?.name?.trim() || ''
  if (!name) return 'AD'
  const parts = name.split(' ').filter(Boolean)
  const first = parts[0]?.[0] ?? ''
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return (first + last).toUpperCase() || 'AD'
})

const closeDropdown = () => {
  dropdownOpen.value = false
}

const onDocumentClick = (event: MouseEvent) => {
  if (!dropdownRef.value) return
  if (!dropdownRef.value.contains(event.target as Node)) {
    closeDropdown()
  }
}

const handleLogout = async () => {
  await store.dispatch('auth/logout')
  closeDropdown()
  mobileNavOpen.value = false
  router.push({ name: 'Login' })
}

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
})

type NavItem = {
  to: string
  label: string
  icon: unknown
  isActive: (path: string) => boolean
}

const navItems: NavItem[] = [
  { to: '/admin-dashboard', label: 'Overview', icon: LayoutDashboard },
  { to: '/admin-dashboard/claims', label: 'All Claims', icon: FileText },
  { to: '/admin-dashboard/review', label: 'Focus Review', icon: Focus },
  { to: '/admin-dashboard/reports', label: 'Reports', icon: BarChart3 },
].map((item) => ({
  ...item,
  isActive: (path: string) => {
    if (item.to === '/admin-dashboard') return path === item.to
    return path === item.to || path.startsWith(`${item.to}/`)
  },
}))

const isActive = (item: NavItem) => item.isActive(route.path)

const closeMobileNav = () => {
  mobileNavOpen.value = false
}

watch(
  () => route.path,
  () => {
    mobileNavOpen.value = false
  },
)
</script>

<template>
  <div class="min-h-screen bg-background">
    <header class="sticky top-0 z-40 glass-strong border-b">
      <div class="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <div class="flex items-center gap-2">
          <div class="flex h-8 w-8 items-center justify-center rounded-lg bg-primary">
            <FileText class="h-4 w-4 text-primary-foreground" />
          </div>
          <div class="flex items-center gap-2">
            <span class="text-lg font-semibold tracking-tight">DicePay</span>
            <span class="hidden sm:inline text-xs font-medium rounded-full bg-primary/10 text-primary px-2 py-0.5">Review Desk</span>
          </div>
        </div>

        <nav class="hidden md:flex items-center gap-1 rounded-full bg-secondary p-1">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            :class="
              cn(
                'flex items-center gap-2 rounded-full px-4 py-2 text-sm font-medium transition-all duration-300',
                isActive(item)
                  ? 'bg-card text-foreground shadow-sm'
                  : 'text-muted-foreground hover:text-foreground',
              )
            "
          >
            <component :is="item.icon" class="h-4 w-4" />
            <span>{{ item.label }}</span>
          </RouterLink>
        </nav>

        <div class="relative flex items-center gap-3" ref="dropdownRef">
          <button
            type="button"
            class="md:hidden inline-flex h-9 w-9 items-center justify-center rounded-full bg-secondary text-muted-foreground transition-colors hover:bg-secondary/80 hover:text-foreground"
            :aria-label="mobileNavOpen ? 'Close navigation menu' : 'Open navigation menu'"
            :aria-expanded="mobileNavOpen"
            @click.stop="mobileNavOpen = !mobileNavOpen"
          >
            <Menu v-if="!mobileNavOpen" class="h-4 w-4" />
            <X v-else class="h-4 w-4" />
          </button>

          <button
            type="button"
            class="flex items-center gap-2 rounded-full bg-secondary px-2 py-1 transition-colors hover:bg-secondary/80"
            @click.stop="dropdownOpen = !dropdownOpen"
          >
            <div
              class="h-8 w-8 rounded-full bg-primary/10 flex items-center justify-center text-xs font-semibold text-primary"
            >
              {{ userInitials }}
            </div>
            <ChevronDown class="h-4 w-4 text-muted-foreground" :class="dropdownOpen ? 'rotate-180' : ''" />
          </button>

          <div
            v-if="dropdownOpen"
            class="absolute right-0 top-12 w-64 rounded-xl border bg-card p-3 shadow-xl"
            @click.stop
          >
            <div class="space-y-1 px-2 py-1">
              <p class="text-sm font-semibold text-foreground">
                {{ user?.name || 'Admin' }}
              </p>
              <p class="text-xs text-muted-foreground">
                {{ user?.email || 'admin@example.com' }}
              </p>
              <p class="text-xs font-medium text-primary">
                {{ user?.role || 'ADMIN' }}
              </p>
            </div>

            <div class="my-2 h-px bg-border" />

            <button
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-2 py-2 text-sm text-destructive hover:bg-destructive/10"
              @click="handleLogout"
            >
              <LogOut class="h-4 w-4" />
              Logout
            </button>
          </div>
        </div>
      </div>

      <div
        v-if="mobileNavOpen"
        class="md:hidden border-t bg-card/95 backdrop-blur-sm"
      >
        <nav class="mx-auto max-w-7xl px-3 py-3 sm:px-6">
          <div class="grid grid-cols-1 gap-1">
            <RouterLink
              v-for="item in navItems"
              :key="`mobile-${item.to}`"
              :to="item.to"
              :class="
                cn(
                  'flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors',
                  isActive(item)
                    ? 'bg-primary/10 text-primary'
                    : 'text-muted-foreground hover:bg-secondary hover:text-foreground',
                )
              "
              @click="closeMobileNav"
            >
              <component :is="item.icon" class="h-4 w-4" />
              <span>{{ item.label }}</span>
            </RouterLink>
          </div>
        </nav>
      </div>
    </header>

    <main class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <slot />
    </main>
  </div>
</template>
