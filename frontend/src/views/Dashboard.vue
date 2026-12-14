<script setup lang="ts">
import { ref, computed } from "vue"
import { useRoute } from "vue-router"

import AppSidebar from "@/components/AppSidebar.vue"
import AppHeader from "@/components/AppHeader.vue"

defineOptions({ name: "DashboardView" })

const route = useRoute()
const isSidebarCollapsed = ref(false)

const toggleSidebar = () => {
  isSidebarCollapsed.value = !isSidebarCollapsed.value
}

const currentView = computed(() => {
  const name = route.name as string
  if (name === 'Dashboard') return 'HOME'
  if (name === 'DashboardExpenses') return 'EXPENSES'
  if (name === 'DashboardClaims') return 'CLAIMS'
  if (name === 'DashboardPolicy') return 'POLICY'
  return 'HOME'
})
</script>

<template>
  <div class="flex h-screen overflow-hidden bg-background text-foreground font-sans">

    <!-- Desktop Sidebar -->
    <AppSidebar
      :currentView="currentView"
      :isCollapsed="isSidebarCollapsed"
      @toggleCollapse="toggleSidebar"
    />

    <!-- Main Content -->
    <div class="flex-1 flex flex-col min-w-0">

      <!-- Header - shows navigation dropdown on mobile only -->
      <AppHeader
        :currentView="currentView"
      />

      <!-- Main Content Area -->
      <main class="flex-1 overflow-y-auto p-4 md:p-6 lg:p-8">
        <div
          class="mx-auto max-w-7xl animate-in fade-in slide-in-from-bottom-4 duration-500"
        >
          <router-view />
        </div>
      </main>

    </div>
  </div>
</template>
