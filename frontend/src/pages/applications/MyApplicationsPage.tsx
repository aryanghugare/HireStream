import { Link, useSearchParams } from 'react-router-dom'
import { ClipboardList, MessageSquare } from 'lucide-react'
import { ApplicationStatusBadge } from '@/components/ApplicationStatusBadge'
import { EmptyState } from '@/components/EmptyState'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Pagination } from '@/components/Pagination'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useMyApplicationsQuery } from '@/features/applications/applicationsApi'
import { errorMessage } from '@/lib/errors'
import { formatDate, timeAgo } from '@/lib/format'
import { STATUS_LABELS, WITHDRAWABLE, type ApplicationStatus } from '@/types/application'
import { WithdrawButton } from './WithdrawButton'

export function MyApplicationsPage() {
  const [url, setUrl] = useSearchParams()
  const status = (url.get('status') as ApplicationStatus) || undefined
  const page = Math.max(0, Number(url.get('page')) || 0)
  const { data, isLoading, error } = useMyApplicationsQuery({ status, page })

  const set = (key: string, value: string) => {
    const next = new URLSearchParams(url)
    if (value) next.set(key, value)
    else next.delete(key)
    if (key !== 'page') next.delete('page')
    setUrl(next)
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold">My applications</h1>
          <p className="text-muted-foreground">Where each of your applications stands.</p>
        </div>
        <label className="flex items-center gap-2 text-sm">
          Status
          <NativeSelect className="w-44" value={status ?? ''} onChange={(e) => set('status', e.target.value)}>
            <option value="">All</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </NativeSelect>
        </label>
      </div>

      {isLoading ? (
        <Skeleton className="h-32 w-full" />
      ) : error ? (
        <p role="alert" className="text-destructive">{errorMessage(error)}</p>
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={ClipboardList} title={status ? 'No applications with this status' : 'No applications yet'}
                    action={<Button asChild><Link to="/jobs">Find jobs</Link></Button>} />
      ) : (
        <>
          <div className="space-y-3">
            {data.content.map((a) => (
              <Card key={a.id}>
                <CardContent className="space-y-3">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <Link to={`/jobs/${a.jobId}`} className="text-lg font-semibold hover:underline">{a.jobTitle}</Link>
                      <p className="text-sm text-muted-foreground">{a.companyName ?? 'Company'}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <ApplicationStatusBadge status={a.status} />
                      {WITHDRAWABLE.includes(a.status) && <WithdrawButton application={a} />}
                    </div>
                  </div>
                  {a.statusMessage && a.status !== 'WITHDRAWN' && (
                    <div className="flex gap-2 rounded-md bg-muted p-3 text-sm">
                      <MessageSquare className="mt-0.5 size-4 shrink-0" />
                      <p className="whitespace-pre-line"><span className="font-medium">From the employer: </span>{a.statusMessage}</p>
                    </div>
                  )}
                  <p className="text-xs text-muted-foreground">
                    Applied {formatDate(a.appliedAt)}
                    {a.statusChangedAt && a.status !== 'PENDING' && ` · Updated ${timeAgo(a.statusChangedAt)}`}
                    {a.withdrawnReason && ` · Reason: ${a.withdrawnReason}`}
                  </p>
                </CardContent>
              </Card>
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => set('page', String(p))} />
        </>
      )}
    </div>
  )
}
