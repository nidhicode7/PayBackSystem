<script setup lang="ts">
defineOptions({ name: 'AppNavbar' })
import { ref, computed, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { useStore } from "vuex";
import { Button } from "@/components/ui/button";
import { Menu, X, ArrowRight } from "lucide-vue-next";

const navLinks = [
  { label: "Live Demo", sectionId: "demo" },
  { label: "Features", sectionId: "features" },
  { label: "How It Works", sectionId: "how-it-works" },
  { label: "FAQs", sectionId: "faq" },
];
const mobileOpen = ref(false);
const isHovering = ref(false);
const closeTimer = ref<ReturnType<typeof setTimeout> | null>(null);
const router = useRouter();
const store = useStore();

const isAuthenticated = computed(() => store.getters["auth/isAuthenticated"]);
const user = computed(() => store.state.auth.user);
const userInitial = computed(() => user.value?.name?.charAt(0).toUpperCase() || "U");

function goToLogin() {
  router.push("/login");
  mobileOpen.value = false;
}

function goToRegister() {
  router.push("/register");
  mobileOpen.value = false;
}

function goToDashboard() {
  const target = user.value?.role === "ADMIN" ? "/admin-dashboard" : "/dashboard";
  router.push(target);
  mobileOpen.value = false;
  isHovering.value = false;
}

async function navigateToSection(sectionId: string) {
  mobileOpen.value = false;

  if (router.currentRoute.value.path !== "/") {
    await router.push({ path: "/", hash: `#${sectionId}` });
    return;
  }

  const section = document.getElementById(sectionId);
  if (section) {
    section.scrollIntoView({ behavior: "smooth", block: "start" });
  } else {
    await router.push({ path: "/", hash: `#${sectionId}` });
  }
}

function cancelClose() {
  if (closeTimer.value) {
    clearTimeout(closeTimer.value);
    closeTimer.value = null;
  }
}

function openProfileMenu() {
  cancelClose();
  isHovering.value = true;
}

function scheduleCloseProfileMenu() {
  cancelClose();
  closeTimer.value = setTimeout(() => {
    isHovering.value = false;
  }, 180);
}

function logout() {
  store.commit("auth/CLEAR_AUTH");
  cancelClose();
  isHovering.value = false;
  mobileOpen.value = false;
  setTimeout(() => {
    router.push("/");
  }, 100);
}

onBeforeUnmount(() => {
  cancelClose();
});
</script>

<template>
  <nav class="fixed top-4 left-1/2 -translate-x-1/2 z-50 w-[95%] max-w-6xl rounded-2xl glass">
    <div class="px-6 h-14 flex items-center justify-between">
      <div class="flex items-center gap-2">
        <div class="w-8 h-8 rounded-lg bg-primary flex items-center justify-center">
          <span class="text-primary-foreground font-bold text-sm">D</span>
        </div>
        <span class="font-bold text-lg text-foreground">DicePay</span>
      </div>

      <div class="hidden md:flex items-center gap-8">
        <button
          v-for="link in navLinks"
          :key="link.sectionId"
          type="button"
          class="text-sm text-muted-foreground hover:text-foreground transition-colors"
          @click="navigateToSection(link.sectionId)"
        >
          {{ link.label }}
        </button>
      </div>

      <div class="hidden md:flex items-center gap-3">
        <template v-if="!isAuthenticated">
          <Button variant="ghost" size="sm" @click="goToLogin">Login</Button>
          <Button size="sm" @click="goToRegister">Sign Up</Button>
        </template>

        <template v-else>
          <div class="relative" @mouseenter="openProfileMenu" @mouseleave="scheduleCloseProfileMenu">
            <div class="w-8 h-8 rounded-full bg-primary text-white flex items-center justify-center font-semibold cursor-pointer text-sm">
              {{ userInitial }}
            </div>

            <div
              v-if="isHovering"
              class="absolute right-0 mt-2 w-52 rounded-lg border border-slate-200 bg-white shadow-lg overflow-hidden z-50"
              @mouseenter="openProfileMenu"
              @mouseleave="scheduleCloseProfileMenu"
            >
              <div class="px-3 py-2.5 space-y-0.5">
                <p class="text-sm font-semibold text-slate-900 truncate">
                  {{ user?.name }}
                </p>
                <p class="text-xs text-slate-500 truncate">
                  {{ user?.email || 'employee@example.com' }}
                </p>
              </div>

              <div class="h-px bg-slate-200" />

              <button
                class="w-full text-left px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 transition-colors flex items-center gap-2"
                @click="goToDashboard"
              >
                <ArrowRight class="h-4 w-4" />
                Go to Dashboard
              </button>

              <button class="w-full text-left px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50 transition-colors flex items-center gap-2" @click="logout">
                <ArrowRight class="h-4 w-4" />
                Logout
              </button>
            </div>
          </div>
        </template>
      </div>

      <button class="md:hidden text-foreground" @click="mobileOpen = !mobileOpen">
        <Menu v-if="!mobileOpen" :size="24" />
        <X v-else :size="24" />
      </button>
    </div>

    <div v-if="mobileOpen" class="md:hidden px-6 pb-4">
      <button
        v-for="link in navLinks"
        :key="link.sectionId"
        type="button"
        class="block py-2 text-sm text-muted-foreground hover:text-foreground transition-colors"
        @click="navigateToSection(link.sectionId)"
      >
        {{ link.label }}
      </button>
      <div class="flex gap-3 mt-3">
        <template v-if="!isAuthenticated">
          <Button variant="ghost" size="sm" @click="goToLogin">Login</Button>
          <Button size="sm" @click="goToRegister">Sign Up</Button>
        </template>
        <template v-else>
          <Button size="sm" @click="goToDashboard">Dashboard</Button>
          <Button variant="ghost" size="sm" @click="logout">Logout</Button>
        </template>
      </div>
    </div>
  </nav>
</template>
