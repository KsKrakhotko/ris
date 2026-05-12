import type { ReactElement } from 'react'
import { useEffect, useState } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'
import type { UserProfile } from '../types'

type Role = UserProfile['roles'][number]

export function RoleRoute({ roles, children }: { roles: Role[]; children: ReactElement }) {
  const token = useAuthStore((s) => s.accessToken)
  const profile = useAuthStore((s) => s.profile)
  const loadProfile = useAuthStore((s) => s.loadProfile)
  const [bootstrapped, setBootstrapped] = useState(false)

  useEffect(() => {
    if (!token) {
      setBootstrapped(true)
      return
    }
    if (profile) {
      setBootstrapped(true)
      return
    }
    let cancelled = false
    void loadProfile()
      .catch(() => {})
      .finally(() => {
        if (!cancelled) setBootstrapped(true)
      })
    return () => {
      cancelled = true
    }
  }, [token, profile, loadProfile])

  if (!token) {
    return <Navigate to="/login" replace />
  }
  if (!bootstrapped) {
    return <p className="ticket-muted py-10 text-center">Загрузка…</p>
  }
  const p = useAuthStore.getState().profile
  if (!p) {
    return <Navigate to="/login" replace />
  }
  if (!roles.some((r) => p.roles.includes(r))) {
    return <Navigate to="/" replace />
  }
  return children
}
