import { Link } from 'react-router-dom'
import { Bot, FileText, Search } from 'lucide-react'
import { useAppSelector } from '@/app/hooks'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

const HIGHLIGHTS = [
  { icon: Search, title: 'Find the right job', text: 'Search open jobs by skill, city, work mode, level and salary.' },
  { icon: FileText, title: 'Apply with your résumé', text: 'Keep several résumés and choose one for each application.' },
  { icon: Bot, title: 'AI that helps both sides', text: 'Résumé feedback for candidates, AI screening for employers.' },
]

export function HomePage() {
  const user = useAppSelector((s) => s.auth.user)

  return (
    <div className="space-y-12">
      <section className="space-y-4 py-10 text-center">
        <h1 className="text-4xl font-bold tracking-tight sm:text-5xl">
          {user ? `Welcome back, ${user.fullName.split(' ')[0]}` : 'Hiring, made smarter'}
        </h1>
        <p className="mx-auto max-w-2xl text-lg text-muted-foreground">
          HireStream connects candidates and employers, with AI to write better résumés and to screen
          applications fairly.
        </p>
        <div className="flex justify-center gap-3">
          {user ? (
            <Button size="lg" asChild><Link to="/jobs">Browse jobs</Link></Button>
          ) : (
            <>
              <Button size="lg" asChild><Link to="/signup">Create a free account</Link></Button>
              <Button size="lg" variant="outline" asChild><Link to="/login">Log in</Link></Button>
            </>
          )}
        </div>
      </section>

      <section className="grid gap-4 sm:grid-cols-3">
        {HIGHLIGHTS.map(({ icon: Icon, title, text }) => (
          <Card key={title}>
            <CardHeader>
              <Icon className="size-6 text-primary" />
              <CardTitle>{title}</CardTitle>
            </CardHeader>
            <CardContent className="text-sm text-muted-foreground">{text}</CardContent>
          </Card>
        ))}
      </section>
    </div>
  )
}
