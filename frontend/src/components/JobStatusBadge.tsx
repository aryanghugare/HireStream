import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import type { JobStatus } from '@/types/job'

const STYLE: Record<JobStatus, [string, string]> = {
  DRAFT: ['Draft', 'bg-zinc-100 text-zinc-700'],
  OPEN: ['Open', 'bg-green-100 text-green-700'],
  CLOSED: ['Closed', 'bg-red-100 text-red-700'],
}

export function JobStatusBadge({ status }: { status: JobStatus }) {
  const [label, color] = STYLE[status] ?? [status, '']
  return <Badge className={cn('border-transparent', color)}>{label}</Badge>
}
