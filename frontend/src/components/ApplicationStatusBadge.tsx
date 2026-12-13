import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { STATUS_LABELS, type ApplicationStatus } from '@/types/application'

const COLORS: Record<ApplicationStatus, string> = {
  PENDING: 'bg-slate-100 text-slate-700',
  REVIEWING: 'bg-blue-100 text-blue-700',
  SHORTLISTED: 'bg-violet-100 text-violet-700',
  INTERVIEW_SCHEDULED: 'bg-amber-100 text-amber-800',
  REJECTED: 'bg-red-100 text-red-700',
  HIRED: 'bg-green-100 text-green-700',
  WITHDRAWN: 'bg-zinc-100 text-zinc-500',
}

export function ApplicationStatusBadge({ status }: { status: ApplicationStatus }) {
  return <Badge className={cn('border-transparent', COLORS[status])}>{STATUS_LABELS[status]}</Badge>
}
