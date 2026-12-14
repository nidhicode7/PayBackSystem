<script setup lang="ts">
import { computed } from "vue"
import { useRouter } from "vue-router"
import {
  Home,
  FileText,
  ChevronRight,
  CreditCard,
  X,
  BookOpen,
} from "lucide-vue-next"

import { Button } from "@/components/ui/button"

enum View {
  HOME = "HOME",
  EXPENSES = "EXPENSES",
  CLAIMS = "CLAIMS",
  POLICY = "POLICY",
  SETTINGS = "SETTINGS",
}

const props = defineProps<{
  currentView: string
  isCollapsed: boolean
}>()

const emit = defineEmits<{
  (e: "toggleCollapse"): void
}>()

const router = useRouter()

const navItems = [
  { view: View.HOME, label: "Dashboard", icon: Home, routeName: "Dashboard" },
  { view: View.EXPENSES, label: "Expenses", icon: CreditCard, routeName: "DashboardExpenses" },
  { view: View.CLAIMS, label: "View Claims", icon: FileText, routeName: "DashboardClaims" },
  { view: View.POLICY, label: "Policy", icon: BookOpen, routeName: "DashboardPolicy" },
]

const sidebarWidth = computed(() =>
  props.isCollapsed ? "w-16" : "w-64"
)

const handleNavigation = (routeName: string) => {
  router.push({ name: routeName })
}
</script>

<template>
  <!-- Desktop Sidebar -->
  <aside
    class="hidden md:flex flex-col bg-card border-r border-border transition-all duration-300 ease-in-out h-full"
    :class="sidebarWidth"
  >
    <!-- Top header + collapse button -->
    <div class="h-16 flex items-center justify-end px-3 border-b border-border">
      <!-- Collapse button -->
      <Button
        variant="ghost"
        size="icon"
        class="h-8 w-8"
        @click="emit('toggleCollapse')"
      >
        <X v-if="!props.isCollapsed" class="w-4 h-4" />
        <ChevronRight v-else class="w-4 h-4" />
      </Button>
    </div>

    <!-- Navigation -->
    <nav class="flex-1 py-6 space-y-2 px-2">
      <button
        v-for="item in navItems"
        :key="item.view"
        @click="handleNavigation(item.routeName)"
        :title="props.isCollapsed ? item.label : ''"
        class="w-full flex items-center px-3 py-2.5 rounded-md text-sm font-medium transition-colors"
        :class="[
          props.currentView === item.view
            ? 'bg-primary text-primary-foreground shadow-sm'
            : 'text-muted-foreground hover:bg-secondary hover:text-foreground',
          props.isCollapsed ? 'justify-center' : 'space-x-3'
        ]"
      >
        <component
          :is="item.icon"
          class="w-5 h-5"
        />
        <span v-if="!props.isCollapsed">{{ item.label }}</span>
      </button>
    </nav>
  </aside>

</template>
