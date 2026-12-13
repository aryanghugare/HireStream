import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, CheckCircle2, FileText, Loader2, Sparkles } from 'lucide-react'
import { toast } from 'sonner'
import { EmptyState } from '@/components/EmptyState'
import { FormField } from '@/components/form/FormField'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { useDraftCoverLetterMutation } from '@/features/ai/aiApi'
import { useApplyMutation, useMyApplicationFor } from '@/features/applications/applicationsApi'
import { useJobQuery } from '@/features/jobs/jobsApi'
import { useMyResumesQuery } from '@/features/resumes/resumesApi'
import { errorBody, errorMessage } from '@/lib/errors'
import { deadlinePassed, formatDate, timeAgo } from '@/lib/format'
import { cn } from '@/lib/utils'
import { JobMeta } from '@/pages/jobs/JobMeta'
import { QuickResumeForm } from './QuickResumeForm'

const MAX_COVER_LETTER = 5000

function todayIso(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function ApplyPage() {
  const jobId = Number(useParams().id)
  const navigate = useNavigate()
  const { data: job, isLoading: jobLoading, error: jobError } = useJobQuery(jobId, { skip: !Number.isInteger(jobId) })
  const { data: resumes, isLoading: resumesLoading } = useMyResumesQuery()
  const { application: existing, isLoading: appsLoading } = useMyApplicationFor(jobId, !Number.isInteger(jobId))
  const [apply, { isLoading: applying, error: applyError }] = useApplyMutation()
  const [draft, { isLoading: drafting }] = useDraftCoverLetterMutation()

  const [chosenResume, setChosenResume] = useState<number | null>(null)
  const [coverLetter, setCoverLetter] = useState('')
  const [expectedSalary, setExpectedSalary] = useState('')
  const [availableFrom, setAvailableFrom] = useState('')

  // The default résumé is chosen until the candidate picks another one.
  const resumeId = chosenResume ?? resumes?.find((r) => r.isDefault)?.id ?? resumes?.[0]?.id ?? null

  if (jobLoading || resumesLoading || appsLoading) return <Skeleton className="h-96 w-full" />
  if (!job) {
    return <EmptyState icon={FileText} title="This job is not available" text={errorMessage(jobError)}
                       action={<Button asChild variant="outline"><Link to="/jobs">Back to jobs</Link></Button>} />
  }
  if (existing) {
    return (
      <EmptyState icon={CheckCircle2} title="You have already applied to this job"
                  text={`Applied ${timeAgo(existing.appliedAt)}. Track it under My applications.`}
                  action={<Button asChild><Link to="/applications">My applications</Link></Button>} />
    )
  }
  if (job.status !== 'OPEN' || deadlinePassed(job.applicationDeadline)) {
    return <EmptyState icon={FileText} title="This job is no longer accepting applications"
                       action={<Button asChild variant="outline"><Link to="/jobs">Back to jobs</Link></Button>} />
  }

  const draftWithAi = async () => {
    if (!resumeId) return
    try {
      setCoverLetter((await draft({ jobId, resumeId }).unwrap()).slice(0, MAX_COVER_LETTER))
      toast.success('Draft ready: read it and make it your own')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0], 'The AI could not write a draft right now'))
    }
  }

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!resumeId) return
    try {
      await apply({
        jobId,
        resumeId,
        coverLetter: coverLetter.trim() || undefined,
        expectedSalary: expectedSalary ? Number(expectedSalary) : undefined,
        availableFrom: availableFrom || undefined,
      }).unwrap()
      toast.success(`Applied to ${job.title}`)
      navigate('/applications', { replace: true })
    } catch {
      // shown next to the button
    }
  }

  const fieldErrors = errorBody(applyError)?.fieldErrors ?? {}

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <Button variant="ghost" asChild className="-ml-3">
        <Link to={`/jobs/${jobId}`}><ArrowLeft /> Back to the job</Link>
      </Button>

      <Card>
        <CardHeader>
          <CardDescription>Applying to</CardDescription>
          <CardTitle className="text-2xl">{job.title}</CardTitle>
          <p className="text-muted-foreground">{job.companyName ?? 'Company'}</p>
          <JobMeta job={job} />
          {job.applicationDeadline && (
            <p className="text-sm text-muted-foreground">Apply by {formatDate(job.applicationDeadline)}</p>
          )}
        </CardHeader>
      </Card>

      <form onSubmit={submit} className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>1. Résumé</CardTitle>
            <CardDescription>The employer sees this résumé as it is now; later edits do not change this application.</CardDescription>
          </CardHeader>
          <CardContent>
            {resumes && resumes.length > 0 ? (
              <div role="radiogroup" aria-label="Résumé" className="grid gap-3 sm:grid-cols-2">
                {resumes.map((r) => (
                  <button key={r.id} type="button" role="radio" aria-checked={resumeId === r.id}
                          onClick={() => setChosenResume(r.id)}
                          className={cn('rounded-lg border p-3 text-left transition-colors hover:bg-muted',
                            resumeId === r.id && 'border-primary bg-muted ring-1 ring-primary')}>
                    <div className="flex items-center gap-2 font-medium">
                      <FileText className="size-4" /> {r.title}
                      {r.isDefault && <Badge variant="secondary">Default</Badge>}
                    </div>
                    {r.headline && <p className="mt-1 text-sm text-muted-foreground">{r.headline}</p>}
                    <p className="mt-1 text-xs text-muted-foreground">Updated {timeAgo(r.updatedAt)}</p>
                  </button>
                ))}
              </div>
            ) : (
              <QuickResumeForm onCreated={setChosenResume} />
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>2. Cover letter <span className="text-sm font-normal text-muted-foreground">(optional)</span></CardTitle>
            <CardDescription>Why you are a good fit. The AI can write a first draft from this job and your résumé.</CardDescription>
          </CardHeader>
          <CardContent className="space-y-2">
            <Textarea id="coverLetter" rows={10} maxLength={MAX_COVER_LETTER} value={coverLetter}
                      onChange={(e) => setCoverLetter(e.target.value)} aria-invalid={!!fieldErrors.coverLetter}
                      placeholder="Dear hiring team, ..." />
            <div className="flex items-center justify-between gap-2">
              <Button type="button" variant="outline" size="sm" onClick={draftWithAi} disabled={!resumeId || drafting}>
                {drafting ? <Loader2 className="animate-spin" /> : <Sparkles />}
                {coverLetter ? 'Write a new draft with AI' : 'Draft with AI'}
              </Button>
              <span className="text-xs text-muted-foreground">{coverLetter.length} / {MAX_COVER_LETTER}</span>
            </div>
            {fieldErrors.coverLetter && <p className="text-sm text-destructive">{fieldErrors.coverLetter}</p>}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>3. Details <span className="text-sm font-normal text-muted-foreground">(optional)</span></CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            <FormField id="expectedSalary" label={`Expected yearly salary (${job.currency})`} error={fieldErrors.expectedSalary}>
              <Input id="expectedSalary" type="number" min={0} step={10000} value={expectedSalary}
                     onChange={(e) => setExpectedSalary(e.target.value)} />
            </FormField>
            <FormField id="availableFrom" label="Available from" error={fieldErrors.availableFrom}>
              <Input id="availableFrom" type="date" min={todayIso()} value={availableFrom}
                     onChange={(e) => setAvailableFrom(e.target.value)} />
            </FormField>
          </CardContent>
        </Card>

        {applyError && !Object.keys(fieldErrors).length && (
          <p role="alert" className="text-sm text-destructive">{errorMessage(applyError)}</p>
        )}
        <div className="flex justify-end gap-3">
          <Button type="button" variant="ghost" asChild><Link to={`/jobs/${jobId}`}>Cancel</Link></Button>
          <Button type="submit" disabled={!resumeId || applying}>
            {applying && <Loader2 className="animate-spin" />} Submit application
          </Button>
        </div>
      </form>
    </div>
  )
}
