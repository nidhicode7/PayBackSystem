/**
 * Type definitions for the Employee Expense Reimbursement App
 */

import type { DateValue } from "reka-ui"
import type { AnyCalendarDate } from "@internationalized/date"

export type ClaimStatus = 'pending' | 'approved' | 'rejected' | 'request_for_reopening'

export interface ClaimMessage {
  id: string
  claimId: string
  sender: 'employee' | 'admin'
  senderName: string
  senderAvatar: string
  content: string
  timestamp: string
}

export type ClaimCategory =
  | 'travel'
  | 'meals'
  | 'supplies'
  | 'software'
  | 'equipment'
  | 'training'
  | 'other'

export interface Claim {
  id: string
  employeeId?: string
  employeeName: string
  employeeAvatar: string
  employeeEmail: string
  title: string
  description: string
  category: ClaimCategory
  amount: number
  currency: string
  status: ClaimStatus
  submittedAt: string
  reviewedAt?: string
  reviewNote?: string
  receiptUrl: string
  blocked?: boolean
}

export const categoryLabels: Record<ClaimCategory, string> = {
  travel: 'Travel',
  meals: 'Meals',
  supplies: 'Supplies',
  software: 'Software',
  equipment: 'Equipment',
  training: 'Training',
  other: 'Other',
}

export type DateRange = { start?: DateValue | AnyCalendarDate | null; end?: DateValue | AnyCalendarDate | null } | null

export interface Filters {
  status: string
  expenseType: string
  dateRange: DateRange
  minAmount: string
  maxAmount: string
}

export interface CacheEntry<T> {
  data: T
  etag?: string
  fetchedAt: number
}
