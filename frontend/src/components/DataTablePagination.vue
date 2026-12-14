<script setup lang="ts">
import Button from '@/components/ui/button/Button.vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { computed } from 'vue'

interface DataTablePaginationProps {
  currentPage: number
  totalPages: number
  totalItems: number
  itemsPerPage: number
}

const props = defineProps<DataTablePaginationProps>()

const emit = defineEmits<{
  (e: 'page-change', page: number): void
}>()

const startItem = computed(() => (props.currentPage - 1) * props.itemsPerPage + 1)

const endItem = computed(() => Math.min(props.currentPage * props.itemsPerPage, props.totalItems))

const pages = computed(() => Array.from({ length: props.totalPages }, (_, i) => i + 1))

function changePage(page: number) {
  if (page < 1 || page > props.totalPages) return
  emit('page-change', page)
}
</script>

<template>
  <div
    class="flex flex-col gap-3 border-t border-border px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
  >
    <p class="text-sm text-muted-foreground">
      Showing
      <span class="font-medium text-foreground">{{ startItem }}</span>
      to
      <span class="font-medium text-foreground">{{ endItem }}</span>
      of
      <span class="font-medium text-foreground">{{ totalItems }}</span>
      results
    </p>

    <div class="flex flex-wrap items-center gap-2">
      <!-- Previous -->
      <Button
        variant="outline"
        size="sm"
        :disabled="currentPage === 1"
        @click="changePage(currentPage - 1)"
      >
        <ChevronLeft class="h-4 w-4" />
        <span class="hidden sm:inline">Previous</span>
      </Button>

      <!-- Page numbers -->
      <div class="hidden items-center gap-1 sm:flex">
        <Button
          v-for="page in pages"
          :key="page"
          :variant="page === currentPage ? 'default' : 'ghost'"
          size="sm"
          class="h-8 w-8 p-0"
          @click="changePage(page)"
        >
          {{ page }}
        </Button>
      </div>

      <!-- Next -->
      <Button
        variant="outline"
        size="sm"
        :disabled="currentPage === totalPages"
        @click="changePage(currentPage + 1)"
      >
        <span class="hidden sm:inline">Next</span>
        <ChevronRight class="h-4 w-4" />
      </Button>
    </div>
  </div>
</template>
