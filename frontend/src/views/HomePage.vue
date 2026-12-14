<script setup lang="ts">
import DotBackground from "@/components/DotBackground.vue";
import Navbar from "@/components/landing/Navbar.vue";
import HeroSection from "@/components/landing/HeroSection.vue";
import ProductDemo from "@/components/landing/ProductDemo.vue";
import FeaturesSection from "@/components/landing/FeaturesSection.vue";
import ConversationShowcase from "@/components/landing/ConversationShowcase.vue";
import ProcessSection from "@/components/landing/ProcessSection.vue";
import StatsSection from "@/components/landing/StatsSection.vue";
import FAQSection from "@/components/landing/FAQSection.vue";
import CTABanner from "@/components/landing/CTABanner.vue";
import Footer from "@/components/landing/Footer.vue";
</script>

<template>
  <div class="relative min-h-screen w-full bg-gradient-to-br from-background via-background to-accent/20 overflow-x-hidden selection:bg-primary selection:text-primary-foreground text-foreground">
    <DotBackground />
    <div class="relative z-10">
      <Navbar />
      <HeroSection />
      <ProductDemo />
      <FeaturesSection />
      <ConversationShowcase />
      <ProcessSection />
      <StatsSection />
      <FAQSection />
      <CTABanner />
      <Footer />
    </div>
  </div>
</template>
