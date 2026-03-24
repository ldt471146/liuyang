import type { CurrentUserProfile } from '@/api/auth'
import { AUTH_PROFILE_KEY, AUTH_TOKEN_KEY } from '@/constants/auth'

export function readToken(): string {
  return localStorage.getItem(AUTH_TOKEN_KEY) ?? ''
}

export function writeToken(token: string) {
  localStorage.setItem(AUTH_TOKEN_KEY, token)
}

export function readProfile(): CurrentUserProfile | null {
  const raw = localStorage.getItem(AUTH_PROFILE_KEY)
  return raw ? (JSON.parse(raw) as CurrentUserProfile) : null
}

export function writeProfile(profile: CurrentUserProfile) {
  localStorage.setItem(AUTH_PROFILE_KEY, JSON.stringify(profile))
}

export function clearAuthStorage() {
  localStorage.removeItem(AUTH_TOKEN_KEY)
  localStorage.removeItem(AUTH_PROFILE_KEY)
}
