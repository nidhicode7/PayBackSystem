<script setup lang="ts">
import { markRaw } from "vue";
import { useScrollAnimation } from "@/hooks/useScrollAnimation";
import {
  FileText,
  Upload,
  Clock,
  MessageSquare,
  History,
  RotateCcw,
  CheckCircle,
  BarChart3,
  Bell,
  Shield,
  Users,
  Layers,
} from "lucide-vue-next";

const employeeFeatures = [
  { icon: markRaw(FileText), title: "Submit Claims in Seconds", description: "Fill a simple form with amount, category, description and upload receipts instantly." },
  { icon: markRaw(Upload), title: "Receipt Upload", description: "Attach PDFs, images, or any document format as proof of expense — drag and drop supported." },
  { icon: markRaw(Clock), title: "Real-time Status Tracking", description: "Track your claim from submission through review to reimbursement with live status updates." },
  { icon: markRaw(MessageSquare), title: "Chat with Admin", description: "Every claim has a dedicated conversation thread — clarify details directly without email chains." },
  { icon: markRaw(History), title: "Complete Claim History", description: "View all past submissions with statuses, amounts, dates, and complete audit trail in one place." },
  { icon: markRaw(RotateCcw), title: "Request Reopen", description: "Wrongly rejected? Submit a reopen request with additional context for re-review." },
];

const adminFeatures = [
  { icon: markRaw(CheckCircle), title: "Centralized Approval Dashboard", description: "Review, approve, or reject claims from a single powerful dashboard with filters and search." },
  { icon: markRaw(Layers), title: "Reopen Request Management", description: "Handle reopen requests efficiently — review additional context and make informed decisions." },
  { icon: markRaw(Users), title: "Bulk Operations", description: "Approve or reject multiple claims at once. Perfect for end-of-month processing cycles." },
  { icon: markRaw(Bell), title: "Email Notifications", description: "Automatic email alerts for new submissions, status changes, and conversation replies." },
  { icon: markRaw(BarChart3), title: "Analytics Dashboard", description: "Comprehensive insights into spending patterns, category breakdowns, and department budgets." },
  { icon: markRaw(Shield), title: "Audit & Compliance", description: "Full audit trail for every claim — who submitted, who approved, when, and all conversations." },
];

const { target: empRef, isVisible: empVisible } = useScrollAnimation(0.05);
const { target: adminRef, isVisible: adminVisible } = useScrollAnimation(0.05);
</script>

<template>
  <section id="features" class="py-24 px-6 bg-muted/30 relative scroll-mt-24">
    <div class="max-w-6xl mx-auto relative z-10">
      <div ref="empRef" class="mb-24">
        <div
          class="text-center mb-16 transition-all duration-700"
          :class="empVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
        >
          <span class="inline-block px-3 py-1 rounded-full bg-primary/10 text-primary text-xs font-semibold mb-4 tracking-wide uppercase">
            For Employees
          </span>
          <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">Submit & track with ease</h2>
          <p class="text-lg text-muted-foreground max-w-xl mx-auto">
            Everything employees need to submit expenses, track progress, and communicate with admins.
          </p>
        </div>
        <div class="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
          <div
            v-for="(feature, i) in employeeFeatures"
            :key="feature.title"
            class="group p-6 rounded-xl border border-border bg-card card-3d transition-all duration-500"
            :class="empVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
            :style="{ transitionDelay: empVisible ? `${i * 80}ms` : '0ms' }"
          >
            <div class="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center mb-4 group-hover:bg-primary/20 group-hover:scale-110 transition-all duration-300">
              <component :is="feature.icon" class="w-5 h-5 text-primary" />
            </div>
            <h3 class="font-semibold text-foreground mb-2">{{ feature.title }}</h3>
            <p class="text-sm text-muted-foreground leading-relaxed">{{ feature.description }}</p>
          </div>
        </div>
      </div>

      <div ref="adminRef" id="solutions" class="pt-12 mt-12 border-t border-border scroll-mt-20">
        <div
          class="text-center mb-16 transition-all duration-700"
          :class="adminVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
        >
          <span class="inline-block px-3 py-1 rounded-full bg-primary/10 text-primary text-xs font-semibold mb-4 tracking-wide uppercase">
            For Admins
          </span>
          <h2 class="text-3xl md:text-5xl font-bold text-foreground mb-4">Complete control & visibility</h2>
          <p class="text-lg text-muted-foreground max-w-xl mx-auto">
            Powerful tools to manage approvals, track budgets, and maintain compliance across your organization.
          </p>
        </div>
        <div class="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
          <div
            v-for="(feature, i) in adminFeatures"
            :key="feature.title"
            class="group p-6 rounded-xl border border-border bg-card card-3d transition-all duration-500"
            :class="adminVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'"
            :style="{ transitionDelay: adminVisible ? `${i * 80}ms` : '0ms' }"
          >
            <div class="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center mb-4 group-hover:bg-primary/20 group-hover:scale-110 transition-all duration-300">
              <component :is="feature.icon" class="w-5 h-5 text-primary" />
            </div>
            <h3 class="font-semibold text-foreground mb-2">{{ feature.title }}</h3>
            <p class="text-sm text-muted-foreground leading-relaxed">{{ feature.description }}</p>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>
