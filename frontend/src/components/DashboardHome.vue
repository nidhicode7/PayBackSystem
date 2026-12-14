<script setup lang="ts">
import { computed, onMounted, ref } from "vue"
import { format, formatDistanceToNow } from "date-fns"
import { useRouter } from "vue-router"
import {
  Clock,
  CheckCircle,
  XCircle,
  Plus,
  Search,
  TrendingUp,
  Filter,
  RefreshCw,
  Eye,
  MoreHorizontal,
  FileText,
  IndianRupee,
} from "lucide-vue-next"

import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  CardDescription,
} from "@/components/ui/card"
import { Button } from "@/components/ui/button"
import Input from "@/components/ui/input/Input.vue"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu"
import { Skeleton } from "@/components/ui/skeleton"
import StatusBadge from "@/components/StatusBadge.vue"
import { useToast } from "@/hooks/useToast"
import { useStore } from "vuex"
import apiService, { type DashboardSummary, type ClaimSummary } from "@/services/api"

const summary = ref<DashboardSummary | null>(null)
const recentClaims = ref<ClaimSummary[]>([])
const isLoading = ref(true)
const isRefreshing = ref(false)
const searchQuery = ref("")
const selectedFilter = ref("all")
const { toast } = useToast()
const store = useStore()
const router = useRouter()

const filteredClaims = computed(() => {
  let claims = recentClaims.value

  if (searchQuery.value) {
    const query = searchQuery.value.toLowerCase()
    claims = claims.filter(claim =>
      claim.summary.toLowerCase().includes(query) ||
      claim.expenseType.toLowerCase().includes(query)
    )
  }

  if (selectedFilter.value !== "all") {
    claims = claims.filter(claim => claim.status.toLowerCase() === selectedFilter.value)
  }

  return claims
})

const currentGreeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 12) return "Good morning"
  if (hour < 18) return "Good afternoon"
  return "Good evening"
})

const userName = computed(() => {
  return store.state.auth.user?.name || "User"
})

const monthlySeries = computed(() => {
  if (!summary.value?.monthlyTotals?.length) return []

  return summary.value.monthlyTotals.map((item) => {
    const labelDate = new Date(`${item.month}-01`)
    return {
      label: format(labelDate, "MMM"),
      amount: Number(item.totalAmount) || 0,
    }
  })
})

const maxMonthlyAmount = computed(() =>
  Math.max(...monthlySeries.value.map((item) => item.amount), 0)
)

function formatCurrency(amount: number) {
  return amount.toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
  })
}

function getStatusIcon(status: string) {
  switch (status.toLowerCase()) {
    case 'approved': return CheckCircle
    case 'rejected': return XCircle
    case 'pending': return Clock
    default: return Clock
  }
}

function getStatusColor(status: string) {
  switch (status.toLowerCase()) {
    case 'approved': return 'text-emerald-600'
    case 'rejected': return 'text-red-600'
    case 'pending': return 'text-amber-600'
    default: return 'text-gray-600'
  }
}

async function fetchDashboardSummary() {
  try {
    summary.value = await apiService.getMyDashboardSummary()
  } catch (error) {
    const message =
      error instanceof Error ? error.message : "Failed to load dashboard summary"
    toast({
      variant: "destructive",
      title: "Dashboard error",
      description: message,
    })
  }
}

async function fetchRecentClaims() {
  try {
    const data = await apiService.getMyRecentClaims(0, 10)
    recentClaims.value = data.content ?? []
  } catch (error) {
    const message =
      error instanceof Error ? error.message : "Failed to load recent claims"
    toast({
      variant: "destructive",
      title: "Claims error",
      description: message,
    })
  }
}

async function handleRefresh() {
  isRefreshing.value = true
  await Promise.all([
    fetchDashboardSummary(),
    fetchRecentClaims()
  ])
  isRefreshing.value = false
  toast({
    title: "Dashboard Updated",
    variant: "success",
    description: "All data has been refreshed successfully",
  })
}

async function handleNewClaim() {
  router.push({name : 'DashboardExpenses'})
}

function handleViewClaim(claimId: string) {
  store.dispatch('claims/setSelectedClaimId', claimId)
  router.push({ name: 'DashboardClaims' })
}

onMounted(async () => {
  isLoading.value = true
  await Promise.all([
    fetchDashboardSummary(),
    fetchRecentClaims()
  ])
  isLoading.value = false
})
</script>

