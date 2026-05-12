import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import { api } from '../api/client'
import type { UserProfile } from '../types'

type AuthState = {
  accessToken: string | null
  refreshToken: string | null
  profile: UserProfile | null
  setTokens: (access: string, refresh: string) => void
  logout: () => void
  loadProfile: () => Promise<void>
  hasRole: (role: UserProfile['roles'][number]) => boolean
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      accessToken: null,
      refreshToken: null,
      profile: null,
      setTokens: (access, refresh) => set({ accessToken: access, refreshToken: refresh }),
      logout: () => set({ accessToken: null, refreshToken: null, profile: null }),
      loadProfile: async () => {
        const { data } = await api.get<UserProfile>('/users/me')
        set({ profile: data })
      },
      hasRole: (role) => {
        const roles = get().profile?.roles ?? []
        return roles.includes(role)
      },
    }),
    {
      name: 'festival-auth',
      // Профиль в persist — чтобы роли (ADMIN и т.д.) были сразу после F5, и блок «заявки» на карточке фестиваля не пропадал до догрузки /users/me
      partialize: (s) => ({ accessToken: s.accessToken, refreshToken: s.refreshToken, profile: s.profile }),
    },
  ),
)
