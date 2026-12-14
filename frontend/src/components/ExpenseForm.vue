<!-- /**
 * ExpenseForm.vue
 *
 * Features:
 * - Manual field-level validation (title, type, amount, date, description)
 * - 30-day claim window enforcement
 * - Prevents future expense dates
 * - Decimal and integer precision validation for amount
 * - Conditional receipt requirement (mandatory for claims > ₹500)
 * - Multipart form submission (JSON + optional receipt file)
 * - Toast-based success and error feedback
 */ -->
<script setup lang="ts">
import { ref, nextTick } from "vue"
import type { DateValue } from "reka-ui"
import { Upload, CalendarIcon } from "lucide-vue-next"
import { useForm } from "vee-validate"
import { format } from "date-fns"
import { parseDate } from "@internationalized/date"
import { toDate } from "reka-ui/date"

import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
} from "@/components/ui/form"

import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover"

import { Calendar } from "@/components/ui/calendar"

import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card"

import Button from "@/components/ui/button/Button.vue"
import Input from "@/components/ui/input/Input.vue"
import { Textarea } from "@/components/ui/textarea"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"

import { buildApiUrl, getAuthHeaders } from "@/lib/api"
import { useToast } from "@/hooks/useToast"

const EXPENSE_TYPES = ["TRAVEL", "MEALS", "SUPPLIES"] as const
const { toast } = useToast()

/* ---------------- Form ---------------- */

type FormValues = {
  title: string
  expenseType: string
  amount: string
  expenseDate: string
  description: string
}

const { values, setFieldError, isSubmitting, handleSubmit, resetForm } = useForm<FormValues>({
  initialValues: {
    title: "",
    expenseType: "",
    amount: "",
    expenseDate: "",
    description: "",
  },
})

/* ---------------- Manual Validation ---------------- */

function setOrClearError(field: keyof FormValues, message?: string) {
  setFieldError(field, message)
}

function validateField(field: keyof FormValues) {
  if (field === "title") {
    if (!values.title?.trim()) {
      setOrClearError("title", "Title is required")
      return false
    }
    if (values.title.length > 255) {
      setOrClearError("title", "Title must not exceed 255 characters")
      return false
    }
    setOrClearError("title")
    return true
  }

  if (field === "expenseType") {
    if (!values.expenseType) {
      setOrClearError("expenseType", "Expense type is required")
      return false
    }
    setOrClearError("expenseType")
    return true
  }

  if (field === "amount") {
    const amountValue = Number(values.amount)
    if (!values.amount) {
      setOrClearError("amount", "Amount is required")
      return false
    }
    if (!Number.isFinite(amountValue) || amountValue <= 0) {
      setOrClearError("amount", "Amount must be greater than zero")
      return false
    }

    const normalizedAmount = String(values.amount)
    const [integerPart = "", decimalPart] = normalizedAmount.split(".")
    if (integerPart.replace(/^0+/, "").length > 17) {
      setOrClearError("amount", "Amount must have at most 17 integer digits")
      return false
    }
    if (decimalPart && decimalPart.length > 2) {
      setOrClearError("amount", "Amount can have at most 2 decimal places")
      return false
    }

    setOrClearError("amount")
    return true
  }

  if (field === "expenseDate") {
    if (!values.expenseDate) {
      setOrClearError("expenseDate", "Expense date is required")
      return false
    }

    const selected = new Date(`${values.expenseDate}T00:00:00`)
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    if (selected > today) {
      setOrClearError("expenseDate", "Expense date cannot be in the future")
      return false
    }

    // Enforce 30-day claim window
    const thirtyDaysAgo = new Date(today)
    thirtyDaysAgo.setDate(today.getDate() - 30)
    if (selected < thirtyDaysAgo) {
      setOrClearError("expenseDate", "Claims must be submitted within 30 days of the expense date")
      return false
    }

    setOrClearError("expenseDate")
    return true
  }

  if (field === "description") {
    if (!values.description?.trim()) {
      setOrClearError("description", "Description is required")
      return false
    }
    if (values.description.length > 1000) {
      setOrClearError("description", "Description must not exceed 1000 characters")
      return false
    }
    setOrClearError("description")
    return true
  }

  return true
}

function validateReceipt() {
  const amountValue = Number(values.amount)

  // Receipt is mandatory for claims above ₹500
  if (amountValue > 500 && !receiptFile.value) {
    return false
  }

  return true
}

function validateAll() {
  const fields: Array<keyof FormValues> = [
    "title",
    "expenseType",
    "amount",
    "expenseDate",
    "description",
  ]

  const fieldsValid = fields.every((field) => validateField(field))
  const receiptValid = validateReceipt()

  return fieldsValid && receiptValid
}

