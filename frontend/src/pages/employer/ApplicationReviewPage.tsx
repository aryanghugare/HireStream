import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, CheckCircle2, FileText, Loader2, MessageSquare, RefreshCw, Sparkles, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { AiScoreBadge } from '@/components/AiScoreBadge'
import { ApplicationStatusBadge } from '@/components/ApplicationStatusBadge'
import { EmptyState } from '@/components/EmptyState'
import { FormField } from '@/components/form/FormField'
import { NativeSelect } from '@/components/form/NativeSelect'
import { ResumeView } from '@/components/resume/ResumeView'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import {
  useAddNoteMutation,
  useChangeStatusMutation,
  useNotesQuery,
  useReceivedOneQuery,
  useReceivedResumeQuery,
  useRescreenMutation,
  useScreeningQuery,
} from '@/features/review/reviewApi'
import { errorMessage, errorStatus } from '@/lib/errors'
import { formatDate, formatYearly, timeAgo } from '@/lib/format'
import { cn } from '@/lib/utils'
import { NEXT_STATUSES, STATUS_LABELS, type ApplicationStatus, type ReceivedApplication } from '@/types/application'
import { StarButton } from './ReceivedApplicationsPage'

function ScoreBar({ label, value }: { label: string; value: number }) {
  const color = value >= 75 ? 'bg-green-500' : value >= 50 ? 'bg-amber-500' : 'bg-red-500'
  return (
    <div className="space-y-1">
      <div className="flex justify-between text-sm"><span>{label}</span><span className="font-medium">{value}</span></div>
      <div className="h-2 rounded-full bg-muted" role="meter" aria-label={label} aria-valuenow={value} aria-valuemin={0} aria-valuemax={100}>
        <div className={cn('h-2 rounded-full', color)} style={{ width: `${Math.max(0, Math.min(100, value))}%` }} />
      </div>
    </div>
  )
}

function List({ title, items, icon: Icon, tone }: { title: string; items: string[]; icon: typeof CheckCircle2; tone: string }) {
  if (!items.length) return null
  return (
    <div className="space-y-1.5">
      <p className="text-sm font-medium">{title}</p>
      <ul className="space-y-1 text-sm">
        {items.map((item) => (
          <li key={item} className="flex gap-2"><Icon className={cn('mt-0.5 size-4 shrink-0', tone)} /> {item}</li>
        ))}
      </ul>
    </div>
  )
}

function ScreeningPanel({ application }: { application: ReceivedApplication }) {
  const { data: s, isLoading, error } = useScreeningQuery(application.id)
  const [rescreen, { isLoading: running }] = useRescreenMutation()
  const notYet = errorStatus(error) === 404

  const run = async () => {
    try {
      await rescreen(application.id).unwrap()
      toast.success('Screened again')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0], 'The AI could not screen this right now'))
    }
  }

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-3">
        <div className="space-y-1">
          <CardTitle className="flex items-center gap-2"><Sparkles className="size-5" /> AI screening</CardTitle>
          <CardDescription>
            {s ? `Screened ${timeAgo(s.screenedAt)} by ${s.model}. A guide for you, not a decision.` : 'How well the résumé fits this job.'}
          </CardDescription>
        </div>
        <Button variant="outline" size="sm" onClick={run} disabled={running}>
          {running ? <Loader2 className="animate-spin" /> : <RefreshCw />} {s ? 'Screen again' : 'Screen now'}
        </Button>
      </CardHeader>
      <CardContent>
        {isLoading ? (
          <Skeleton className="h-32 w-full" />
        ) : !s ? (
          <p className="text-sm text-muted-foreground">
            {notYet ? 'Not screened yet. Screening runs a few seconds after the candidate applies; if it failed, screen it now.'
              : errorMessage(error)}
          </p>
        ) : (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center gap-4">
              <div className="text-center">
                <p className="text-4xl font-bold">{s.score}</p>
                <p className="text-xs text-muted-foreground">out of 100</p>
              </div>
              <AiScoreBadge score={null} status={s.shortlistStatus} />
            </div>
            <div className="grid gap-3 sm:grid-cols-3">
              <ScoreBar label="Skills" value={s.skillsMatchScore} />
              <ScoreBar label="Experience" value={s.experienceMatchScore} />
              <ScoreBar label="Education" value={s.educationMatchScore} />
            </div>
            {s.summary && <p className="text-sm leading-relaxed">{s.summary}</p>}
            <div className="flex flex-wrap gap-1.5">
              {s.matchedSkills.map((k) => <Badge key={`m-${k}`} className="border-transparent bg-green-100 text-green-800">{k}</Badge>)}
              {s.missingSkills.map((k) => <Badge key={`x-${k}`} variant="outline" className="text-muted-foreground line-through">{k}</Badge>)}
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <List title="Strengths" items={s.strengths} icon={CheckCircle2} tone="text-green-600" />
              <List title="Concerns" items={s.concerns} icon={XCircle} tone="text-red-500" />
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

function StatusCard({ application }: { application: ReceivedApplication }) {
  const [change, { isLoading }] = useChangeStatusMutation()
  const next = NEXT_STATUSES[application.status]
  const [status, setStatus] = useState<ApplicationStatus | ''>('')
  const [message, setMessage] = useState('')

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!status) return
    try {
      await change({ id: application.id, status, message: message.trim() || undefined }).unwrap()
      toast.success(`Moved to ${STATUS_LABELS[status]}: the candidate gets an email`)
      setStatus('')
      setMessage('')
    } catch (err) {
      toast.error(errorMessage(err as Parameters<typeof errorMessage>[0]))
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center justify-between gap-2">Status <ApplicationStatusBadge status={application.status} /></CardTitle>
        {application.statusChangedAt && <CardDescription>Changed {timeAgo(application.statusChangedAt)}</CardDescription>}
      </CardHeader>
      <CardContent>
        {next.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            {application.status === 'WITHDRAWN' ? 'The candidate withdrew this application.' : 'This is a final status.'}
          </p>
        ) : (
          <form onSubmit={submit} className="space-y-3">
            <FormField id="nextStatus" label="Move to">
              <NativeSelect id="nextStatus" required value={status} onChange={(e) => setStatus(e.target.value as ApplicationStatus)}>
                <option value="">Choose…</option>
                {next.map((s) => <option key={s} value={s}>{STATUS_LABELS[s]}</option>)}
              </NativeSelect>
            </FormField>
            <FormField id="statusMessage" label="Message to the candidate (optional)">
              <Textarea id="statusMessage" rows={3} maxLength={1000} value={message} onChange={(e) => setMessage(e.target.value)}
                        placeholder={status === 'INTERVIEW_SCHEDULED' ? 'e.g. Tuesday 11:00 on Google Meet' : undefined} />
            </FormField>
            <Button type="submit" className="w-full" disabled={!status || isLoading}
                    variant={status === 'REJECTED' ? 'destructive' : 'default'}>
              {isLoading && <Loader2 className="animate-spin" />} Update status
            </Button>
          </form>
        )}
      </CardContent>
    </Card>
  )
}

