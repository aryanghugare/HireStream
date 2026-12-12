import { Bot, FileText, Search } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

const HIGHLIGHTS = [
  { icon: Search, title: 'Find the right job', text: 'Search open jobs by skill, city, work mode, level and salary.' },
  { icon: FileText, title: 'Apply with your résumé', text: 'Keep several résumés and choose one for each application.' },
  { icon: Bot, title: 'AI that helps both sides', text: 'Résumé feedback for candidates, AI screening for employers.' },
]

export function HomePage() {
  return (
    <div className="space-y-12">
      <section className="space-y-4 py-10 text-center">
        <h1 className="text-4xl font-bold tracking-tight sm:text-5xl">Hiring, made smarter</h1>
        <p className="mx-auto max-w-2xl text-lg text-muted-foreground">
          HireStream connects candidates and employers, with AI to write better résumés and to screen
          applications fairly.
        </p>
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
