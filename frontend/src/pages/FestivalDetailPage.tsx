import axios from 'axios'
import { type FormEvent, useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, getApiErrorMessage } from '../api/client'
import { useAuthStore } from '../store/authStore'
import type { Festival, FestivalApplication, FestivalStats, PagedModel, ProgramItem } from '../types'

function localDateTimeToIso(value: string): string {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return ''
  return d.toISOString()
}

function isoToLocalDateTime(iso: string): string {
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function FestivalDetailPage() {
  const { id } = useParams()
  const festivalId = Number(id)
  const accessToken = useAuthStore((s) => s.accessToken)
  const profile = useAuthStore((s) => s.profile)
  const hasRole = useAuthStore((s) => s.hasRole)

  const [festival, setFestival] = useState<Festival | null>(null)
  const [programs, setPrograms] = useState<ProgramItem[]>([])
  const [applications, setApplications] = useState<FestivalApplication[]>([])
  const [stats, setStats] = useState<FestivalStats | null>(null)
  const [myApplication, setMyApplication] = useState<FestivalApplication | null | undefined>(undefined)
  const [message, setMessage] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [programPdfOk, setProgramPdfOk] = useState<string | null>(null)

  const [editingProgramId, setEditingProgramId] = useState<number | null>(null)
  const [eTitle, setETitle] = useState('')
  const [eDesc, setEDesc] = useState('')
  const [eStart, setEStart] = useState('')
  const [eEnd, setEEnd] = useState('')
  const [eVenue, setEVenue] = useState('')
  const [eCapacity, setECapacity] = useState('50')

  const [pTitle, setPTitle] = useState('')
  const [pDesc, setPDesc] = useState('')
  const [pStart, setPStart] = useState('')
  const [pEnd, setPEnd] = useState('')
  const [pVenue, setPVenue] = useState('')
  const [pCapacity, setPCapacity] = useState('50')

  const reload = useCallback(async () => {
    if (!id || Number.isNaN(festivalId)) return
    if (accessToken) {
      const st = useAuthStore.getState()
      if (!st.profile) {
        try {
          await st.loadProfile()
        } catch {
          /* профиль недоступен — права организатора/админа не выставим */
        }
      }
    }
    const [{ data: f }, { data: p }] = await Promise.all([
      api.get<Festival>(`/festivals/${festivalId}`),
      api.get<ProgramItem[]>(`/festivals/${festivalId}/programs`),
    ])
    setFestival(f)
    setPrograms(p)
    const { profile: loadedProfile, hasRole: hr } = useAuthStore.getState()
    const manage = Boolean(
      accessToken &&
        loadedProfile &&
        ((hr('ORGANIZER') && loadedProfile.id === f.organizerId) || hr('ADMIN')),
    )
    if (accessToken && manage) {
      try {
        const { data: s } = await api.get<FestivalStats>(`/festivals/${festivalId}/stats`)
        setStats(s)
      } catch {
        setStats(null)
      }
      try {
        const { data } = await api.get<PagedModel<FestivalApplication>>(
          `/festivals/${festivalId}/applications`,
          { params: { page: 0, size: 50 } },
        )
        setApplications(data.content)
      } catch {
        setApplications([])
      }
    } else {
      setStats(null)
      setApplications([])
    }
    if (accessToken && hr('PARTICIPANT')) {
      try {
        const { data: mine } = await api.get<FestivalApplication>(`/festivals/${festivalId}/my-application`)
        setMyApplication(mine)
      } catch (err: unknown) {
        setMyApplication(axios.isAxiosError(err) && err.response?.status === 404 ? null : null)
      }
    } else {
      setMyApplication(undefined)
    }
  }, [accessToken, festivalId, id])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await reload()
      } catch {
        if (!cancelled) setError('Не удалось загрузить фестиваль')
      }
    })()
    return () => {
      cancelled = true
    }
  }, [reload])

  const canManage =
    Boolean(profile && festival && ((hasRole('ORGANIZER') && profile.id === festival.organizerId) || hasRole('ADMIN')))

  async function submitApplication(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await api.post(`/festivals/${festivalId}/applications`, { message: message || null })
      setMessage('')
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отправить заявку'))
    }
  }

  async function createProgram(e: FormEvent) {
    e.preventDefault()
    setError(null)
    const startsAt = localDateTimeToIso(pStart)
    const endsAt = localDateTimeToIso(pEnd)
    if (!startsAt || !endsAt) {
      setError('Укажите дату и время начала и окончания мероприятия')
      return
    }
    try {
      await api.post(`/festivals/${festivalId}/programs`, {
        title: pTitle.trim(),
        description: pDesc.trim() || null,
        startsAt,
        endsAt,
        venue: pVenue.trim(),
        capacity: Math.max(1, Number.parseInt(pCapacity, 10) || 50),
      })
      setPTitle('')
      setPDesc('')
      setPStart('')
      setPEnd('')
      setPVenue('')
      setPCapacity('50')
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось создать пункт программы'))
    }
  }

  async function decide(appId: number, decision: 'APPROVED' | 'REJECTED') {
    setError(null)
    try {
      await api.patch(`/festival-applications/${appId}`, { decision })
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось обновить заявку'))
    }
  }

  async function registerProgram(programId: number) {
    setError(null)
    try {
      await api.post(`/program-items/${programId}/registrations`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось записаться (нужна одобренная заявка и свободные места)'))
    }
  }

  async function cancelProgram(programId: number) {
    setError(null)
    try {
      await api.delete(`/program-items/${programId}/registrations/me`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отменить запись'))
    }
  }

  async function toggleFavorite(programId: number, inFavorites: boolean) {
    setError(null)
    try {
      if (inFavorites) {
        await api.delete(`/program-items/${programId}/favorites/me`)
      } else {
        await api.post(`/program-items/${programId}/favorites`)
      }
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось обновить избранное'))
    }
  }

  async function downloadProgramPdf() {
    setError(null)
    setProgramPdfOk(null)
    try {
      const { data } = await api.get<Blob>(`/festivals/${festivalId}/program/export/pdf`, { responseType: 'blob' })
      const blob = new Blob([data], { type: 'application/pdf' })
      const href = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = href
      a.download = `festival-program-${festivalId}.pdf`
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(href)
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось сформировать PDF программы'))
    }
  }

  async function sendProgramPdfToEmail(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setProgramPdfOk(null)
    try {
      await api.post(`/festivals/${festivalId}/program/export/pdf/email`)
      setProgramPdfOk('PDF программы отправлен на почту вашего аккаунта')
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отправить PDF на почту'))
    }
  }

  async function requestSpotWait(programId: number) {
    setError(null)
    try {
      await api.post(`/program-items/${programId}/spot-wait`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось подписаться на уведомление'))
    }
  }

  async function cancelSpotWait(programId: number) {
    setError(null)
    try {
      await api.delete(`/program-items/${programId}/spot-wait/me`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отменить уведомление'))
    }
  }

  async function withdrawMyApplication(applicationId: number) {
    setError(null)
    try {
      await api.delete(`/festival-applications/${applicationId}`)
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось отозвать заявку'))
    }
  }

  function startEditProgram(item: ProgramItem) {
    setEditingProgramId(item.id)
    setETitle(item.title)
    setEDesc(item.description ?? '')
    setEStart(isoToLocalDateTime(item.startsAt))
    setEEnd(isoToLocalDateTime(item.endsAt))
    setEVenue(item.venue)
    setECapacity(String(item.capacity))
  }

  function cancelEditProgram() {
    setEditingProgramId(null)
  }

  async function saveEditProgram(e: FormEvent) {
    e.preventDefault()
    if (!editingProgramId) return
    setError(null)
    const startsAt = localDateTimeToIso(eStart)
    const endsAt = localDateTimeToIso(eEnd)
    if (!startsAt || !endsAt) {
      setError('Укажите дату и время начала и окончания мероприятия')
      return
    }
    try {
      await api.put(`/program-items/${editingProgramId}`, {
        title: eTitle.trim(),
        description: eDesc.trim() || null,
        startsAt,
        endsAt,
        venue: eVenue.trim(),
        capacity: Math.max(1, Number.parseInt(eCapacity, 10) || 50),
      })
      cancelEditProgram()
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось сохранить изменения'))
    }
  }

  async function deleteProgramItem(programId: number) {
    if (!window.confirm('Удалить мероприятие и все записи на него?')) return
    setError(null)
    try {
      await api.delete(`/program-items/${programId}`)
      if (editingProgramId === programId) cancelEditProgram()
      await reload()
    } catch (err: unknown) {
      setError(getApiErrorMessage(err, 'Не удалось удалить мероприятие'))
    }
  }

  if (!festival) {
    return <p className="ticket-muted px-1">{error ?? 'Загрузка…'}</p>
  }

  return (
    <div className="space-y-8 text-left">
      <Link to="/festivals" className="ticket-link inline-flex items-center gap-2 text-sm font-medium">
        <i className="fa-solid fa-arrow-left" aria-hidden />
        Назад к списку
      </Link>

      <div className="ticket-card">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="font-display text-3xl font-semibold text-[var(--ticket-charcoal)] relative inline-block">
              {festival.name}
              <span
                className="absolute -bottom-2 left-0 block h-0.5 w-14 rounded-full"
                style={{ background: 'var(--ticket-purple)' }}
              />
            </h1>
            {festival.description && <p className="ticket-muted mt-6 leading-relaxed">{festival.description}</p>}
            <p className="mt-3 text-sm text-[var(--ticket-slate)]">
              <i className="fa-solid fa-location-dot mr-1 text-[var(--ticket-purple)]" aria-hidden />
              {festival.location} · {festival.startDate} — {festival.endDate} · <strong>{festival.status}</strong>
              <span className="ml-2 inline-flex items-center gap-1 rounded-full bg-[rgba(138,43,226,0.12)] px-2 py-0.5 text-xs font-medium text-[var(--ticket-purple)]">
                <i className="fa-regular fa-eye" aria-hidden />
                {festival.viewCount} просмотров
              </span>
            </p>
          </div>
          {canManage && (
            <Link to={`/festivals/${festival.id}/edit`} className="ticket-btn-outline shrink-0">
              <i className="fa-solid fa-pen" aria-hidden />
              Редактировать
            </Link>
          )}
        </div>
        <div className="mt-4 space-y-3 border-t border-[rgba(138,43,226,0.15)] pt-4">
          <div className="flex flex-wrap items-center gap-2">
            <button type="button" className="ticket-btn-outline text-sm" onClick={downloadProgramPdf}>
              <i className="fa-regular fa-file-pdf mr-1" aria-hidden />
              Скачать программу в PDF
            </button>
          </div>
          {accessToken ? (
            <form onSubmit={sendProgramPdfToEmail} className="flex flex-wrap items-end gap-2">
              <button type="submit" className="ticket-btn-primary text-sm">
                <i className="fa-solid fa-paper-plane mr-1" aria-hidden />
                Отправить PDF на почту аккаунта
              </button>
            </form>
          ) : (
            <p className="ticket-muted text-sm">Чтобы отправить PDF программы на почту, войдите в аккаунт.</p>
          )}
          {programPdfOk && <p className="text-sm font-medium text-emerald-700">{programPdfOk}</p>}
        </div>
      </div>

      {canManage && stats && (
        <div className="ticket-card-soft">
          <h2 className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">
            <i className="fa-solid fa-chart-simple mr-2 text-[var(--ticket-purple)]" aria-hidden />
            Сводка для организатора
          </h2>
          <dl className="mt-4 grid gap-3 text-sm sm:grid-cols-2 lg:grid-cols-5">
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Ожидают</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.pendingApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Одобрено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.approvedApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Отклонено</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.rejectedApplications}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Записей на программу</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.totalProgramRegistrations}</dd>
            </div>
            <div className="rounded-lg border border-[rgba(138,43,226,0.2)] bg-white/70 px-3 py-2">
              <dt className="ticket-muted">Пунктов программы</dt>
              <dd className="font-display text-xl font-semibold text-[var(--ticket-charcoal)]">{stats.programItemCount}</dd>
            </div>
          </dl>
        </div>
      )}

      {error && <p className="ticket-alert-error">{error}</p>}

      {accessToken && hasRole('PARTICIPANT') && (
        <div className="space-y-4">
          {myApplication === undefined && <p className="ticket-muted px-1">Проверка заявки…</p>}
          {myApplication !== undefined && myApplication !== null && (
            <div className="ticket-card space-y-3">
              <div className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">Ваша заявка</div>
              <p className="text-xs font-semibold uppercase tracking-wide text-[var(--ticket-purple)]">{myApplication.status}</p>
              {myApplication.message && <p className="ticket-muted text-sm">{myApplication.message}</p>}
              {myApplication.status === 'PENDING' && (
                <button type="button" className="ticket-btn-secondary" onClick={() => withdrawMyApplication(myApplication.id)}>
                  <i className="fa-solid fa-xmark mr-1" aria-hidden />
                  Отозвать заявку
                </button>
              )}
            </div>
          )}
          {myApplication === null && (festival.status === 'PUBLISHED' || festival.status === 'ACTIVE') && (
            <form onSubmit={submitApplication} className="ticket-card space-y-3">
              <div className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">Подать заявку на фестиваль</div>
              <textarea
                className="ticket-textarea min-h-[5rem]"
                rows={3}
                placeholder="Сообщение организатору (необязательно)"
                value={message}
                onChange={(e) => setMessage(e.target.value)}
              />
              <button type="submit" className="ticket-btn-primary">
                <i className="fa-solid fa-paper-plane" aria-hidden />
                Отправить заявку
              </button>
            </form>
          )}
        </div>
      )}

      {canManage && (
        <form onSubmit={createProgram} className="ticket-card space-y-4">
          <h2 className="ticket-page-title text-xl">Новое мероприятие в программе</h2>
          <div>
            <label className="ticket-label" htmlFor="p-title">
              Название
            </label>
            <input id="p-title" className="ticket-input" value={pTitle} onChange={(e) => setPTitle(e.target.value)} required maxLength={255} />
          </div>
          <div>
            <label className="ticket-label" htmlFor="p-desc">
              Описание
            </label>
            <textarea id="p-desc" className="ticket-textarea min-h-[4rem]" value={pDesc} onChange={(e) => setPDesc(e.target.value)} />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="ticket-label" htmlFor="p-start">
                Начало
              </label>
              <input id="p-start" className="ticket-input" type="datetime-local" value={pStart} onChange={(e) => setPStart(e.target.value)} required />
            </div>
            <div>
              <label className="ticket-label" htmlFor="p-end">
                Окончание
              </label>
              <input id="p-end" className="ticket-input" type="datetime-local" value={pEnd} onChange={(e) => setPEnd(e.target.value)} required />
            </div>
          </div>
          <div>
            <label className="ticket-label" htmlFor="p-venue">
              Место
            </label>
            <input id="p-venue" className="ticket-input" value={pVenue} onChange={(e) => setPVenue(e.target.value)} required maxLength={512} />
          </div>
          <div>
            <label className="ticket-label" htmlFor="p-cap">
              Вместимость
            </label>
            <input
              id="p-cap"
              className="ticket-input max-w-[12rem]"
              type="number"
              min={1}
              value={pCapacity}
              onChange={(e) => setPCapacity(e.target.value)}
            />
          </div>
          <button type="submit" className="ticket-btn-primary">
            <i className="fa-solid fa-plus" aria-hidden />
            Добавить в программу
          </button>
        </form>
      )}

      <div>
        <h2 className="ticket-page-title text-2xl">Программа</h2>
        {programs.length === 0 && <p className="ticket-muted mt-6">Пока нет мероприятий.</p>}
        <ul className="mt-8 space-y-4">
          {programs.map((p) => (
            <li key={p.id} className="ticket-card-soft">
              {canManage && editingProgramId === p.id ? (
                <form onSubmit={saveEditProgram} className="space-y-3 text-left">
                  <div className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">Редактирование</div>
                  <div>
                    <label className="ticket-label" htmlFor={`e-title-${p.id}`}>
                      Название
                    </label>
                    <input
                      id={`e-title-${p.id}`}
                      className="ticket-input"
                      value={eTitle}
                      onChange={(e) => setETitle(e.target.value)}
                      required
                      maxLength={255}
                    />
                  </div>
                  <div>
                    <label className="ticket-label" htmlFor={`e-desc-${p.id}`}>
                      Описание
                    </label>
                    <textarea
                      id={`e-desc-${p.id}`}
                      className="ticket-textarea min-h-[4rem]"
                      value={eDesc}
                      onChange={(e) => setEDesc(e.target.value)}
                    />
                  </div>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <div>
                      <label className="ticket-label" htmlFor={`e-start-${p.id}`}>
                        Начало
                      </label>
                      <input
                        id={`e-start-${p.id}`}
                        className="ticket-input"
                        type="datetime-local"
                        value={eStart}
                        onChange={(e) => setEStart(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <label className="ticket-label" htmlFor={`e-end-${p.id}`}>
                        Окончание
                      </label>
                      <input
                        id={`e-end-${p.id}`}
                        className="ticket-input"
                        type="datetime-local"
                        value={eEnd}
                        onChange={(e) => setEEnd(e.target.value)}
                        required
                      />
                    </div>
                  </div>
                  <div>
                    <label className="ticket-label" htmlFor={`e-venue-${p.id}`}>
                      Место
                    </label>
                    <input
                      id={`e-venue-${p.id}`}
                      className="ticket-input"
                      value={eVenue}
                      onChange={(e) => setEVenue(e.target.value)}
                      required
                      maxLength={512}
                    />
                  </div>
                  <div>
                    <label className="ticket-label" htmlFor={`e-cap-${p.id}`}>
                      Вместимость
                    </label>
                    <input
                      id={`e-cap-${p.id}`}
                      className="ticket-input max-w-[12rem]"
                      type="number"
                      min={1}
                      value={eCapacity}
                      onChange={(e) => setECapacity(e.target.value)}
                    />
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <button type="submit" className="ticket-btn-primary">
                      Сохранить
                    </button>
                    <button type="button" className="ticket-btn-outline" onClick={cancelEditProgram}>
                      Отмена
                    </button>
                  </div>
                </form>
              ) : (
                <>
                  <div className="font-display text-lg font-semibold text-[var(--ticket-charcoal)]">{p.title}</div>
                  <div className="ticket-muted mt-2 text-sm">
                    {new Date(p.startsAt).toLocaleString()} — {new Date(p.endsAt).toLocaleString()} · {p.venue}
                  </div>
                  <div className="mt-1 text-xs font-medium text-[var(--ticket-purple)]">
                    Записано {p.registeredCount} / {p.capacity}
                  </div>
                  {canManage && (
                    <div className="mt-3 flex flex-wrap gap-2">
                      <button type="button" className="ticket-btn-outline text-sm" onClick={() => startEditProgram(p)}>
                        <i className="fa-solid fa-pen mr-1" aria-hidden />
                        Редактировать
                      </button>
                      <button type="button" className="ticket-btn-danger text-sm" onClick={() => deleteProgramItem(p.id)}>
                        <i className="fa-solid fa-trash mr-1" aria-hidden />
                        Удалить
                      </button>
                    </div>
                  )}
                  {accessToken && hasRole('PARTICIPANT') && (
                    <div className="mt-3 flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        className={p.favorite ? 'ticket-btn-primary text-sm' : 'ticket-btn-outline text-sm'}
                        title={p.favorite ? 'Убрать из избранного' : 'В избранное'}
                        onClick={() => toggleFavorite(p.id, p.favorite)}
                      >
                        <i className={p.favorite ? 'fa-solid fa-heart' : 'fa-regular fa-heart'} aria-hidden />
                        {p.favorite ? ' В избранном' : ' Избранное'}
                      </button>
                      <button type="button" className="ticket-btn-success" onClick={() => registerProgram(p.id)}>
                        <i className="fa-solid fa-user-plus mr-1" aria-hidden />
                        Записаться
                      </button>
                      <button type="button" className="ticket-btn-secondary text-sm" onClick={() => cancelProgram(p.id)}>
                        Отменить запись
                      </button>
                      {myApplication?.status === 'APPROVED' &&
                        p.registeredCount >= p.capacity &&
                        !p.registeredByMe &&
                        new Date(p.endsAt) > new Date() && (
                          <>
                            {!p.spotWaitRequested ? (
                              <button type="button" className="ticket-btn-outline text-sm" onClick={() => requestSpotWait(p.id)}>
                                <i className="fa-regular fa-bell mr-1" aria-hidden />
                                Уведомить о свободном месте
                              </button>
                            ) : (
                              <button type="button" className="ticket-btn-secondary text-sm" onClick={() => cancelSpotWait(p.id)}>
                                <i className="fa-solid fa-bell-slash mr-1" aria-hidden />
                                Отменить уведомление
                              </button>
                            )}
                          </>
                        )}
                    </div>
                  )}
                </>
              )}
            </li>
          ))}
        </ul>
      </div>

      {canManage && accessToken && (
        <div>
          <h2 className="ticket-page-title text-2xl">Заявки участников</h2>
          {applications.length === 0 ? (
            <p className="ticket-muted mt-6 rounded-lg border border-dashed border-[rgba(138,43,226,0.35)] bg-white/60 px-4 py-6">Заявок пока нет.</p>
          ) : (
            <ul className="mt-8 space-y-3">
              {applications.map((a) => (
                <li key={a.id} className="ticket-card-soft flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="font-medium text-[var(--ticket-charcoal)]">{a.userEmail}</div>
                    <div className="text-xs font-semibold uppercase tracking-wide text-[var(--ticket-slate)]">{a.status}</div>
                    {a.message && <p className="ticket-muted mt-2 text-sm">{a.message}</p>}
                  </div>
                  {a.status === 'PENDING' && (
                    <div className="flex flex-wrap gap-2">
                      <button type="button" className="ticket-btn-success" onClick={() => decide(a.id, 'APPROVED')}>
                        Подтвердить
                      </button>
                      <button type="button" className="ticket-btn-danger" onClick={() => decide(a.id, 'REJECTED')}>
                        Отклонить
                      </button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}
