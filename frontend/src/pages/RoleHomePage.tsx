import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useAppSelector } from '@/app/hooks'
import { ROLE_LABELS } from '@/types/user'

/** Landing page after login for employers and admins, until their dashboards are built. */
export function RoleHomePage({ title, items }: { title: string; items: string[] }) {
  const user = useAppSelector((s) => s.auth.user)
  if (!user) return null
  return (
    <div className="space-y-6">
      <div className="space-y-1">
        <h1 className="text-3xl font-bold">{title}</h1>
        <p className="text-muted-foreground">Signed in as {user.fullName} ({user.email})</p>
      </div>
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            Your account <Badge variant="secondary">{ROLE_LABELS[user.role]}</Badge>
          </CardTitle>
          <CardDescription>What you will manage here:</CardDescription>
        </CardHeader>
        <CardContent>
          <ul className="list-disc space-y-1 pl-5 text-sm text-muted-foreground">
            {items.map((item) => <li key={item}>{item}</li>)}
          </ul>
        </CardContent>
      </Card>
    </div>
  )
}
