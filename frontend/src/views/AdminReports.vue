<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  BarChart3,
  FileText,
  Clock,
  CheckCircle2,
  XCircle,
  DollarSign,
  Download,
  TrendingUp,
  Percent,
  Users,
  Loader2,
  RotateCcw,
  Mail,
  Send,
  Share2,
  ChevronDown,
  AlertTriangle,
  PieChart,
} from 'lucide-vue-next'
import AdminLayout from '@/components/admin/layout/AdminLayout.vue'
import StatsCard from '@/components/admin/dashboard/StatsCard.vue'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { formatMoney } from '@/lib/formatters'
import apiService from '@/services/api'
import type {
  ReportSummary,
  TrendDataPoint,
  CategoryBreakdown,
  TopClaimant,
  AnalyticsResponse,
} from '@/services/api'
import { useToast } from '@/hooks/useToast'

// ─── State ──────────────────────────────────────────────────────────
const loading = ref(true)
const exporting = ref(false)
const emailing = ref(false)
const reportEmail = ref('')
const showExportPanel = ref(false)
const emailSentSuccess = ref(false)

const { toast } = useToast()

const summary = ref<ReportSummary | null>(null)
const trends = ref<TrendDataPoint[]>([])
const categories = ref<CategoryBreakdown[]>([])
const topClaimants = ref<TopClaimant[]>([])
const analytics = ref<AnalyticsResponse | null>(null)

const trendMonths = ref(12)
const trendMetric = ref<'count' | 'amount'>('count')

// ─── Data Fetching ──────────────────────────────────────────────────
async function fetchAll() {
  loading.value = true
  try {
    const [s, t, c, tc, a] = await Promise.all([
      apiService.getReportSummary(),
      apiService.getReportTrends(trendMonths.value),
      apiService.getReportCategoryBreakdown(),
      apiService.getReportTopClaimants(10),
      apiService.getReportAnalytics(),
    ])
    summary.value = s
    trends.value = t
    categories.value = c
    topClaimants.value = tc
    analytics.value = a
  } catch (e) {
    console.error('Failed to fetch reports', e)
  } finally {
    loading.value = false
  }
}

watch(trendMonths, async (months) => {
  try {
    trends.value = await apiService.getReportTrends(months)
  } catch (e) {
    console.error('Failed to refresh trends', e)
  }
})

onMounted(fetchAll)

// ─── CSV Export ─────────────────────────────────────────────────────
async function handleExportCsv() {
  exporting.value = true
  try {
    const { blob, filename } = await apiService.exportReportCsv()
    if (!blob || blob.size === 0) {
      throw new Error('Downloaded report is empty.')
    }

    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = filename || `claims-report-${new Date().toISOString().slice(0, 10)}.csv`
    a.style.display = 'none'
    document.body.appendChild(a)

    // Use direct click first; if blocked/fails, fallback to opening blob URL.
    try {
      a.click()
    } catch {
      window.open(url, '_blank')
    } finally {
      a.remove()
      // Revoke after a delay so slower browsers can start download reliably.
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    }

    toast({
      title: 'Download started',
      description: 'Your CSV report is downloading.',
    })
  } catch (e) {
    console.error('CSV export failed', e)
    toast({
      variant: 'destructive',
      title: 'Export failed',
      description: e instanceof Error ? e.message : 'Could not export CSV report.',
    })
  } finally {
    exporting.value = false
  }
}

async function handleEmailReport() {
  const email = reportEmail.value.trim()
  if (!email) {
    toast({
      variant: 'destructive',
      title: 'Email required',
      description: 'Please enter an email address to send the report.',
    })
    return
  }

  emailing.value = true
  emailSentSuccess.value = false
  try {
    await apiService.emailReportCsv({ email })
    emailSentSuccess.value = true
    toast({
      title: 'Report sent!',
      description: `Report emailed to ${email}`,
    })
    setTimeout(() => { emailSentSuccess.value = false }, 3000)
  } catch (e) {
    console.error('Email report failed', e)
    toast({
      variant: 'destructive',
      title: 'Send failed',
      description: e instanceof Error ? e.message : 'Could not send report email.',
    })
  } finally {
    emailing.value = false
  }
}

