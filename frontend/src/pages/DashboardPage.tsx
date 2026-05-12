import { type FormEvent, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, getApiErrorMessage } from '../api/client'
import { StarRatingInput } from '../components/StarRatingInput'
import { useAuthStore } from '../store/authStore'

export function DashboardPage() {
  const profile = useAuthStore((s) => s.profile)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const [settingsOpen, setSettingsOpen] = useState(false)

  const [profileFirstName, setProfileFirstName] = useState('')
  const [profileLastName, setProfileLastName] = useState('')
  const [profileError, setProfileError] = useState<string | null>(null)
  const [profileOk, setProfileOk] = useState<string | null>(null)

  const [newEmail, setNewEmail] = useState('')
  const [emailCode, setEmailCode] = useState('')
  const [emailError, setEmailError] = useState<string | null>(null)
  const [emailOk, setEmailOk] = useState<string | null>(null)

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [newPasswordRepeat, setNewPasswordRepeat] = useState('')
  const [passwordError, setPasswordError] = useState<string | null>(null)
  const [passwordOk, setPasswordOk] = useState<string | null>(null)

  const [reviewStars, setReviewStars] = useState(0)
  const [reviewText, setReviewText] = useState('')
  const [reviewError, setReviewError] = useState<string | null>(null)
  const [reviewOk, setReviewOk] = useState<string | null>(null)

  useEffect(() => {
    void loadProfile()
  }, [loadProfile])

  useEffect(() => {
    if (!profile) return
    setProfileFirstName(profile.firstName)
    setProfileLastName(profile.lastName)
  }, [profile])

  async function submitProfile(e: FormEvent) {
    e.preventDefault()
    setProfileError(null)
    setProfileOk(null)
    if (profileFirstName.trim().length < 1 || profileLastName.trim().length < 1) {
      setProfileError('Имя и фамилия не должны быть пустыми')
      return
    }
    try {
      await api.patch('/users/me/profile', {
        firstName: profileFirstName.trim(),
        lastName: profileLastName.trim(),
      })
      await loadProfile()
      setProfileOk('Профиль обновлён')
    } catch (err: unknown) {
      setProfileError(getApiErrorMessage(err, 'Не удалось обновить профиль'))
    }
  }

  async function sendEmailCode(e: FormEvent) {
    e.preventDefault()
    setEmailError(null)
    setEmailOk(null)
    if (!newEmail.trim()) {
      setEmailError('Укажите новую почту')
      return
    }
    try {
      await api.post('/users/me/email/send-code', { newEmail: newEmail.trim() })
      setEmailOk('Код отправлен на новую почту')
    } catch (err: unknown) {
      setEmailError(getApiErrorMessage(err, 'Не удалось отправить код'))
    }
  }

  async function confirmEmailChange(e: FormEvent) {
    e.preventDefault()
    setEmailError(null)
    setEmailOk(null)
    if (!newEmail.trim() || !emailCode.trim()) {
      setEmailError('Укажите новую почту и код подтверждения')
      return
    }
    try {
      await api.patch('/users/me/email', {
        newEmail: newEmail.trim(),
        verificationCode: emailCode.trim(),
      })
      await loadProfile()
      setEmailCode('')
      setEmailOk('Email успешно изменён')
    } catch (err: unknown) {
      setEmailError(getApiErrorMessage(err, 'Не удалось изменить email'))
    }
  }

  async function submitPassword(e: FormEvent) {
    e.preventDefault()
    setPasswordError(null)
    setPasswordOk(null)
    if (newPassword.length < 8) {
      setPasswordError('Новый пароль должен содержать минимум 8 символов')
      return
    }
    if (newPassword !== newPasswordRepeat) {
      setPasswordError('Повтор пароля не совпадает')
      return
    }
    try {
      await api.patch('/users/me/password', {
        currentPassword,
        newPassword,
      })
      setCurrentPassword('')
      setNewPassword('')
      setNewPasswordRepeat('')
      setPasswordOk('Пароль изменён')
    } catch (err: unknown) {
      setPasswordError(getApiErrorMessage(err, 'Не удалось изменить пароль'))
    }
  }

  async function submitReview(e: FormEvent) {
    e.preventDefault()
    setReviewError(null)
    setReviewOk(null)
    if (reviewStars < 1) {
      setReviewError('Выберите оценку, нажав на звёзды')
      return
    }
    const t = reviewText.trim()
    if (t.length < 3) {
      setReviewError('Комментарий слишком короткий')
      return
    }
    try {
      await api.post('/public/reviews', { stars: reviewStars, comment: t })
      setReviewText('')
      setReviewStars(0)
      setReviewOk('Спасибо! Отзыв опубликован — его можно увидеть на главной странице.')
    } catch (err: unknown) {
      setReviewError(getApiErrorMessage(err, 'Не удалось отправить отзыв'))
    }
  }

  if (!profile) {
    return <p className="ticket-muted">Загрузка профиля…</p>
  }

  return (
    <div className="max-w-2xl space-y-6 text-left">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="ticket-page-title mb-0 text-3xl">Профиль</h1>
        <button type="button" className="ticket-btn-outline text-sm" onClick={() => setSettingsOpen((v) => !v)}>
          <i className="fa-solid fa-pen-to-square" aria-hidden />
          {settingsOpen ? 'Скрыть настройки' : 'Настройки профиля'}
        </button>
      </div>

      <div className="ticket-card space-y-3 text-sm">
        <div className="flex gap-2 border-b border-[rgba(138,43,226,0.12)] pb-2">
          <span className="w-28 shrink-0 font-medium text-[var(--ticket-slate)]">Email</span>
          <span className="text-[var(--ticket-charcoal)]">{profile.email}</span>
        </div>
        <div className="flex gap-2">
          <span className="w-28 shrink-0 font-medium text-[var(--ticket-slate)]">Роли</span>
          <span className="font-medium text-[var(--ticket-purple-dark)]">{profile.roles.join(', ')}</span>
        </div>
      </div>

      {settingsOpen && (
        <>
          <div className="ticket-add-review-panel">
            <h2 className="ticket-form-section-title text-xl">Редактирование профиля</h2>
            <form onSubmit={submitProfile} className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="ticket-label" htmlFor="profile-first-name">
                    Имя
                  </label>
                  <input
                    id="profile-first-name"
                    className="ticket-input"
                    value={profileFirstName}
                    onChange={(e) => setProfileFirstName(e.target.value)}
                    maxLength={128}
                    required
                  />
                </div>
                <div>
                  <label className="ticket-label" htmlFor="profile-last-name">
                    Фамилия
                  </label>
                  <input
                    id="profile-last-name"
                    className="ticket-input"
                    value={profileLastName}
                    onChange={(e) => setProfileLastName(e.target.value)}
                    maxLength={128}
                    required
                  />
                </div>
              </div>
              {profileError && <p className="ticket-alert-error text-sm">{profileError}</p>}
              {profileOk && <p className="text-sm font-medium text-emerald-700">{profileOk}</p>}
              <button type="submit" className="ticket-btn-primary">
                <i className="fa-solid fa-floppy-disk" aria-hidden />
                Сохранить профиль
              </button>
            </form>
          </div>

          <div className="ticket-add-review-panel">
            <h2 className="ticket-form-section-title text-xl">Смена email</h2>
            <p className="ticket-muted mb-3 text-sm">Введите новый email, получите код и подтвердите смену.</p>
            <form onSubmit={sendEmailCode} className="space-y-3">
              <div>
                <label className="ticket-label" htmlFor="new-email">
                  Новый email
                </label>
                <input
                  id="new-email"
                  className="ticket-input"
                  type="email"
                  value={newEmail}
                  onChange={(e) => setNewEmail(e.target.value)}
                  required
                />
              </div>
              <button type="submit" className="ticket-btn-outline">
                <i className="fa-solid fa-envelope" aria-hidden />
                Отправить код
              </button>
            </form>
            <form onSubmit={confirmEmailChange} className="mt-4 space-y-3">
              <div>
                <label className="ticket-label" htmlFor="email-code">
                  Код подтверждения
                </label>
                <input
                  id="email-code"
                  className="ticket-input"
                  value={emailCode}
                  onChange={(e) => setEmailCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                  placeholder="6 цифр"
                  required
                />
              </div>
              {emailError && <p className="ticket-alert-error text-sm">{emailError}</p>}
              {emailOk && <p className="text-sm font-medium text-emerald-700">{emailOk}</p>}
              <button type="submit" className="ticket-btn-primary">
                <i className="fa-solid fa-check" aria-hidden />
                Подтвердить смену email
              </button>
            </form>
          </div>

          <div className="ticket-add-review-panel">
            <h2 className="ticket-form-section-title text-xl">Смена пароля</h2>
            <form onSubmit={submitPassword} className="space-y-4">
              <div>
                <label className="ticket-label" htmlFor="current-password">
                  Текущий пароль
                </label>
                <input
                  id="current-password"
                  className="ticket-input"
                  type="password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  required
                />
              </div>
              <div>
                <label className="ticket-label" htmlFor="new-password">
                  Новый пароль
                </label>
                <input
                  id="new-password"
                  className="ticket-input"
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  minLength={8}
                  required
                />
              </div>
              <div>
                <label className="ticket-label" htmlFor="repeat-password">
                  Повторите новый пароль
                </label>
                <input
                  id="repeat-password"
                  className="ticket-input"
                  type="password"
                  value={newPasswordRepeat}
                  onChange={(e) => setNewPasswordRepeat(e.target.value)}
                  minLength={8}
                  required
                />
              </div>
              {passwordError && <p className="ticket-alert-error text-sm">{passwordError}</p>}
              {passwordOk && <p className="text-sm font-medium text-emerald-700">{passwordOk}</p>}
              <button type="submit" className="ticket-btn-primary">
                <i className="fa-solid fa-key" aria-hidden />
                Изменить пароль
              </button>
            </form>
          </div>
        </>
      )}

      <div className="ticket-add-review-panel">
        <h2 className="ticket-form-section-title text-xl">Отзыв о сервисе</h2>
        <p className="ticket-muted mb-3 text-sm">Оценка и текст публикуются на главной странице после отправки.</p>
        <form onSubmit={submitReview} className="space-y-4">
          <div>
            <span className="ticket-label">Оценка</span>
            <StarRatingInput value={reviewStars} onChange={setReviewStars} idPrefix="profile-review" />
            <p className="ticket-muted mt-1 text-xs">Нажмите на звезду</p>
          </div>
          <div>
            <label className="ticket-label" htmlFor="profile-rev-text">
              Ваш отзыв
            </label>
            <textarea
              id="profile-rev-text"
              className="ticket-textarea min-h-[7rem]"
              value={reviewText}
              onChange={(e) => setReviewText(e.target.value)}
              maxLength={2000}
              required
              placeholder="Расскажите о работе сервиса"
            />
          </div>
          {reviewError && <p className="ticket-alert-error text-sm">{reviewError}</p>}
          {reviewOk && <p className="text-sm font-medium text-emerald-700">{reviewOk}</p>}
          <button type="submit" className="ticket-btn-primary">
            <i className="fa-solid fa-paper-plane" aria-hidden />
            Отправить отзыв
          </button>
        </form>
      </div>

      <div className="flex flex-wrap gap-2">
        <Link to="/" className="ticket-btn-outline text-sm">
          На главную
        </Link>
        <Link to="/festivals" className="ticket-btn-outline text-sm">
          Каталог
        </Link>
        {(profile.roles.includes('ORGANIZER') || profile.roles.includes('ADMIN')) && (
          <Link to="/festivals/create" className="ticket-btn-primary text-sm">
            Новый фестиваль
          </Link>
        )}
        {profile.roles.includes('ADMIN') && (
          <Link to="/admin/users" className="ticket-btn-outline text-sm">
            Пользователи
          </Link>
        )}
      </div>
    </div>
  )
}