function NotesCard({ id }: { id: number }) {
  const { data: notes = [] } = useNotesQuery(id)
  const [add, { isLoading }] = useAddNoteMutation()
  const [content, setContent] = useState('')

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!content.trim()) return
    try {
      await add({ id, content: content.trim() }).unwrap()
      setContent('')
    } catch (err) {
      toast.error(errorMessage(err as Parameters<typeof errorMessage>[0]))
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2"><MessageSquare className="size-5" /> Private notes</CardTitle>
        <CardDescription>Only your team sees these.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        {notes.map((n) => (
          <div key={n.id} className="rounded-md bg-muted p-2 text-sm">
            <p className="whitespace-pre-line">{n.content}</p>
            <p className="mt-1 text-xs text-muted-foreground">{timeAgo(n.createdAt)}</p>
          </div>
        ))}
        <form onSubmit={submit} className="space-y-2">
          <Textarea aria-label="New note" rows={2} maxLength={3000} value={content} onChange={(e) => setContent(e.target.value)}
                    placeholder="e.g. Strong Kafka answers in the phone screen" />
          <Button type="submit" size="sm" variant="secondary" disabled={isLoading || !content.trim()}>Add note</Button>
        </form>
      </CardContent>
    </Card>
  )
}

export function ApplicationReviewPage() {
  const id = Number(useParams().id)
  const valid = Number.isInteger(id)
  const { data: a, isLoading, error } = useReceivedOneQuery(id, { skip: !valid })
  const { data: resume, isLoading: resumeLoading, error: resumeError } = useReceivedResumeQuery(id, { skip: !valid })

  if (isLoading) return <Skeleton className="h-96 w-full" />
  if (!a) {
    return <EmptyState icon={FileText} title="Application not found" text={errorMessage(error)}
                       action={<Button asChild variant="outline"><Link to="/employer/applications">All applications</Link></Button>} />
  }

  return (
    <div className="space-y-6">
      <div className="space-y-1">
        <Button variant="ghost" asChild className="-ml-3">
          <Link to={`/employer/applications?jobId=${a.jobId}`}><ArrowLeft /> Applications for this job</Link>
        </Button>
        <div className="flex flex-wrap items-center gap-2">
          <h1 className="text-3xl font-bold">{a.candidateName ?? 'Candidate'}</h1>
          <StarButton application={a} />
          <AiScoreBadge score={a.aiScore} status={a.aiShortlistStatus} />
        </div>
        <p className="text-muted-foreground">
          {a.candidateEmail && <a href={`mailto:${a.candidateEmail}`} className="underline">{a.candidateEmail}</a>}
          {' · '}applied to <Link to={`/jobs/${a.jobId}`} className="underline">{a.jobTitle}</Link> {timeAgo(a.appliedAt)}
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-[1fr_340px]">
        <div className="space-y-6">
          <ScreeningPanel application={a} />
          <Card>
            <CardHeader><CardTitle>Cover letter</CardTitle></CardHeader>
            <CardContent>
              {a.coverLetter
                ? <p className="whitespace-pre-line text-sm leading-relaxed">{a.coverLetter}</p>
                : <p className="text-sm text-muted-foreground">No cover letter.</p>}
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>Résumé</CardTitle>
              <CardDescription>As it was when they applied.</CardDescription>
            </CardHeader>
            <CardContent>
              {resumeLoading ? <Skeleton className="h-40 w-full" />
                : resume ? <ResumeView resume={resume} />
                : <p className="text-sm text-muted-foreground">{errorMessage(resumeError, 'Résumé not available')}</p>}
            </CardContent>
          </Card>
        </div>

        <aside className="space-y-6">
          <StatusCard application={a} />
          <Card>
            <CardHeader><CardTitle>Details</CardTitle></CardHeader>
            <CardContent className="space-y-1 text-sm">
              <p>Expected salary: {a.expectedSalary != null ? formatYearly(a.expectedSalary) : 'not given'}</p>
              <p>Available from: {a.availableFrom ? formatDate(a.availableFrom) : 'not given'}</p>
              {a.withdrawnReason && <p>Withdrawal reason: {a.withdrawnReason}</p>}
            </CardContent>
          </Card>
          <NotesCard id={a.id} />
        </aside>
      </div>
    </div>
  )
}