// ─── Trend Chart Helpers ────────────────────────────────────────────
const chartWidth = 700
const chartHeight = 220
const chartPadX = 48
const chartPadTop = 20
const chartPadBot = 40

function trendValueFor(point: TrendDataPoint) {
  return trendMetric.value === 'amount' ? point.totalAmount : point.claimCount
}

const maxTrendValue = computed(() => Math.max(...trends.value.map((t) => trendValueFor(t)), 1))

function trendBarX(index: number, total: number) {
  const usable = chartWidth - chartPadX * 2
  const gap = usable / Math.max(total, 1)
  return chartPadX + gap * index + gap / 2
}

function trendBarHeight(value: number) {
  const usable = chartHeight - chartPadTop - chartPadBot
  return (value / maxTrendValue.value) * usable
}

function trendBarY(value: number) {
  return chartHeight - chartPadBot - trendBarHeight(value)
}

const barWidth = computed(() => {
  const usable = chartWidth - chartPadX * 2
  const gap = usable / Math.max(trends.value.length, 1)
  return Math.min(gap * 0.55, 40)
})

// ─── Donut Chart Helpers ────────────────────────────────────────────
const donutSize = 180
const donutRadius = 70
const donutStroke = 24
const categoryTotal = computed(() => categories.value.reduce((s, c) => s + c.totalAmount, 0))

const categoryColors = [
  'hsl(230 60% 52%)',
  'hsl(160 50% 45%)',
  'hsl(40 90% 55%)',
  'hsl(350 65% 55%)',
  'hsl(270 55% 55%)',
  'hsl(190 60% 45%)',
  'hsl(20 80% 55%)',
]

const donutSegments = computed(() => {
  if (categoryTotal.value === 0) return []
  let cumulative = 0
  const circumference = 2 * Math.PI * donutRadius
  return categories.value.map((cat, i) => {
    const fraction = cat.totalAmount / categoryTotal.value
    const dashLen = fraction * circumference
    const dashGap = circumference - dashLen
    const offset = -cumulative * circumference + circumference * 0.25
    cumulative += fraction
    return {
      dasharray: `${dashLen} ${dashGap}`,
      offset,
      color: categoryColors[i % categoryColors.length],
      label: cat.category,
      pct: (fraction * 100).toFixed(1),
    }
  })
})

// ─── Operational Metrics (from backend /analytics) ─────────────────
const agingMetrics = computed(() => {
  if (!analytics.value) return { over3Days: 0, over5Days: 0, over7Days: 0, oldestDays: 0 }
  return {
    over3Days: analytics.value.pendingOver3Days,
    over5Days: analytics.value.pendingOver5Days,
    over7Days: analytics.value.pendingOver7Days,
    oldestDays: analytics.value.oldestPendingDays,
  }
})

type ApprovalBucket = {
  label: string
  count: number
  percent: number
}

const approvalTimeDistribution = computed<ApprovalBucket[]>(() => {
  if (!analytics.value?.approvalTimeDistribution) {
    return [
      { label: '< 24h', count: 0, percent: 0 },
      { label: '1-3 days', count: 0, percent: 0 },
      { label: '3-7 days', count: 0, percent: 0 },
      { label: '> 7 days', count: 0, percent: 0 },
    ]
  }
  return analytics.value.approvalTimeDistribution
})

const statusSegments = computed(() => {
  if (!summary.value) return []
  const raw = [
    { label: 'Pending', count: summary.value.pendingClaims, color: 'hsl(38 92% 50%)' },
    { label: 'Approved', count: summary.value.approvedClaims, color: 'hsl(148 66% 42%)' },
    { label: 'Rejected', count: summary.value.rejectedClaims, color: 'hsl(0 72% 53%)' },
    { label: 'Reopen', count: summary.value.reopenRequestedClaims, color: 'hsl(230 65% 52%)' },
  ]
  const total = raw.reduce((sum, item) => sum + item.count, 0)
  if (total === 0) return []

  let cumulative = 0
  const circumference = 2 * Math.PI * donutRadius
  return raw.map((item) => {
    const fraction = item.count / total
    const dashLen = fraction * circumference
    const dashGap = circumference - dashLen
    const offset = -cumulative * circumference + circumference * 0.25
    cumulative += fraction
    return {
      ...item,
      percent: fraction * 100,
      dasharray: `${dashLen} ${dashGap}`,
      offset,
    }
  })
})

