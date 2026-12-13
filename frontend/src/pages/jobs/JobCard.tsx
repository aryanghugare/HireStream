import { Link } from 'react-router-dom'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { SaveJobButton } from '@/features/saved/SaveJobButton'
import { formatDate, timeAgo } from '@/lib/format'
import type { Job } from '@/types/job'
import { JobMeta } from './JobMeta'

const MAX_SKILLS = 5

export function JobCard({ job }: { job: Job }) {
  return (
    <Card className="transition-shadow hover:shadow-md">
      <CardContent className="flex gap-4">
        <div className="min-w-0 flex-1 space-y-2">
          <div>
            <Link to={`/jobs/${job.id}`} className="text-lg font-semibold hover:underline">
              {job.title}
            </Link>
            <p className="text-sm text-muted-foreground">{job.companyName ?? 'Company'}</p>
          </div>
          <JobMeta job={job} />
          {job.skills.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {job.skills.slice(0, MAX_SKILLS).map((s) => <Badge key={s.id} variant="secondary">{s.name}</Badge>)}
              {job.skills.length > MAX_SKILLS && <Badge variant="outline">+{job.skills.length - MAX_SKILLS}</Badge>}
            </div>
          )}
          <p className="text-xs text-muted-foreground">
            Posted {timeAgo(job.publishedAt ?? job.createdAt)}
            {job.applicationDeadline && ` · Apply by ${formatDate(job.applicationDeadline)}`}
          </p>
        </div>
        <div className="shrink-0">
          <SaveJobButton jobId={job.id} />
        </div>
      </CardContent>
    </Card>
  )
}
