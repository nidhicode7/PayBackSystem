<script setup lang="ts">
import { computed } from "vue"
import { Badge } from "@/components/ui/badge"

const props = defineProps<{ status?: string }>()

type BadgeConfig = {
  label: string
  className: string
}

const config = computed<BadgeConfig>(() => {
  switch ((props.status ?? "").toUpperCase()) {
    case "APPROVED":
      return {
        label: "Approved",
        className:
          "border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-300",
      }
    case "PENDING":
      return {
        label: "Pending",
        className:
          "border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-300",
      }
    case "REJECTED":
      return {
        label: "Rejected",
        className:
          "border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300",
      }
    default:
      return {
        label: props.status ?? "Unknown",
        className:
          "border-muted-foreground/30 bg-muted text-muted-foreground dark:border-muted-foreground/30",
      }
  }
})
</script>

<template>
  <Badge variant="outline" :class="config.className">
    {{ config.label }}
  </Badge>
</template>