const reopenInsights = computed(() => {
  if (!analytics.value) {
    return {
      reopenRate: 0,
      openOver5Days: 0,
      topCategory: '—',
      topEmployee: '—',
    }
  }
  const a = analytics.value
  return {
    reopenRate: a.reopenRatePercent,
    openOver5Days: a.reopenOpenOver5Days,
    topCategory:
      a.mostReopenedCategory && a.mostReopenedCategory !== '—'
        ? `${a.mostReopenedCategory} (${a.mostReopenedCategoryCount})`
        : '—',
    topEmployee:
      a.topReopenEmployee && a.topReopenEmployee !== '—'
        ? `${a.topReopenEmployee} (${a.topReopenEmployeeCount})`
        : '—',
  }
})

const monthComparison = computed(() => {
  if (!analytics.value?.monthComparison) return null
  const mc = analytics.value.monthComparison
  const hasBaseline = mc.countDeltaPercent !== null || mc.amountDeltaPercent !== null
  if (!hasBaseline) return null
  return {
    claimCount: {
      current: mc.currentCount,
      delta: mc.countDeltaPercent,
    },
    amount: {
      current: mc.currentAmount,
      delta: mc.amountDeltaPercent,
    },
  }
})

function formatTrendLabel(point: TrendDataPoint) {
  if (trendMetric.value === 'count') return String(point.claimCount)
  const value = point.totalAmount
  if (value >= 100000) return `₹${(value / 100000).toFixed(1)}L`
  if (value >= 1000) return `₹${(value / 1000).toFixed(1)}k`
  return `₹${value.toFixed(0)}`
}

function deltaText(delta: number | null) {
  if (delta === null) return ''
  const arrow = delta >= 0 ? '↑' : '↓'
  return `${arrow} ${Math.abs(delta).toFixed(1)}% vs previous month`
}

</script>

