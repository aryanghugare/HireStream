import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { COMPANY_STATUS_LABELS, type CompanyStatus } from '@/types/company'

const COLORS: Record<CompanyStatus, string> = {
  PENDING_VERIFICATION: 'bg-amber-100 text-amber-800',
  ACTIVE: 'bg-green-100 text-green-700',
  SUSPENDED: 'bg-red-100 text-red-700',
  REJECTED: 'bg-zinc-200 text-zinc-700',
}

export function CompanyStatusBadge({ status }: { status: CompanyStatus }) {
  return <Badge className={cn('border-transparent', COLORS[status])}>{COMPANY_STATUS_LABELS[status]}</Badge>
}
