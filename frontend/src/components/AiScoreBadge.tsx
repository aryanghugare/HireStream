import { Sparkles } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { AI_STATUS_LABELS, type AiShortlistStatus } from '@/types/application'

const COLORS: Record<AiShortlistStatus, string> = {
  AUTO_SHORTLISTED: 'bg-green-100 text-green-800',
  REVIEW_RECOMMENDED: 'bg-emerald-50 text-emerald-700',
  PENDING_REVIEW: 'bg-amber-100 text-amber-800',
  LOW_MATCH: 'bg-red-100 text-red-700',
  NOT_SCREENED: 'bg-zinc-100 text-zinc-500',
}

/** AI match score and its label, e.g. "92 · Strong match". */
export function AiScoreBadge({ score, status }: { score: number | null; status: AiShortlistStatus }) {
  return (
    <Badge className={cn('gap-1 border-transparent', COLORS[status])} title="AI match score (0–100)">
      <Sparkles className="size-3" />
      {score != null && status !== 'NOT_SCREENED' ? `${score} · ` : ''}{AI_STATUS_LABELS[status]}
    </Badge>
  )
}
