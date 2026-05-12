import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { useAuthStore } from '../store/authStore'
import type { Festival, FestivalStatus, PagedModel } from '../types'

export function FestivalsPage() {
  const profile = useAuthStore((s) => s.profile)
  const canCreate = Boolean(profile?.roles.includes('ORGANIZER') || profile?.roles.includes('ADMIN'))
  const [page, setPage] = useState<PagedModel<Festival> | null>(null)
  const [status, setStatus] = useState<FestivalStatus | ''>('')
  const [fromDate, setFromDate] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const params: Record<string, string> = { page: '0', size: '10', sort: 'startDate,desc' }
        if (status) params.status = status
        if (fromDate) params.fromDate = fromDate
        const { data } = await api.get<PagedModel<Festival>>('/festivals', { params })
        if (!cancelled) setPage(data)
      } catch {
        if (!cancelled) setError('Не удалось загрузить фестивали')
      }
    })()
    return () => {
      cancelled = true
    }
  }, [status, fromDate])

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-[rgba(138,43,226,0.2)] pb-5">
        <h1 className="ticket-page-title text-3xl">Фестивали</h1>
        <div className="flex flex-wrap items-center gap-3">
          {canCreate && (
            <Link to="/festivals/create" className="ticket-btn-primary text-sm">
              <i className="fa-solid fa-plus" aria-hidden />
              Новый фестиваль
            </Link>
          )}
          <select
            className="ticket-select w-auto min-w-[10rem]"
            value={status}
            onChange={(e) => setStatus(e.target.value as FestivalStatus | '')}
          >
            <option value="">Все статусы</option>
            <option value="DRAFT">DRAFT</option>
            <option value="PUBLISHED">PUBLISHED</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="COMPLETED">COMPLETED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
          <input type="date" className="ticket-input w-auto min-w-[11rem]" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
        </div>
      </div>
      {error && <p className="ticket-alert-error">{error}</p>}
      <ul className="grid gap-5 sm:grid-cols-1 md:grid-cols-2">
        {page?.content.map((f) => (
          <li key={f.id} className="ticket-card-soft text-left">
            <Link
              to={`/festivals/${f.id}`}
              className="font-display text-lg font-semibold text-[var(--ticket-charcoal)] transition hover:text-[var(--ticket-purple)]"
            >
              {f.name}
            </Link>
            <p className="ticket-muted mt-2 text-sm">
              <i className="fa-regular fa-calendar mr-1 text-[var(--ticket-purple)]" aria-hidden />
              {f.startDate} — {f.endDate}
            </p>
            <p className="ticket-muted text-sm">
              <i className="fa-solid fa-location-dot mr-1 text-[var(--ticket-purple)]" aria-hidden />
              {f.location} · {f.status}
            </p>
            <p className="mt-1 text-xs text-[var(--ticket-slate)]">
              <i className="fa-regular fa-eye mr-1" aria-hidden />
              {f.viewCount} просмотров страницы
            </p>
          </li>
        ))}
      </ul>
    </div>
  )
}
