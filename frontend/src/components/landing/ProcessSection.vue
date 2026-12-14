<script setup lang="ts">
import { markRaw } from "vue";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { FileText, Search, CheckCircle, Banknote } from "lucide-vue-next";

const steps = [
  { icon: markRaw(FileText), title: "Submit", description: "Employee fills out the claim form with amount, category, description, and receipt." },
  { icon: markRaw(Search), title: "Review", description: "Admin reviews the claim details, asks questions via the conversation thread." },
  { icon: markRaw(CheckCircle), title: "Approve", description: "Claim is approved (or rejected with reason). Employee is notified instantly." },
  { icon: markRaw(Banknote), title: "Reimburse", description: "Approved amount is processed and the employee receives their reimbursement." },
];

const { target, isVisible } = useScrollAnimation(0.15);
</script>

<template>
  <section id="how-it-works" ref="target" class="py-24 px-6 bg-muted/30 relative scroll-mt-24">
    <div class="max-w-5xl mx-auto relative z-10">
      <div
        class="text-center mb-20 transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">How it works</h2>
        <p class="text-lg text-muted-foreground max-w-xl mx-auto">
          From submission to reimbursement in four simple steps.
        </p>
      </div>

      <div class="relative">
        <div class="hidden md:block absolute top-8 left-[12.5%] right-[12.5%] h-[2px] bg-border">
          <div
            class="h-full bg-primary transition-all duration-[1.5s] ease-out"
            :style="{ width: isVisible ? '100%' : '0%' }"
          />
        </div>

        <div class="grid md:grid-cols-4 gap-12 md:gap-0">
          <div
            v-for="(step, i) in steps"
            :key="step.title"
            class="relative flex flex-col items-center text-center transition-all duration-700"
            :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
            :style="{ transitionDelay: isVisible ? `${i * 200 + 300}ms` : '0ms' }"
          >
            <div class="w-16 h-16 rounded-full bg-card border-2 border-primary flex items-center justify-center mb-5 relative z-10 shadow-lg animate-pulse-glow">
              <component :is="step.icon" class="w-6 h-6 text-primary" />
            </div>
            <span class="text-xs text-muted-foreground font-medium tracking-wide uppercase mb-1">
              Step {{ i + 1 }}
            </span>
            <h3 class="font-bold text-foreground text-lg mb-2">{{ step.title }}</h3>
            <p class="text-sm text-muted-foreground leading-relaxed max-w-[220px]">
              {{ step.description }}
            </p>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>