/* ---------------- Receipt ---------------- */

const isDateOpen = ref(false)
const isDragging = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)
const receiptFile = ref<File | null>(null)

function setReceiptFile(file: File | null, inputEl?: HTMLInputElement) {
  if (file && file.size > 5 * 1024 * 1024) {
    toast({
      variant: "destructive",
      title: "File too large",
      description: "Receipt must be ≤ 5MB",
    })
    if (inputEl) inputEl.value = ""
    receiptFile.value = null
    return
  }

  receiptFile.value = file
}

function onFileChange(e: Event) {
  const target = e.target as HTMLInputElement
  const file = target.files?.[0] ?? null
  setReceiptFile(file, target)
}

function onDragOver() {
  isDragging.value = true
}

function onDragLeave() {
  isDragging.value = false
}

function onDrop(e: DragEvent) {
  isDragging.value = false
  const file = e.dataTransfer?.files?.[0] ?? null
  setReceiptFile(file)
}

function clearReceipt() {
  receiptFile.value = null
  if (fileInputRef.value) fileInputRef.value.value = ""
}

/* ---------------- Submit ---------------- */

const onSubmit = handleSubmit(async (formValues) => {
  if (!validateAll()) {
    // Show specific error if receipt is missing for amount > 500
    if (Number(formValues.amount) > 500 && !receiptFile.value) {
      toast({
        variant: "destructive",
        title: "Receipt Required",
        description: "Receipt is mandatory for claims above ₹500",
      })
    }
    return
  }

  try {
    const payload = {
      title: formValues.title,
      expenseType: formValues.expenseType,
      amount: Number(formValues.amount),
      expenseDate: formValues.expenseDate,
      description: formValues.description,
    }

    const formData = new FormData()
    formData.append("claim", new Blob([JSON.stringify(payload)], { type: "application/json" }))
    if (receiptFile.value) formData.append("receipt", receiptFile.value)

    const res = await fetch(buildApiUrl("/claims"), {
      method: "POST",
      headers: getAuthHeaders(),
      body: formData,
    })

    if (!res.ok) {
      const errorData = await res.json().catch(() => null)
      throw new Error(errorData?.message || "Submission failed")
    }

    toast({
      title: "Claim submitted",
      variant: 'success',
      description: "Sent for approval",
    })

    resetForm()
    clearReceipt()
  } catch (err: unknown) {
    toast({
      variant: "destructive",
      title: "Error",
      description: err instanceof Error ? err.message : "Submission failed",
    })
  }
})
</script>

