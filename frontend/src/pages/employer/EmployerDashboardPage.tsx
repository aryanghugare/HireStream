import { Link, useSearchParams } from 'react-router-dom'
import { Briefcase, Building2, Inbox, Pencil, Plus, Send, Trash2, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { CompanyStatusBadge } from '@/components/CompanyStatusBadge'
import { ConfirmButton } from '@/components/ConfirmButton'
import { EmptyState } from '@/components/EmptyState'
import { JobStatusBadge } from '@/components/JobStatusBadge'
import { Pagination } from '@/components/Pagination'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useMyCompanyQuery } from '@/features/company/companyApi'
import {
  useCloseJobMutation,
  useDeleteJobMutation,
  useMyJobsQuery,
  usePublishJobMutation,
} from '@/features/employer/employerJobsApi'
import { errorMessage, errorStatus } from '@/lib/errors'
import { deadlinePassed, formatDate, timeAgo } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { Company } from '@/types/company'
import type { Job, JobStatus } from '@/types/job'

const COMPANY_NOTES: Record<Company['status'], string> = {
  PENDING_VERIFICATION: 'An admin checks every new company. You can post jobs once it is verified.',
  ACTIVE: 'Verified: your open jobs are visible to job seekers.',
  SUSPENDED: 'Suspended by an admin: your jobs are hidden and you cannot post new ones.',
  REJECTED: 'Rejected by an admin. Fix your company details and contact support.',
}

function CompanyCard() {
  const { data: company, isLoading, error } = useMyCompanyQuery()
  if (isLoading) return <Skeleton className="h-28 w-full" />
  if (!company) {
    if (errorStatus(error) !== 404) return <p role="alert" className="text-destructive">{errorMessage(error)}</p>
    return (
      <EmptyState icon={Building2} title="Create your company profile first"
                  text="Job seekers see it on every job you post. An admin verifies it before you can publish jobs."
                  action={<Button asChild><Link to="/employer/company">Create company profile</Link></Button>} />
    )
  }
  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-4">
        <div className="space-y-1">
          <CardTitle className="flex flex-wrap items-center gap-2">
            <Building2 className="size-5" /> {company.name} <CompanyStatusBadge status={company.status} />
          </CardTitle>
          <CardDescription>{company.tagline || COMPANY_NOTES[company.status]}</CardDescription>
          {company.tagline && <p className="text-sm text-muted-foreground">{COMPANY_NOTES[company.status]}</p>}
        </div>
        <Button variant="outline" size="sm" asChild><Link to="/employer/company"><Pencil /> Edit</Link></Button>
      </CardHeader>
    </Card>
  )
}

