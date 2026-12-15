import { useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Loader2, Sparkles } from 'lucide-react'
import { toast } from 'sonner'
import { EmptyState } from '@/components/EmptyState'
import { FormField } from '@/components/form/FormField'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { useDraftJobDescriptionMutation } from '@/features/ai/aiApi'
import { useCreateJobMutation, useUpdateJobMutation, type JobRequest } from '@/features/employer/employerJobsApi'
import { useJobCategoriesQuery, useJobQuery, useJobSkillsQuery, useJobTagsQuery } from '@/features/jobs/jobsApi'
import { errorBody, errorMessage } from '@/lib/errors'
import { cn } from '@/lib/utils'
import {
  EXPERIENCE_LABELS,
  JOB_TYPE_LABELS,
  WORK_MODE_LABELS,
  type ExperienceLevel,
  type Job,
  type JobType,
  type WorkMode,
} from '@/types/job'

const MAX_SKILLS = 30
const MAX_TAGS = 10

function todayIso(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** Toggle chips: a compact multi-select for skills and tags. */
function ChipPicker({ label, options, selected, max, onChange }: {
  label: string
  options: { id: number; name: string }[]
  selected: number[]
  max: number
  onChange: (ids: number[]) => void
}) {
  const [filter, setFilter] = useState('')
  const shown = options.filter((o) => o.name.toLowerCase().includes(filter.toLowerCase()))
  const toggle = (id: number) =>
    onChange(selected.includes(id) ? selected.filter((s) => s !== id) : selected.length < max ? [...selected, id] : selected)

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between gap-2">
        <span className="text-sm font-medium">{label} <span className="text-muted-foreground">({selected.length}/{max})</span></span>
        <Input className="h-8 max-w-48" placeholder="Filter" value={filter} onChange={(e) => setFilter(e.target.value)}
               aria-label={`Filter ${label.toLowerCase()}`} />
      </div>
      <div className="flex max-h-40 flex-wrap gap-1.5 overflow-y-auto">
        {shown.map((o) => {
          const on = selected.includes(o.id)
          return (
            <button key={o.id} type="button" aria-pressed={on} onClick={() => toggle(o.id)}
                    className={cn('rounded-full border px-3 py-1 text-sm transition-colors',
                      on ? 'border-primary bg-primary text-primary-foreground' : 'hover:bg-muted')}>
              {o.name}
            </button>
          )
        })}
        {shown.length === 0 && <span className="text-sm text-muted-foreground">Nothing matches.</span>}
      </div>
    </div>
  )
}

function initialValues(job?: Job): Record<string, string> {
  const s = (v: unknown) => (v == null ? '' : String(v))
  return {
    title: s(job?.title), description: s(job?.description), requirements: s(job?.requirements),
    responsibilities: s(job?.responsibilities), benefits: s(job?.benefits),
    categoryId: s(job?.category?.id), city: s(job?.city), state: s(job?.state), country: s(job?.country ?? 'India'),
    workMode: s(job?.workMode), jobType: s(job?.jobType), experienceLevel: s(job?.experienceLevel),
    minSalary: s(job?.minSalary), maxSalary: s(job?.maxSalary), currency: s(job?.currency ?? 'INR'),
    openings: s(job?.openings ?? 1), applicationDeadline: s(job?.applicationDeadline),
  }
}