<template>
  <div class="max-w-4xl mx-auto space-y-8">

    <div>
      <h2 class="text-3xl font-bold">New Expense</h2>
      <p class="text-muted-foreground">Submit a claim for reimbursement</p>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>Expense Details</CardTitle>
        <CardDescription>
          Provide accurate information for faster approval
        </CardDescription>
      </CardHeader>

      <CardContent>
        <form @submit="onSubmit" class="space-y-8">

          <!-- Title -->
          <FormField name="title" v-slot="{ field, errorMessage }">
            <FormItem>
              <FormLabel>Title</FormLabel>
              <FormControl>
                <Input
                  type="text"
                  placeholder="Enter a title for this expense"
                  :model-value="field.value"
                  @update:modelValue="(value) => { field.onChange(value); validateField('title') }"
                  :class="errorMessage && 'border-destructive focus-visible:ring-destructive'"
                />
              </FormControl>
              <p v-if="errorMessage" class="text-xs text-destructive">
                {{ errorMessage }}
              </p>
            </FormItem>
          </FormField>

          <div class="grid md:grid-cols-2 gap-6">

            <!-- Expense Type -->
            <FormField name="expenseType" v-slot="{ field, errorMessage }">
              <FormItem>
                <FormLabel>Expense Type</FormLabel>
                <Select
                  :model-value="field.value"
                  @update:model-value="(value) => { field.onChange(value); nextTick(() => validateField('expenseType')) }"
                >
                  <FormControl>
                    <SelectTrigger :class="errorMessage && 'border-destructive'">
                      <SelectValue placeholder="Choose expense type" />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem v-for="t in EXPENSE_TYPES" :key="t" :value="t">
                      {{ t }}
                    </SelectItem>
                  </SelectContent>
                </Select>
                <p v-if="errorMessage" class="text-xs text-destructive">
                  {{ errorMessage }}
                </p>
              </FormItem>
            </FormField>

            <!-- Amount -->
            <FormField name="amount" v-slot="{ field, errorMessage }">
              <FormItem>
                <FormLabel>Amount</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    placeholder="Enter amount"
                    :model-value="field.value"
                    @update:modelValue="(value) => { field.onChange(value); validateField('amount') }"
                    :class="errorMessage && 'border-destructive focus-visible:ring-destructive'"
                  />
                </FormControl>
                <p v-if="errorMessage" class="text-xs text-destructive">
                  {{ errorMessage }}
                </p>
              </FormItem>
            </FormField>

            <!-- Calendar -->
            <FormField name="expenseDate" v-slot="{ field, errorMessage }">
              <FormItem>
                <FormLabel>Expense Date</FormLabel>

                <Popover v-model:open="isDateOpen">
                  <PopoverTrigger as-child>
                    <FormControl>
                      <Button
                        variant="outline"
                        class="w-full justify-start text-left font-normal"
                        :class="errorMessage && 'border-destructive text-destructive'"
                      >
                        <CalendarIcon class="mr-2 h-4 w-4" />
                        {{
                          field.value
                            ? format(new Date(`${field.value}T00:00:00`), "PPP")
                            : "Pick a date"
                        }}
                      </Button>
                    </FormControl>
                  </PopoverTrigger>

                  <PopoverContent class="w-auto p-0">
                    <Calendar
                      :model-value="field.value ? parseDate(field.value) : undefined"
                      @update:modelValue="(d: DateValue | undefined) => {
                        field.onChange(d ? format(toDate(d), 'yyyy-MM-dd') : '')
                        nextTick(() => validateField('expenseDate'))
                        isDateOpen = false
                      }"
                      :isDateDisabled="(date) => {
                        const jsDate = toDate(date)
                        const today = new Date()
                        today.setHours(0, 0, 0, 0)

                        // Disable future dates
                        if (jsDate > today) return true

                        // Disable dates older than 30 days
                        const thirtyDaysAgo = new Date(today)
                        thirtyDaysAgo.setDate(today.getDate() - 30)
                        if (jsDate < thirtyDaysAgo) return true

                        return false
                      }"
                    />
                  </PopoverContent>
                </Popover>

                <p v-if="errorMessage" class="text-xs text-destructive">
                  {{ errorMessage }}
                </p>
              </FormItem>
            </FormField>

          </div>

          <!-- Description -->
          <FormField name="description" v-slot="{ field, errorMessage }">
            <FormItem>
              <FormLabel>Description</FormLabel>
              <FormControl>
                <Textarea
                  placeholder="Describe the expense..."
                  :model-value="field.value"
                  @update:modelValue="(value) => { field.onChange(value); validateField('description') }"
                  :class="errorMessage && 'border-destructive focus-visible:ring-destructive'"
                />
              </FormControl>

              <div class="flex justify-between text-xs text-muted-foreground">
                <span v-if="errorMessage" class="text-destructive">
                  {{ errorMessage }}
                </span>
                <span :class="(values.description?.length ?? 0) > 1000 ? 'text-destructive' : ''">
                  {{ values.description?.length ?? 0 }}/1000
                </span>
              </div>
            </FormItem>
          </FormField>

          <!-- Receipt -->
          <div class="space-y-2">
            <label class="text-sm font-medium">
              Receipt {{ Number(values.amount) > 500 ? '(mandatory)' : '(optional)' }}
            </label>
            <div
              class="border-2 border-dashed rounded-xl p-6 text-sm text-muted-foreground transition-colors"
              :class="isDragging ? 'border-primary bg-primary/5 text-foreground' : 'border-border'"
              @dragover.prevent="onDragOver"
              @dragleave.prevent="onDragLeave"
              @drop.prevent="onDrop"
            >
              <div class="flex items-center gap-2 mb-3">
                <Upload class="h-5 w-5" />
                PDF, JPG, PNG — max 5MB
              </div>
              <div class="flex flex-col gap-3">
                <Input
                  ref="fileInputRef"
                  type="file"
                  accept=".pdf,image/*"
                  @change="onFileChange"
                />
                <p v-if="receiptFile" class="text-xs text-foreground">
                  Selected: {{ receiptFile.name }}
                </p>
                <p v-else class="text-xs text-muted-foreground">
                  Drag and drop a file here, or click to browse.
                </p>
                <p v-if="Number(values.amount) > 500 && !receiptFile" class="text-xs text-destructive">
                  Receipt is required for claims above ₹500
                </p>
              </div>
            </div>
          </div>

          <!-- Actions -->
          <div class="flex justify-end gap-4">
            <Button type="button" variant="outline" @click="resetForm(); clearReceipt()">Cancel</Button>
            <Button type="submit" :disabled="isSubmitting">
              {{ isSubmitting ? "Submitting..." : "Submit Claim" }}
            </Button>
          </div>

        </form>
      </CardContent>
    </Card>
  </div>
</template>