function JobActions({ job }: { job: Job }) {
  const [publish, { isLoading: publishing }] = usePublishJobMutation()
  const [close] = useCloseJobMutation()
  const [remove] = useDeleteJobMutation()
  const run = async (action: () => Promise<unknown>, done: string) => {
    try {
      await action()
      toast.success(done)
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }

  return (
    <div className="flex flex-wrap justify-end gap-1">
      {job.status !== 'DRAFT' && (
        <Button variant="ghost" size="sm" asChild>
          <Link to={`/employer/applications?jobId=${job.id}&sort=AI_SCORE`}><Inbox /> Applicants</Link>
        </Button>
      )}
      {job.status !== 'CLOSED' && (
        <Button variant="ghost" size="sm" asChild><Link to={`/employer/jobs/${job.id}/edit`}><Pencil /> Edit</Link></Button>
      )}
      {job.status === 'DRAFT' && (
        <Button size="sm" disabled={publishing} onClick={() => run(() => publish(job.id).unwrap(), 'Job published')}>
          <Send /> Publish
        </Button>
      )}
      {job.status === 'OPEN' && (
        <ConfirmButton title={`Close “${job.title}”?`} action="Close job"
                       text="It stops taking applications and leaves the search. Applications you received stay."
                       onConfirm={() => run(() => close(job.id).unwrap(), 'Job closed')}>
          <Button variant="outline" size="sm"><XCircle /> Close</Button>
        </ConfirmButton>
      )}
      {job.status === 'DRAFT' && (
        <ConfirmButton title={`Delete the draft “${job.title}”?`} action="Delete" text="This cannot be undone."
                       onConfirm={() => run(() => remove(job.id).unwrap(), 'Draft deleted')}>
          <Button variant="ghost" size="icon" aria-label={`Delete ${job.title}`}><Trash2 /></Button>
        </ConfirmButton>
      )}
    </div>
  )
}

const TABS: { value: JobStatus | ''; label: string }[] = [
  { value: '', label: 'All' },
  { value: 'DRAFT', label: 'Drafts' },
  { value: 'OPEN', label: 'Open' },
  { value: 'CLOSED', label: 'Closed' },
]

export function EmployerDashboardPage() {
  const [url, setUrl] = useSearchParams()
  const status = (url.get('status') as JobStatus) || undefined
  const page = Math.max(0, Number(url.get('page')) || 0)
  const { data: company } = useMyCompanyQuery()
  const { data: jobs, isLoading, error } = useMyJobsQuery({ status, page, size: 10 })
  const canPost = company?.status === 'ACTIVE'

  const go = (next: Record<string, string>) => setUrl(new URLSearchParams(Object.entries(next).filter(([, v]) => v)))

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold">Employer dashboard</h1>
          <p className="text-muted-foreground">Your company and the jobs you post.</p>
        </div>
        <Button asChild={canPost} disabled={!canPost} title={canPost ? undefined : 'Your company must be verified first'}>
          {canPost ? <Link to="/employer/jobs/new"><Plus /> Post a job</Link> : <span><Plus /> Post a job</span>}
        </Button>
      </div>

      <CompanyCard />

      <section className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-xl font-semibold">Job posts</h2>
          <nav className="flex gap-1 rounded-lg bg-muted p-1" aria-label="Filter jobs">
            {TABS.map((tab) => (
              <button key={tab.label} onClick={() => go({ status: tab.value })}
                      className={cn('rounded-md px-3 py-1 text-sm', (status ?? '') === tab.value && 'bg-background shadow-sm')}>
                {tab.label}
              </button>
            ))}
          </nav>
        </div>

        {isLoading ? (
          <Skeleton className="h-40 w-full" />
        ) : error ? (
          <p role="alert" className="text-destructive">{errorMessage(error)}</p>
        ) : !jobs?.content.length ? (
          <EmptyState icon={Briefcase} title={status ? 'No jobs with this status' : 'No job posts yet'}
                      text={canPost ? 'Post a job: it starts as a draft until you publish it.' : undefined} />
        ) : (
          <>
            <div className="space-y-2">
              {jobs.content.map((job) => (
                <Card key={job.id}>
                  <CardContent className="flex flex-wrap items-center justify-between gap-3">
                    <div className="min-w-0 space-y-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <Link to={`/jobs/${job.id}`} className="font-semibold hover:underline">{job.title}</Link>
                        <JobStatusBadge status={job.status} />
                        {job.status === 'OPEN' && deadlinePassed(job.applicationDeadline) && (
                          <span className="text-xs text-destructive">deadline passed</span>
                        )}
                      </div>
                      <p className="text-xs text-muted-foreground">
                        {job.status === 'DRAFT' ? `Created ${timeAgo(job.createdAt)}` : `Published ${timeAgo(job.publishedAt)}`}
                        {job.applicationDeadline && ` · Apply by ${formatDate(job.applicationDeadline)}`}
                        {job.openings != null && ` · ${job.openings} ${job.openings === 1 ? 'opening' : 'openings'}`}
                      </p>
                    </div>
                    <JobActions job={job} />
                  </CardContent>
                </Card>
              ))}
            </div>
            <Pagination page={jobs.page} totalPages={jobs.totalPages}
                        onChange={(p) => go({ status: status ?? '', page: String(p) })} />
          </>
        )}
      </section>
    </div>
  )
}
