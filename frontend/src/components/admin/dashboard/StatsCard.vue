<script setup lang="ts">
import { computed } from 'vue'
import { cn } from '@/lib/utils'
import AnimatedCounter from './AnimatedCounter.vue'

interface Props {
  label: string
  value: number
  prefix?: string
  suffix?: string
  decimals?: number
  accent?: 'default' | 'warning' | 'success' | 'destructive'
}

const props = withDefaults(defineProps<Props>(), {
  prefix: '',
  suffix: '',
  decimals: 0,
  accent: 'default',
})

const accentClass = computed(() => {
  const map = {
    default: 'from-primary/10 to-primary/5 border-primary/20',
    warning: 'from-warning/10 to-warning/5 border-warning/20',
    success: 'from-success/10 to-success/5 border-success/20',
    destructive: 'from-destructive/10 to-destructive/5 border-destructive/20',
  }
  return map[props.accent]
})

const iconAccentClass = computed(() => {
  const map = {
    default: 'text-primary',
    warning: 'text-warning',
    success: 'text-success',
    destructive: 'text-destructive',
  }
  return map[props.accent]
})
</script>

<template>
  <div
    :class="
      cn(
        'hover-lift group relative h-full min-h-[118px] overflow-hidden rounded-2xl border bg-gradient-to-br p-4 sm:min-h-[128px] sm:p-5 transition-all',
        accentClass,
      )
    "
  >
    <div class="flex items-start justify-between gap-2">
      <div class="min-w-0 flex-1 space-y-1.5 sm:space-y-2">
        <p class="text-xs sm:text-sm font-medium text-muted-foreground leading-snug break-words">{{ props.label }}</p>
        <AnimatedCounter
          :value="props.value"
          :prefix="props.prefix"
          :suffix="props.suffix"
          :decimals="props.decimals"
          class="block max-w-full font-bold tracking-tight leading-none text-foreground text-[clamp(1.05rem,5.2vw,1.75rem)] sm:text-[clamp(1.2rem,2.6vw,1.875rem)]"
        />
      </div>
      <div :class="cn('shrink-0 rounded-xl p-2 sm:p-2.5 bg-card/60', iconAccentClass)">
        <slot name="icon" />
      </div>
    </div>
  </div>
</template>
