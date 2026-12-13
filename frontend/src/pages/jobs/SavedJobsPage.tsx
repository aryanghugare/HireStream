import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Bookmark } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { Pagination } from '@/components/Pagination'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { SaveJobButton } from '@/features/saved/SaveJobButton'
import { useSavedJobsQuery } from '@/features/saved/savedJobsApi'
import { errorMessage } from '@/lib/errors'
import { timeAgo } from '@/lib/format'
import { JobMeta } from './JobMeta'

export function SavedJobsPage() {
  const [page, setPage] = useState(0)
  const { data, isLoading, error } = useSavedJobsQuery({ page })

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Saved jobs</h1>
        <p className="text-muted-foreground">Jobs you bookmarked, with their current status.</p>
      </div>

      {isLoading ? (
        <Skeleton className="h-32 w-full" />
      ) : error ? (
        <p role="alert" className="text-destructive">{errorMessage(error)}</p>
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={Bookmark} title="No saved jobs yet" text="Use the bookmark on any job to keep it here."
                    action={<Button asChild><Link to="/jobs">Browse jobs</Link></Button>} />
      ) : (
        <>
          <div className="space-y-3">
            {data.content.map((s) => (
              <Card key={s.id}>
                <CardContent className="flex gap-4">
                  <div className="min-w-0 flex-1 space-y-2">
                    <div className="flex flex-wrap items-center gap-2">
                      {s.available ? (
                        <Link to={`/jobs/${s.jobId}`} className="text-lg font-semibold hover:underline">{s.jobTitle}</Link>
                      ) : (
                        <span className="text-lg font-semibold">{s.jobTitle}</span>
                      )}
                      {s.available === false && <Badge variant="destructive">No longer open</Badge>}
                      {s.available === null && <Badge variant="outline">Status unknown right now</Badge>}
                    </div>
                    <p className="text-sm text-muted-foreground">{s.companyName ?? 'Company'}</p>
                    {s.job && <JobMeta job={s.job} />}
                    <p className="text-xs text-muted-foreground">Saved {timeAgo(s.savedAt)}</p>
                  </div>
                  <SaveJobButton jobId={s.jobId} />
                </CardContent>
              </Card>
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  )
}
