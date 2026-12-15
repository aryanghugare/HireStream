import { Link, NavLink, Outlet } from 'react-router-dom'
import { BriefcaseBusiness } from 'lucide-react'
import { useAppSelector } from '@/app/hooks'
import { Button } from '@/components/ui/button'
import { useMeQuery } from '@/features/auth/authApi'
import { cn } from '@/lib/utils'
import type { UserRole } from '@/types/user'
import { UserMenu } from './UserMenu'

const NAV: Record<UserRole, { to: string; label: string }[]> = {
  ROLE_JOB_SEEKER: [{ to: '/jobs', label: 'Jobs' }, { to: '/saved', label: 'Saved' }, { to: '/applications', label: 'Applications' }, { to: '/resumes', label: 'Résumés' }],
  ROLE_EMPLOYER: [{ to: '/employer', label: 'Dashboard' }, { to: '/employer/applications', label: 'Applications' }, { to: '/jobs', label: 'Jobs' }],
  ROLE_ADMIN: [{ to: '/admin', label: 'Admin' }, { to: '/jobs', label: 'Jobs' }],
}

/** Header, page content and footer shared by every page. */
export function AppLayout() {
  const { token, user } = useAppSelector((s) => s.auth)
  // With a saved session, reload the user once: picks up profile changes, and signs out at once
  // if the token expired or the account was suspended meanwhile.
  useMeQuery(undefined, { skip: !token })

  return (
    <div className="flex min-h-svh flex-col bg-muted/30">
      <header className="sticky top-0 z-40 border-b bg-background/95 backdrop-blur">
        <div className="mx-auto flex h-14 max-w-6xl items-center gap-6 px-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <BriefcaseBusiness className="size-5" />
            HireStream
          </Link>
          <nav className="flex items-center gap-4 text-sm">
            {user && NAV[user.role].map(({ to, label }) => (
              <NavLink
                key={to}
                to={to}
                className={({ isActive }) => cn('text-muted-foreground hover:text-foreground', isActive && 'text-foreground font-medium')}
              >
                {label}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto flex items-center gap-2">
            {token ? (
              <UserMenu />
            ) : (
              <>
                <Button variant="ghost" asChild><Link to="/login">Log in</Link></Button>
                <Button asChild><Link to="/signup">Sign up</Link></Button>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-8">
        <Outlet />
      </main>

      <footer className="border-t bg-background">
        <div className="mx-auto max-w-6xl px-4 py-4 text-sm text-muted-foreground">
          HireStream · AI-powered job portal
        </div>
      </footer>
    </div>
  )
}
