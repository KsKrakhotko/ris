import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { useAuthStore } from '../store/authStore'
import type { Festival, PagedModel } from '../types'

export function OrganizerPage() {
  const profile = useAuthStore((s) => s.profile)
  const isAdmin = profile?.roles.includes('ADMIN') ?? false
  const [mine, setMine] = useState<Festival[]>([])

  useEffect(() => {
    if (!profile?.id && !isAdmin) return
    let cancelled = false
    ;(async () => {
      const { data } = await api.get<PagedModel<Festival>>('/festivals', {
        params: { page: 0, size: 100, sort: 'startDate,desc' },
      })
      const list = isAdmin ? data.content : data.content.filter((f) => f.organizerId === profile!.id)
      if (!cancelled) setMine(list)
    })()
    return () => {
      cancelled = true
    }
  }, [profile?.id, isAdmin])

  return (
    <div className="space-y-6 text-left">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="ticket-page-title text-3xl">{isAdmin ? 'Фестивали (администратор)' : 'Мои фестивали'}</h1>
          <p className="ticket-muted mt-6">
            {isAdmin
              ? 'Все фестивали в системе — перейдите к карточке, чтобы одобрять заявки участников и вести программу.'
              : 'Фестивали, где вы указаны как организатор.'}
          </p>
        </div>
        <Link to="/festivals/create" className="ticket-btn-primary text-sm">
          <i className="fa-solid fa-plus" aria-hidden />
          Создать фестиваль
        </Link>
      </div>
      <ul className="space-y-4">
        {mine.map((f) => (
          <li key={f.id} className="ticket-card-soft">
            <Link
              className="font-display text-lg font-semibold text-[var(--ticket-charcoal)] transition hover:text-[var(--ticket-purple)]"
              to={`/festivals/${f.id}`}
            >
              <i className="fa-solid fa-music mr-2 text-[var(--ticket-purple)]" aria-hidden />
              {f.name}
            </Link>
            <div className="mt-1 text-xs font-semibold uppercase tracking-wide text-[var(--ticket-slate)]">{f.status}</div>
          </li>
        ))}
      </ul>
      {mine.length === 0 && (
        <p className="ticket-muted rounded-lg border border-dashed border-[rgba(138,43,226,0.35)] bg-white/60 px-4 py-6 text-center">
          Пока нет фестивалей. Нажмите «Создать фестиваль», чтобы добавить первый.
        </p>
      )}
    </div>
  )
}
