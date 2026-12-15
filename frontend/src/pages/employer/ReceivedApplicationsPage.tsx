import { Link, useSearchParams } from 'react-router-dom'
import { Inbox, Star } from 'lucide-react'
import { toast } from 'sonner'
import { AiScoreBadge } from '@/components/AiScoreBadge'
import { ApplicationStatusBadge } from '@/components/ApplicationStatusBadge'
import { EmptyState } from '@/components/EmptyState'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Pagination } from '@/components/Pagination'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useMyJobsQuery } from '@/features/employer/employerJobsApi'
import { useReceivedQuery, useToggleStarMutation, type ReceivedFilters } from '@/features/review/reviewApi'
import { errorMessage } from '@/lib/errors'
import { formatYearly, timeAgo } from '@/lib/format'
import { cn } from '@/lib/utils'
import {
  AI_STATUS_LABELS,
  STATUS_LABELS,
  type AiShortlistStatus,
  type ApplicationStatus,
  type ReceivedApplication,
} from '@/types/application'

export function StarButton({ application }: { application: ReceivedApplication }) {
  const [toggle, { isLoading }] = useToggleStarMutation()
  const click = async () => {
    try {
      await toggle(application.id).unwrap()
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }
  return (
    <Button variant="ghost" size="icon" onClick={click} disabled={isLoading} aria-pressed={application.starred}
            aria-label={application.starred ? 'Unstar' : 'Star'}>
      <Star className={cn(application.starred && 'fill-amber-400 text-amber-500')} />
    </Button>
  )
}

/** Filters live in the URL, e.g. ?jobId=3&sort=AI_SCORE, so the dashboard can link straight to one job. */
function filtersFromUrl(url: URLSearchParams): ReceivedFilters {
  const jobId = Number(url.get('jobId'))
  return {
    jobId: Number.isInteger(jobId) && jobId > 0 ? jobId : undefined,
    status: (url.get('status') as ApplicationStatus) || undefined,
    aiStatus: (url.get('aiStatus') as AiShortlistStatus) || undefined,
    starred: url.get('starred') === 'true' ? true : undefined,
    sort: url.get('sort') === 'AI_SCORE' ? 'AI_SCORE' : 'NEWEST',
    page: Math.max(0, Number(url.get('page')) || 0),
    size: 10,
  }
}

export function ReceivedApplicationsPage() {
  const [url, setUrl] = useSearchParams()
  const filters = filtersFromUrl(url)
  const { data, isLoading, isFetching, error } = useReceivedQuery(filters)
  const { data: jobs } = useMyJobsQuery({ size: 100 })

  const set = (key: string, value: string) => {
    const next = new URLSearchParams(url)
    if (value) next.set(key, value)
    else next.delete(key)
    if (key !== 'page') next.delete('page')
    setUrl(next)
  }

  const filter = (key: string, label: string, options: [string, string][], className = 'w-44') => (
    <label className="flex flex-col gap-1 text-sm">
      {label}
      <NativeSelect className={className} value={url.get(key) ?? ''} onChange={(e) => set(key, e.target.value)}>
        <option value="">All</option>
        {options.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
      </NativeSelect>
    </label>
  )

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Applications</h1>
        <p className="text-muted-foreground">Every application is screened by AI against the job; sort by match to see the best first.</p>
      </div>

      <div className="flex flex-wrap items-end gap-3 rounded-lg border bg-background p-3">
        {filter('jobId', 'Job', (jobs?.content ?? []).map((j) => [String(j.id), j.title]), 'w-56')}
        {filter('status', 'Status', Object.entries(STATUS_LABELS))}
        {filter('aiStatus', 'AI match', Object.entries(AI_STATUS_LABELS))}
        <label className="flex flex-col gap-1 text-sm">
          Sort by
          <NativeSelect className="w-40" value={filters.sort} onChange={(e) => set('sort', e.target.value === 'NEWEST' ? '' : e.target.value)}>
            <option value="NEWEST">Newest first</option>
            <option value="AI_SCORE">Best AI match</option>
          </NativeSelect>
        </label>
        <label className="flex items-center gap-2 pb-2 text-sm">
          <input type="checkbox" className="size-4" checked={filters.starred === true}
                 onChange={(e) => set('starred', e.target.checked ? 'true' : '')} />
          Starred only
        </label>
      </div>

      {isLoading ? (
        <Skeleton className="h-40 w-full" />
      ) : error ? (
        <p role="alert" className="text-destructive">{errorMessage(error)}</p>
      ) : !data?.content.length ? (
        <EmptyState icon={Inbox} title="No applications match" text="New applications appear here as candidates apply." />
      ) : (
        <>
          <p className="text-sm text-muted-foreground">{data.totalElements} {data.totalElements === 1 ? 'application' : 'applications'}</p>
          <div className={cn('space-y-2', isFetching && 'opacity-60')}>
            {data.content.map((a) => (
              <Card key={a.id}>
                <CardContent className="flex flex-wrap items-center gap-3">
                  <StarButton application={a} />
                  <div className="min-w-0 flex-1">
                    <Link to={`/employer/applications/${a.id}`} className="font-semibold hover:underline">
                      {a.candidateName ?? 'Candidate'}
                    </Link>
                    <p className="text-sm text-muted-foreground">
                      {a.jobTitle} · applied {timeAgo(a.appliedAt)}
                      {a.expectedSalary != null && ` · expects ${formatYearly(a.expectedSalary)}`}
                    </p>
                  </div>
                  <AiScoreBadge score={a.aiScore} status={a.aiShortlistStatus} />
                  <ApplicationStatusBadge status={a.status} />
                  <Button variant="outline" size="sm" asChild><Link to={`/employer/applications/${a.id}`}>Review</Link></Button>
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
