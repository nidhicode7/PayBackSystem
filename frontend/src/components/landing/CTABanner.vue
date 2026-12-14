<script setup lang="ts">
import { computed } from "vue";
import { useRouter } from "vue-router";
import { useStore } from "vuex";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { Button } from "@/components/ui/button";
import { ArrowRight } from "lucide-vue-next";

const { target, isVisible } = useScrollAnimation(0.2);
const router = useRouter();
const store = useStore();

const isAuthenticated = computed(() => store.getters["auth/isAuthenticated"]);
const user = computed(() => store.state.auth.user);

function getStarted() {
  if (isAuthenticated.value) {
    router.push(user.value?.role === "ADMIN" ? "/admin-dashboard" : "/dashboard");
  } else {
    router.push("/register");
  }
}
</script>

<template>
  <section ref="target" class="py-24 px-6">
    <div
      class="max-w-4xl mx-auto rounded-2xl bg-primary p-12 md:p-16 text-center relative overflow-hidden transition-all duration-700 glow-primary"
      :class="isVisible ? 'opacity-100 translate-y-0 scale-100' : 'opacity-0 translate-y-8 scale-95'"
    >
      <div class="relative z-10">
        <h2 class="text-3xl md:text-4xl font-bold text-primary-foreground mb-4">
          Ready to streamline your expense claims?
        </h2>
        <p class="text-primary-foreground/80 text-lg mb-8 max-w-xl mx-auto">
          Join organizations that trust DicePay for fast, transparent reimbursements.
        </p>
        <Button size="lg" variant="secondary" class="gap-2 text-base px-8" @click="getStarted">
          {{ isAuthenticated ? 'Go to Dashboard' : 'Get Started' }}
          <ArrowRight :size="16" />
        </Button>
      </div>
    </div>
  </section>
</template>
