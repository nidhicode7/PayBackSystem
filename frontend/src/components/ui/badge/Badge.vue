<script setup lang="ts">
import { computed } from "vue"
import type { HTMLAttributes } from "vue"
import type { BadgeVariants } from "."
import { Primitive } from "reka-ui"
import { cn } from "@/lib/utils"
import { badgeVariants } from "."

const props = withDefaults(defineProps<{
  as?: string
  asChild?: boolean
  variant?: BadgeVariants["variant"]
  class?: HTMLAttributes["class"]
}>(), {
  as: "div",
  asChild: false,
})

const delegatedProps = computed(() => ({
  as: props.as,
  asChild: props.asChild,
}))
</script>

<template>
  <Primitive
    data-slot="badge"
    :class="cn(badgeVariants({ variant }), props.class)"
    v-bind="delegatedProps"
  >
    <slot />
  </Primitive>
</template>
