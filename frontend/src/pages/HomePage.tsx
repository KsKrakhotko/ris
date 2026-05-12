import { type FormEvent, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, getApiErrorMessage } from '../api/client'
import { useAuthStore } from '../store/authStore'
import type { ReviewListResponse, ReviewItem, SiteInfo } from '../types'

function telHref(phone: string) {
  return `tel:${phone.replace(/[^\d+]/g, '')}`
}

function ReviewStarsRead({ value }: { value: number }) {
  return (
    <div className="ticket-review-rating" aria-label={`${value} из 5`}>
      {[1, 2, 3, 4, 5].map((i) => (
        <i key={i} className={i <= value ? 'fa-solid fa-star' : 'fa-regular fa-star'} aria-hidden />
      ))}
    </div>
  )
}

function formatReviewDate(iso: string) {
  try {
    return new Date(iso).toLocaleDateString('ru-RU', { day: 'numeric', month: 'long', year: 'numeric' })
  } catch {
    return iso
  }
}

export function HomePage() {
  const profile = useAuthStore((s) => s.profile)
  const token = useAuthStore((s) => s.accessToken)
  const [site, setSite] = useState<SiteInfo | null>(null)
  const [reviewsData, setReviewsData] = useState<ReviewListResponse | null>(null)

  const [fbMessage, setFbMessage] = useState('')
  const [fbEmail, setFbEmail] = useState('')
  const [fbName, setFbName] = useState('')
  const [fbError, setFbError] = useState<string | null>(null)
  const [fbOk, setFbOk] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const [{ data: s }, { data: r }] = await Promise.all([
          api.get<SiteInfo>('/public/site-info'),
          api.get<ReviewListResponse>('/public/reviews'),
        ])
        if (!cancelled) {
          setSite(s)
          setReviewsData(r)
        }
      } catch {
        if (!cancelled) setSite(null)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (profile) {
      const n = `${profile.firstName} ${profile.lastName}`.trim()
      setFbName(n)
    }
  }, [profile])

  async function submitFeedback(e: FormEvent) {
    e.preventDefault()
    setFbError(null)
    setFbOk(null)
    const msg = fbMessage.trim()
    if (msg.length < 5) {
      setFbError('Опишите проблему чуть подробнее (не менее 5 символов)')
      return
    }
    if (!token) {
      const em = fbEmail.trim()
      if (!em) {
        setFbError('Укажите email для ответа')
        return
      }
      if (fbName.trim().length < 2) {
        setFbError('Укажите имя (не менее 2 символов) — так мы обратимся к вам в переписке')
        return
      }
    }
    try {
      await api.post('/public/feedback', {
        message: msg,
        replyEmail: token ? undefined : fbEmail.trim() || undefined,
        senderName: fbName.trim() || undefined,
      })
      setFbMessage('')
      setFbEmail('')
      if (profile) {
        setFbName(`${profile.firstName} ${profile.lastName}`.trim())
      } else {
        setFbName('')
      }
      setFbOk('Сообщение отправлено. Мы ответим на указанную почту.')
    } catch (err: unknown) {
      setFbError(getApiErrorMessage(err, 'Не удалось отправить сообщение'))
    }
  }

  const recentReviews: ReviewItem[] =
    reviewsData && reviewsData.reviews.length > 0 ? reviewsData.reviews.slice(0, 6) : []

  return (
    <div className="ticket-home-content w-full">
      <header className="ticket-page-header">
        <h1 className="ticket-page-header-title">Главная</h1>
      </header>

      <section className="ticket-welcome-card">
        <h2 className="ticket-welcome-title">Добро пожаловать в систему фестивалей</h2>
        <p className="ticket-welcome-text">
          Каталог событий, заявки участников и программа мероприятий — в одном интерфейсе.
        </p>
        <Link to="/festivals" className="ticket-btn-primary">
          <i className="fa-solid fa-compass" aria-hidden />
          Каталог фестивалей
        </Link>
      </section>

      <h3 className="ticket-reviews-section-title">
        <i className="fa-solid fa-map-marker-alt" aria-hidden />
        Офис и контакты
      </h3>

      {site ? (
        <>
          <div className="ticket-contact-section">
            <div className="ticket-contact-card">
              <div className="ticket-contact-title">
                <i className="fa-solid fa-building" aria-hidden />
                <span>Центральный офис</span>
              </div>
              <div className="ticket-contact-info">
                <strong>FestivalHub</strong>
                <br />
                {site.officeAddress}
              </div>
            </div>
            <div className="ticket-contact-card">
              <div className="ticket-contact-title">
                <i className="fa-regular fa-clock" aria-hidden />
                <span>Режим работы</span>
              </div>
              <table className="ticket-hours-table">
                <thead>
                  <tr>
                    <th>Период</th>
                    <th>График</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td>Операторы и обработка обращений</td>
                    <td>{site.officeHours}</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div className="ticket-contact-card">
              <div className="ticket-contact-title">
                <i className="fa-solid fa-phone" aria-hidden />
                <span>Связь</span>
              </div>
              <div className="ticket-contact-info">
                <strong>Телефон:</strong>{' '}
                <a className="ticket-link" href={telHref(site.supportPhone)}>
                  {site.supportPhone}
                </a>
              </div>
              <div className="ticket-contact-info">
                <strong>Email:</strong>{' '}
                <a className="ticket-link" href={`mailto:${site.supportEmail}`}>
                  {site.supportEmail}
                </a>
              </div>
              <div className="ticket-contact-social">
                <a
                  className="ticket-social-icon-btn ticket-social-icon-btn--instagram"
                  href={site.instagramUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label="Instagram"
                  title="Instagram"
                >
                  <i className="fa-brands fa-instagram" aria-hidden />
                </a>
                <a
                  className="ticket-social-icon-btn ticket-social-icon-btn--telegram"
                  href={site.telegramUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label="Telegram"
                  title="Telegram"
                >
                  <i className="fa-brands fa-telegram" aria-hidden />
                </a>
              </div>
            </div>
          </div>

          <div className="ticket-map-container">
            <iframe
              title="Карта Google — офис в Минске"
              src={site.mapEmbedUrl}
              allowFullScreen
              loading="lazy"
              referrerPolicy="no-referrer-when-downgrade"
            />
          </div>
        </>
      ) : (
        <p className="ticket-muted mb-8 text-sm">Не удалось загрузить контакты и карту.</p>
      )}

      <div className="ticket-feedback-panel">
        <h2 className="ticket-form-section-title">Обратная связь</h2>
        <p className="ticket-muted mb-4 text-sm leading-relaxed">
          Сообщите о проблеме — письмо уйдёт на почту поддержки. Если вы не вошли в аккаунт, укажите email для ответа;
          авторизованным ответ придёт на почту аккаунта.
        </p>
        <form onSubmit={submitFeedback} className="space-y-4">
          <div className="ticket-feedback-sender">
            <label className="ticket-label mb-2 flex items-center gap-2" htmlFor="fb-name">
              <i className="fa-solid fa-user text-[var(--ticket-purple)]" aria-hidden />
              Как к вам обращаться
            </label>
            <input
              id="fb-name"
              className="ticket-input"
              type="text"
              value={fbName}
              onChange={(e) => setFbName(e.target.value)}
              maxLength={120}
              autoComplete="name"
              placeholder="Имя и фамилия"
            />
            <p className="ticket-muted mt-2 text-xs leading-relaxed">
              Имя попадёт в письмо поддержке вместе с сообщением.
              {!token && ' Обязательно для гостей.'}
              {token && ' Оставьте пустым, чтобы взять имя из профиля.'}
            </p>
          </div>
          <div>
            <label className="ticket-label" htmlFor="fb-msg">
              Сообщение
            </label>
            <textarea
              id="fb-msg"
              className="ticket-textarea min-h-[8rem]"
              value={fbMessage}
              onChange={(e) => setFbMessage(e.target.value)}
              maxLength={4000}
              required
              placeholder="Опишите шаги, ожидаемое и фактическое поведение…"
            />
          </div>
          {!token && (
            <div>
              <label className="ticket-label" htmlFor="fb-email">
                Ваш email для ответа
              </label>
              <input
                id="fb-email"
                className="ticket-input"
                type="email"
                value={fbEmail}
                onChange={(e) => setFbEmail(e.target.value)}
                placeholder="you@example.com"
              />
            </div>
          )}
          {fbError && <p className="ticket-alert-error">{fbError}</p>}
          {fbOk && <p className="text-sm font-medium text-emerald-700">{fbOk}</p>}
          <button type="submit" className="ticket-btn-primary">
            <i className="fa-solid fa-paper-plane" aria-hidden />
            Отправить
          </button>
        </form>
      </div>

      <div className="mb-2 flex flex-wrap items-end justify-between gap-3">
        <h3 className="ticket-reviews-section-title mb-0">
          <i className="fa-solid fa-star" aria-hidden />
          Отзывы
        </h3>
        {reviewsData && reviewsData.totalReviews > 0 && (
          <div className="flex items-center gap-2 text-sm">
            <ReviewStarsRead value={Math.round(reviewsData.averageStars)} />
            <span className="ticket-muted">
              {reviewsData.averageStars.toFixed(1)} · {reviewsData.totalReviews}{' '}
              {reviewsData.totalReviews === 1 ? 'отзыв' : reviewsData.totalReviews < 5 ? 'отзыва' : 'отзывов'}
            </span>
          </div>
        )}
      </div>

      <p className="ticket-muted mb-4 text-sm">
        Оставить отзыв о сервисе можно в{' '}
        <Link to="/dashboard" className="ticket-link">
          профиле
        </Link>{' '}
        (раздел доступен после входа).
      </p>

      {reviewsData && recentReviews.length > 0 ? (
        <div className="ticket-reviews-grid">
          {recentReviews.map((r) => (
            <article key={r.id} className="ticket-review-card">
              <div className="ticket-review-header">
                <span className="ticket-review-author">{r.authorDisplay}</span>
                <span className="ticket-review-date">{formatReviewDate(r.createdAt)}</span>
              </div>
              <ReviewStarsRead value={r.stars} />
              <p className="ticket-review-text mt-3">{r.comment}</p>
            </article>
          ))}
        </div>
      ) : (
        <p className="ticket-muted mb-6 rounded-lg border border-dashed border-[rgba(138,43,226,0.35)] bg-white/60 px-4 py-8 text-center text-sm">
          Пока нет отзывов. Будьте первым — в{' '}
          <Link to="/dashboard" className="ticket-link">
            профиле
          </Link>
          .
        </p>
      )}

      <h3 className="ticket-reviews-section-title">
        <i className="fa-solid fa-bolt" aria-hidden />
        Быстрые ссылки
      </h3>
      <div className="ticket-routes-grid pb-4">
        <Link to="/festivals" className="ticket-route-card block no-underline">
          <div className="ticket-route-card-body">
            <h4 className="ticket-route-card-title">Фестивали</h4>
            <p className="ticket-route-card-desc">Каталог, фильтры и страница события</p>
          </div>
        </Link>
        {!token && (
          <>
            <Link to="/login" className="ticket-route-card block no-underline">
              <div className="ticket-route-card-body">
                <h4 className="ticket-route-card-title">Вход</h4>
                <p className="ticket-route-card-desc">Авторизация по email и паролю</p>
              </div>
            </Link>
            <Link to="/register" className="ticket-route-card block no-underline">
              <div className="ticket-route-card-body">
                <h4 className="ticket-route-card-title">Регистрация</h4>
                <p className="ticket-route-card-desc">Создать аккаунт участника</p>
              </div>
            </Link>
          </>
        )}
        {token && profile && (
          <>
            {profile.roles.includes('PARTICIPANT') && (
              <Link to="/me/applications" className="ticket-route-card block no-underline">
                <div className="ticket-route-card-body">
                  <h4 className="ticket-route-card-title">Мои заявки</h4>
                  <p className="ticket-route-card-desc">Статус участия</p>
                </div>
              </Link>
            )}
            {(profile.roles.includes('ORGANIZER') || profile.roles.includes('ADMIN')) && (
              <Link to="/organizer" className="ticket-route-card block no-underline">
                <div className="ticket-route-card-body">
                  <h4 className="ticket-route-card-title">Организатор</h4>
                  <p className="ticket-route-card-desc">Кабинет и события</p>
                </div>
              </Link>
            )}
            {(profile.roles.includes('ORGANIZER') || profile.roles.includes('ADMIN')) && (
              <Link to="/festivals/create" className="ticket-route-card block no-underline">
                <div className="ticket-route-card-body">
                  <h4 className="ticket-route-card-title">Новый фестиваль</h4>
                  <p className="ticket-route-card-desc">Создать событие</p>
                </div>
              </Link>
            )}
            {profile.roles.includes('ADMIN') && (
              <Link to="/admin/users" className="ticket-route-card block no-underline">
                <div className="ticket-route-card-body">
                  <h4 className="ticket-route-card-title">Пользователи</h4>
                  <p className="ticket-route-card-desc">Роли и доступ</p>
                </div>
              </Link>
            )}
          </>
        )}
      </div>
    </div>
  )
}
