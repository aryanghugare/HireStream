import { Link } from 'react-router-dom'
import { Sparkles } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { errorStatus } from '@/lib/errors'
import { useRecommendedJobsQuery, useSimilarJobsQuery, type JobMatch } from './matchingApi'

function MatchRow({ match }: { match: JobMatch }) {
  return (
    <li className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <Link to={`/jobs/${match.job.id}`} className="font-medium hover:underline">{match.job.title}</Link>
        <p className="truncate text-xs text-muted-foreground">{match.job.companyName ?? 'Company'}</p>
      </div>
      <Badge variant="secondary" title="How close this job is to your résumé, by meaning">{match.matchPercent}%</Badge>
    </li>
  )
}

/** "Recommended for you" on the jobs page: semantic matches for the seeker's default résumé. */
export function RecommendedJobs() {
  const { data, isLoading, error } = useRecommendedJobsQuery()
  if (isLoading) return <Skeleton className="h-40 w-full" />
  if (errorStatus(error) === 404) {
    return (
      <Card>
        <CardContent className="space-y-2 text-sm">
          <p className="flex items-center gap-2 font-medium"><Sparkles className="size-4" /> Recommended for you</p>
          <p className="text-muted-foreground">Create a résumé and we will suggest jobs that fit it.</p>
          <Button asChild size="sm" variant="outline"><Link to="/resumes">Create a résumé</Link></Button>
        </CardContent>
      </Card>
    )
  }
  if (error || !data || data.length === 0) return null   // AI off or no open jobs: just hide the box
  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2 text-base"><Sparkles className="size-4" /> Recommended for you</CardTitle>
        <p className="text-xs text-muted-foreground">Matched to your default résumé by meaning, not just keywords.</p>
      </CardHeader>
      <CardContent>
        <ul className="space-y-3">{data.map((m) => <MatchRow key={m.job.id} match={m} />)}</ul>
      </CardContent>
    </Card>
  )
}

/** "Similar jobs" on a job page. */
export function SimilarJobs({ jobId }: { jobId: number }) {
  const { data } = useSimilarJobsQuery(jobId)
  if (!data || data.length === 0) return null
  return (
    <Card>
      <CardHeader><CardTitle className="text-base">Similar jobs</CardTitle></CardHeader>
      <CardContent>
        <ul className="space-y-3">{data.map((m) => <MatchRow key={m.job.id} match={m} />)}</ul>
      </CardContent>
    </Card>
  )
}
