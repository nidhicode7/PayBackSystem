<!--
@author Nidhishaa
-->
<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import apiService from '../services/api'
import { Button } from '../components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { useToast } from '../hooks/useToast'
import DotBackground from '@/components/DotBackground.vue'
import { Eye, EyeOff, ArrowLeft, UserPlus } from 'lucide-vue-next'
/**
 * @author Nidhishaa
 */

const router = useRouter()
const { toast } = useToast()

const name = ref('')
const email = ref('')
const password = ref('')
const confirmPassword = ref('')
const isLoading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)

// Password validation requirements for registration
const passwordRequirements = computed(() => ({
  length: password.value.length >= 8,
  hasUpperCase: /[A-Z]/.test(password.value),
  hasLowerCase: /[a-z]/.test(password.value),
  hasNumber: /[0-9]/.test(password.value),
  hasSpecialChar: /[!@#$%^&*()_+\-=[\]{};':"\\|,.<>/?]/.test(password.value),
}))

const isPasswordValid = computed(() =>
  passwordRequirements.value.length &&
  passwordRequirements.value.hasLowerCase &&
  passwordRequirements.value.hasNumber &&
  passwordRequirements.value.hasSpecialChar
)

async function handleRegister() {
  if (isLoading.value) return

  isLoading.value = true
  errorMessage.value = ''
  successMessage.value = ''

  try {
    if (!name.value || !email.value || !password.value || !confirmPassword.value) {
      toast({
        variant: 'warning',
        title: 'Missing fields',
        description: 'All fields are required',
      })
      isLoading.value = false
      return
    }

    if (name.value.trim().length < 2) {
      toast({
        variant: 'warning',
        title: 'Invalid name',
        description: 'Name must be at least 2 characters',
      })
      isLoading.value = false
      return
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    if (!emailRegex.test(email.value)) {
      toast({
        variant: 'warning',
        title: 'Invalid email',
        description: 'Valid email required',
      })
      isLoading.value = false
      return
    }

    if (!isPasswordValid.value) {
      toast({
        variant: 'warning',
        title: 'Weak password',
        description: 'Password must meet all requirements',
      })
      isLoading.value = false
      return
    }

    if (password.value !== confirmPassword.value) {
      toast({
        variant: 'warning',
        title: 'Password mismatch',
        description: 'Passwords do not match',
      })
      isLoading.value = false
      return
    }

    await apiService.register({
      name: name.value,
      email: email.value,
      password: password.value,
    })

    successMessage.value = 'Registration successful. Redirecting to login...'

    toast({
      variant: 'success',
      title: 'Registration successful',
      description: 'Redirecting to login...',
    })

    name.value = ''
    email.value = ''
    password.value = ''
    confirmPassword.value = ''

    setTimeout(() => {
      router.push('/login')
    }, 2000)
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Registration failed. Please try again.'
    errorMessage.value = message
    toast({
      variant: 'destructive',
      title: 'Registration failed',
      description: message,
    })
  } finally {
    isLoading.value = false
  }
}

function goToLogin() {
  router.push('/login')
}
</script>

<template>
  <div class="relative min-h-screen w-full bg-gradient-to-br from-background via-background to-accent/20 overflow-hidden">
    <DotBackground />

    <div class="relative z-10 min-h-screen flex items-center justify-center px-4 py-10">
      <Card class="w-full max-w-md glass-strong shadow-2xl border border-border/70">
        <CardHeader class="space-y-3 pb-4">
          <div class="flex items-center justify-between">
            <button class="text-xs text-muted-foreground hover:text-foreground transition-colors inline-flex items-center gap-1" @click="router.push('/')">
              <ArrowLeft class="w-3.5 h-3.5" />
              Back to home
            </button>
            <div class="inline-flex items-center gap-1 rounded-full bg-primary/10 px-2.5 py-1 text-[11px] font-medium text-primary">
              <UserPlus class="w-3.5 h-3.5" />
              Employee Sign Up
            </div>
          </div>
          <CardTitle class="text-2xl md:text-3xl font-bold text-center text-foreground">
            Create your DicePay account
          </CardTitle>
          <CardDescription class="text-center text-muted-foreground">Register to start submitting and tracking claims</CardDescription>
        </CardHeader>

        <CardContent>
        <form @submit.prevent="handleRegister" class="space-y-6">

          <!-- Name -->
          <div class="space-y-2">
            <label class="block text-sm font-medium text-foreground">Full Name</label>
            <input
              v-model="name"
              type="text"
              placeholder="Your name"
              class="w-full px-4 py-2.5 rounded-lg border border-border bg-background/80 text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
            />
          </div>

          <!-- Email -->
          <div class="space-y-2">
            <label class="block text-sm font-medium text-foreground">Email</label>
            <input
              v-model="email"
              type="email"
              placeholder="you@company.com"
              class="w-full px-4 py-2.5 rounded-lg border border-border bg-background/80 text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
            />
          </div>

          <!-- ✅ Password with Strong Requirements -->
          <div class="space-y-2">
            <label class="block text-sm font-medium text-foreground">Password</label>

            <div class="relative">
              <input
                v-model="password"
                :type="showPassword ? 'text' : 'password'"
                placeholder="Create a strong password"
                :class="[
                  'w-full px-4 py-2.5 pr-10 border rounded-lg focus:outline-none transition-all bg-background/80',
                  password.length === 0
                    ? 'border-border focus:ring-primary/40'
                    : isPasswordValid
                      ? 'border-success focus:ring-success/40'
                      : 'border-destructive focus:ring-destructive/40'
                ]"
              />
              <button
                v-if="password"
                type="button"
                @click="showPassword = !showPassword"
                class="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground focus:outline-none"
                :title="showPassword ? 'Hide password' : 'Show password'"
              >
                <EyeOff v-if="showPassword" class="w-4 h-4" />
                <Eye v-else class="w-4 h-4" />
              </button>
            </div>

            <!-- Password Requirements Checklist -->
            <div v-if="password" class="bg-muted/50 border border-border rounded-lg p-3 space-y-1">
              <p class="text-xs font-semibold text-foreground mb-2">Password Requirements:</p>
              <div class="flex items-center gap-2 text-xs">
                <span v-if="passwordRequirements.length" class="text-success">✓</span>
                <span v-else class="text-destructive">✗</span>
                <span>8+ characters</span>
              </div>
              <div class="flex items-center gap-2 text-xs">
                <span v-if="passwordRequirements.hasLowerCase" class="text-success">✓</span>
                <span v-else class="text-destructive">✗</span>
                <span>At least one lowercase letter (a-z)</span>
              </div>
              <div class="flex items-center gap-2 text-xs">
                <span v-if="passwordRequirements.hasNumber" class="text-success">✓</span>
                <span v-else class="text-destructive">✗</span>
                <span>At least one number (0-9)</span>
              </div>
              <div class="flex items-center gap-2 text-xs">
                <span v-if="passwordRequirements.hasSpecialChar" class="text-success">✓</span>
                <span v-else class="text-destructive">✗</span>
                <span>At least one special character (!@#$%^&*)</span>
              </div>
            </div>
          </div>

          <!-- Confirm Password -->
          <div class="space-y-2">
            <label class="block text-sm font-medium text-foreground">Confirm Password</label>
            <div class="relative">
              <input
                v-model="confirmPassword"
                :type="showConfirmPassword ? 'text' : 'password'"
                placeholder="Re-enter password"
                class="w-full px-4 py-2.5 pr-10 rounded-lg border border-border bg-background/80 text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
              />
              <button
                v-if="confirmPassword"
                type="button"
                @click="showConfirmPassword = !showConfirmPassword"
                class="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground focus:outline-none"
                :title="showConfirmPassword ? 'Hide password' : 'Show password'"
              >
                <EyeOff v-if="showConfirmPassword" class="w-4 h-4" />
                <Eye v-else class="w-4 h-4" />
              </button>
            </div>
          </div>

          <!-- Error -->
          <div v-if="errorMessage" class="bg-destructive/10 border border-destructive/30 text-destructive text-sm p-3 rounded-lg">
            {{ errorMessage }}
          </div>

          <!-- Success -->
          <div v-if="successMessage" class="bg-success/10 border border-success/30 text-success text-sm p-3 rounded-lg">
            {{ successMessage }}
          </div>

          <!-- Submit -->
          <Button
            type="submit"
            :disabled="isLoading"
            class="w-full rounded-lg font-medium py-2.5 bg-primary hover:bg-primary/90 text-primary-foreground"
          >
            {{ isLoading ? 'Registering...' : 'Register' }}
          </Button>

          <!-- Back to login -->
          <div class="text-center space-y-2">
            <p class="text-sm text-slate-600">Already have an account?</p>
            <Button
              type="button"
              @click="goToLogin"
              variant="outline"
              class="w-full rounded-lg border-border bg-background/60 hover:bg-accent/50"
            >
              Back to Login
            </Button>
          </div>

        </form>
        </CardContent>
      </Card>
    </div>
  </div>
</template>

<style scoped>
input:focus {
  transition: all 0.3s ease;
}
</style>
