import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, getApiErrorMessage } from '../api/client'
import type { FestivalApplication, PagedModel } from '../types'

export function MyApplicationsPage() {
  const [page, setPage] = useState<PagedModel<FestivalApplication> | null>(null)
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(async () => {
    const { data } = await api.get<PagedModel<FestivalApplication>>('/me/festival-applications', {
      params: { page: 0, size: 20 },
    })
    setPage(data)
  }, [])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await reload()
      } catch {
        if (!cancelled) setPage({ content: [], page: { number: 0, size: 0, totalElements: 0, totalPages: 0 } })
      }
    })()
    return () => {
      cancelled = true
    }
  }, [reload])

  async function withdraw(id: number) {
    setError(null)
    try {
      await api.delete(`/festival-applications/${id}`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отозвать заявку'))
    }
  }

  return (
    <div className="space-y-6">
      <h1 className="ticket-page-title text-3xl">Мои заявки</h1>
      {error && <p className="ticket-alert-error">{error}</p>}
      <ul className="space-y-4 text-left">
        {page?.content.map((a) => (
          <li key={a.id} className="ticket-card-soft">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <Link to={`/festivals/${a.festivalId}`} className="font-display text-lg font-semibold text-[var(--ticket-charcoal)] ticket-link">
                  {a.festivalName}
                </Link>
                <div className="mt-1 text-xs font-semibold uppercase tracking-wide text-[var(--ticket-purple)]">{a.status}</div>
              </div>
              {a.status === 'PENDING' && (
                <button type="button" className="ticket-btn-secondary shrink-0 text-sm" onClick={() => withdraw(a.id)}>
                  Отозвать
                </button>
              )}
            </div>
            {a.message && <p className="ticket-muted mt-3 border-t border-[rgba(138,43,226,0.15)] pt-3">{a.message}</p>}
          </li>
        ))}
      </ul>
    </div>
  )
}
