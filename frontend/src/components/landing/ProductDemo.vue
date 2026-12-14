<script setup lang="ts">
import { ref, watch, onBeforeUnmount } from "vue";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { Check, Upload } from "lucide-vue-next";

const formSteps = [
  { label: "Claim Title", value: "Q4 Client Dinner — NYC", delay: 0 },
  { label: "Expense Type", value: "Meals & Entertainment", delay: 600 },
  { label: "Amount", value: "$284.50", delay: 1200 },
  { label: "Date", value: "2026-02-10", delay: 1800 },
  { label: "Description", value: "Client dinner with Acme Corp team to discuss Q1 roadmap", delay: 2400 },
];

const { target, isVisible } = useScrollAnimation(0.2);
const activeStep = ref(-1);
const submitted = ref(false);
const iteration = ref(0);
let timers: number[] = [];

const clearTimers = () => {
  timers.forEach((timer) => clearTimeout(timer));
  timers = [];
};

const runAnimation = () => {
  clearTimers();
  activeStep.value = -1;
  submitted.value = false;

  formSteps.forEach((step, i) => {
    timers.push(window.setTimeout(() => (activeStep.value = i), step.delay + 500));
  });

  timers.push(window.setTimeout(() => (submitted.value = true), 3800));
  timers.push(window.setTimeout(() => (iteration.value += 1), 7800));
};

watch([isVisible, iteration], ([visible]) => {
  if (!visible) return;
  runAnimation();
});

onBeforeUnmount(clearTimers);
</script>

<template>
  <section id="demo" ref="target" class="py-24 px-6 relative scroll-mt-24">
    <div class="max-w-5xl mx-auto">
      <div
        class="text-center mb-16 transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">See it in action</h2>
        <p class="text-lg text-muted-foreground max-w-xl mx-auto">
          Submit an expense claim in under 60 seconds — no training required.
        </p>
      </div>

      <div
        class="rounded-2xl border border-border bg-card shadow-2xl overflow-hidden transition-all duration-700 delay-200 card-3d animate-pulse-glow"
        :class="isVisible ? 'opacity-100 translate-y-0 scale-100' : 'opacity-0 translate-y-12 scale-95'"
      >
        <div class="flex items-center gap-2 px-4 py-3 bg-muted/50 border-b border-border">
          <div class="flex gap-1.5">
            <div class="w-3 h-3 rounded-full bg-destructive/60" />
            <div class="w-3 h-3 rounded-full bg-warning/60" />
            <div class="w-3 h-3 rounded-full bg-success/60" />
          </div>
          <div class="flex-1 mx-4">
            <div class="bg-background rounded-md px-3 py-1 text-xs text-muted-foreground text-center max-w-md mx-auto">
              app.dicepay.com/claims/new
            </div>
          </div>
        </div>

        <div class="p-8 md:p-12 bg-background relative">
          <div
            class="max-w-lg mx-auto space-y-5 transition-opacity duration-300"
            :class="submitted ? 'opacity-0 pointer-events-none' : 'opacity-100'"
            :aria-hidden="submitted"
          >
            <h3 class="text-lg font-semibold text-foreground mb-6">New Expense Claim</h3>

            <div
              v-for="(step, i) in formSteps"
              :key="step.label"
              class="transition-all duration-500"
              :class="i <= activeStep ? 'opacity-100 translate-y-0' : 'opacity-30 translate-y-2'"
            >
              <label class="block text-sm font-medium text-muted-foreground mb-1.5">
                {{ step.label }}
              </label>
              <div class="h-10 rounded-md border border-border bg-muted/30 px-3 flex items-center text-sm text-foreground overflow-hidden">
                <span v-if="i <= activeStep" class="typing-animation">{{ step.value }}</span>
                <span v-else class="text-muted-foreground/40">Enter {{ step.label.toLowerCase() }}...</span>
              </div>
            </div>

            <div
              class="transition-all duration-500"
              :class="activeStep >= 4 ? 'opacity-100 translate-y-0' : 'opacity-30 translate-y-2'"
            >
              <label class="block text-sm font-medium text-muted-foreground mb-1.5">Receipt</label>
              <div class="h-20 rounded-md border border-dashed border-border bg-muted/20 flex items-center justify-center gap-2 text-sm text-muted-foreground">
                <Upload :size="16" />
                receipt_q4_dinner.pdf
              </div>
            </div>

            <div class="pt-2 transition-all duration-500" :class="activeStep >= 4 ? 'opacity-100' : 'opacity-30'">
              <div class="h-10 rounded-md bg-primary flex items-center justify-center text-sm font-medium text-primary-foreground">
                Submit Claim
              </div>
            </div>
          </div>

          <div
            class="absolute inset-0 p-8 md:p-12 flex items-center justify-center transition-opacity duration-300"
            :class="submitted ? 'opacity-100' : 'opacity-0 pointer-events-none'"
            :aria-hidden="!submitted"
          >
            <div class="flex flex-col items-center justify-center animate-scale-in">
              <div class="w-16 h-16 rounded-full bg-success/10 flex items-center justify-center mb-4 glow-primary">
                <Check class="w-8 h-8 text-success" />
              </div>
              <h3 class="text-xl font-semibold text-foreground mb-2">Claim Submitted Successfully</h3>
              <p class="text-muted-foreground text-sm">Your claim has been sent to the admin for review.</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>
