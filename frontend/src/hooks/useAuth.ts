import type { AdminRole } from '@/types/annual'

const TOKEN_KEY = 'xuanke-token'
const USER_KEY = 'xuanke-user'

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
