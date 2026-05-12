import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'

export function OAuthCallbackPage() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const setTokens = useAuthStore((s) => s.setTokens)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const access = params.get('accessToken')
    const refresh = params.get('refreshToken')
    if (!access || !refresh) {
      setError('Отсутствуют токены в callback URL')
      return
    }
    ;(async () => {
      try {
        setTokens(access, refresh)
        await loadProfile()
        navigate('/festivals', { replace: true })
      } catch {
        setError('Не удалось загрузить профиль')
      }
    })()
  }, [loadProfile, navigate, params, setTokens])

  if (error) {
    return (
      <div className="ticket-card max-w-md mx-auto text-center">
        <i className="fa-solid fa-circle-exclamation mb-3 text-2xl text-[var(--ticket-danger)]" aria-hidden />
        <p className="ticket-alert-error">{error}</p>
      </div>
    )
  }
  return (
    <div className="ticket-auth-shell">
      <div className="ticket-auth-card text-center">
        <i className="fa-solid fa-spinner fa-spin text-2xl text-[var(--ticket-purple)]" aria-hidden />
        <p className="ticket-muted mt-4">Завершение входа…</p>
      </div>
    </div>
  )
}
