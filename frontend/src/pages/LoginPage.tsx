import { type FormEvent, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import axios from 'axios'
import { useAuthStore } from '../store/authStore'

function safeReturnPath(from: unknown): string {
  if (typeof from !== 'string' || !from.startsWith('/')) return '/'
  if (from.startsWith('//')) return '/'
  return from
}

export function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const fromState = (location.state as { from?: string } | null)?.from
  const setTokens = useAuthStore((s) => s.setTokens)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      const base = `${import.meta.env.VITE_API_BASE ?? ''}/api/v1`
      const { data } = await axios.post<{ accessToken: string; refreshToken: string }>(`${base}/auth/login`, {
        email,
        password,
      })
      setTokens(data.accessToken, data.refreshToken)
      await loadProfile()
      navigate(safeReturnPath(fromState))
    } catch {
      setError('Неверный email или пароль')
    }
  }

  return (
    <div className="ticket-auth-shell">
      <div className="ticket-auth-card">
        <div className="ticket-auth-logo">
          <i className="fa-solid fa-ticket" aria-hidden />
          <h1>Вход</h1>
        </div>
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="ticket-label" htmlFor="login-email">
              Email
            </label>
            <input
              id="login-email"
              className="ticket-input"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </div>
          <div>
            <label className="ticket-label" htmlFor="login-password">
              Пароль
            </label>
            <input
              id="login-password"
              className="ticket-input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>
          {error && <p className="ticket-alert-error">{error}</p>}
          <button type="submit" className="ticket-btn-primary w-full">
            <i className="fa-solid fa-right-to-bracket" aria-hidden />
            Войти
          </button>
        </form>
        <p className="mt-6 text-center text-sm text-[var(--ticket-slate)]">
          Нет аккаунта?{' '}
          <Link to="/register" className="ticket-link" state={fromState ? { from: fromState } : undefined}>
            Регистрация
          </Link>
        </p>
      </div>
    </div>
  )
}
