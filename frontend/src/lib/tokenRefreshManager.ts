/**
 * Token Refresh Manager
 * 
 * Implements proactive token refresh mechanism:
 * - Decodes access token to extract expiry time
 * - Schedules refresh 60 seconds before actual expiry
 * - Silently refreshes token without user interaction
 * - Updates Vuex store with new token
 */

import { setAccessToken } from './authToken'
import store from '../store'

let refreshTimer: ReturnType<typeof setTimeout> | null = null
let refreshMutex = false

/**
 * Decode JWT token payload (client-side only, no verification)
 * WARNING: Only use for reading non-sensitive data
 */
export function decodeToken(token: string): Record<string, unknown> | null {
  try {
    const parts = token.split('.')
    if (parts.length !== 3) return null

    const decoded = JSON.parse(atob(parts[1]))
    return decoded
  } catch (error) {
    console.error('❌ Token decode failed:', error)
    return null
  }
}

/**
 * Get time remaining until token expiry (in milliseconds)
 */
export function getTimeUntilExpiry(token: string): number | null {
  const decoded = decodeToken(token)
  if (!decoded || !decoded.exp) {
    console.warn('⚠️ Cannot determine token expiry')
    return null
  }

  const expiryTimeMs = (decoded.exp as number) * 1000 // exp is in seconds
  const currentTimeMs = Date.now()
  const timeUntilExpiry = expiryTimeMs - currentTimeMs

  return timeUntilExpiry > 0 ? timeUntilExpiry : 0
}

/**
 * Stop the refresh timer
 */
export function stopRefreshTimer(): void {
  if (refreshTimer) {
    clearTimeout(refreshTimer)
    refreshTimer = null
    console.log('🛑 Refresh timer stopped')
  }
}

/**
 * Start proactive token refresh timer
 * Refreshes 60 seconds before token expiry
 */
export function startRefreshTimer(accessToken: string): void {
  stopRefreshTimer() // Clear any existing timer

  const timeUntilExpiry = getTimeUntilExpiry(accessToken)

  if (timeUntilExpiry === null) {
    console.warn('⚠️ Cannot start refresh timer: unable to determine token expiry')
    return
  }

  const REFRESH_BUFFER_MS = 120 * 1000 // 120 seconds before expiry
  const refreshTime = timeUntilExpiry - REFRESH_BUFFER_MS

  if (refreshTime <= 0) {
    console.warn('⚠️ Token expires within 60 seconds, skipping proactive refresh')
    return
  }

  const refreshTimeSeconds = (refreshTime / 1000).toFixed(1)
  console.log(`⏱️ Proactive refresh scheduled in ${refreshTimeSeconds} seconds`)

  refreshTimer = setTimeout(async () => {
    await refreshTokenProactively()
  }, refreshTime)
}

/**
 * Proactively refresh token (called by timer, not by API failure)
 */
export async function refreshTokenProactively(): Promise<void> {
  // Prevent duplicate refresh calls
  if (refreshMutex) {
    console.warn('⚠️ Refresh already in progress, skipping duplicate')
    return
  }

  refreshMutex = true

  try {
    console.log('🔄 Starting proactive token refresh...')

    // Use helper for API base URL
    const { getApiBaseUrl } = await import('./api');
    const response = await fetch(`${getApiBaseUrl()}/auth/refresh`, {
      method: 'POST',
      credentials: 'include', // Important: send refresh token cookie
      headers: {
        'Content-Type': 'application/json',
      },
    })

    if (!response.ok) {
      throw new Error(`Refresh failed with status ${response.status}`)
    }

    const data = await response.json()
    const newAccessToken = data.accessToken

    console.log('✅ Proactive refresh successful, new token obtained')

    // Update token in storage
    setAccessToken(newAccessToken)

    // Update Vuex store
    if (store.state.auth.user) {
      store.commit('auth/SET_AUTH', {
        token: newAccessToken,
        user: store.state.auth.user,
      })
    }

    // Schedule next refresh
    startRefreshTimer(newAccessToken)
  } catch (error) {
    console.error('❌ Proactive refresh failed:', error)
    // If proactive refresh fails, don't logout immediately
    // The reactive 401 handler will catch failed API calls
  } finally {
    refreshMutex = false
  }
}
