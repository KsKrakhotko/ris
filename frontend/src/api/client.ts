import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'

export function getApiErrorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError(err)) {
    const status = err.response?.status
    if (status === 401) {
      return 'Сессия недействительна или истекла. Войдите снова.'
    }
    const data = err.response?.data as
      | { message?: string; errors?: Record<string, string[]>; detail?: string }
      | undefined
    if (data && typeof data.message === 'string' && data.message.length > 0) {
      return data.message
    }
    if (data?.errors && typeof data.errors === 'object') {
      const parts = Object.values(data.errors)
        .flat()
        .filter((s) => typeof s === 'string')
      if (parts.length > 0) return parts.join('; ')
    }
    if (data && typeof data.detail === 'string' && data.detail.length > 0) {
      return data.detail
    }
  }
  return fallback
}

const baseURL = `${import.meta.env.VITE_API_BASE ?? ''}/api/v1`

export const api = axios.create({
  baseURL,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use(async (config) => {
  const { useAuthStore } = await import('../store/authStore')
  if (!useAuthStore.persist.hasHydrated()) {
    await useAuthStore.persist.rehydrate()
  }
  const token = useAuthStore.getState().accessToken
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

type Retryable = InternalAxiosRequestConfig & { _retry?: boolean }

api.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config as Retryable | undefined
    const status = error.response?.status
    if (!original || original._retry || original.url?.includes('/auth/refresh')) {
      return Promise.reject(error)
    }
    if (status === 401) {
      const { useAuthStore } = await import('../store/authStore')
      const refresh = useAuthStore.getState().refreshToken
      if (!refresh) {
        useAuthStore.getState().logout()
        return Promise.reject(error)
      }
      original._retry = true
      try {
        const { data } = await axios.post<{ accessToken: string; refreshToken: string }>(
          `${baseURL}/auth/refresh`,
          { refreshToken: refresh },
        )
        useAuthStore.getState().setTokens(data.accessToken, data.refreshToken)
        original.headers.Authorization = `Bearer ${data.accessToken}`
        return api(original)
      } catch {
        useAuthStore.getState().logout()
        return Promise.reject(error)
      }
    }
    return Promise.reject(error)
  },
)
