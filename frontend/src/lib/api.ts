
import { getEnv } from './env'

// API base URL: same-origin /api by default (proxied to the backend by Vite in dev, Vercel in prod)
export function getApiBaseUrl() {
  return getEnv('VITE_API_URL', '/api')
}

const rawBaseUrl = getApiBaseUrl();
const API_BASE_URL = rawBaseUrl.endsWith("/") ? rawBaseUrl.slice(0, -1) : rawBaseUrl;
export function buildApiUrl(path: string): string {
  if (!API_BASE_URL) {
    return path.startsWith("/") ? path : `/${path}`;
  }
  return path.startsWith("/") ? `${API_BASE_URL}${path}` : `${API_BASE_URL}/${path}`;
}

export function getAuthHeaders(): Record<string, string> {
  const token =
    sessionStorage.getItem("access_token") ||
    sessionStorage.getItem("authToken") ||
    sessionStorage.getItem("token") ||
    localStorage.getItem("access_token") ||
    localStorage.getItem("authToken") ||
    localStorage.getItem("token");

  if (!token) return {};
  return { Authorization: `Bearer ${token}` };
}