<template>
  <div class="space-y-6 animate-in fade-in slide-in-from-bottom-4 duration-500">

    <!-- Welcome Header -->
    <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4 md:gap-6">
      <div class="space-y-2">
        <h1 class="text-2xl sm:text-3xl lg:text-4xl font-bold text-foreground leading-tight">
          {{ currentGreeting }}, {{ userName }}! 👋
        </h1>
        <p class="text-muted-foreground text-sm sm:text-base">
          Here's what's happening with your expenses today
        </p>
      </div>
      <div class="flex flex-wrap sm:flex-nowrap items-center gap-2 md:gap-3">
        <Button
          variant="outline"
          size="sm"
          @click="handleRefresh"
          :disabled="isRefreshing"
          class="gap-2 flex-1 sm:flex-none"
        >
          <RefreshCw :class="{ 'animate-spin': isRefreshing }" class="h-4 w-4" />
          <span class="hidden sm:inline">Refresh</span>
        </Button>
        <Button
          size="sm"
          @click="handleNewClaim"
          class="gap-2 bg-primary hover:bg-primary-hover flex-1 sm:flex-none"
        >
          <Plus class="h-4 w-4" />
          New Claim
        </Button>
      </div>
    </div>

    <!-- Summary Cards -->
    <div class="grid gap-3 sm:gap-4 grid-cols-1 sm:grid-cols-2 lg:grid-cols-4">
      <Card class="border-l-4 border-l-primary/20 hover:shadow-md transition-all duration-300 hover:-translate-y-1">
        <CardHeader class="flex flex-row items-center justify-between pb-3 space-y-0">
          <CardTitle class="text-sm font-medium text-muted-foreground">Total Expenses</CardTitle>
          <div class="p-2 bg-primary/10 rounded-lg shrink-0">
            <IndianRupee class="h-4 w-4 text-primary" />
          </div>
        </CardHeader>
        <CardContent class="pt-0">
          <div class="text-xl sm:text-2xl font-bold text-foreground leading-tight">
            {{ isLoading ? '---' : formatCurrency(summary?.totalAmount ?? 0) }}
          </div>
          <p class="text-xs text-muted-foreground mt-1 flex items-center gap-1">
            <TrendingUp class="h-3 w-3" />
            {{ isLoading ? '---' : summary?.totalCount ?? 0 }} total claims
          </p>
        </CardContent>
      </Card>

      <Card class="border-l-4 border-l-amber-400/50 hover:shadow-md transition-shadow">
        <CardHeader class="flex flex-row items-center justify-between pb-2">
          <CardTitle class="text-sm font-medium text-muted-foreground">Pending</CardTitle>
          <div class="p-2 bg-amber-50 rounded-lg">
            <Clock class="h-4 w-4 text-amber-600" />
          </div>
        </CardHeader>
        <CardContent>
          <div class="text-2xl font-bold text-foreground">
            {{ isLoading ? '---' : formatCurrency(summary?.pendingAmount ?? 0) }}
          </div>
          <p class="text-xs text-muted-foreground mt-1 flex items-center gap-1">
            <Clock class="h-3 w-3" />
            {{ isLoading ? '---' : summary?.pendingCount ?? 0 }} awaiting review
          </p>
        </CardContent>
      </Card>

      <Card class="border-l-4 border-l-emerald-400/50 hover:shadow-md transition-shadow">
        <CardHeader class="flex flex-row items-center justify-between pb-2">
          <CardTitle class="text-sm font-medium text-muted-foreground">Approved</CardTitle>
          <div class="p-2 bg-emerald-50 rounded-lg">
            <CheckCircle class="h-4 w-4 text-emerald-600" />
          </div>
        </CardHeader>
        <CardContent>
          <div class="text-2xl font-bold text-foreground">
            {{ isLoading ? '---' : formatCurrency(summary?.approvedAmount ?? 0) }}
          </div>
          <p class="text-xs text-muted-foreground mt-1 flex items-center gap-1">
            <CheckCircle class="h-3 w-3" />
            {{ isLoading ? '---' : summary?.approvedCount ?? 0 }} approved
          </p>
        </CardContent>
      </Card>

      <Card class="border-l-4 border-l-red-400/50 hover:shadow-md transition-shadow">
        <CardHeader class="flex flex-row items-center justify-between pb-2">
          <CardTitle class="text-sm font-medium text-muted-foreground">Rejected</CardTitle>
          <div class="p-2 bg-red-50 rounded-lg">
            <XCircle class="h-4 w-4 text-red-600" />
          </div>
        </CardHeader>
        <CardContent>
          <div class="text-2xl font-bold text-foreground">
            {{ isLoading ? '---' : formatCurrency(summary?.rejectedAmount ?? 0) }}
          </div>
          <p class="text-xs text-muted-foreground mt-1 flex items-center gap-1">
            <XCircle class="h-3 w-3" />
            {{ isLoading ? '---' : summary?.rejectedCount ?? 0 }} rejected
          </p>
        </CardContent>
      </Card>
    </div>

    <!-- Main Content Grid -->
    <div class="grid gap-6">

      <!-- Chart -->
      <Card>
        <CardHeader>
          <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
            <div>
              <CardTitle class="flex items-center gap-2 text-lg">
                <TrendingUp class="h-5 w-5 text-primary" />
                Monthly Overview
              </CardTitle>
              <CardDescription class="text-sm">
                Your spending trend over the last 7 months
              </CardDescription>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          <div class="min-h-[200px] sm:min-h-[240px] flex items-end gap-2 sm:gap-3 p-2 sm:p-4">
            <div v-if="isLoading" class="flex gap-2 sm:gap-3 w-full items-end">
              <Skeleton class="h-24 flex-1" />
              <Skeleton class="h-32 flex-1" />
              <Skeleton class="h-28 flex-1" />
              <Skeleton class="h-36 flex-1" />
              <Skeleton class="h-20 flex-1" />
              <Skeleton class="h-40 flex-1" />
              <Skeleton class="h-32 flex-1" />
            </div>
            <div v-else-if="monthlySeries.length" class="flex gap-1 sm:gap-2 md:gap-3 w-full items-end h-[160px] sm:h-[180px]">
              <div
                v-for="item in monthlySeries"
                :key="item.label"
                class="flex flex-1 flex-col items-center gap-1 sm:gap-2 h-full justify-end min-w-0"
              >
                <div class="text-[10px] sm:text-xs font-medium text-muted-foreground truncate w-full text-center">
                  {{ formatCurrency(item.amount) }}
                </div>
                <div
                  class="w-full rounded-t-lg bg-gradient-to-t from-primary via-primary/80 to-primary/60 hover:from-primary-hover transition-colors cursor-pointer"
                  :style="{
                    height: maxMonthlyAmount ? `${Math.max((item.amount / maxMonthlyAmount) * 120, 8)}px` : '8px',
                  }"
                />
                <div class="text-[10px] sm:text-xs text-muted-foreground font-medium">{{ item.label }}</div>
              </div>
            </div>
            <div v-else class="flex items-center justify-center w-full h-40">
              <div class="text-center text-muted-foreground">
                <TrendingUp class="h-8 w-8 mx-auto mb-2 opacity-50" />
                <p class="text-sm">No monthly data available</p>
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div>
              <CardTitle class="flex items-center gap-2 text-lg">
                <FileText class="h-5 w-5 text-primary" />
                Recent Expenses
              </CardTitle>
              <CardDescription class="text-sm">
                Your latest expense claims and their status
              </CardDescription>
            </div>
            <div class="flex flex-col sm:flex-row gap-2 sm:gap-3">
              <div class="relative">
                <Search class="h-4 w-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-muted-foreground" />
                <Input
                  placeholder="Search transactions..."
                  v-model="searchQuery"
                  class="pl-9 w-full sm:w-[200px]"
                />
              </div>
              <Select v-model="selectedFilter">
                <SelectTrigger class="w-full sm:w-[140px]">
                  <Filter class="h-4 w-4" />
                  <SelectValue placeholder="Filter" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">All Status</SelectItem>
                  <SelectItem value="pending">Pending</SelectItem>
                  <SelectItem value="approved">Approved</SelectItem>
                  <SelectItem value="rejected">Rejected</SelectItem>
                </SelectContent>
              </Select>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          <div class="space-y-4">
            <div v-if="isLoading" class="space-y-3">
              <Skeleton v-for="i in 5" :key="i" class="h-16" />
            </div>
            <div v-else-if="filteredClaims.length" class="space-y-3">
              <div
                v-for="claim in filteredClaims"
                :key="claim.id"
                class="flex flex-col sm:flex-row sm:items-center sm:justify-between p-4 rounded-lg border hover:bg-accent/50 transition-colors cursor-pointer group gap-3 sm:gap-4"
              >
                <div class="flex items-center gap-3 sm:gap-4 min-w-0 flex-1">
                  <div class="p-2 bg-primary/10 rounded-lg shrink-0">
                    <component :is="getStatusIcon(claim.status)" :class="getStatusColor(claim.status)" class="h-4 w-4" />
                  </div>
                  <div class="min-w-0 flex-1">
                    <p class="font-medium text-foreground group-hover:text-primary transition-colors truncate">
                      {{ claim.summary || claim.expenseType }}
                    </p>
                    <p class="text-sm text-muted-foreground truncate">
                      {{ claim.expenseType }} •
                      {{ formatDistanceToNow(new Date(claim.createdAt), { addSuffix: true }) }}
                    </p>
                  </div>
                </div>
                <div class="flex items-center justify-between sm:justify-end gap-3 sm:gap-4">
                  <div class="text-left sm:text-right">
                    <p class="font-semibold text-foreground text-sm sm:text-base">
                      {{ formatCurrency(claim.amount) }}
                    </p>
                    <div class="mt-1">
                      <StatusBadge :status="claim.status" />
                    </div>
                  </div>
                  <DropdownMenu>
                    <DropdownMenuTrigger asChild>
                      <Button variant="ghost" size="sm" class="opacity-70 sm:opacity-0 sm:group-hover:opacity-100 transition-opacity shrink-0">
                        <MoreHorizontal class="h-4 w-4" />
                      </Button>
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end">
                      <DropdownMenuItem class="gap-2" @click="handleViewClaim(claim.id)">
                        <Eye class="h-4 w-4" />
                        View Details
                      </DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </div>
              </div>
            </div>
            <div v-else class="flex items-center justify-center h-32">
              <div class="text-center text-muted-foreground">
                <FileText class="h-8 w-8 mx-auto mb-2 opacity-50" />
                <p class="text-sm">No expenses found</p>
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

    </div>
  </div>
</template>
