import { defineStore } from 'pinia'

import { getProfileApi, loginApi, logoutApi, type CurrentUserProfile, type LoginPayload } from '@/api/auth'
import { clearAuthStorage, readProfile, readToken, writeProfile, writeToken } from '@/utils/auth'

interface AuthState {
  token: string
  profile: CurrentUserProfile | null
  initialized: boolean
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: readToken(),
    profile: readProfile(),
    initialized: false
  }),
  getters: {
    menus: (state) => state.profile?.menus ?? [],
    nickname: (state) => state.profile?.nickname ?? '访客'
  },
  actions: {
    async login(payload: LoginPayload) {
      const response = await loginApi(payload)
      this.token = response.token
      this.profile = response.profile
      this.initialized = true
      writeToken(response.token)
      writeProfile(response.profile)
    },
    async fetchProfile() {
      const profile = await getProfileApi()
      this.profile = profile
      this.token = readToken()
      this.initialized = true
      writeProfile(profile)
    },
    async logout() {
      try {
        await logoutApi()
      } finally {
        this.clear()
      }
    },
    restore() {
      this.token = readToken()
      this.profile = readProfile()
    },
    clear() {
      this.token = ''
      this.profile = null
      this.initialized = false
      clearAuthStorage()
    }
  }
})
