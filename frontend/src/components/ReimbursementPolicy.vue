<script setup lang="ts">
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card"
import { Badge } from "@/components/ui/badge"
import {
  FileCheck,
  Calendar,
  Clock,
  Receipt,
  RotateCcw,
  Lock,
  IndianRupee,
} from "lucide-vue-next"
</script>

<template>
  <div class="max-w-4xl mx-auto space-y-8">
    <div>
      <h2 class="text-3xl font-bold">Reimbursement Policy</h2>
      <p class="text-muted-foreground">Guidelines and rules for expense reimbursement claims</p>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>Claim Submission Guidelines</CardTitle>
        <CardDescription>
          Please review these policies before submitting your expense claims
        </CardDescription>
      </CardHeader>

      <CardContent class="space-y-6">
        <!-- Maximum Reimbursement Limit -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <IndianRupee class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center gap-2">
              <h3 class="font-semibold text-lg">Maximum Reimbursement Limit</h3>
              <Badge variant="outline">Important</Badge>
            </div>
            <p class="text-sm text-muted-foreground">
              The maximum amount you can claim per individual expense is <strong class="text-foreground">₹20,000</strong>.
              Claims exceeding this amount will be automatically rejected by the system.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Claim Window -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <Calendar class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center gap-2">
              <h3 class="font-semibold text-lg">Claim Submission Window</h3>
              <Badge variant="outline">Time-Sensitive</Badge>
            </div>
            <p class="text-sm text-muted-foreground">
              You must submit your expense claim <strong class="text-foreground">within 30 days</strong> after the expense date.
              Claims for expenses older than 30 days cannot be submitted and will not be processed.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Processing Time -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <Clock class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <h3 class="font-semibold text-lg">Reimbursement Processing Time</h3>
            <p class="text-sm text-muted-foreground">
              Once your claim is approved, you can expect to receive your reimbursement within
              <strong class="text-foreground">7–14 business days</strong>. Processing times may vary during peak periods.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Receipt Requirement -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <Receipt class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center gap-2">
              <h3 class="font-semibold text-lg">Receipt Requirement</h3>
              <Badge variant="outline">Mandatory</Badge>
            </div>
            <p class="text-sm text-muted-foreground">
              A valid receipt is <strong class="text-foreground">mandatory for all claims above ₹500</strong>.
              Claims exceeding this amount without a receipt will be automatically rejected.
              Receipts must be in PDF, JPEG, or PNG format and should not exceed 5 MB in size.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Reopen Policy -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <RotateCcw class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center gap-2">
              <h3 class="font-semibold text-lg">Claim Reopen Policy</h3>
              <Badge variant="destructive">One-Time Only</Badge>
            </div>
            <p class="text-sm text-muted-foreground">
              If your claim is rejected, you can request to <strong class="text-foreground">reopen it only once</strong>.
              If the reopened claim is rejected again, it will be <strong class="text-foreground">permanently blocked</strong> and
              cannot be modified or resubmitted. Please ensure all necessary documentation and information are provided
              before requesting a reopen.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Final Decision Rule -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <Lock class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center gap-2">
              <h3 class="font-semibold text-lg">Final Decision Rule</h3>
              <Badge variant="outline">Read-Only</Badge>
            </div>
            <p class="text-sm text-muted-foreground">
              Once a claim has been <strong class="text-foreground">approved or rejected</strong>, it
              <strong class="text-foreground">cannot be edited or deleted</strong>.
              You can only edit or delete claims that are in <strong class="text-foreground">PENDING</strong> status.
              Please review your claim carefully before submission.
            </p>
          </div>
        </div>

        <div class="border-t border-border"></div>

        <!-- Edit & Delete Permissions -->
        <div class="flex gap-4">
          <div class="shrink-0 mt-1">
            <div class="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
              <FileCheck class="w-5 h-5 text-primary" />
            </div>
          </div>
          <div class="flex-1 space-y-2">
            <h3 class="font-semibold text-lg">Edit & Delete Permissions</h3>
            <p class="text-sm text-muted-foreground">
              You can only modify or delete claims that are in <strong class="text-foreground">PENDING</strong> status.
              Once reviewed (approved or rejected), claims become immutable to maintain audit trail integrity.
            </p>
          </div>
        </div>
      </CardContent>
    </Card>

    <!-- Additional Notes -->
    <Card>
      <CardHeader>
        <CardTitle>Additional Notes</CardTitle>
      </CardHeader>
      <CardContent class="space-y-3 text-sm text-muted-foreground">
        <ul class="list-disc list-inside space-y-2">
          <li>All claims are subject to management approval and verification</li>
          <li>False or fraudulent claims may result in disciplinary action</li>
          <li>Keep original receipts for your records as they may be requested for audit purposes</li>
          <li>Ensure all claim information is accurate and complete to avoid processing delays</li>
          <li>For any questions or clarifications, please contact the finance department</li>
        </ul>
      </CardContent>
    </Card>
  </div>
</template>
