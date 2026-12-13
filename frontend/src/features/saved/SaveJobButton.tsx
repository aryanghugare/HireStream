import { Bookmark, BookmarkCheck } from 'lucide-react'
import { toast } from 'sonner'
import { useAppSelector } from '@/app/hooks'
import { Button } from '@/components/ui/button'
import { errorMessage } from '@/lib/errors'
import { useSaveJobMutation, useSavedJobIdsQuery, useUnsaveJobMutation } from './savedJobsApi'

/** Bookmark toggle for job seekers; renders nothing for other roles. */
export function SaveJobButton({ jobId, withLabel = false }: { jobId: number; withLabel?: boolean }) {
  const isSeeker = useAppSelector((s) => s.auth.user?.role === 'ROLE_JOB_SEEKER')
  const { data: savedIds } = useSavedJobIdsQuery(undefined, { skip: !isSeeker })
  const [save, { isLoading: saving }] = useSaveJobMutation()
  const [unsave, { isLoading: removing }] = useUnsaveJobMutation()
  if (!isSeeker) return null

  const saved = savedIds?.includes(jobId) ?? false
  const toggle = async () => {
    try {
      if (saved) {
        await unsave(jobId).unwrap()
        toast.success('Removed from saved jobs')
      } else {
        await save(jobId).unwrap()
        toast.success('Job saved')
      }
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }

  const Icon = saved ? BookmarkCheck : Bookmark
  const label = saved ? 'Saved' : 'Save'
  return (
    <Button
      variant={withLabel ? 'outline' : 'ghost'}
      size={withLabel ? 'default' : 'icon'}
      onClick={toggle}
      disabled={saving || removing}
      aria-pressed={saved}
      aria-label={saved ? 'Remove from saved jobs' : 'Save job'}
    >
      <Icon className={saved ? 'fill-current' : undefined} />
      {withLabel && label}
    </Button>
  )
}
