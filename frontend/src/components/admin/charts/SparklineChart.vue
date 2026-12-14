<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

interface Point {
  day: string
  claims: number
}

const props = defineProps<{ data: Point[] }>()

const width = 600
const height = 140
const paddingX = 16
const paddingY = 18
const innerPadding = 4
const baselineY = height - paddingY

const animated = ref(false)
const revealWidth = ref(0)
const containerRef = ref<HTMLDivElement | null>(null)
const hoveredIndex = ref<number | null>(null)
const tooltipX = ref(0)
const tooltipY = ref(0)
const targetX = ref(0)
const targetY = ref(0)
let rafId: number | null = null

const points = computed(() => {
  if (props.data.length === 0) return []
  const values = props.data.map((d) => d.claims)
  const max = Math.max(...values, 1)
  const min = Math.min(...values, 0)
  const range = max - min || 1
  return props.data.map((d, i) => {
    const x = paddingX + (i / (props.data.length - 1 || 1)) * (width - paddingX * 2)
    const usableHeight = baselineY - paddingY - innerPadding
    const normalized = (d.claims - min) / range
    const y = baselineY - normalized * usableHeight
    return { x, y }
  })
})

const smoothPath = computed(() => {
  if (points.value.length === 0) return ''
  if (points.value.length === 1) return `M ${points.value[0].x} ${points.value[0].y}`
  const d: string[] = []
  const tension = 0.25
  d.push(`M ${points.value[0].x} ${points.value[0].y}`)
  for (let i = 0; i < points.value.length - 1; i += 1) {
    const p0 = points.value[i - 1] ?? points.value[i]
    const p1 = points.value[i]
    const p2 = points.value[i + 1]
    const p3 = points.value[i + 2] ?? p2
    const cp1x = p1.x + (p2.x - p0.x) * tension
    const cp1y = p1.y + (p2.y - p0.y) * tension
    const cp2x = p2.x - (p3.x - p1.x) * tension
    const cp2y = p2.y - (p3.y - p1.y) * tension
    d.push(`C ${cp1x} ${cp1y}, ${cp2x} ${cp2y}, ${p2.x} ${p2.y}`)
  }
  return d.join(' ')
})

const areaPath = computed(() => {
  if (points.value.length === 0) return ''
  const line = smoothPath.value
  const last = points.value[points.value.length - 1]
  const first = points.value[0]
  return `${line} L ${last.x} ${baselineY} L ${first.x} ${baselineY} Z`
})

const linePath = computed(() => smoothPath.value)

onMounted(() => {
  requestAnimationFrame(() => {
    animated.value = true
    revealWidth.value = width
  })
})

const onMouseMove = (event: MouseEvent) => {
  if (!containerRef.value || points.value.length === 0) return
  const rect = containerRef.value.getBoundingClientRect()
  const relativeX = event.clientX - rect.left
  const ratio = Math.min(1, Math.max(0, relativeX / rect.width))
  const index = Math.round(ratio * (points.value.length - 1))
  const wasHovering = hoveredIndex.value !== null
  hoveredIndex.value = index
  const point = points.value[index]
  if (point) {
    const scaleX = rect.width / width
    targetX.value = point.x * scaleX
    targetY.value = rect.height - 18
  } else {
    targetX.value = relativeX
    targetY.value = rect.height - 18
  }
  if (!wasHovering) {
    tooltipX.value = targetX.value
    tooltipY.value = targetY.value
  }
}

const onMouseLeave = () => {
  hoveredIndex.value = null
}

const smoothStep = () => {
  const ease = 0.18
  tooltipX.value += (targetX.value - tooltipX.value) * ease
  tooltipY.value += (targetY.value - tooltipY.value) * ease
  rafId = requestAnimationFrame(smoothStep)
}

onMounted(() => {
  rafId = requestAnimationFrame(smoothStep)
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
})
</script>

<template>
  <div ref="containerRef" class="relative h-36 w-full pb-4" @mousemove="onMouseMove" @mouseleave="onMouseLeave">
    <svg :viewBox="`0 0 ${width} ${height}`" preserveAspectRatio="none" class="h-full w-full">
      <defs>
        <linearGradient id="claimsGradient" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="hsl(230 60% 52% / 0.25)" />
          <stop offset="100%" stop-color="hsl(230 60% 52% / 0)" />
        </linearGradient>
        <clipPath id="sparklineReveal">
          <rect
            :width="revealWidth"
            :height="height"
            x="0"
            y="0"
            class="sparkline-reveal"
          />
        </clipPath>
      </defs>
      <g clip-path="url(#sparklineReveal)">
        <line
          :x1="paddingX"
          :x2="width - paddingX"
          :y1="baselineY"
          :y2="baselineY"
          stroke="hsl(240 6% 90%)"
          stroke-width="1"
        />
        <path :d="areaPath" fill="url(#claimsGradient)" class="sparkline-area" />
        <path
          :d="linePath"
          fill="none"
          stroke="hsl(230 60% 52%)"
          stroke-width="2.5"
          pathLength="1"
          :class="['sparkline-line', animated ? 'sparkline-line-animate' : '']"
        />
        <circle
          v-if="hoveredIndex !== null"
          :cx="points[hoveredIndex]?.x"
          :cy="points[hoveredIndex]?.y"
          r="4.5"
          fill="hsl(230 60% 52%)"
          stroke="white"
          stroke-width="2"
        />
      </g>
    </svg>
    <div
      v-if="hoveredIndex !== null"
      class="pointer-events-none absolute -translate-x-1/2 -translate-y-full rounded-lg border bg-card px-2 py-1 text-xs shadow-md"
      :style="{ left: `${tooltipX}px`, top: `${tooltipY}px` }"
    >
      <div class="text-muted-foreground">{{ props.data[hoveredIndex]?.day }}</div>
      <div class="font-semibold text-foreground">{{ props.data[hoveredIndex]?.claims }} claims</div>
    </div>
    <svg :viewBox="`0 0 ${width} 20`" preserveAspectRatio="none" class="mt-3 h-5 w-full">
      <text
        v-for="(item, i) in props.data"
        :key="item.day"
        :x="points[i]?.x ?? paddingX"
        y="4"
        text-anchor="middle"
        dominant-baseline="hanging"
        class="sparkline-label"
      >
        {{ item.day }}
      </text>
    </svg>
  </div>
</template>

<style scoped>
.sparkline-reveal {
  transition: width 1.1s ease;
}

.sparkline-line {
  stroke-dasharray: 1;
  stroke-dashoffset: 1;
}

.sparkline-line-animate {
  animation: sparkline-draw 1.1s ease forwards;
}

@keyframes sparkline-draw {
  to {
    stroke-dashoffset: 0;
  }
}

.sparkline-label {
  fill: hsl(215 16% 52%);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  text-rendering: optimizeLegibility;
}
</style>
