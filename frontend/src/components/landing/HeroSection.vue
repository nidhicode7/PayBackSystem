<!--
@author Nidhishaa
-->
<script setup lang="ts">
import { computed } from "vue";
import { useRouter } from "vue-router";
import { useStore } from "vuex";
import { Button } from "@/components/ui/button";
import { ArrowRight, PlusCircle, Layout } from "lucide-vue-next";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";

/**
 * @author Nidhishaa
 */

const { target, isVisible } = useScrollAnimation(0.1);
const router = useRouter();
const store = useStore();

const isAuthenticated = computed(() => store.getters["auth/isAuthenticated"]);
const user = computed(() => store.state.auth.user);

function submitExpense() {
  if (isAuthenticated.value) {
    router.push(user.value?.role === "ADMIN" ? "/admin-dashboard" : "/dashboard/expenses");
  } else {
    router.push("/login");
  }
}

function managerDashboard() {
  if (isAuthenticated.value) {
    router.push(user.value?.role === "ADMIN" ? "/admin-dashboard" : "/dashboard");
  } else {
    router.push("/login");
  }
}
</script>

<template>
  <section class="relative min-h-screen flex flex-col items-center justify-center pt-24 px-6 overflow-hidden">
    <div class="absolute top-1/4 left-1/4 w-[500px] h-[500px] bg-primary/10 rounded-full blur-[100px] animate-float" />
    <div class="absolute bottom-1/4 right-1/4 w-[400px] h-[400px] bg-accent/40 rounded-full blur-[80px] animate-float-delayed" />
    <div class="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-primary/5 rounded-full blur-[120px]" />

    <div ref="target" class="relative z-10 max-w-5xl mx-auto text-center">
      <div
        class="transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h1 class="text-5xl md:text-7xl font-bold tracking-tight text-foreground mb-6 leading-[1.1]">
          Streamline Expense Management
          <span class="gradient-text"> with Smart Approvals</span>
        </h1>

        <p class="text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto mb-10 leading-relaxed">
          Employees submit expenses effortlessly. Admins control approvals, track budgets,
          and manage reimbursements — all in one powerful platform with real-time tracking.
        </p>

        <div class="flex flex-col sm:flex-row items-center justify-center gap-4 mb-16">
          <Button
            size="lg"
            class="gap-2 text-base px-8 shadow-lg hover:shadow-xl transition-all duration-300 hover:-translate-y-0.5 glow-primary"
            @click="submitExpense"
          >
            <PlusCircle :size="18" />
            Check Expenses
            <ArrowRight :size="16" />
          </Button>
          <Button
            variant="outline"
            size="lg"
            class="gap-2 text-base px-8 hover:-translate-y-0.5 transition-all duration-300"
            @click="managerDashboard"
          >
            <Layout :size="18" />
            View Dashboard
          </Button>
        </div>
      </div>
    </div>

    <div class="absolute bottom-8 left-1/2 -translate-x-1/2 flex flex-col items-center gap-2 text-muted-foreground animate-bounce">
      <span class="text-xs">Scroll to explore</span>
      <div class="w-5 h-8 rounded-full border-2 border-muted-foreground/30 flex justify-center pt-1">
        <div class="w-1 h-2 rounded-full bg-primary/50" />
      </div>
    </div>
  </section>
</template>
