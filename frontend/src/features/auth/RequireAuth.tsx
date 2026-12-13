import { Navigate, Outlet, useLocation, useSearchParams } from 'react-router-dom'
import { useAppSelector } from '@/app/hooks'
import type { UserRole } from '@/types/user'
import { safeRedirect } from '@/lib/forms'
import { homePathFor } from './authSlice'

/**
 * Guards a group of routes. Signed out: go to login, then come back here.
 * Wrong role: go to the user's own home page. (The backend checks roles too; this only
 * keeps people out of pages that would fail for them.)
 */
export function RequireAuth({ roles }: { roles?: UserRole[] }) {
  const { token, user } = useAppSelector((s) => s.auth)
  const location = useLocation()

  if (!token || !user) {
    const from = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?from=${from}`} replace />
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to={homePathFor(user.role)} replace />
  }
  return <Outlet />
}

/**
 * Login and sign-up pages: a signed-in user is sent on instead, to the page they came from
 * (?from=...) or their home page. This also runs the moment login succeeds.
 */
export function GuestOnly() {
  const { token, user } = useAppSelector((s) => s.auth)
  const [params] = useSearchParams()
  if (!token) return <Outlet />
  return <Navigate to={safeRedirect(params.get('from')) ?? homePathFor(user?.role)} replace />
}
