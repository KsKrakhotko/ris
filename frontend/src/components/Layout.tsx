import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'

function sidebarLinkClass(isActive: boolean) {
  return `ticket-sidebar-link${isActive ? ' ticket-sidebar-link--active' : ''}`
}

export function Layout() {
  const accessToken = useAuthStore((s) => s.accessToken)
  const profile = useAuthStore((s) => s.profile)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const logout = useAuthStore((s) => s.logout)

  const location = useLocation()
  const [sidebarOpen, setSidebarOpen] = useState(false)

  useEffect(() => {
    if (accessToken && !profile) {
      void loadProfile().catch(() => {})
    }
  }, [accessToken, profile, loadProfile])

  useEffect(() => {
    setSidebarOpen(false)
  }, [location.pathname])

  const closeSidebar = () => setSidebarOpen(false)

  const organizerOrAdmin = profile?.roles.includes('ORGANIZER') || profile?.roles.includes('ADMIN')
  const isAdmin = profile?.roles.includes('ADMIN')

  return (
    <div className="flex min-h-screen bg-[var(--ticket-ivory)]">
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/35 md:hidden"
          aria-hidden
          onClick={closeSidebar}
          role="presentation"
        />
      )}

      <aside
        id="app-sidebar"
        className={`ticket-sidebar fixed inset-y-0 left-0 z-50 flex flex-col transition-transform duration-200 ease-out md:static md:z-0 md:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
        }`}
      >
        <div className="flex h-16 shrink-0 items-center gap-3 border-b border-[rgba(138,43,226,0.18)] px-4">
          <Link
            to="/"
            onClick={closeSidebar}
            className="ticket-nav-brand flex min-w-0 flex-1 items-center gap-3 no-underline group"
          >
            <span
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg text-lg text-white transition group-hover:opacity-90"
              style={{ background: 'var(--ticket-purple)' }}
            >
              <i className="fa-solid fa-champagne-glasses" aria-hidden />
            </span>
            <span className="min-w-0">
              <span className="font-display block truncate text-base font-semibold leading-tight text-[var(--ticket-charcoal)]">
                FestivalHub
              </span>
              <span className="block truncate text-[11px] font-medium text-[var(--ticket-slate)]">Фестивали</span>
            </span>
          </Link>
          <button
            type="button"
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg text-[var(--ticket-slate)] hover:bg-[rgba(138,43,226,0.1)] md:hidden"
            aria-label="Закрыть меню"
            onClick={closeSidebar}
          >
            <i className="fa-solid fa-xmark text-lg" aria-hidden />
          </button>
        </div>

        <nav className="flex flex-1 flex-col overflow-y-auto py-3" aria-label="Основное меню">
          <div className="ticket-sidebar-section-title">Разделы</div>
          <NavLink to="/" end className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
            <i className="fa-solid fa-house" aria-hidden />
            Главная
          </NavLink>
          <NavLink to="/festivals" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
            <i className="fa-solid fa-list" aria-hidden />
            Фестивали
          </NavLink>

          {accessToken && (
            <>
              <div className="ticket-sidebar-section-title">Личный кабинет</div>
              <NavLink
                to="/me/applications"
                className={({ isActive }) => sidebarLinkClass(isActive)}
                onClick={closeSidebar}
              >
                <i className="fa-regular fa-file-lines" aria-hidden />
                Мои заявки
              </NavLink>
              <NavLink to="/dashboard" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
                <i className="fa-regular fa-user" aria-hidden />
                Профиль
              </NavLink>
              {organizerOrAdmin && (
                <NavLink to="/organizer" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
                  <i className="fa-solid fa-calendar-days" aria-hidden />
                  Организатор
                </NavLink>
              )}
              {isAdmin && (
                <NavLink to="/admin/users" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
                  <i className="fa-solid fa-users-gear" aria-hidden />
                  Админка
                </NavLink>
              )}
            </>
          )}

          {!accessToken && (
            <>
              <div className="ticket-sidebar-section-title">Вход</div>
              <NavLink to="/login" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
                <i className="fa-solid fa-right-to-bracket" aria-hidden />
                Вход
              </NavLink>
              <NavLink to="/register" className={({ isActive }) => sidebarLinkClass(isActive)} onClick={closeSidebar}>
                <i className="fa-solid fa-user-plus" aria-hidden />
                Регистрация
              </NavLink>
            </>
          )}
        </nav>

        <div className="ticket-sidebar-footer">
          {accessToken && profile && (
            <p className="mb-3 truncate text-xs text-[var(--ticket-slate)]" title={profile.email}>
              <span className="font-medium text-[var(--ticket-charcoal)]">{profile.firstName}</span> · {profile.email}
            </p>
          )}
          {accessToken ? (
            <button
              type="button"
              className="ticket-sidebar-logout"
              onClick={() => {
                closeSidebar()
                logout()
              }}
            >
              <i className="fa-solid fa-right-from-bracket" aria-hidden />
              Выйти
            </button>
          ) : null}
        </div>
      </aside>

      <div className="flex min-h-screen min-w-0 flex-1 flex-col">
        <header className="flex shrink-0 items-center gap-3 border-b border-[rgba(138,43,226,0.2)] bg-white/85 px-4 py-3 backdrop-blur-sm md:hidden">
          <button
            type="button"
            className="flex h-10 w-10 items-center justify-center rounded-lg text-[var(--ticket-charcoal)] hover:bg-[rgba(138,43,226,0.1)]"
            aria-expanded={sidebarOpen}
            aria-controls="app-sidebar"
            aria-label="Открыть меню"
            onClick={() => setSidebarOpen(true)}
          >
            <i className="fa-solid fa-bars text-xl" aria-hidden />
          </button>
          <Link to="/" className="font-display min-w-0 truncate text-lg font-semibold text-[var(--ticket-charcoal)] no-underline">
            FestivalHub
          </Link>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 md:px-10 md:py-10">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
