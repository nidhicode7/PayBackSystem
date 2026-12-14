/**
 * Utility functions for the Filter Panel
 */
import type { ClassValue } from 'clsx'
import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

export type SortKey = "expenseType" | "amount" | "expenseDate" | "status" | "createdAt"

export type SortEntry = { key: SortKey; order: 'asc' | 'desc' }

export interface BuildQueryState {
  page: number
  size: number
  sortPriority: SortEntry[]
  search?: string
  status?: string
  expenseType?: string
  minAmount?: string
  maxAmount?: string
  startDate?: string
  endDate?: string
}

/**
 * Builds URLSearchParams for claims API requests with pagination, sorting, and filtering
 */
export function buildQueryParams(state: BuildQueryState): URLSearchParams {
  const params = new URLSearchParams()
  params.set("page", String(state.page))
  params.set("size", String(state.size))

  for (const { key, order } of state.sortPriority) {
    params.append('sortBy', key)
    params.append('sortOrder', order)
  }

  if (state.search) params.set("search", state.search)
  if (state.status) params.set("status", state.status)
  if (state.expenseType) params.set("expenseType", state.expenseType)
  if (state.minAmount) params.set("minAmount", state.minAmount)
  if (state.maxAmount) params.set("maxAmount", state.maxAmount)
  if (state.startDate) params.set("startDate", state.startDate)
  if (state.endDate) params.set("endDate", state.endDate)

  return params
}
