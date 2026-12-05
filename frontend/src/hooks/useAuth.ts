import type { AdminRole } from '@/types/annual'
import { fetchMe } from '@/api/annual'

const TOKEN_KEY = 'annual-meeting-token'
const USER_KEY = 'annual-meeting-user'
const SESSION_CHECK_INTERVAL_MS = 15000

export interface StoredAdmin {
  username: string
  role: AdminRole
}

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function saveSession(token: string, user: StoredAdmin): void {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function getSessionUser(): StoredAdmin | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as StoredAdmin
  } catch {
    return null
  }
}

export function clearSession(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function isSuperAdmin(): boolean {
  return getSessionUser()?.role === 'ADMIN'
}

export function useSessionHeartbeat(): void {
  const route = useRoute()
  let timer: number | undefined

  function checkSession(): void {
    if (
      !getToken() ||
      !route.path.startsWith('/admin') ||
      route.path === '/admin/login'
    ) {
      return
    }
    fetchMe().catch(() => undefined)
  }

  onMounted(() => {
    checkSession()
    timer = window.setInterval(checkSession, SESSION_CHECK_INTERVAL_MS)
  })
  onUnmounted(() => {
    if (timer !== undefined) {
      window.clearInterval(timer)
    }
  })
}
