<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { FileText, Clock, CheckCircle2, XCircle, DollarSign, ArrowRight, TrendingUp, RotateCcw } from 'lucide-vue-next'
import AdminLayout from '@/components/admin/layout/AdminLayout.vue'
import StatsCard from '@/components/admin/dashboard/StatsCard.vue'
import SparklineChart from '@/components/admin/charts/SparklineChart.vue'
import { Button } from '@/components/ui/button'
const store = useStore()

const router = useRouter()
const stats = computed(() => store.getters['claims/stats'])
const sparklineData = computed(() => store.getters['claims/sparklineData'])
const weekOffset = computed({
  get: () => store.state.claims.weekOffset as number,
  set: (value) => store.dispatch('claims/setWeekOffset', value),
})

const formatWeekLabel = (start: Date) => {
  const formatter = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' })
  const end = new Date(start)
  end.setDate(end.getDate() + 6)
  return `${formatter.format(start)} – ${formatter.format(end)}`
}

const getStartOfWeek = (date: Date) => {
  const d = new Date(date)
  const day = (d.getDay() + 6) % 7
  d.setDate(d.getDate() - day)
  d.setHours(0, 0, 0, 0)
  return d
}

const weekOptions = computed(() => {
  const options: { label: string; value: number }[] = []
  const start = getStartOfWeek(new Date())
  for (let i = 0; i < 12; i += 1) {
    const weekStart = new Date(start)
    weekStart.setDate(weekStart.getDate() - i * 7)
    const label = i === 0 ? `Current Week (${formatWeekLabel(weekStart)})` : formatWeekLabel(weekStart)
    options.push({ label, value: i })
  }
  return options
})

onMounted(() => {
  store.dispatch('claims/fetchClaims')
  store.dispatch('claims/fetchDashboardStats')
  store.dispatch('claims/fetchWeeklyStats')
})
</script>

<template>
  <AdminLayout>
    <div class="space-y-8">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div class="space-y-1 animate-fade-in">
          <h1 class="text-3xl font-bold tracking-tight">Dashboard</h1>
          <p class="text-muted-foreground">Overview of expense claims across your organization.</p>
        </div>
        <Button
          size="lg"
          class="group gap-2 rounded-full px-6 shadow-md hover:shadow-lg transition-all"
          @click="router.push('/admin-dashboard/review')"
        >
          <span>Review Queue</span>
          <ArrowRight class="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
        </Button>
      </div>

      <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-4 lg:grid-cols-3 2xl:grid-cols-6" :style="{ '--stagger': '0.08s' }">
        <div class="animate-scale-in h-full" style="animation-delay: 0s">
          <StatsCard label="Total Claims" :value="stats.total" accent="default">
            <template #icon>
              <FileText class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
        <div class="animate-scale-in h-full" style="animation-delay: 0.08s">
          <StatsCard label="Pending" :value="stats.pending" accent="warning">
            <template #icon>
              <Clock class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
        <div class="animate-scale-in h-full" style="animation-delay: 0.16s">
          <StatsCard label="Approved" :value="stats.approved" accent="success">
            <template #icon>
              <CheckCircle2 class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
        <div class="animate-scale-in h-full" style="animation-delay: 0.24s">
          <StatsCard label="Rejected" :value="stats.rejected" accent="destructive">
            <template #icon>
              <XCircle class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
        <div class="animate-scale-in h-full" style="animation-delay: 0.32s">
          <StatsCard label="Reopen Requested" :value="stats.request_for_reopening" accent="warning">
            <template #icon>
              <RotateCcw class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
        <div class="animate-scale-in h-full" style="animation-delay: 0.4s">
          <StatsCard label="Total Amount" :value="stats.totalAmount" prefix="₹" :decimals="2" accent="default">
            <template #icon>
              <DollarSign class="h-5 w-5" />
            </template>
          </StatsCard>
        </div>
      </div>

      <div class="animate-fade-in rounded-2xl border bg-card p-4 sm:p-6" style="animation-delay: 0.4s">
        <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-2">
            <TrendingUp class="h-4 w-4 text-muted-foreground" />
            <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">
              Claims This Week
            </h2>
          </div>
          <div class="flex items-center gap-2 rounded-full bg-secondary/70 px-3 py-1.5 shadow-sm">
            <span class="text-xs font-medium text-muted-foreground">Week</span>
            <select
              :value="weekOffset"
              class="bg-transparent text-sm font-semibold outline-none cursor-pointer"
              @change="(e) => (weekOffset = Number((e.target as HTMLSelectElement).value))"
            >
              <option v-for="option in weekOptions" :key="option.value" :value="option.value">
                {{ option.label }}
              </option>
            </select>
          </div>
        </div>
        <SparklineChart :data="sparklineData" />
      </div>
    </div>
  </AdminLayout>
</template>
