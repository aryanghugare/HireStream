import { NavLink, Outlet } from 'react-router-dom'
import { cn } from '@/lib/utils'

const TABS = [
  { to: '/admin', label: 'Companies', end: true },
  { to: '/admin/users', label: 'Users' },
  { to: '/admin/jobs', label: 'Jobs' },
  { to: '/admin/metadata', label: 'Categories, skills & tags' },
]

export function AdminLayout() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Admin</h1>
        <p className="text-muted-foreground">Verify companies, manage users and the lists employers pick from.</p>
      </div>
      <nav className="flex flex-wrap gap-1 border-b" aria-label="Admin sections">
        {TABS.map((tab) => (
          <NavLink key={tab.to} to={tab.to} end={tab.end}
                   className={({ isActive }) => cn('-mb-px border-b-2 px-3 py-2 text-sm',
                     isActive ? 'border-primary font-medium' : 'border-transparent text-muted-foreground hover:text-foreground')}>
            {tab.label}
          </NavLink>
        ))}
      </nav>
      <Outlet />
    </div>
  )
}
