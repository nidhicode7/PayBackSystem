<script setup lang="ts">
defineOptions({ name: 'AppFooter' })
const year = new Date().getFullYear();
</script>

<template>
  <footer class="border-t border-border py-12 px-6">
    <div class="max-w-6xl mx-auto flex flex-col md:flex-row items-center justify-between gap-6">
      <div class="flex items-center gap-2">
        <div class="w-7 h-7 rounded-lg bg-primary flex items-center justify-center">
          <span class="text-primary-foreground font-bold text-xs">D</span>
        </div>
        <span class="font-semibold text-foreground">DicePay</span>
      </div>

      <p class="text-sm text-muted-foreground">© {{ year }} DicePay. All rights reserved.</p>
    </div>
  </footer>
</template>
