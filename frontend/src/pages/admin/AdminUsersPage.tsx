import { useSearchParams } from 'react-router-dom'
import { Users } from 'lucide-react'
import { useAppSelector } from '@/app/hooks'
import { ConfirmButton } from '@/components/ConfirmButton'
import { EmptyState } from '@/components/EmptyState'
import { Pagination } from '@/components/Pagination'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { useAdminUsersQuery, useDeleteUserMutation, useUserActionMutation } from '@/features/admin/adminApi'
import { errorMessage } from '@/lib/errors'
import { timeAgo } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { AdminUser, UserStatus } from '@/types/admin'
import { ROLE_LABELS, type UserRole } from '@/types/user'
import { FilterSelect, Table } from './adminShared'
import { runAction } from '@/lib/actions'

const STATUS_STYLE: Record<UserStatus, string> = {
  ACTIVE: 'bg-green-100 text-green-700',
  INACTIVE: 'bg-zinc-100 text-zinc-600',
  SUSPENDED: 'bg-amber-100 text-amber-800',
  DELETED: 'bg-red-100 text-red-700',
}

function Actions({ user }: { user: AdminUser }) {
  const me = useAppSelector((s) => s.auth.user?.id)
  const [act, { isLoading }] = useUserActionMutation()
  const [remove] = useDeleteUserMutation()
  if (user.id === me) return <span className="text-xs text-muted-foreground">you</span>
  if (user.status === 'DELETED') return null

  return (
    <div className="flex justify-end gap-1">
      {user.status === 'ACTIVE' ? (
        <ConfirmButton title={`Suspend ${user.fullName}?`} action="Suspend"
                       text="They are signed out within a minute and cannot log in until reactivated."
                       onConfirm={() => runAction(() => act({ id: user.id, action: 'suspend' }).unwrap(), `${user.fullName} suspended`)}>
          <Button size="sm" variant="outline" disabled={isLoading}>Suspend</Button>
        </ConfirmButton>
      ) : (
        <Button size="sm" variant="outline" disabled={isLoading}
                onClick={() => runAction(() => act({ id: user.id, action: 'activate' }).unwrap(), `${user.fullName} activated`)}>
          Activate
        </Button>
      )}
      <ConfirmButton title={`Delete ${user.fullName}?`} action="Delete"
                     text="The account is closed for good: they can no longer log in. Their past applications stay for employers' records."
                     onConfirm={() => runAction(() => remove(user.id).unwrap(), `${user.fullName} deleted`)}>
        <Button size="sm" variant="ghost" className="text-destructive">Delete</Button>
      </ConfirmButton>
    </div>
  )
}

export function AdminUsersPage() {
  const [url, setUrl] = useSearchParams()
  const role = (url.get('role') as UserRole) || undefined
  const status = (url.get('status') as UserStatus) || undefined
  const page = Math.max(0, Number(url.get('page')) || 0)
  const { data, isLoading, error } = useAdminUsersQuery({ role, status, page })

  const set = (key: string, value: string) => {
    const next = new URLSearchParams(url)
    if (value) next.set(key, value)
    else next.delete(key)
    if (key !== 'page') next.delete('page')
    setUrl(next)
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-3">
        <FilterSelect label="Role" value={role ?? ''} options={Object.entries(ROLE_LABELS)} onChange={(v) => set('role', v)} />
        <FilterSelect label="Status" value={status ?? ''} onChange={(v) => set('status', v)}
                      options={[['ACTIVE', 'Active'], ['SUSPENDED', 'Suspended'], ['INACTIVE', 'Inactive'], ['DELETED', 'Deleted']]} />
        {data && <p className="pb-2 text-sm text-muted-foreground">{data.totalElements} users</p>}
      </div>
      {isLoading ? <Skeleton className="h-40 w-full" />
        : error ? <p role="alert" className="text-destructive">{errorMessage(error)}</p>
        : !data?.content.length ? <EmptyState icon={Users} title="No users match" />
        : (
          <>
            <Table head={['Name', 'Email', 'Role', 'Status', 'Last login', 'Joined', '']}>
              {data.content.map((u) => (
                <tr key={u.id}>
                  <td className="px-3 py-2 font-medium">{u.fullName}</td>
                  <td className="px-3 py-2">{u.email}</td>
                  <td className="px-3 py-2">{ROLE_LABELS[u.role]}</td>
                  <td className="px-3 py-2">
                    <Badge className={cn('border-transparent', STATUS_STYLE[u.status])}>{u.status.toLowerCase()}</Badge>
                  </td>
                  <td className="px-3 py-2 text-muted-foreground">{u.lastLoginAt ? timeAgo(u.lastLoginAt) : 'never'}</td>
                  <td className="px-3 py-2 text-muted-foreground">{timeAgo(u.createdAt)}</td>
                  <td className="px-3 py-2"><Actions user={u} /></td>
                </tr>
              ))}
            </Table>
            <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => set('page', String(p))} />
          </>
        )}
    </div>
  )
}
