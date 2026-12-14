<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { cn } from '@/lib/utils'

interface Props {
  value: number
  prefix?: string
  suffix?: string
  duration?: number
  decimals?: number
  class?: string
}

const props = withDefaults(defineProps<Props>(), {
  prefix: '',
  suffix: '',
  duration: 1200,
  decimals: 0,
})

const display = ref(0)
let frame: number | null = null
let startTime = 0
let startValue = 0

const animate = (now: number) => {
  const elapsed = now - startTime
  const progress = Math.min(elapsed / props.duration, 1)
  const eased = 1 - Math.pow(1 - progress, 3)
  const current = startValue + (props.value - startValue) * eased
  display.value = current
  if (progress < 1) {
    frame = requestAnimationFrame(animate)
  }
}

watch(
  () => props.value,
  () => {
    startValue = display.value
    startTime = performance.now()
    if (frame) cancelAnimationFrame(frame)
    frame = requestAnimationFrame(animate)
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  if (frame) cancelAnimationFrame(frame)
})
</script>

<template>
  <span :class="cn('inline-block max-w-full overflow-hidden text-ellipsis whitespace-nowrap align-baseline tabular-nums', props.class)">
    {{ props.prefix }}{{ props.decimals > 0 ? display.toFixed(props.decimals) : Math.round(display).toLocaleString() }}{{ props.suffix }}
  </span>
</template>
