import type { ReactElement } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Layout } from './components/Layout'
import { RoleRoute } from './components/RoleRoute'
import { AdminUsersPage } from './pages/AdminUsersPage'
import { DashboardPage } from './pages/DashboardPage'
import { FestivalDetailPage } from './pages/FestivalDetailPage'
import { FestivalFormPage } from './pages/FestivalFormPage'
import { FestivalsPage } from './pages/FestivalsPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { MyApplicationsPage } from './pages/MyApplicationsPage'
import { OAuthCallbackPage } from './pages/OAuthCallbackPage'
import { OrganizerPage } from './pages/OrganizerPage'
import { RegisterPage } from './pages/RegisterPage'
import { useAuthStore } from './store/authStore'

function PrivateRoute({ children }: { children: ReactElement }) {
  const token = useAuthStore((s) => s.accessToken)
  if (!token) {
    return <Navigate to="/login" replace />
  }
  return children
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          {/* Специфичные пути фестивалей — до :id */}
          <Route
            path="/festivals/create"
            element={
              <RoleRoute roles={['ORGANIZER', 'ADMIN']}>
                <FestivalFormPage />
              </RoleRoute>
            }
          />
          <Route
            path="/festivals/:id/edit"
            element={
              <RoleRoute roles={['ORGANIZER', 'ADMIN']}>
                <FestivalFormPage />
              </RoleRoute>
            }
          />
          <Route path="/festivals" element={<FestivalsPage />} />
          <Route path="/festivals/:id" element={<FestivalDetailPage />} />
          <Route
            path="/me/applications"
            element={
              <PrivateRoute>
                <MyApplicationsPage />
              </PrivateRoute>
            }
          />
          <Route
            path="/dashboard"
            element={
              <PrivateRoute>
                <DashboardPage />
              </PrivateRoute>
            }
          />
          <Route
            path="/organizer"
            element={
              <PrivateRoute>
                <OrganizerPage />
              </PrivateRoute>
            }
          />
          <Route
            path="/admin/users"
            element={
              <RoleRoute roles={['ADMIN']}>
                <AdminUsersPage />
              </RoleRoute>
            }
          />
          <Route path="/oauth/callback" element={<OAuthCallbackPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
