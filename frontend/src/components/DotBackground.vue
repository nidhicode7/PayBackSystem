<script setup lang="ts"></script>

<template>
  <div class="fixed inset-0 h-full w-full pointer-events-none z-0 overflow-hidden">
    <div class="dot-layer absolute inset-0 h-full w-full animate-[float_20s_ease-in-out_infinite]" />

    <div class="purple-glow absolute top-0 left-1/2 -translate-x-1/2 w-full max-w-[1000px] h-[500px] rounded-full" />
  </div>
</template>

<style scoped>
.dot-layer {
  background-image: radial-gradient(circle, color-mix(in oklab, var(--primary) 45%, transparent) 1px, transparent 1px);
  background-size: 24px 24px;
  mask-image: radial-gradient(ellipse 80% 80% at 50% 0%, #000 60%, transparent 100%);
}

.purple-glow {
  background: color-mix(in oklab, var(--primary) 14%, transparent);
  filter: blur(120px);
}
</style>
