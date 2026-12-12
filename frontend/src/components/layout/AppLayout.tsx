import { Link, Outlet } from 'react-router-dom'
import { BriefcaseBusiness } from 'lucide-react'

/** Header, page content and footer shared by every page. */
export function AppLayout() {
  return (
    <div className="flex min-h-svh flex-col bg-muted/30">
      <header className="sticky top-0 z-40 border-b bg-background/95 backdrop-blur">
        <div className="mx-auto flex h-14 max-w-6xl items-center gap-6 px-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <BriefcaseBusiness className="size-5" />
            HireStream
          </Link>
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
