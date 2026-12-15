import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Eye, FileText, Loader2, Pencil, Sparkles } from 'lucide-react'
import { toast } from 'sonner'
import { EmptyState } from '@/components/EmptyState'
import { FormField } from '@/components/form/FormField'
import { NativeSelect } from '@/components/form/NativeSelect'
import { ResumeView } from '@/components/resume/ResumeView'
import { SectionEditor } from '@/components/resume/SectionEditor'
import { EDUCATION, EXPERIENCE, LANGUAGES, PROJECTS, SKILLS } from '@/components/resume/sections'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { useDraftResumeSummaryMutation } from '@/features/ai/aiApi'
import {
  useResumeQuery,
  useUpdatePersonalInfoMutation,
  useUpdateResumeMutation,
} from '@/features/resumes/resumesApi'
import { errorBody, errorMessage } from '@/lib/errors'
import {
  TEMPLATE_LABELS,
  VISIBILITY_LABELS,
  type PersonalInfo,
  type Resume,
  type ResumeTemplate,
  type ResumeVisibility,
} from '@/types/resume'

const MAX_SUMMARY = 3000

function BasicsForm({ resume }: { resume: Resume }) {
  const [save, { isLoading, error }] = useUpdateResumeMutation()
  const [draft, { isLoading: drafting }] = useDraftResumeSummaryMutation()
  const [values, setValues] = useState({
    title: resume.title,
    summary: resume.summary ?? '',
    template: resume.template ?? 'PROFESSIONAL',
    visibility: resume.visibility,
  })
  const fieldErrors = errorBody(error)?.fieldErrors ?? {}

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    try {
      await save({
        id: resume.id,
        title: values.title.trim(),
        summary: values.summary.trim() || undefined,
        template: values.template as ResumeTemplate,
        visibility: values.visibility,
      }).unwrap()
      toast.success('Résumé saved')
    } catch {
      // shown in the form
    }
  }

  const draftSummary = async () => {
    try {
      const text = await draft({ resumeId: resume.id }).unwrap()
      setValues((v) => ({ ...v, summary: text.slice(0, MAX_SUMMARY) }))
      toast.success('Draft ready: edit it, then save')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0], 'The AI could not write a summary right now'))
    }
  }

  return (
    <Card>
      <CardHeader><CardTitle>Basics</CardTitle></CardHeader>
      <CardContent>
        <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
          <FormField id="title" label="Title *" error={fieldErrors.title} hint="Only you see this">
            <Input id="title" required maxLength={100} value={values.title}
                   onChange={(e) => setValues({ ...values, title: e.target.value })} />
          </FormField>
          <FormField id="visibility" label="Who can see it" error={fieldErrors.visibility}>
            <NativeSelect id="visibility" value={values.visibility}
                          onChange={(e) => setValues({ ...values, visibility: e.target.value as ResumeVisibility })}>
              {Object.entries(VISIBILITY_LABELS).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
            </NativeSelect>
          </FormField>
          <FormField id="template" label="Template" error={fieldErrors.template}>
            <NativeSelect id="template" value={values.template}
                          onChange={(e) => setValues({ ...values, template: e.target.value as ResumeTemplate })}>
              {Object.entries(TEMPLATE_LABELS).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
            </NativeSelect>
          </FormField>
          <div className="space-y-2 sm:col-span-2">
            <FormField id="summary" label="Summary" error={fieldErrors.summary}>
              <Textarea id="summary" rows={5} maxLength={MAX_SUMMARY} value={values.summary}
                        onChange={(e) => setValues({ ...values, summary: e.target.value })}
                        placeholder="Two or three lines about your experience and what you want next." />
            </FormField>
            <div className="flex items-center justify-between">
              <Button type="button" variant="outline" size="sm" onClick={draftSummary} disabled={drafting}>
                {drafting ? <Loader2 className="animate-spin" /> : <Sparkles />} Write with AI
              </Button>
              <span className="text-xs text-muted-foreground">{values.summary.length} / {MAX_SUMMARY}</span>
            </div>
          </div>
          {error && !Object.keys(fieldErrors).length && (
            <p role="alert" className="text-sm text-destructive sm:col-span-2">{errorMessage(error)}</p>
          )}
          <div className="flex justify-end sm:col-span-2">
            <Button type="submit" disabled={isLoading || !values.title.trim()}>
              {isLoading && <Loader2 className="animate-spin" />} Save basics
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}

const PERSONAL_FIELDS: { name: keyof PersonalInfo; label: string; type?: string; max: number }[] = [
  { name: 'firstName', label: 'First name', max: 60 },
  { name: 'lastName', label: 'Last name', max: 60 },
  { name: 'headline', label: 'Headline', max: 150 },
  { name: 'email', label: 'Email', type: 'email', max: 254 },
  { name: 'phone', label: 'Phone', type: 'tel', max: 20 },
  { name: 'city', label: 'City', max: 100 },
  { name: 'country', label: 'Country', max: 100 },
  { name: 'linkedinUrl', label: 'LinkedIn URL', type: 'url', max: 300 },
  { name: 'githubUrl', label: 'GitHub URL', type: 'url', max: 300 },
  { name: 'portfolioUrl', label: 'Portfolio URL', type: 'url', max: 300 },
]

function PersonalInfoForm({ resume }: { resume: Resume }) {
  const [save, { isLoading, error }] = useUpdatePersonalInfoMutation()
  const [values, setValues] = useState<Record<string, string>>(() =>
    Object.fromEntries(PERSONAL_FIELDS.map((f) => [f.name, resume.personalInfo?.[f.name] ?? ''])))
  const fieldErrors = errorBody(error)?.fieldErrors ?? {}

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const info = Object.fromEntries(Object.entries(values).map(([k, v]) => [k, v.trim() || null]))
    try {
      await save({ id: resume.id, info }).unwrap()
      toast.success('Contact details saved')
    } catch {
      // shown in the form
    }
  }

  return (
    <Card>
      <CardHeader><CardTitle>Contact details</CardTitle></CardHeader>
      <CardContent>
        <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
          {PERSONAL_FIELDS.map((f) => (
            <FormField key={f.name} id={`pi-${f.name}`} label={f.label} error={fieldErrors[f.name]}>
              <Input id={`pi-${f.name}`} type={f.type ?? 'text'} maxLength={f.max} value={values[f.name]}
                     aria-invalid={!!fieldErrors[f.name]}
                     onChange={(e) => setValues({ ...values, [f.name]: e.target.value })} />
            </FormField>
          ))}
          {error && !Object.keys(fieldErrors).length && (
            <p role="alert" className="text-sm text-destructive sm:col-span-2">{errorMessage(error)}</p>
          )}
          <div className="flex justify-end sm:col-span-2">
            <Button type="submit" disabled={isLoading}>{isLoading && <Loader2 className="animate-spin" />} Save contact details</Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}

export function ResumeEditorPage() {
  const id = Number(useParams().id)
  const { data: resume, isLoading, error } = useResumeQuery(id, { skip: !Number.isInteger(id) })
  const [preview, setPreview] = useState(false)

  if (isLoading) return <Skeleton className="h-96 w-full" />
  if (!resume) {
    return <EmptyState icon={FileText} title="Résumé not found" text={errorMessage(error)}
                       action={<Button asChild variant="outline"><Link to="/resumes">My résumés</Link></Button>} />
  }

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="space-y-1">
          <Button variant="ghost" asChild className="-ml-3"><Link to="/resumes"><ArrowLeft /> My résumés</Link></Button>
          <h1 className="flex flex-wrap items-center gap-2 text-3xl font-bold">
            {resume.title} {resume.isDefault && <Badge>Default</Badge>}
          </h1>
        </div>
        <Button variant="outline" onClick={() => setPreview(!preview)}>
          {preview ? <><Pencil /> Edit</> : <><Eye /> Preview</>}
        </Button>
      </div>

      {preview ? (
        <Card><CardContent><ResumeView resume={resume} /></CardContent></Card>
      ) : (
        <>
          {/* keyed by id: the forms keep what the user typed while the résumé refetches after each save */}
          <BasicsForm key={`b-${resume.id}`} resume={resume} />
          <PersonalInfoForm key={`p-${resume.id}`} resume={resume} />
          <SectionEditor resumeId={resume.id} items={resume.workExperiences} config={EXPERIENCE} />
          <SectionEditor resumeId={resume.id} items={resume.educations} config={EDUCATION} />
          <SectionEditor resumeId={resume.id} items={resume.projects} config={PROJECTS} />
          <SectionEditor resumeId={resume.id} items={resume.skills} config={SKILLS} />
          <SectionEditor resumeId={resume.id} items={resume.languages} config={LANGUAGES} />
        </>
      )}
    </div>
  )
}
