<script setup lang="ts">
import { markRaw } from "vue";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { ArrowRight, CheckCircle, MessageSquare, RotateCcw } from "lucide-vue-next";

const capabilities = [
  {
    icon: markRaw(CheckCircle),
    title: "Smart Approval Workflow",
    description: "Claims are routed automatically based on type and amount. Admins get a clean dashboard to approve or reject with one click.",
    highlight: "Reduce approval time by 80%",
  },
  {
    icon: markRaw(MessageSquare),
    title: "Per-Claim Conversations",
    description: "No more back-and-forth emails. Every claim has a built-in conversation thread between the employee and admin.",
    highlight: "Zero context switching",
  },
  {
    icon: markRaw(RotateCcw),
    title: "Reopen & Re-review",
    description: "Employees can request a re-review on rejected claims with additional context. Admins handle reopen requests from their dashboard.",
    highlight: "Fair & transparent process",
  },
];

const { target, isVisible } = useScrollAnimation(0.1);
</script>

<template>
  <section id="pricing" ref="target" class="py-24 px-6">
    <div class="max-w-6xl mx-auto">
      <div
        class="text-center mb-16 transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">Why DicePay?</h2>
        <p class="text-lg text-muted-foreground max-w-xl mx-auto">
          Built for teams that value speed, transparency, and simplicity in expense management.
        </p>
      </div>

      <div class="grid md:grid-cols-3 gap-8">
        <div
          v-for="(cap, i) in capabilities"
          :key="cap.title"
          class="group relative p-8 rounded-2xl border border-border bg-card card-3d transition-all duration-700"
          :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-12'"
          :style="{ transitionDelay: isVisible ? `${i * 150}ms` : '0ms' }"
        >
          <div class="w-12 h-12 rounded-xl bg-primary/10 flex items-center justify-center mb-6 group-hover:bg-primary/20 group-hover:scale-110 transition-all duration-300">
            <component :is="cap.icon" class="w-6 h-6 text-primary" />
          </div>
          <h3 class="text-xl font-bold text-foreground mb-3">{{ cap.title }}</h3>
          <p class="text-muted-foreground text-sm leading-relaxed mb-6">{{ cap.description }}</p>
          <div class="flex items-center gap-2 text-primary text-sm font-semibold">
            <ArrowRight class="w-4 h-4" />
            {{ cap.highlight }}
          </div>
        </div>
      </div>
    </div>
  </section>
</template>
