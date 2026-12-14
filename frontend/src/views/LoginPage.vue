<!--
@author Nidhishaa
-->
<script setup lang="ts">
import { ref, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { Button } from '../components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { useToast } from '../hooks/useToast'
import apiService from '@/services/api'
import DotBackground from '@/components/DotBackground.vue'
import { Eye, EyeOff, ArrowLeft, ShieldCheck, User } from 'lucide-vue-next'

/**
 * @author Nidhishaa
 */

const router = useRouter()
const { toast } = useToast()
const store = useStore()

// Form states
const selectedRole = computed({
  get: () => store.state.auth.selectedRole as 'ADMIN' | 'EMPLOYEE',
  set: (value) => store.dispatch('auth/setSelectedRole', value),
})

// Step 1: Credentials
const email = ref('')
const password = ref('')
const showPassword = ref(false)

// Login: Basic password validation only (8+ characters)
// Users just enter their registered password - no strict requirements needed
const isPasswordValid = computed(() => password.value.length >= 8)

// Account lockout after failed attempts
const failedAttempts = ref(0)
const isLockedOut = ref(false)
const lockoutSecondsRemaining = ref(0)
let lockoutTimerInterval: NodeJS.Timeout | null = null

function startLockoutTimer() {
  isLockedOut.value = true
  lockoutSecondsRemaining.value = 30
  if (lockoutTimerInterval) clearInterval(lockoutTimerInterval)

  lockoutTimerInterval = setInterval(() => {
    lockoutSecondsRemaining.value--
    if (lockoutSecondsRemaining.value <= 0) {
      if (lockoutTimerInterval) clearInterval(lockoutTimerInterval)
      isLockedOut.value = false
      failedAttempts.value = 0
    }
  }, 1000)
}

// Step 2: OTP Verification
const showOtpForm = ref(false)
const otp = ref('')
const otpExpirySeconds = ref(60)
const isOtpExpired = computed(() => otpExpirySeconds.value <= 0)

const errorMessage = ref('')
const isLoading = ref(false)

// Countdown timer for OTP expiry
let otpTimerInterval: NodeJS.Timeout | null = null

function startOtpTimer() {
  otpExpirySeconds.value = 60
  if (otpTimerInterval) clearInterval(otpTimerInterval)

  otpTimerInterval = setInterval(() => {
    otpExpirySeconds.value--
    if (otpExpirySeconds.value <= 0) {
      if (otpTimerInterval) clearInterval(otpTimerInterval)
    }
  }, 1000)
}

/**
 * Step 1: Send credentials and trigger 2FA for ADMIN, or direct login for EMPLOYEE
 */
async function handleLogin() {
  isLoading.value = true
  errorMessage.value = ''

  try {
    // Check if account is locked out
    if (isLockedOut.value) {
      toast({
        variant: 'destructive',
        title: 'Account Locked',
        description: `Too many failed attempts. Please try again in ${lockoutSecondsRemaining.value} seconds.`,
      })
      isLoading.value = false
      return
    }

    console.log('🔐 Step 1: Login with credentials', {
      email: email.value,
      role: selectedRole.value,
    })

    if (!email.value || !password.value) {
      toast({
        variant: 'warning',
        title: 'Missing credentials',
        description: 'Email and password are required',
      })
      isLoading.value = false
      return
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    if (!emailRegex.test(email.value)) {
      toast({
        variant: 'warning',
        title: 'Invalid email',
        description: 'Please enter a valid email address',
      })
      isLoading.value = false
      return
    }

    if (!isPasswordValid.value) {
      toast({
        variant: 'warning',
        title: 'Invalid password',
        description: 'Password must meet all requirements',
      })
      isLoading.value = false
      return
    }

    // Admin uses 2FA with OTP, Employee uses direct login
    if (selectedRole.value === 'ADMIN') {
      // Admin login with 2FA
      console.log('🔐 Admin login with 2FA')

      // Call 2FA endpoint for admin
      const response = await apiService.post<{
        accessToken: string
        userId: string
        name: string
        email: string
        role: 'ADMIN' | 'EMPLOYEE'
      }>('/auth/admin/login-2fa', {
        email: email.value,
        password: password.value,
      }, false)

      // Reset failed attempts on success
      failedAttempts.value = 0

      console.log('✅ OTP sent successfully to admin:', response)

      toast({
        variant: 'default',
        title: 'OTP Sent',
        description: `We've sent a 6-digit code to ${email.value}`,
      })

      // Move to OTP verification form
      showOtpForm.value = true
      startOtpTimer()
    } else {
      // Employee direct login without 2FA
      console.log('🔐 Employee login without 2FA')

      const response = await apiService.post<{
        accessToken: string
        userId: string
        name: string
        email: string
        role: 'ADMIN' | 'EMPLOYEE'
      }>('/auth/login', {
        email: email.value,
        password: password.value,
      }, false)

      // Reset failed attempts on success
      failedAttempts.value = 0

      console.log('✅ Employee login successful:', response)

      // Store token and user data
      if (response.accessToken) {
        localStorage.setItem('authToken', response.accessToken)
        const userData = {
          id: response.userId,
          name: response.name,
          email: response.email,
          role: response.role,
        }
        localStorage.setItem('user', JSON.stringify(userData))

        // Also store in Vuex for reactivity
        await store.dispatch('auth/setAuth', {
          token: response.accessToken,
          user: userData,
        })

        toast({
          variant: 'success',
          title: 'Login successful',
          description: 'Redirecting to dashboard...',
        })

        // Redirect to employee dashboard
        setTimeout(() => {
          console.log('📝 Redirecting to employee dashboard')
          router.push('/dashboard')
        }, 1000)
      }
    }

  } catch (error) {
    // Increment failed attempts
    failedAttempts.value++

    const message = error instanceof Error ? error.message : 'Login failed. Please try again.'
    console.error('❌ Login error:', message, error)
    errorMessage.value = message

    // Check if we've exceeded max attempts
    if (failedAttempts.value >= 3) {
      toast({
        variant: 'destructive',
        title: 'Account Locked',
        description: 'Too many failed attempts. Account locked for 30 seconds.',
      })
      startLockoutTimer()
    } else {
      toast({
        variant: 'destructive',
        title: 'Login failed',
        description: `${message} (${3 - failedAttempts.value} attempts remaining)`,
      })
    }
  } finally {
    isLoading.value = false
  }
}

/**
 * Step 2: Verify OTP and complete login
 */
async function handleOtpVerification() {
  isLoading.value = true
  errorMessage.value = ''

  try {
    console.log('🔐 Step 2: Verify OTP', {
      email: email.value,
      otpLength: otp.value.length,
    })

    if (!otp.value || otp.value.length !== 6) {
      toast({
        variant: 'warning',
        title: 'Invalid OTP',
        description: 'OTP must be 6 digits',
      })
      return
    }

    if (isOtpExpired.value) {
      toast({
        variant: 'destructive',
        title: 'OTP Expired',
        description: 'Please request a new OTP and try again',
      })
      showOtpForm.value = false
      resetForm()
      return
    }

    // Verify OTP and get tokens
    const response = await apiService.post<{
      accessToken: string
      userId: string
      name: string
      email: string
      role: 'ADMIN' | 'EMPLOYEE'
    }>('/auth/verify-otp', {
      email: email.value,
      otp: otp.value,
    }, false)

    console.log('✅ OTP verified! User logged in:', response)

    // Store tokens in Vuex
    await store.dispatch('auth/setAuth', {
      token: response.accessToken,
      user: {
        id: response.userId,
        name: response.name,
        email: response.email,
        role: response.role,
      },
    })

    toast({
      variant: 'default',
      title: 'Login Successful',
      description: `Welcome back, ${response.name}!`,
    })

    // Redirect based on role
    if (selectedRole.value === 'ADMIN') {
      console.log('📊 Redirecting to admin dashboard')
      router.push('/admin-dashboard')
    } else {
      console.log('📝 Redirecting to employee dashboard')
      router.push('/dashboard')
    }

  } catch (error) {
    const message = error instanceof Error ? error.message : 'OTP verification failed. Please try again.'
    console.error('❌ OTP verification error:', message, error)
    errorMessage.value = message

    toast({
      variant: 'destructive',
      title: 'Verification Failed',
      description: message,
    })
  } finally {
    isLoading.value = false
  }
}

function goBack() {
  showOtpForm.value = false
  otp.value = ''
  errorMessage.value = ''
  if (otpTimerInterval) clearInterval(otpTimerInterval)
}

function resetForm() {
  email.value = ''
  password.value = ''
  otp.value = ''
  errorMessage.value = ''
  showOtpForm.value = false
  if (otpTimerInterval) clearInterval(otpTimerInterval)
  if (lockoutTimerInterval) clearInterval(lockoutTimerInterval)
}

function goToRegister() {
  router.push('/register')
}

// Cleanup on unmount
onUnmounted(() => {
  if (otpTimerInterval) clearInterval(otpTimerInterval)
  if (lockoutTimerInterval) clearInterval(lockoutTimerInterval)
})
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
              Secure Login
            </div>
          </div>
          <CardTitle class="text-2xl md:text-3xl font-bold text-center text-foreground">
            Welcome back to DicePay
          </CardTitle>
          <CardDescription class="text-center text-muted-foreground">
            {{ showOtpForm ? 'Verify your identity to continue' : 'Sign in to continue to your workspace' }}
          </CardDescription>
        </CardHeader>

        <CardContent>
        <!-- STEP 1: LOGIN FORM -->
        <form v-if="!showOtpForm" @submit.prevent="handleLogin" class="space-y-4">
          <!-- Role Selection -->
          <div class="space-y-2">
            <label class="block text-sm font-medium text-foreground">Select Role</label>
            <div class="grid grid-cols-2 gap-2 rounded-xl bg-muted/50 p-1">
              <button
                type="button"
                @click="selectedRole = 'EMPLOYEE'"
                :class="[
                  'inline-flex items-center justify-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition-all',
                  selectedRole === 'EMPLOYEE' ? 'bg-primary text-primary-foreground shadow-md' : 'text-muted-foreground hover:text-foreground'
                ]"
              >
                <User class="w-4 h-4" />
                Employee
              </button>
              <button
                type="button"
                @click="selectedRole = 'ADMIN'"
                :class="[
                  'inline-flex items-center justify-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition-all',
                  selectedRole === 'ADMIN' ? 'bg-primary text-primary-foreground shadow-md' : 'text-muted-foreground hover:text-foreground'
                ]"
              >
                <ShieldCheck class="w-4 h-4" />
                Admin
              </button>
            </div>
          </div>

          <!-- Email Input -->
          <div class="space-y-2">
            <label for="email" class="block text-sm font-medium text-foreground">Email Address</label>
            <input
              v-model="email"
              type="email"
              id="email"
              placeholder="you@company.com"
              class="w-full px-4 py-2.5 rounded-lg border border-border bg-background/80 text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
              required
            />
            <p v-if="email && !email.includes('@')" class="text-xs text-destructive">Please enter a valid email</p>
          </div>

          <!-- Password Input -->
          <div class="space-y-2">
            <label for="password" class="block text-sm font-medium text-foreground">Password</label>
            <div class="relative">
              <input
                v-model="password"
                :type="showPassword ? 'text' : 'password'"
                id="password"
                placeholder="Enter your password"
                class="w-full px-4 py-2.5 pr-10 rounded-lg border border-border bg-background/80 text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
                required
              />
              <button
                type="button"
                @click="showPassword = !showPassword"
                class="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground transition-colors"
                :title="showPassword ? 'Hide password' : 'Show password'"
              >
                <EyeOff v-if="showPassword" class="w-4 h-4" />
                <Eye v-else class="w-4 h-4" />
              </button>
            </div>
            <p v-if="password" :class="isPasswordValid ? 'text-xs text-success' : 'text-xs text-warning'">
              {{ isPasswordValid ? 'Password looks good' : 'Password must be at least 8 characters' }}
            </p>
          </div>

          <!-- Lockout Warning -->
          <div v-if="isLockedOut" class="bg-destructive/10 border border-destructive/30 text-destructive text-sm p-4 rounded-lg text-center">
            <strong class="block mb-2">Account Locked</strong>
            <p class="text-lg font-bold mb-1">{{ lockoutSecondsRemaining }}s</p>
            <p class="text-xs">Too many failed attempts. Please wait before trying again.</p>
          </div>

          <!-- Info Message -->
          <div
            v-if="selectedRole === 'ADMIN'"
            class="bg-primary/10 border border-primary/25 text-primary text-xs p-3 rounded-lg"
          >
            <strong>Admin login uses 2FA:</strong> A one-time OTP will be sent to your email after credentials are verified.
          </div>


          <!-- Submit Button -->
          <Button
            type="submit"
            :disabled="isLoading || !email || !password || !isPasswordValid || isLockedOut"
            class="w-full rounded-lg font-medium py-2.5 bg-primary hover:bg-primary/90 text-primary-foreground disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {{ isLockedOut
              ? `Locked (${lockoutSecondsRemaining}s)`
              : (isLoading ? 'Processing...' : (selectedRole === 'ADMIN' ? 'Send OTP' : 'Login'))
            }}
          </Button>

          <!-- Register Link -->
          <div class="flex gap-2">
            <Button
              type="button"
              @click="goToRegister"
              variant="outline"
              class="flex-1 rounded-lg border-border bg-background/60 hover:bg-accent/50"
            >
              Create Account
            </Button>
          </div>

          <!-- Footer Message -->
          <p class="text-center text-xs text-muted-foreground bg-muted/50 py-2 rounded-lg">
            {{ selectedRole === 'ADMIN'
              ? 'Admin login only. Contact your administrator.'
              : 'New here? Click "Create Account" to register.' }}
          </p>
        </form>

        <!-- STEP 2: OTP VERIFICATION FORM -->
        <form v-else @submit.prevent="handleOtpVerification" class="space-y-4">
          <!-- Email Display -->
          <div class="bg-muted/50 border border-border p-3 rounded-lg">
            <p class="text-xs text-muted-foreground">Verifying:</p>
            <p class="text-sm font-semibold text-foreground">{{ email }}</p>
          </div>

          <!-- OTP Input -->
          <div class="space-y-2">
            <label for="otp" class="block text-sm font-medium text-foreground">Enter OTP Code</label>
            <input
              v-model="otp"
              type="text"
              id="otp"
              placeholder="000000"
              maxlength="6"
              inputmode="numeric"
              class="w-full px-4 py-3 text-center text-2xl tracking-widest rounded-lg border border-border bg-background/80 font-mono text-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
              required
            />
            <p class="text-xs text-muted-foreground">We sent a 6-digit code to your email</p>
          </div>

          <!-- Expiry Timer -->
          <div class="flex items-center justify-between bg-muted/50 border border-border p-3 rounded-lg">
            <span class="text-sm text-muted-foreground">Code expires in:</span>
            <span :class="otpExpirySeconds <= 10 ? 'text-destructive font-bold' : 'text-success font-bold'">
              {{ otpExpirySeconds }}s
            </span>
          </div>

          <!-- Error Message -->
          <div v-if="errorMessage" class="bg-destructive/10 border border-destructive/30 text-destructive text-xs p-3 rounded-lg">
            {{ errorMessage }}
          </div>

          <!-- Verify Button -->
          <Button
            type="submit"
            :disabled="isLoading || otp.length !== 6 || isOtpExpired"
            class="w-full rounded-lg font-medium py-2.5 bg-primary hover:bg-primary/90 text-primary-foreground disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {{ isLoading ? 'Verifying...' : 'Verify & Login' }}
          </Button>

          <!-- Back Button -->
          <Button
            type="button"
            @click="goBack"
            variant="outline"
            class="w-full rounded-lg border-border bg-background/60 hover:bg-accent/50"
          >
            Back to Login
          </Button>

          <!-- Resend OTP Link -->
          <div class="text-center">
            <p class="text-xs text-muted-foreground">
              Didn't receive the code?
              <button
                type="button"
                @click="handleLogin"
                class="text-primary hover:text-primary/80 font-semibold"
              >
                Resend OTP
              </button>
            </p>
          </div>
        </form>
        </CardContent>
      </Card>
    </div>
  </div>
</template>

<style scoped>
input:focus,
select:focus,
button:focus-visible {
  transition: all 0.3s ease;
}

/* Numeric OTP input styling */
input[inputmode="numeric"]::placeholder {
  letter-spacing: 8px;
}
</style>

