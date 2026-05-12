import { type FormEvent, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client'
import type { Festival, FestivalStatus } from '../types'

const STATUSES: FestivalStatus[] = ['DRAFT', 'PUBLISHED', 'ACTIVE', 'COMPLETED', 'CANCELLED']

export function FestivalFormPage() {
  const { id } = useParams()
  const isEdit = Boolean(id)
  const festivalId = id ? Number(id) : NaN
  const navigate = useNavigate()

  const [loading, setLoading] = useState(isEdit)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [location, setLocation] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [status, setStatus] = useState<FestivalStatus>('DRAFT')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!isEdit || Number.isNaN(festivalId)) {
      setLoading(false)
      return
    }
    let cancelled = false
    void api
      .get<Festival>(`/festivals/${festivalId}`)
      .then(({ data }) => {
        if (cancelled) return
        setName(data.name)
        setDescription(data.description ?? '')
        setLocation(data.location)
        setStartDate(data.startDate)
        setEndDate(data.endDate)
        setStatus(data.status)
      })
      .catch(() => navigate('/festivals', { replace: true }))
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [isEdit, festivalId, navigate])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    const body = {
      name: name.trim(),
      description: description.trim() || null,
      location: location.trim(),
      startDate,
      endDate,
      status,
    }
    try {
      if (isEdit) {
        await api.put(`/festivals/${festivalId}`, body)
        navigate(`/festivals/${festivalId}`)
      } else {
        const { data } = await api.post<Festival>('/festivals', body)
        navigate(`/festivals/${data.id}`)
      }
    } catch {
      setError('Не удалось сохранить фестиваль. Проверьте поля и права доступа.')
    }
  }

  if (loading) {
    return <p className="ticket-muted py-8 text-center">Загрузка…</p>
  }

  return (
    <div className="mx-auto max-w-xl space-y-6 text-left">
      <Link to={isEdit ? `/festivals/${festivalId}` : '/festivals'} className="ticket-link inline-flex items-center gap-2 text-sm font-medium">
        <i className="fa-solid fa-arrow-left" aria-hidden />
        {isEdit ? 'К фестивалю' : 'К списку'}
      </Link>

      <div className="ticket-card space-y-5">
        <h1 className="ticket-page-title text-2xl">{isEdit ? 'Редактирование фестиваля' : 'Новый фестиваль'}</h1>
        {error && <p className="ticket-alert-error">{error}</p>}
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="ticket-label" htmlFor="f-name">
              Название
            </label>
            <input id="f-name" className="ticket-input" value={name} onChange={(e) => setName(e.target.value)} required maxLength={255} />
          </div>
          <div>
            <label className="ticket-label" htmlFor="f-desc">
              Описание
            </label>
            <textarea id="f-desc" className="ticket-textarea min-h-[6rem]" value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>
          <div>
            <label className="ticket-label" htmlFor="f-loc">
              Локация (для погоды — город или «City, Country»)
            </label>
            <input id="f-loc" className="ticket-input" value={location} onChange={(e) => setLocation(e.target.value)} required maxLength={512} />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="ticket-label" htmlFor="f-start">
                Дата начала
              </label>
              <input id="f-start" className="ticket-input" type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} required />
            </div>
            <div>
              <label className="ticket-label" htmlFor="f-end">
                Дата окончания
              </label>
              <input id="f-end" className="ticket-input" type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} required />
            </div>
          </div>
          <div>
            <label className="ticket-label" htmlFor="f-status">
              Статус
            </label>
            <select id="f-status" className="ticket-select" value={status} onChange={(e) => setStatus(e.target.value as FestivalStatus)}>
              {STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </div>
          <div className="flex flex-wrap gap-3 pt-2">
            <button type="submit" className="ticket-btn-primary">
              <i className="fa-solid fa-floppy-disk" aria-hidden />
              {isEdit ? 'Сохранить' : 'Создать'}
            </button>
            <Link to={isEdit ? `/festivals/${festivalId}` : '/festivals'} className="ticket-btn-outline">
              Отмена
            </Link>
          </div>
        </form>
      </div>
    </div>
  )
}
