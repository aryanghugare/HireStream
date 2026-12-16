import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Building2, CalendarClock, Users } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useAppSelector } from '@/app/hooks'
import { ApplicationStatusBadge } from '@/components/ApplicationStatusBadge'
import { useMyApplicationFor } from '@/features/applications/applicationsApi'
import { useJobQuery } from '@/features/jobs/jobsApi'
import { SimilarJobs } from '@/features/matching/MatchLists'
import { SaveJobButton } from '@/features/saved/SaveJobButton'
import { errorMessage, errorStatus } from '@/lib/errors'
import { deadlinePassed, formatDate, timeAgo } from '@/lib/format'
import { JobMeta } from './JobMeta'

/** Text written by the employer is shown as plain text (never as HTML), keeping its line breaks. */
function Section({ title, text }: { title: string; text: string | null }) {
  if (!text?.trim()) return null
  return (
    <section className="space-y-2">
      <h2 className="text-lg font-semibold">{title}</h2>
      <p className="whitespace-pre-line text-sm leading-relaxed text-muted-foreground">{text}</p>
    </section>
  )
}

export function JobDetailPage() {
  const id = Number(useParams().id)
  const { data: job, isLoading, error } = useJobQuery(id, { skip: !Number.isInteger(id) })
  const isSeeker = useAppSelector((s) => s.auth.user?.role === 'ROLE_JOB_SEEKER')
  const { application } = useMyApplicationFor(id, !isSeeker || !Number.isInteger(id))

  if (isLoading) return <Skeleton className="h-96 w-full" />
  if (!job) {
    return (
      <EmptyState
        icon={Building2}
        title={errorStatus(error) === 404 || !Number.isInteger(id) ? 'This job is not available' : 'Could not load this job'}
        text={errorStatus(error) === 404 ? 'It may have been closed or removed.' : errorMessage(error)}
        action={<Button asChild variant="outline"><Link to="/jobs">Back to jobs</Link></Button>}
      />
    )
  }

  const open = job.status === 'OPEN' && !deadlinePassed(job.applicationDeadline)

  return (
    <div className="space-y-6">
      <Button variant="ghost" asChild className="-ml-3">
        <Link to="/jobs"><ArrowLeft /> All jobs</Link>
      </Button>

      <div className="grid gap-6 lg:grid-cols-[1fr_300px]">
        <Card>
          <CardHeader className="space-y-3">
            <div className="flex flex-wrap items-center gap-2">
              {job.category && <Badge variant="outline">{job.category.name}</Badge>}
              {!open && <Badge variant="destructive">Not accepting applications</Badge>}
            </div>
            <CardTitle className="text-2xl">{job.title}</CardTitle>
            <p className="text-muted-foreground">{job.companyName ?? 'Company'}</p>
            <JobMeta job={job} />
          </CardHeader>
          <CardContent className="space-y-6">
            <Section title="About the role" text={job.description} />
            <Section title="Responsibilities" text={job.responsibilities} />
            <Section title="Requirements" text={job.requirements} />
            <Section title="Benefits" text={job.benefits} />
            {job.skills.length > 0 && (
              <section className="space-y-2">
                <h2 className="text-lg font-semibold">Skills</h2>
                <div className="flex flex-wrap gap-1.5">
                  {job.skills.map((s) => <Badge key={s.id} variant="secondary">{s.name}</Badge>)}
                </div>
              </section>
            )}
          </CardContent>
        </Card>

        <aside className="space-y-4">
          <Card>
            <CardContent className="space-y-4">
              {isSeeker && application && (
                <div className="space-y-2 rounded-md bg-muted p-3 text-sm">
                  <div className="flex items-center justify-between">You applied <ApplicationStatusBadge status={application.status} /></div>
                  <Link to="/applications" className="font-medium underline">See my applications</Link>
                </div>
              )}
              <div className="flex gap-2">
                {isSeeker && !application && (
                  <Button className="flex-1" disabled={!open} asChild={open}>
                    {open ? <Link to={`/jobs/${job.id}/apply`}>Apply now</Link> : <span>Closed</span>}
                  </Button>
                )}
                <SaveJobButton jobId={job.id} withLabel />
              </div>
              <ul className="space-y-2 text-sm text-muted-foreground">
                <li className="flex items-center gap-2"><CalendarClock className="size-4" />
                  {job.applicationDeadline ? `Apply by ${formatDate(job.applicationDeadline)}` : 'No deadline'}</li>
                {job.openings != null && (
                  <li className="flex items-center gap-2"><Users className="size-4" />
                    {job.openings} {job.openings === 1 ? 'opening' : 'openings'}</li>
                )}
                <li>Posted {timeAgo(job.publishedAt ?? job.createdAt)}</li>
              </ul>
            </CardContent>
          </Card>
          {job.tags.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {job.tags.map((t) => <Badge key={t.id} variant="outline">#{t.name}</Badge>)}
            </div>
          )}
          {open && <SimilarJobs jobId={job.id} />}
        </aside>
      </div>
    </div>
  )
}