<template>
  <AdminLayout>
    <div class="space-y-8">
      <!-- Header -->
      <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between animate-fade-in">
        <div class="space-y-1">
          <h1 class="text-3xl font-bold tracking-tight flex items-center gap-2">
            <BarChart3 class="h-7 w-7 text-primary" />
            Reports
          </h1>
          <p class="text-muted-foreground">Comprehensive analytics &amp; insights across all expense claims.</p>
        </div>

        <!-- Export / Share Toggle -->
        <div class="relative">
          <Button
            size="lg"
            class="gap-2 rounded-full px-6 shadow-md hover:shadow-lg transition-all group"
            @click="showExportPanel = !showExportPanel"
          >
            <Share2 class="h-4 w-4" />
            <span>Export &amp; Share</span>
            <ChevronDown
              class="h-3.5 w-3.5 text-primary-foreground/70 transition-transform duration-200"
              :class="showExportPanel ? 'rotate-180' : ''"
            />
          </Button>
        </div>
      </div>

      <!-- Export & Share Panel (unified card) -->
      <Transition
        enter-active-class="transition-all duration-300 ease-out"
        enter-from-class="opacity-0 -translate-y-3 scale-[0.98]"
        enter-to-class="opacity-100 translate-y-0 scale-100"
        leave-active-class="transition-all duration-200 ease-in"
        leave-from-class="opacity-100 translate-y-0 scale-100"
        leave-to-class="opacity-0 -translate-y-3 scale-[0.98]"
      >
        <div
          v-if="showExportPanel"
          class="rounded-2xl border bg-gradient-to-br from-card via-card to-primary/[0.03] p-6 shadow-lg"
        >
          <div class="grid gap-6 md:grid-cols-2">
            <!-- Download CSV -->
            <div class="group relative overflow-hidden rounded-xl border bg-card p-5 transition-all hover:shadow-md">
              <div class="absolute inset-0 bg-gradient-to-br from-primary/[0.04] to-transparent opacity-0 group-hover:opacity-100 transition-opacity" />
              <div class="relative space-y-3">
                <div class="flex items-center gap-3">
                  <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-primary/10">
                    <Download class="h-5 w-5 text-primary" />
                  </div>
                  <div>
                    <h3 class="font-semibold text-foreground">Download CSV</h3>
                    <p class="text-xs text-muted-foreground">Export all claims data to a spreadsheet file</p>
                  </div>
                </div>
                <Button
                  class="w-full gap-2 rounded-xl"
                  :disabled="exporting"
                  @click="handleExportCsv"
                >
                  <Loader2 v-if="exporting" class="h-4 w-4 animate-spin" />
                  <Download v-else class="h-4 w-4" />
                  {{ exporting ? 'Preparing download…' : 'Download Report' }}
                </Button>
              </div>
            </div>

            <!-- Email Report -->
            <div class="group relative overflow-hidden rounded-xl border bg-card p-5 transition-all hover:shadow-md">
              <div class="absolute inset-0 bg-gradient-to-br from-primary/[0.04] to-transparent opacity-0 group-hover:opacity-100 transition-opacity" />
              <div class="relative space-y-3">
                <div class="flex items-center gap-3">
                  <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-primary/10">
                    <Mail class="h-5 w-5 text-primary" />
                  </div>
                  <div>
                    <h3 class="font-semibold text-foreground">Email Report</h3>
                    <p class="text-xs text-muted-foreground">Send the CSV report as an email attachment</p>
                  </div>
                </div>
                <div class="flex items-center gap-2">
                  <div class="relative flex-1">
                    <Mail class="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground/50" />
                    <Input
                      v-model="reportEmail"
                      type="email"
                      placeholder="recipient@company.com"
                      class="h-10 pl-9 rounded-xl"
                    />
                  </div>
                  <Button
                    class="h-10 gap-2 rounded-xl px-5"
                    :disabled="emailing || !reportEmail.trim()"
                    :class="emailSentSuccess ? 'bg-green-600 hover:bg-green-600' : ''"
                    @click="handleEmailReport"
                  >
                    <Loader2 v-if="emailing" class="h-4 w-4 animate-spin" />
                    <CheckCircle2 v-else-if="emailSentSuccess" class="h-4 w-4" />
                    <Send v-else class="h-4 w-4" />
                    <span class="hidden sm:inline">{{ emailing ? 'Sending…' : emailSentSuccess ? 'Sent!' : 'Send' }}</span>
                  </Button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </Transition>

      <!-- Loading skeleton -->
      <div v-if="loading" class="space-y-6">
        <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <div v-for="n in 8" :key="n" class="h-28 rounded-2xl bg-muted/40 animate-pulse" />
        </div>
        <div class="h-56 rounded-2xl bg-muted/40 animate-pulse" />
        <div class="grid lg:grid-cols-2 gap-6">
          <div class="h-64 rounded-2xl bg-muted/40 animate-pulse" />
          <div class="h-64 rounded-2xl bg-muted/40 animate-pulse" />
        </div>
      </div>

      <!-- Content -->
      <template v-else-if="summary">
        <!-- KPI Tiles - Row 1 -->
        <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="animate-scale-in" style="animation-delay: 0s">
            <StatsCard label="Total Claims" :value="summary.totalClaims" accent="default">
              <template #icon><FileText class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.06s">
            <StatsCard label="Pending" :value="summary.pendingClaims" accent="warning">
              <template #icon><Clock class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.12s">
            <StatsCard label="Approved" :value="summary.approvedClaims" accent="success">
              <template #icon><CheckCircle2 class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.18s">
            <StatsCard label="Rejected" :value="summary.rejectedClaims" accent="destructive">
              <template #icon><XCircle class="h-5 w-5" /></template>
            </StatsCard>
          </div>
        </div>

        <!-- KPI Tiles - Row 2 -->
        <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="animate-scale-in" style="animation-delay: 0.24s">
            <StatsCard label="Total Amount" :value="summary.totalAmount" prefix="₹" :decimals="2" accent="default">
              <template #icon><DollarSign class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.30s">
            <StatsCard label="Approved Amount" :value="summary.approvedAmount" prefix="₹" :decimals="2" accent="success">
              <template #icon><TrendingUp class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.36s">
            <StatsCard label="Approval Rate" :value="summary.approvalRate" prefix="" :decimals="1" accent="success">
              <template #icon><Percent class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.42s">
            <StatsCard label="Reopen Requested" :value="summary.reopenRequestedClaims" accent="warning">
              <template #icon><RotateCcw class="h-5 w-5" /></template>
            </StatsCard>
          </div>
        </div>

        <!-- Insights Strip -->
        <div class="animate-fade-in grid grid-cols-2 sm:grid-cols-4 gap-4" style="animation-delay: 0.46s">
          <div class="animate-scale-in" style="animation-delay: 0.48s">
            <StatsCard label="Avg. Approval Time" :value="summary.avgApprovalTimeHours" :decimals="1" suffix="h" accent="default">
              <template #icon><Clock class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.52s">
            <StatsCard label="Pending Amount" :value="summary.pendingAmount" prefix="₹" :decimals="2" accent="warning">
              <template #icon><DollarSign class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.56s">
            <StatsCard label="Rejected Amount" :value="summary.rejectedAmount" prefix="₹" :decimals="2" accent="destructive">
              <template #icon><XCircle class="h-5 w-5" /></template>
            </StatsCard>
          </div>
          <div class="animate-scale-in" style="animation-delay: 0.60s">
            <StatsCard label="Rejection Rate" :value="summary.rejectionRate" :decimals="1" suffix="%" accent="destructive">
              <template #icon><Percent class="h-5 w-5" /></template>
            </StatsCard>
          </div>
        </div>

        <!-- Month-over-month comparison -->
        <div
          v-if="monthComparison"
          class="grid gap-4 sm:grid-cols-2"
        >
          <div class="rounded-xl border bg-card p-4">
            <p class="text-xs uppercase tracking-wider text-muted-foreground">Claim Count (Current Month)</p>
            <p class="mt-1 text-2xl font-bold tabular-nums">{{ monthComparison.claimCount.current }}</p>
            <p
              v-if="monthComparison.claimCount.delta !== null"
              class="mt-1 text-xs"
              :class="monthComparison.claimCount.delta >= 0 ? 'text-green-600' : 'text-red-600'"
            >
              {{ deltaText(monthComparison.claimCount.delta) }}
            </p>
          </div>
          <div class="rounded-xl border bg-card p-4">
            <p class="text-xs uppercase tracking-wider text-muted-foreground">Amount (Current Month)</p>
            <p class="mt-1 text-2xl font-bold tabular-nums">{{ formatMoney(monthComparison.amount.current) }}</p>
            <p
              v-if="monthComparison.amount.delta !== null"
              class="mt-1 text-xs"
              :class="monthComparison.amount.delta >= 0 ? 'text-green-600' : 'text-red-600'"
            >
              {{ deltaText(monthComparison.amount.delta) }}
            </p>
          </div>
        </div>

        <!-- Operational Health -->
        <div class="grid gap-6 lg:grid-cols-2">
          <div class="rounded-2xl border bg-card p-6">
            <div class="mb-4 flex items-center gap-2">
              <AlertTriangle class="h-4 w-4 text-amber-500" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Aging Claims (SLA)</h2>
            </div>
            <div class="grid grid-cols-3 gap-3">
              <div class="rounded-lg border bg-muted/30 p-3">
                <p class="text-xs text-muted-foreground">Pending &gt; 3 days</p>
                <p class="mt-1 text-xl font-bold tabular-nums">{{ agingMetrics.over3Days }}</p>
              </div>
              <div class="rounded-lg border bg-muted/30 p-3">
                <p class="text-xs text-muted-foreground">Pending &gt; 7 days</p>
                <p class="mt-1 text-xl font-bold tabular-nums">{{ agingMetrics.over7Days }}</p>
              </div>
              <div class="rounded-lg border bg-muted/30 p-3">
                <p class="text-xs text-muted-foreground">Oldest pending</p>
                <p class="mt-1 text-xl font-bold tabular-nums">{{ agingMetrics.oldestDays }}d</p>
              </div>
            </div>
            <p v-if="agingMetrics.over5Days > 0" class="mt-4 text-sm text-amber-600 font-medium">
              ⚠ {{ agingMetrics.over5Days }} claims older than 5 days need attention.
            </p>
            <p v-else class="mt-4 text-sm text-muted-foreground">No aging risk claims right now.</p>
          </div>

          <div class="rounded-2xl border bg-card p-6">
            <div class="mb-4 flex items-center gap-2">
              <Clock class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Approval Time Distribution</h2>
            </div>
            <div class="space-y-3">
              <div v-for="bucket in approvalTimeDistribution" :key="bucket.label" class="space-y-1">
                <div class="flex items-center justify-between text-xs">
                  <span class="font-medium text-foreground">{{ bucket.label }}</span>
                  <span class="text-muted-foreground">{{ bucket.count }} ({{ bucket.percent.toFixed(1) }}%)</span>
                </div>
                <div class="h-2 rounded-full bg-muted/60 overflow-hidden">
                  <div class="h-2 rounded-full bg-primary transition-all" :style="{ width: `${bucket.percent}%` }" />
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Status + Reopen Insights -->
        <div class="grid gap-6 lg:grid-cols-2">
          <div class="rounded-2xl border bg-card p-6">
            <div class="mb-4 flex items-center gap-2">
              <PieChart class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Status Distribution</h2>
            </div>
            <div v-if="statusSegments.length === 0" class="py-8 text-sm text-muted-foreground">No status data available.</div>
            <div v-else class="flex flex-col items-center gap-5 sm:flex-row sm:items-start">
              <svg :viewBox="`0 0 ${donutSize} ${donutSize}`" class="w-40 h-40 shrink-0">
                <circle
                  v-for="segment in statusSegments"
                  :key="segment.label"
                  :cx="donutSize / 2"
                  :cy="donutSize / 2"
                  :r="donutRadius"
                  fill="none"
                  :stroke="segment.color"
                  :stroke-width="donutStroke"
                  :stroke-dasharray="segment.dasharray"
                  :stroke-dashoffset="segment.offset"
                  stroke-linecap="round"
                >
                  <title>{{ segment.label }}: {{ segment.count }} ({{ segment.percent.toFixed(1) }}%)</title>
                </circle>
              </svg>
              <ul class="w-full space-y-2 text-sm">
                <li v-for="segment in statusSegments" :key="`legend-${segment.label}`" class="flex items-center justify-between rounded-lg border px-3 py-2">
                  <span class="flex items-center gap-2">
                    <span class="inline-block h-2.5 w-2.5 rounded-full" :style="{ backgroundColor: segment.color }" />
                    <span class="font-medium">{{ segment.label }}</span>
                  </span>
                  <span class="text-muted-foreground">{{ segment.count }} · {{ segment.percent.toFixed(1) }}%</span>
                </li>
              </ul>
            </div>
          </div>

          <div class="rounded-2xl border bg-card p-6">
            <div class="mb-4 flex items-center gap-2">
              <RotateCcw class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Reopen Insights</h2>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div class="rounded-lg border bg-muted/30 p-3">
                <p class="text-xs text-muted-foreground">Reopen Rate</p>
                <p class="mt-1 text-xl font-bold tabular-nums">{{ reopenInsights.reopenRate.toFixed(1) }}%</p>
              </div>
              <div class="rounded-lg border bg-muted/30 p-3">
                <p class="text-xs text-muted-foreground">Open &gt; 5 days</p>
                <p class="mt-1 text-xl font-bold tabular-nums">{{ reopenInsights.openOver5Days }}</p>
              </div>
              <div class="rounded-lg border bg-muted/30 p-3 col-span-2">
                <p class="text-xs text-muted-foreground">Most Reopened Category</p>
                <p class="mt-1 font-semibold">{{ reopenInsights.topCategory }}</p>
              </div>
              <div class="rounded-lg border bg-muted/30 p-3 col-span-2">
                <p class="text-xs text-muted-foreground">Employee with Most Reopen Requests</p>
                <p class="mt-1 font-semibold">{{ reopenInsights.topEmployee }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- Monthly Trends Chart -->
        <div class="animate-fade-in rounded-2xl border bg-card p-6" style="animation-delay: 0.35s">
          <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div class="flex items-center gap-2">
              <TrendingUp class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">
                Monthly Trends
              </h2>
            </div>
            <div class="flex items-center gap-2 rounded-full bg-secondary/70 px-3 py-1.5 shadow-sm">
              <span class="text-xs font-medium text-muted-foreground">Period</span>
              <select
                v-model.number="trendMonths"
                class="bg-transparent text-sm font-semibold outline-none cursor-pointer"
              >
                <option :value="6">6 months</option>
                <option :value="12">12 months</option>
                <option :value="24">24 months</option>
              </select>
            </div>
            <div class="flex items-center gap-1 rounded-full bg-secondary/70 p-1 shadow-sm">
              <button
                class="rounded-full px-3 py-1 text-xs font-semibold transition-colors"
                :class="trendMetric === 'count' ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:text-foreground'"
                @click="trendMetric = 'count'"
              >
                Count
              </button>
              <button
                class="rounded-full px-3 py-1 text-xs font-semibold transition-colors"
                :class="trendMetric === 'amount' ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:text-foreground'"
                @click="trendMetric = 'amount'"
              >
                Amount
              </button>
            </div>
          </div>

          <div v-if="trends.length === 0" class="flex flex-col items-center justify-center py-12 text-muted-foreground">
            <BarChart3 class="h-10 w-10 mb-2 opacity-30" />
            <p class="text-sm">No trend data available for this period</p>
          </div>

          <div v-else class="w-full overflow-x-auto">
            <svg :viewBox="`0 0 ${chartWidth} ${chartHeight}`" preserveAspectRatio="xMidYMid meet" class="w-full min-w-[500px]">
              <defs>
                <linearGradient id="barGradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="hsl(230 60% 52%)" />
                  <stop offset="100%" stop-color="hsl(230 60% 42%)" />
                </linearGradient>
              </defs>
              <!-- Horizontal grid lines -->
              <line
                v-for="n in 4"
                :key="'grid' + n"
                :x1="chartPadX"
                :x2="chartWidth - chartPadX"
                :y1="chartPadTop + ((chartHeight - chartPadTop - chartPadBot) / 4) * (n - 1)"
                :y2="chartPadTop + ((chartHeight - chartPadTop - chartPadBot) / 4) * (n - 1)"
                stroke="hsl(240 6% 90%)"
                stroke-width="0.5"
                stroke-dasharray="4 4"
              />
              <!-- Baseline -->
              <line :x1="chartPadX" :x2="chartWidth - chartPadX" :y1="chartHeight - chartPadBot" :y2="chartHeight - chartPadBot" stroke="hsl(240 6% 85%)" stroke-width="1" />

              <!-- Bars -->
              <g v-for="(pt, i) in trends" :key="pt.period">
                <rect
                  :x="trendBarX(i, trends.length) - barWidth / 2"
                  :y="trendBarY(trendValueFor(pt))"
                  :width="barWidth"
                  :height="trendBarHeight(trendValueFor(pt))"
                  rx="5"
                  fill="url(#barGradient)"
                  class="transition-all duration-500 hover:opacity-80"
                  style="filter: drop-shadow(0 1px 2px rgba(0,0,0,0.08));"
                >
                  <title>{{ pt.period }}: {{ pt.claimCount }} claims · {{ formatMoney(pt.totalAmount) }}</title>
                </rect>
                <!-- Count label -->
                <text
                  v-if="trendValueFor(pt) > 0"
                  :x="trendBarX(i, trends.length)"
                  :y="trendBarY(trendValueFor(pt)) - 6"
                  text-anchor="middle"
                  class="fill-foreground text-[10px] font-semibold"
                >
                  {{ formatTrendLabel(pt) }}
                </text>
                <!-- X label -->
                <text
                  :x="trendBarX(i, trends.length)"
                  :y="chartHeight - chartPadBot + 16"
                  text-anchor="middle"
                  class="fill-muted-foreground text-[9px]"
                >
                  {{ pt.period.slice(5) || pt.period }}
                </text>
              </g>
            </svg>
          </div>

          <!-- Legend -->
          <div class="mt-3 flex flex-wrap gap-4 text-xs text-muted-foreground">
            <span class="flex items-center gap-1.5">
              <span class="inline-block h-2.5 w-2.5 rounded-sm bg-primary" />
              {{ trendMetric === 'count' ? 'Claim Count' : 'Total Amount' }}
            </span>
          </div>
        </div>

        <!-- Category Breakdown + Top Claimants -->
        <div class="grid gap-6 lg:grid-cols-2">
          <!-- Donut Chart -->
          <div class="animate-fade-in rounded-2xl border bg-card p-6" style="animation-delay: 0.4s">
            <div class="flex items-center gap-2 mb-5">
              <BarChart3 class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Category Breakdown</h2>
            </div>
            <div v-if="categories.length === 0" class="flex flex-col items-center justify-center py-12 text-muted-foreground">
              <BarChart3 class="h-10 w-10 mb-2 opacity-30" />
              <p class="text-sm">No category data available</p>
            </div>
            <div v-else class="flex flex-col items-center gap-6 sm:flex-row sm:items-start">
              <svg :viewBox="`0 0 ${donutSize} ${donutSize}`" class="w-44 h-44 shrink-0">
                <circle
                  v-for="(seg, idx) in donutSegments"
                  :key="idx"
                  :cx="donutSize / 2"
                  :cy="donutSize / 2"
                  :r="donutRadius"
                  fill="none"
                  :stroke="seg.color"
                  :stroke-width="donutStroke"
                  :stroke-dasharray="seg.dasharray"
                  :stroke-dashoffset="seg.offset"
                  stroke-linecap="round"
                  class="transition-all duration-700"
                >
                  <title>{{ seg.label }}: {{ seg.pct }}%</title>
                </circle>
                <text :x="donutSize / 2" :y="donutSize / 2 - 6" text-anchor="middle" class="fill-foreground text-lg font-bold">
                  {{ categories.length }}
                </text>
                <text :x="donutSize / 2" :y="donutSize / 2 + 12" text-anchor="middle" class="fill-muted-foreground text-[10px]">
                  categories
                </text>
              </svg>
              <!-- Legend list -->
              <ul class="flex-1 space-y-2.5 text-sm">
                <li v-for="(cat, idx) in categories" :key="cat.category" class="flex items-center justify-between gap-3 rounded-lg px-2 py-1.5 transition-colors hover:bg-muted/40">
                  <span class="flex items-center gap-2.5">
                    <span class="inline-block h-3 w-3 rounded-full shrink-0" :style="{ background: categoryColors[idx % categoryColors.length] }" />
                    <span class="capitalize text-foreground font-medium">{{ cat.category }}</span>
                    <span class="text-xs text-muted-foreground">({{ cat.claimCount }})</span>
                  </span>
                  <span class="font-semibold text-foreground tabular-nums">{{ formatMoney(cat.totalAmount) }}</span>
                </li>
              </ul>
            </div>
          </div>

          <!-- Top Claimants -->
          <div class="animate-fade-in rounded-2xl border bg-card p-6" style="animation-delay: 0.45s">
            <div class="flex items-center gap-2 mb-5">
              <Users class="h-4 w-4 text-muted-foreground" />
              <h2 class="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Top Claimants</h2>
            </div>
            <div v-if="topClaimants.length === 0" class="flex flex-col items-center justify-center py-12 text-muted-foreground">
              <Users class="h-10 w-10 mb-2 opacity-30" />
              <p class="text-sm">No claimant data available</p>
            </div>
            <div v-else class="overflow-x-auto">
              <table class="w-full text-sm">
                <thead>
                  <tr class="border-b text-left text-muted-foreground">
                    <th class="pb-3 font-medium w-8">#</th>
                    <th class="pb-3 font-medium">Employee</th>
                    <th class="pb-3 font-medium text-right">Claims</th>
                    <th class="pb-3 font-medium text-right">Total</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(tc, idx) in topClaimants" :key="tc.userId" class="border-b last:border-0 hover:bg-muted/30 transition-colors">
                    <td class="py-3 text-muted-foreground font-medium">{{ idx + 1 }}</td>
                    <td class="py-3">
                      <div class="flex items-center gap-2.5">
                        <div class="h-8 w-8 rounded-full bg-primary/10 flex items-center justify-center text-xs font-bold text-primary shrink-0 ring-2 ring-primary/5">
                          {{ tc.name.charAt(0).toUpperCase() }}
                        </div>
                        <div class="min-w-0">
                          <p class="font-semibold text-foreground truncate">{{ tc.name }}</p>
                          <p class="text-xs text-muted-foreground truncate">{{ tc.email }}</p>
                        </div>
                      </div>
                    </td>
                    <td class="py-3 text-right text-foreground font-semibold tabular-nums">{{ tc.claimCount }}</td>
                    <td class="py-3 text-right text-foreground font-semibold tabular-nums">{{ formatMoney(tc.totalAmount) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </template>
    </div>
  </AdminLayout>
</template>
