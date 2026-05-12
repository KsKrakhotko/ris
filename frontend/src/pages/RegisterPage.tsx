import { type FormEvent, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import axios from 'axios'
import { getApiErrorMessage } from '../api/client'
import { useAuthStore } from '../store/authStore'

function safeReturnPath(from: unknown): string {
  if (typeof from !== 'string' || !from.startsWith('/')) return '/'
  if (from.startsWith('//')) return '/'
  return from
}

export function RegisterPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const fromState = (location.state as { from?: string } | null)?.from
  const setTokens = useAuthStore((s) => s.setTokens)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [verificationCode, setVerificationCode] = useState('')
  const [codeSent, setCodeSent] = useState(false)
  const [sendingCode, setSendingCode] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const base = `${import.meta.env.VITE_API_BASE ?? ''}/api/v1`

  async function sendCode(e?: FormEvent) {
    e?.preventDefault()
    setError(null)
    if (!email.trim()) {
      setError('Укажите email, на который отправить код')
      return
    }
    setSendingCode(true)
    try {
      await axios.post(`${base}/auth/register/send-code`, { email: email.trim() })
      setCodeSent(true)
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отправить код'))
    } finally {
      setSendingCode(false)
    }
  }

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      const { data } = await axios.post<{ accessToken: string; refreshToken: string }>(`${base}/auth/register`, {
        email: email.trim(),
        password,
        firstName,
        lastName,
        verificationCode: verificationCode.trim(),
      })
      setTokens(data.accessToken, data.refreshToken)
      await loadProfile()
      navigate(safeReturnPath(fromState))
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось зарегистрироваться'))
    }
  }

  return (
    <div className="ticket-auth-shell">
      <div className="ticket-auth-card">
        <div className="ticket-auth-logo">
          <i className="fa-solid fa-user-plus" aria-hidden />
          <h1>Регистрация</h1>
        </div>
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="ticket-label" htmlFor="reg-first">
              Имя
            </label>
            <input id="reg-first" className="ticket-input" value={firstName} onChange={(e) => setFirstName(e.target.value)} required />
          </div>
          <div>
            <label className="ticket-label" htmlFor="reg-last">
              Фамилия
            </label>
            <input id="reg-last" className="ticket-input" value={lastName} onChange={(e) => setLastName(e.target.value)} required />
          </div>
          <div>
            <label className="ticket-label" htmlFor="reg-email">
              Email
            </label>
            <input id="reg-email" className="ticket-input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </div>
          <div className="flex flex-col gap-2 sm:flex-row sm:items-end">
            <button type="button" className="ticket-btn-outline w-full shrink-0 sm:w-auto" disabled={sendingCode} onClick={() => void sendCode()}>
              <i className="fa-solid fa-envelope" aria-hidden />
              {codeSent ? 'Отправить код ещё раз' : 'Отправить код на почту'}
            </button>
            {codeSent && (
              <p className="ticket-muted text-sm">
                Проверьте почту и папку «Спам». Если нет файла <code className="text-xs">application-local.yml</code> с SMTP,
                код выводится в лог сервера (WARN).
              </p>
            )}
          </div>
          <div>
            <label className="ticket-label" htmlFor="reg-code">
              Код из письма (6 цифр)
            </label>
            <input
              id="reg-code"
              className="ticket-input max-w-[12rem]"
              inputMode="numeric"
              autoComplete="one-time-code"
              pattern="\d{6}"
              maxLength={6}
              value={verificationCode}
              onChange={(e) => setVerificationCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
              required
            />
          </div>
          <div>
            <label className="ticket-label" htmlFor="reg-pass">
              Пароль (мин. 8 символов)
            </label>
            <input
              id="reg-pass"
              className="ticket-input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              minLength={8}
              required
            />
          </div>
          {error && <p className="ticket-alert-error">{error}</p>}
          <button type="submit" className="ticket-btn-primary w-full">
            <i className="fa-solid fa-check" aria-hidden />
            Создать аккаунт
          </button>
        </form>
        <p className="mt-6 text-center text-sm text-[var(--ticket-slate)]">
          Уже есть аккаунт?{' '}
          <Link to="/login" className="ticket-link" state={fromState ? { from: fromState } : undefined}>
            Вход
          </Link>
        </p>
      </div>
    </div>
  )
}
