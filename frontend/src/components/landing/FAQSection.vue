<script setup lang="ts">
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { ChevronDown } from "lucide-vue-next";

    const faqs = [
  {
    q: "How do I submit an expense claim?",
    a: "Go to the 'New Claim' page and complete the form with your expense details — title, category, amount, date, and description. Upload a clear copy of your receipt, then click Submit. Your claim will be sent to the admin for review.",
  },
  {
    q: "What happens if my claim is rejected?",
    a: "If your claim is rejected, you will receive a notification explaining the reason. You can review the details in your claim history and take appropriate action if needed.",
  },
  {
    q: "How do I reopen a rejected claim?",
    a: "Open your Claim History, locate the rejected claim, and select 'Request Reopen'. You can provide additional information or upload supporting documents before resubmitting it for review.",
  },
  {
    q: "How does the conversation feature work?",
    a: "Each claim includes a dedicated conversation thread. You and the admin can exchange messages directly within the claim to clarify details, request information, or provide updates.",
  },
  {
    q: "How long does the approval process take?",
    a: "Approval times may vary depending on claim complexity and documentation. You can monitor the status of your claim in real time from your dashboard.",
  },
]


const { target, isVisible } = useScrollAnimation(0.1);
</script>

<template>
  <section id="faq" ref="target" class="py-24 px-6 scroll-mt-24">
    <div class="max-w-3xl mx-auto">
      <div
        class="text-center mb-12 transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">Frequently asked questions</h2>
        <p class="text-lg text-muted-foreground">
          Everything you need to know about submitting and managing expense claims.
        </p>
      </div>

      <div
        class="transition-all duration-700 delay-200"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <div class="w-full">
          <details v-for="(faq, i) in faqs" :key="i" class="group border-b border-border py-4">
            <summary class="list-none cursor-pointer text-left text-foreground font-medium flex items-center justify-between gap-4">
              <span>{{ faq.q }}</span>
              <ChevronDown class="w-4 h-4 text-muted-foreground transition-transform duration-200 group-open:rotate-180" />
            </summary>
            <div class="pt-3 text-muted-foreground text-sm leading-relaxed">
              {{ faq.a }}
            </div>
          </details>
        </div>
      </div>
    </div>
  </section>
</template>