function JobForm({ job }: { job?: Job }) {
  const navigate = useNavigate()
  const { data: categories = [] } = useJobCategoriesQuery()
  const { data: skills = [] } = useJobSkillsQuery()
  const { data: tags = [] } = useJobTagsQuery()
  const [create, createState] = useCreateJobMutation()
  const [update, updateState] = useUpdateJobMutation()
  const [draft, { isLoading: drafting }] = useDraftJobDescriptionMutation()
  const { isLoading, error } = job ? updateState : createState
  const fieldErrors = errorBody(error)?.fieldErrors ?? {}

  const [values, setValues] = useState(() => initialValues(job))
  const [skillIds, setSkillIds] = useState<number[]>(job?.skills.map((s) => s.id) ?? [])
  const [tagIds, setTagIds] = useState<number[]>(job?.tags.map((t) => t.id) ?? [])
  const set = (name: string, value: string) => setValues((v) => ({ ...v, [name]: value }))
  const activeSkills = useMemo(() => skills.filter((s) => s.active || skillIds.includes(s.id)), [skills, skillIds])
  const salaryWrong = values.minSalary !== '' && values.maxSalary !== '' && Number(values.minSalary) > Number(values.maxSalary)

  const text = (name: string) => values[name].trim() || null
  const num = (name: string) => (values[name] === '' ? null : Number(values[name]))

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (salaryWrong) return
    const body: JobRequest = {
      title: values.title.trim(),
      description: values.description.trim(),
      requirements: text('requirements'),
      responsibilities: text('responsibilities'),
      benefits: text('benefits'),
      categoryId: Number(values.categoryId),
      skillIds,
      tagIds,
      city: text('city'),
      state: text('state'),
      country: text('country'),
      workMode: values.workMode as WorkMode,
      jobType: values.jobType as JobType,
      experienceLevel: values.experienceLevel as ExperienceLevel,
      minSalary: num('minSalary'),
      maxSalary: num('maxSalary'),
      currency: values.currency.trim().toUpperCase() || 'INR',
      openings: num('openings'),
      applicationDeadline: values.applicationDeadline || null,
    }
    try {
      const saved = await (job ? update({ id: job.id, body }) : create(body)).unwrap()
      toast.success(job ? 'Job updated' : 'Draft saved: publish it from the dashboard when ready')
      navigate(job ? '/employer' : `/employer?status=DRAFT#job-${saved.id}`)
    } catch {
      // shown in the form
    }
  }

  const draftDescription = async () => {
    try {
      const content = await draft({
        title: values.title.trim(),
        skills: skills.filter((s) => skillIds.includes(s.id)).map((s) => s.name).slice(0, 20),
        experienceLevel: values.experienceLevel || undefined,
        jobType: values.jobType || undefined,
        workMode: values.workMode || undefined,
        category: categories.find((c) => String(c.id) === values.categoryId)?.name,
      }).unwrap()
      set('description', content.slice(0, 20000))
      toast.success('Draft ready: read it and adjust it')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0], 'The AI could not write a description right now'))
    }
  }

  const select = (name: string, label: string, options: [string, string][]) => (
    <FormField id={name} label={`${label} *`} error={fieldErrors[name]}>
      <NativeSelect id={name} required value={values[name]} onChange={(e) => set(name, e.target.value)}>
        <option value="">Choose…</option>
        {options.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
      </NativeSelect>
    </FormField>
  )
  const input = (name: string, label: string, props: React.ComponentProps<typeof Input> = {}) => (
    <FormField id={name} label={label} error={fieldErrors[name]}>
      <Input id={name} value={values[name]} aria-invalid={!!fieldErrors[name]}
             onChange={(e) => set(name, e.target.value)} {...props} />
    </FormField>
  )
  const area = (name: string, label: string, max: number, rows = 5) => (
    <FormField id={name} label={label} error={fieldErrors[name]}>
      <Textarea id={name} rows={rows} maxLength={max} value={values[name]} onChange={(e) => set(name, e.target.value)} />
    </FormField>
  )

  return (
    <form onSubmit={submit} className="space-y-6">
      <Card>
        <CardHeader><CardTitle>The role</CardTitle></CardHeader>
        <CardContent className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">{input('title', 'Job title *', { required: true, maxLength: 150, placeholder: 'e.g. Senior Java Developer' })}</div>
          {select('categoryId', 'Category', categories.filter((c) => c.active || String(c.id) === values.categoryId).map((c) => [String(c.id), c.name]))}
          {select('experienceLevel', 'Experience', Object.entries(EXPERIENCE_LABELS))}
          {select('jobType', 'Job type', Object.entries(JOB_TYPE_LABELS))}
          {select('workMode', 'Work mode', Object.entries(WORK_MODE_LABELS))}
          <div className="sm:col-span-2">
            <ChipPicker label="Skills" options={activeSkills} selected={skillIds} max={MAX_SKILLS} onChange={setSkillIds} />
            {fieldErrors.skillIds && <p className="text-sm text-destructive">{fieldErrors.skillIds}</p>}
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Description</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          <div className="space-y-2">
            {area('description', 'About the role *', 20000, 10)}
            <Button type="button" variant="outline" size="sm" onClick={draftDescription}
                    disabled={drafting || !values.title.trim()}
                    title={values.title.trim() ? undefined : 'Enter the job title first'}>
              {drafting ? <Loader2 className="animate-spin" /> : <Sparkles />} Write with AI
            </Button>
          </div>
          {area('responsibilities', 'Responsibilities', 10000)}
          {area('requirements', 'Requirements', 10000)}
          {area('benefits', 'Benefits', 10000, 3)}
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Place, pay and deadline</CardTitle></CardHeader>
        <CardContent className="grid gap-4 sm:grid-cols-3">
          {input('city', 'City', { maxLength: 100 })}
          {input('state', 'State', { maxLength: 100 })}
          {input('country', 'Country', { maxLength: 100 })}
          {input('minSalary', 'Minimum yearly salary', { type: 'number', min: 0, step: 10000 })}
          {input('maxSalary', 'Maximum yearly salary', { type: 'number', min: 0, step: 10000 })}
          {input('currency', 'Currency', { maxLength: 3, pattern: '[A-Za-z]{3}', title: '3 letters, e.g. INR' })}
          {salaryWrong && <p className="text-sm text-destructive sm:col-span-3">The minimum salary is above the maximum.</p>}
          {input('openings', 'Openings', { type: 'number', min: 1, max: 1000 })}
          {input('applicationDeadline', 'Apply by', { type: 'date', min: todayIso() })}
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Tags <span className="text-sm font-normal text-muted-foreground">(optional)</span></CardTitle></CardHeader>
        <CardContent>
          <ChipPicker label="Tags" options={tags} selected={tagIds} max={MAX_TAGS} onChange={setTagIds} />
        </CardContent>
      </Card>

      {error && !Object.keys(fieldErrors).length && <p role="alert" className="text-sm text-destructive">{errorMessage(error)}</p>}
      {Object.keys(fieldErrors).length > 0 && (
        <p role="alert" className="text-sm text-destructive">Some fields need fixing: {Object.keys(fieldErrors).join(', ')}</p>
      )}
      <div className="flex justify-end gap-2">
        <Button type="button" variant="ghost" asChild><Link to="/employer">Cancel</Link></Button>
        <Button type="submit" disabled={isLoading || salaryWrong}>
          {isLoading && <Loader2 className="animate-spin" />} {job ? 'Save changes' : 'Save as draft'}
        </Button>
      </div>
    </form>
  )
}

export function JobFormPage() {
  const params = useParams()
  const id = params.id ? Number(params.id) : undefined
  const { data: job, isLoading, error } = useJobQuery(id ?? 0, { skip: id === undefined })

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div>
        <Button variant="ghost" asChild className="-ml-3"><Link to="/employer"><ArrowLeft /> Dashboard</Link></Button>
        <h1 className="flex items-center gap-2 text-3xl font-bold">
          {id ? 'Edit job' : 'Post a job'} {job && <Badge variant="outline">{job.status}</Badge>}
        </h1>
      </div>
      {id === undefined ? (
        <JobForm />
      ) : isLoading ? (
        <Skeleton className="h-96 w-full" />
      ) : !job ? (
        <EmptyState icon={ArrowLeft} title="Job not found" text={errorMessage(error)} />
      ) : job.status === 'CLOSED' ? (
        <EmptyState icon={ArrowLeft} title="Closed jobs cannot be edited" />
      ) : (
        <JobForm key={job.id} job={job} />
      )}
    </div>
  )
}
