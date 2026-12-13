import { useState } from 'react'
import { Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { useCreateResumeMutation } from '@/features/resumes/resumesApi'
import { errorMessage } from '@/lib/errors'

/**
 * For a candidate with no résumé yet: create a short one here so they can apply right away.
 * Not a <form>: it sits inside the application form, and forms cannot be nested.
 */
export function QuickResumeForm({ onCreated }: { onCreated: (id: number) => void }) {
  const [create, { isLoading, error }] = useCreateResumeMutation()
  const [title, setTitle] = useState('My résumé')
  const [summary, setSummary] = useState('')

  const submit = async () => {
    if (!title.trim()) return
    try {
      const resume = await create({ title: title.trim(), summary: summary.trim() || undefined }).unwrap()
      toast.success('Résumé created')
      onCreated(resume.id)
    } catch {
      // shown below
    }
  }

  return (
    <div className="space-y-3 rounded-lg border border-dashed p-4">
      <p className="text-sm text-muted-foreground">
        You have no résumé yet. Create a short one now; you can add experience, education and skills later.
      </p>
      <FormField id="resumeTitle" label="Title">
        <Input id="resumeTitle" maxLength={100} value={title} onChange={(e) => setTitle(e.target.value)} />
      </FormField>
      <FormField id="resumeSummary" label="Summary" hint="A few lines about you and what you are looking for">
        <Textarea id="resumeSummary" rows={4} maxLength={3000} value={summary} onChange={(e) => setSummary(e.target.value)} />
      </FormField>
      {error && <p role="alert" className="text-sm text-destructive">{errorMessage(error)}</p>}
      <Button type="button" variant="secondary" onClick={submit} disabled={isLoading || !title.trim()}>
        {isLoading && <Loader2 className="animate-spin" />} Create résumé
      </Button>
    </div>
  )
}
