<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from "vue"
import { useRouter } from "vue-router"
import { useStore } from "vuex"
import { ChevronDown, Home, CreditCard, FileText, Menu, ArrowRight, BookOpen } from "lucide-vue-next"
import { Button } from "@/components/ui/button"
import { useProfileOnMount } from "@/hooks/useProfileOnMount"

defineOptions({ name: "EmployeeHeader" })
const props = defineProps<{
  currentView?: string
}>()

const store = useStore()
const router = useRouter()

useProfileOnMount()

const dropdownOpen = ref(false)
const navDropdownOpen = ref(false)
const isHovering = ref(false)
const hoverTimeout = ref<ReturnType<typeof setTimeout> | null>(null)
const dropdownRef = ref<HTMLElement | null>(null)
const navDropdownRef = ref<HTMLElement | null>(null)

const navItems = [
  { view: "HOME", label: "Dashboard", icon: Home, routeName: "Dashboard" },
  { view: "EXPENSES", label: "Expenses", icon: CreditCard, routeName: "DashboardExpenses" },
  { view: "CLAIMS", label: "View Claims", icon: FileText, routeName: "DashboardClaims" },
  { view: "POLICY", label: "Policy", icon: BookOpen, routeName: "DashboardPolicy" },
]


const user = computed(() => store.state.auth.user)
const userInitials = computed(() => {
  const name = user.value?.name?.trim() || ''
  if (!name) return 'EM'
  const parts = name.split(' ').filter(Boolean)
  const first = parts[0]?.[0] ?? ''
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return (first + last).toUpperCase() || 'EM'
})

const closeDropdown = () => {
  dropdownOpen.value = false
  isHovering.value = false
  if (hoverTimeout.value) {
    clearTimeout(hoverTimeout.value)
  }
}

const onMouseEnter = () => {
  if (hoverTimeout.value) {
    clearTimeout(hoverTimeout.value)
  }
  hoverTimeout.value = setTimeout(() => {
    isHovering.value = true
  }, 300)
}

const onMouseLeave = () => {
  if (hoverTimeout.value) {
    clearTimeout(hoverTimeout.value)
  }
  hoverTimeout.value = setTimeout(() => {
    isHovering.value = false
    dropdownOpen.value = false
  }, 50)
}

const closeNavDropdown = () => {
  navDropdownOpen.value = false
}

const onDocumentClick = (event: MouseEvent) => {
  if (dropdownRef.value && !dropdownRef.value.contains(event.target as Node)) {
    closeDropdown()
  }
  if (navDropdownRef.value && !navDropdownRef.value.contains(event.target as Node)) {
    closeNavDropdown()
  }
}

const handleLogout = async () => {
  await store.dispatch('auth/logout')
  closeDropdown()
  setTimeout(() => {
    router.push({ name: 'Login' })
  }, 100)
}


const handleNavigation = (routeName: string) => {
  router.push({ name: routeName })
  closeNavDropdown()
}

const handleHomeNavigation = () => {
  router.push({ name: 'Home' })
}

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
  if (hoverTimeout.value) {
    clearTimeout(hoverTimeout.value)
  }
})
</script>

<template>
  <header
    class="h-16 border-b border-border bg-card/95 backdrop-blur-md sticky top-0 z-20 px-4 md:px-6 flex items-center justify-between"
  >
    <!-- Left side - Mobile dropdown + DicePay Logo -->
    <div class="flex items-center space-x-4">

      <!-- Mobile Navigation Dropdown -->
      <div class="relative md:hidden" ref="navDropdownRef">
        <Button
          variant="ghost"
          size="sm"
          class="gap-2 text-muted-foreground hover:text-foreground"
          @click.stop="navDropdownOpen = !navDropdownOpen"
        >
          <Menu class="h-4 w-4" />
          <ChevronDown class="h-3 w-3" :class="navDropdownOpen ? 'rotate-180' : ''" />
        </Button>

        <div
          v-if="navDropdownOpen"
          class="absolute left-0 top-12 w-52 rounded-xl border bg-card p-2 shadow-xl z-30"
          @click.stop
        >
          <button
            v-for="item in navItems"
            :key="item.view"
            type="button"
            class="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm hover:bg-accent transition-colors"
            :class="props.currentView === item.view ? 'bg-primary/10 text-primary font-medium' : ''"
            @click="handleNavigation(item.routeName)"
          >
            <component :is="item.icon" class="h-4 w-4" :class="props.currentView === item.view ? 'text-primary' : 'text-muted-foreground'" />
            <span :class="props.currentView === item.view ? 'text-primary' : 'text-foreground'">{{ item.label }}</span>
          </button>
        </div>
      </div>

      <!-- DicePay Logo -->
      <div class="flex items-center gap-2.5 cursor-pointer" @click="handleHomeNavigation">
        <div class="w-7 h-7 rounded bg-primary flex items-center justify-center font-bold text-primary-foreground text-sm">
          Z
        </div>
        <span class="text-lg font-bold tracking-tight text-foreground">DicePay</span>
      </div>
    </div>

    <!-- Right Controls -->
    <div class="flex items-center space-x-4" ref="dropdownRef">
      <!-- Avatar / Profile -->
      <div
        class="relative"
        @mouseenter="onMouseEnter"
        @mouseleave="onMouseLeave"
      >
        <button
          type="button"
          class="flex items-center gap-1.5 rounded-lg bg-slate-100 px-2.5 py-1.5 transition-all hover:bg-slate-200"
          @click.stop="dropdownOpen = !dropdownOpen"
        >
          <div
            class="h-7 w-7 rounded-full bg-primary flex items-center justify-center text-xs font-semibold text-white"
          >
            {{ userInitials }}
          </div>
          <ChevronDown class="h-3.5 w-3.5 text-slate-600 transition-transform" :class="(dropdownOpen || isHovering) ? 'rotate-180' : ''" />
        </button>

        <!-- Profile Card - Shows on hover or click -->
        <div
          v-if="dropdownOpen || isHovering"
          class="absolute right-0 top-full mt-2 w-56 rounded-lg border border-slate-200 bg-white shadow-lg overflow-hidden z-50"
          @click.stop
          @mouseenter="onMouseEnter"
          @mouseleave="onMouseLeave"
        >
          <!-- User Info Section -->
          <div class="px-3 py-2.5 space-y-0.5">
            <p class="text-sm font-semibold text-slate-900 truncate">
              {{ user?.name || 'Employee' }}
            </p>
            <p class="text-xs text-slate-500 truncate">
              {{ user?.email || 'employee@example.com' }}
            </p>
          </div>

          <div class="h-px bg-slate-200" />

          <!-- Logout Button -->
          <button
            type="button"
            class="w-full flex items-center gap-2 px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50 transition-colors"
            @click="handleLogout"
          >
            <ArrowRight class="h-4 w-4" />
            Logout
          </button>
        </div>
      </div>
    </div>
  </header>
</template>
