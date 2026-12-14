<script setup lang="ts">
import { ref, watch, onBeforeUnmount } from "vue";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import { MessageSquare, DollarSign, Calendar, Tag } from "lucide-vue-next";

const chatMessages = [
  { sender: "employee", text: "Hi, I've submitted the receipt for the Q4 dinner. Could you confirm it's legible?", delay: 0 },
  { sender: "admin", text: "Got it! The receipt looks clear. Just need one clarification — were there more than 5 attendees?", delay: 800 },
  { sender: "employee", text: "Yes, there were 6 people total. I've updated the description with all names.", delay: 1600 },
  { sender: "admin", text: "Perfect. Claim approved ✓ — you'll see the reimbursement within 48 hours.", delay: 2400 },
];

const { target, isVisible } = useScrollAnimation(0.15);
const visibleMessages = ref(0);
let timers: number[] = [];

const clearTimers = () => {
  timers.forEach((timer) => clearTimeout(timer));
  timers = [];
};

const runMessages = () => {
  clearTimers();
  visibleMessages.value = 0;
  chatMessages.forEach((msg, i) => {
    timers.push(window.setTimeout(() => (visibleMessages.value = i + 1), msg.delay + 600));
  });
};

watch(isVisible, (visible) => {
  if (!visible) return;
  runMessages();
});

onBeforeUnmount(clearTimers);
</script>

<template>
  <section ref="target" class="py-24 px-6">
    <div class="max-w-6xl mx-auto">
      <div
        class="text-center mb-16 transition-all duration-700"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">Conversations, built in</h2>
        <p class="text-lg text-muted-foreground max-w-xl mx-auto">
          Every claim has its own conversation thread — no more lost emails or Slack messages.
        </p>
      </div>

      <div
        class="grid md:grid-cols-2 gap-8 transition-all duration-700 delay-200"
        :class="isVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
      >
        <div class="rounded-xl border border-border bg-card p-6 card-3d">
          <div class="flex items-center gap-3 mb-6">
            <div class="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center">
              <DollarSign class="w-5 h-5 text-primary" />
            </div>
            <div>
              <h3 class="font-semibold text-foreground">Q4 Client Dinner — NYC</h3>
              <span class="text-xs text-muted-foreground">Claim #1284</span>
            </div>
            <span class="ml-auto px-2.5 py-0.5 rounded-full bg-warning/10 text-warning text-xs font-medium">
              In Review
            </span>
          </div>

          <div class="space-y-4">
            <div v-for="item in [
              { icon: Tag, label: 'Type', value: 'Meals & Entertainment' },
              { icon: DollarSign, label: 'Amount', value: '$284.50' },
              { icon: Calendar, label: 'Submitted', value: 'Feb 10, 2026' },
            ]" :key="item.label" class="flex items-center gap-3 text-sm">
              <component :is="item.icon" class="w-4 h-4 text-muted-foreground" />
              <span class="text-muted-foreground">{{ item.label }}</span>
              <span class="ml-auto font-medium text-foreground">{{ item.value }}</span>
            </div>
          </div>

          <div class="mt-6 pt-4 border-t border-border">
            <div class="text-xs text-muted-foreground mb-2">Attachments</div>
            <div class="flex items-center gap-2 text-sm text-foreground bg-muted/50 rounded-md px-3 py-2">
              📄 receipt_q4_dinner.pdf
            </div>
          </div>
        </div>

        <div class="rounded-xl border border-border bg-card flex flex-col card-3d">
          <div class="px-6 py-4 border-b border-border flex items-center gap-2">
            <MessageSquare class="w-4 h-4 text-primary" />
            <span class="font-medium text-sm text-foreground">Claim Conversation</span>
          </div>

          <div class="flex-1 p-6 space-y-4 min-h-[300px]">
            <div
              v-for="(msg, i) in chatMessages"
              :key="i"
              class="flex transition-all duration-500"
              :class="[
                msg.sender === 'employee' ? 'justify-end' : 'justify-start',
                i < visibleMessages ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-4',
              ]"
            >
              <div
                class="max-w-[80%] rounded-lg px-4 py-2.5 text-sm"
                :class="msg.sender === 'employee' ? 'bg-primary text-primary-foreground' : 'bg-muted text-foreground'"
              >
                <div class="text-xs opacity-70 mb-1">
                  {{ msg.sender === 'employee' ? 'You' : 'Admin' }}
                </div>
                {{ msg.text }}
              </div>
            </div>
          </div>

          <div class="px-6 py-3 border-t border-border">
            <div class="h-9 rounded-md border border-border bg-muted/30 px-3 flex items-center text-sm text-muted-foreground">
              Type a message...
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>
