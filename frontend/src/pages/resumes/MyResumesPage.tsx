import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { FileText, Loader2, Plus, Star, Trash2 } from 'lucide-react'
import { toast } from 'sonner'
import { EmptyState } from '@/components/EmptyState'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import {
  useCreateResumeMutation,
  useDeleteResumeMutation,
  useMakeDefaultResumeMutation,
  useMyResumesQuery,
} from '@/features/resumes/resumesApi'
import { errorMessage } from '@/lib/errors'
import { timeAgo } from '@/lib/format'
import { TEMPLATE_LABELS, VISIBILITY_LABELS, type ResumeSummary } from '@/types/resume'

function DeleteResume({ resume }: { resume: ResumeSummary }) {
  const [remove, { isLoading }] = useDeleteResumeMutation()
  const confirm = async () => {
    try {
      await remove(resume.id).unwrap()
      toast.success('Résumé deleted')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }
  return (
    <AlertDialog>
      <AlertDialogTrigger asChild>
        <Button variant="ghost" size="icon" aria-label={`Delete ${resume.title}`}><Trash2 /></Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>Delete “{resume.title}”?</AlertDialogTitle>
          <AlertDialogDescription>
            Applications you already sent keep the copy employers received.
            {resume.isDefault && ' Another résumé becomes your default.'}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel>Keep it</AlertDialogCancel>
          <AlertDialogAction onClick={confirm} disabled={isLoading}>Delete</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}

export function MyResumesPage() {
  const navigate = useNavigate()
  const { data: resumes, isLoading, error } = useMyResumesQuery()
  const [create, { isLoading: creating }] = useCreateResumeMutation()
  const [makeDefault] = useMakeDefaultResumeMutation()
  const [title, setTitle] = useState('')

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!title.trim()) return
    try {
      const resume = await create({ title: title.trim() }).unwrap()
      navigate(`/resumes/${resume.id}`)
    } catch (err) {
      toast.error(errorMessage(err as Parameters<typeof errorMessage>[0]))
    }
  }

  const setDefault = async (id: number) => {
    try {
      await makeDefault(id).unwrap()
      toast.success('Default résumé changed')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">My résumés</h1>
        <p className="text-muted-foreground">Keep a few versions; the default one is chosen first when you apply.</p>
      </div>

      <form onSubmit={submit} className="flex max-w-xl gap-2">
        <Input placeholder="New résumé title, e.g. Backend developer" maxLength={100} value={title}
               onChange={(e) => setTitle(e.target.value)} aria-label="New résumé title" />
        <Button type="submit" disabled={creating || !title.trim()}>
          {creating ? <Loader2 className="animate-spin" /> : <Plus />} Create
        </Button>
      </form>

      {isLoading ? (
        <Skeleton className="h-32 w-full" />
      ) : error ? (
        <p role="alert" className="text-destructive">{errorMessage(error)}</p>
      ) : !resumes?.length ? (
        <EmptyState icon={FileText} title="No résumés yet" text="Create one above to start." />
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {resumes.map((r) => (
            <Card key={r.id}>
              <CardContent className="flex items-start justify-between gap-3">
                <div className="min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Link to={`/resumes/${r.id}`} className="text-lg font-semibold hover:underline">{r.title}</Link>
                    {r.isDefault && <Badge>Default</Badge>}
                  </div>
                  {r.headline && <p className="text-sm text-muted-foreground">{r.headline}</p>}
                  <p className="text-xs text-muted-foreground">
                    {VISIBILITY_LABELS[r.visibility].split(':')[0]}
                    {r.template && ` · ${TEMPLATE_LABELS[r.template]}`} · Updated {timeAgo(r.updatedAt)}
                  </p>
                </div>
                <div className="flex shrink-0 items-center gap-1">
                  {!r.isDefault && (
                    <Button variant="ghost" size="sm" onClick={() => setDefault(r.id)}><Star /> Make default</Button>
                  )}
                  <Button variant="outline" size="sm" asChild><Link to={`/resumes/${r.id}`}>Edit</Link></Button>
                  <DeleteResume resume={r} />
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
