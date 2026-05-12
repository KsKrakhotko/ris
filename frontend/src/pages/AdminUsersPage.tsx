import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, getApiErrorMessage } from '../api/client'
import type { AdminStats, PagedModel, RoleName, UserProfile } from '../types'

const ALL_ROLES: RoleName[] = ['ADMIN', 'ORGANIZER', 'PARTICIPANT']

function pct(value: number, total: number): number {
  if (total <= 0) return 0
  return Math.round((value / total) * 100)
}

export function AdminUsersPage() {
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PagedModel<UserProfile> | null>(null)
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [draftRoles, setDraftRoles] = useState<RoleName[]>([])

  const load = useCallback(async () => {
    setError(null)
    try {
      const { data: d } = await api.get<PagedModel<UserProfile>>('/users', {
        params: { page, size: 15, sort: 'id,asc' },
      })
      setData(d)
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось загрузить пользователей'))
      return
    }

    try {
      const { data: s } = await api.get<AdminStats>('/users/admin/stats')
      setStats(s)
    } catch {
      setStats(null)
    }
  }, [page])

  useEffect(() => {
    void load()
  }, [load])

  function startEdit(u: UserProfile) {
    setEditingId(u.id)
    setDraftRoles([...u.roles])
  }

  function toggleRole(role: RoleName) {
    setDraftRoles((prev) => (prev.includes(role) ? prev.filter((r) => r !== role) : [...prev, role]))
  }

  async function saveRoles(userId: number) {
    if (draftRoles.length === 0) {
      setError('Выберите хотя бы одну роль')
      return
    }
    setError(null)
    try {
      await api.patch(`/users/${userId}/roles`, { roles: draftRoles })
      setEditingId(null)
      await load()
    } catch {
      setError('Не удалось обновить роли')
    }
  }

  async function downloadAdminStats(kind: 'pdf' | 'excel') {
    const url = kind === 'pdf' ? '/users/admin/stats/export/pdf' : '/users/admin/stats/export/excel'
    const filename = kind === 'pdf' ? 'admin-stats.pdf' : 'admin-stats.xls'
    try {
      const { data } = await api.get<Blob>(url, { responseType: 'blob' })
      const blob = new Blob([data])
      const href = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = href
      a.download = filename
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(href)
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось экспортировать статистику'))
    }
  }

  const festivalTotal = stats?.totalFestivals ?? 0
  const applicationsTotal = stats?.totalApplications ?? 0
  const draftPct = pct(stats?.draftFestivals ?? 0, festivalTotal)
  const publishedPct = pct(stats?.publishedFestivals ?? 0, festivalTotal)
  const activePct = pct(stats?.activeFestivals ?? 0, festivalTotal)
  const completedPct = pct(stats?.completedFestivals ?? 0, festivalTotal)
  const cancelledPct = pct(stats?.cancelledFestivals ?? 0, festivalTotal)
  const pendingPct = pct(stats?.pendingApplications ?? 0, applicationsTotal)
  const approvedPct = pct(stats?.approvedApplications ?? 0, applicationsTotal)
  const rejectedPct = pct(stats?.rejectedApplications ?? 0, applicationsTotal)
  const appsRingBackground = `conic-gradient(
    #8a2be2 0% ${pendingPct}%,
    #4caf50 ${pendingPct}% ${pendingPct + approvedPct}%,
    #f44336 ${pendingPct + approvedPct}% 100%
  )`

  return (
    <div className="space-y-6 text-left">
      <Link to="/" className="ticket-link inline-flex items-center gap-2 text-sm font-medium">
        <i className="fa-solid fa-arrow-left" aria-hidden />
        На главную
      </Link>

      <div>
        <h1 className="ticket-page-title text-3xl">Пользователи</h1>
        <p className="ticket-muted mt-6">Назначение ролей (ADMIN, ORGANIZER, PARTICIPANT).</p>
      </div>

      {stats && (
        <div className="ticket-card-soft">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">
              <i className="fa-solid fa-chart-simple mr-2 text-[var(--ticket-purple)]" aria-hidden />
              Статистика системы
            </h2>
            <div className="flex gap-2">
              <button type="button" className="ticket-btn-outline py-1 text-xs" onClick={() => downloadAdminStats('pdf')}>
                <i className="fa-regular fa-file-pdf mr-1" aria-hidden />
                PDF
              </button>
              <button type="button" className="ticket-btn-outline py-1 text-xs" onClick={() => downloadAdminStats('excel')}>
                <i className="fa-regular fa-file-excel mr-1" aria-hidden />
                Excel
              </button>
            </div>
          </div>
          <dl className="mt-4 grid gap-3 text-sm sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Пользователей</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalUsers}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Фестивалей</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Заявок</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Отзывов сервиса</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalReviews}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Черновиков</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.draftFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Опубликовано</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.publishedFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Активно</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.activeFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Завершено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.completedFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Отменено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.cancelledFestivals}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Заявок ожидает</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.pendingApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Заявок одобрено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.approvedApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Заявок отклонено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.rejectedApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Пунктов программы</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalProgramItems}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Регистраций на программу</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalProgramRegistrations}</dd>
            </div>
          </dl>

          <div className="mt-6 grid gap-4 lg:grid-cols-2">
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/80 p-4">
              <h3 className="mb-3 text-sm font-semibold text-[var(--ticket-charcoal)]">Фестивали по статусам</h3>
              <div className="space-y-2 text-xs">
                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <span className="ticket-muted">Черновики</span>
                    <span className="font-semibold text-[var(--ticket-charcoal)]">
                      {stats.draftFestivals} ({draftPct}%)
                    </span>
                  </div>
                  <div className="h-2 rounded bg-[rgba(138,43,226,0.12)]">
                    <div className="h-2 rounded bg-[var(--ticket-slate)]" style={{ width: `${draftPct}%` }} />
                  </div>
                </div>
                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <span className="ticket-muted">Опубликовано</span>
                    <span className="font-semibold text-[var(--ticket-charcoal)]">
                      {stats.publishedFestivals} ({publishedPct}%)
                    </span>
                  </div>
                  <div className="h-2 rounded bg-[rgba(138,43,226,0.12)]">
                    <div className="h-2 rounded bg-[var(--ticket-purple)]" style={{ width: `${publishedPct}%` }} />
                  </div>
                </div>
                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <span className="ticket-muted">Активно</span>
                    <span className="font-semibold text-[var(--ticket-charcoal)]">
                      {stats.activeFestivals} ({activePct}%)
                    </span>
                  </div>
                  <div className="h-2 rounded bg-[rgba(138,43,226,0.12)]">
                    <div className="h-2 rounded bg-[var(--ticket-success)]" style={{ width: `${activePct}%` }} />
                  </div>
                </div>
                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <span className="ticket-muted">Завершено</span>
                    <span className="font-semibold text-[var(--ticket-charcoal)]">
                      {stats.completedFestivals} ({completedPct}%)
                    </span>
                  </div>
                  <div className="h-2 rounded bg-[rgba(138,43,226,0.12)]">
                    <div className="h-2 rounded bg-[#1f7a1f]" style={{ width: `${completedPct}%` }} />
                  </div>
                </div>
                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <span className="ticket-muted">Отменено</span>
                    <span className="font-semibold text-[var(--ticket-charcoal)]">
                      {stats.cancelledFestivals} ({cancelledPct}%)
                    </span>
                  </div>
                  <div className="h-2 rounded bg-[rgba(138,43,226,0.12)]">
                    <div className="h-2 rounded bg-[var(--ticket-danger)]" style={{ width: `${cancelledPct}%` }} />
                  </div>
                </div>
              </div>
            </div>

            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/80 p-4">
              <h3 className="mb-3 text-sm font-semibold text-[var(--ticket-charcoal)]">Структура заявок</h3>
              <div className="flex items-center gap-4">
                <div
                  className="relative h-28 w-28 rounded-full"
                  style={{ background: applicationsTotal > 0 ? appsRingBackground : 'rgba(138,43,226,0.12)' }}
                  aria-label="Кольцевая диаграмма заявок"
                >
                  <div className="absolute inset-[14px] flex items-center justify-center rounded-full bg-white text-center">
                    <span className="text-xs font-semibold text-[var(--ticket-charcoal)]">{applicationsTotal} заявок</span>
                  </div>
                </div>
                <div className="space-y-2 text-xs">
                  <div className="flex items-center gap-2">
                    <span className="inline-block h-2 w-2 rounded-full bg-[var(--ticket-purple)]" />
                    <span className="ticket-muted">Ожидают:</span>
                    <strong className="text-[var(--ticket-charcoal)]">
                      {stats.pendingApplications} ({pendingPct}%)
                    </strong>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="inline-block h-2 w-2 rounded-full bg-[var(--ticket-success)]" />
                    <span className="ticket-muted">Одобрено:</span>
                    <strong className="text-[var(--ticket-charcoal)]">
                      {stats.approvedApplications} ({approvedPct}%)
                    </strong>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="inline-block h-2 w-2 rounded-full bg-[var(--ticket-danger)]" />
                    <span className="ticket-muted">Отклонено:</span>
                    <strong className="text-[var(--ticket-charcoal)]">
                      {stats.rejectedApplications} ({rejectedPct}%)
                    </strong>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {error && <p className="ticket-alert-error">{error}</p>}

      <div className="ticket-card overflow-x-auto p-0">
        <table className="w-full min-w-[32rem] border-collapse text-sm">
          <thead>
            <tr className="border-b border-[rgba(138,43,226,0.2)] bg-[rgba(138,43,226,0.06)] text-left">
              <th className="px-4 py-3 font-display font-semibold text-[var(--ticket-charcoal)]">ID</th>
              <th className="px-4 py-3 font-display font-semibold text-[var(--ticket-charcoal)]">Email</th>
              <th className="px-4 py-3 font-display font-semibold text-[var(--ticket-charcoal)]">Имя</th>
              <th className="px-4 py-3 font-display font-semibold text-[var(--ticket-charcoal)]">Роли</th>
              <th className="px-4 py-3 font-display font-semibold text-[var(--ticket-charcoal)]" />
            </tr>
          </thead>
          <tbody>
            {data?.content.map((u) => (
              <tr key={u.id} className="border-b border-[rgba(0,0,0,0.06)]">
                <td className="px-4 py-3 text-[var(--ticket-slate)]">{u.id}</td>
                <td className="px-4 py-3 font-medium text-[var(--ticket-charcoal)]">{u.email}</td>
                <td className="px-4 py-3 text-[var(--ticket-slate)]">
                  {u.firstName} {u.lastName}
                </td>
                <td className="px-4 py-3">
                  {editingId === u.id ? (
                    <div className="flex flex-col gap-2">
                      {ALL_ROLES.map((r) => (
                        <label key={r} className="flex cursor-pointer items-center gap-2 text-[var(--ticket-charcoal)]">
                          <input type="checkbox" checked={draftRoles.includes(r)} onChange={() => toggleRole(r)} />
                          {r}
                        </label>
                      ))}
                    </div>
                  ) : (
                    <span className="text-[var(--ticket-purple-dark)]">{u.roles.join(', ')}</span>
                  )}
                </td>
                <td className="px-4 py-3">
                  {editingId === u.id ? (
                    <div className="flex flex-col gap-2 sm:flex-row">
                      <button type="button" className="ticket-btn-success text-xs" onClick={() => saveRoles(u.id)}>
                        Сохранить
                      </button>
                      <button type="button" className="ticket-btn-secondary text-xs" onClick={() => setEditingId(null)}>
                        Отмена
                      </button>
                    </div>
                  ) : (
                    <button type="button" className="ticket-btn-outline py-1 text-xs" onClick={() => startEdit(u)}>
                      <i className="fa-solid fa-pen mr-1" aria-hidden />
                      Роли
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {data?.page && data.page.totalPages > 1 && (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <p className="text-sm text-[var(--ticket-slate)]">
            Страница {data.page.number + 1} из {data.page.totalPages} ({data.page.totalElements} польз.)
          </p>
          <div className="flex gap-2">
            <button
              type="button"
              className="ticket-btn-outline py-1 text-sm"
              disabled={page <= 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
            >
              Назад
            </button>
            <button
              type="button"
              className="ticket-btn-outline py-1 text-sm"
              disabled={page >= data.page.totalPages - 1}
              onClick={() => setPage((p) => p + 1)}
            >
              Вперёд
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
