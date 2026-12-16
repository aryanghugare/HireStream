import { useSearchParams } from 'react-router-dom'
import { SearchX } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Pagination } from '@/components/Pagination'
import { Skeleton } from '@/components/ui/skeleton'
import { useAppSelector } from '@/app/hooks'
import { useSearchJobsQuery } from '@/features/jobs/jobsApi'
import { RecommendedJobs } from '@/features/matching/MatchLists'
import { errorMessage } from '@/lib/errors'
import type { ExperienceLevel, JobSearchParams, JobType, WorkMode } from '@/types/job'
import { JobCard } from './JobCard'
import { JobFilters } from './JobFilters'

const PAGE_SIZE = 10

function toNumber(value: string | null): number | undefined {
  const n = value ? Number(value) : NaN
  return Number.isFinite(n) && n >= 0 ? n : undefined
}

/** Turns the URL into the search request. Unknown values are simply ignored by the backend's enums. */
function paramsFromUrl(url: URLSearchParams): JobSearchParams {
  const skill = toNumber(url.get('skillIds'))
  return {
    keyword: url.get('keyword') ?? undefined,
    city: url.get('city') ?? undefined,
    categoryId: toNumber(url.get('categoryId')),
    skillIds: skill !== undefined ? [skill] : undefined,
    workMode: (url.get('workMode') as WorkMode) || undefined,
    jobType: (url.get('jobType') as JobType) || undefined,
    experienceLevel: (url.get('experienceLevel') as ExperienceLevel) || undefined,
    minSalary: toNumber(url.get('minSalary')),
    sort: url.get('sort') === 'SALARY' ? 'SALARY' : 'NEWEST',
    page: toNumber(url.get('page')) ?? 0,
    size: PAGE_SIZE,
  }
}

export function JobsPage() {
  const [url, setUrl] = useSearchParams()
  const params = paramsFromUrl(url)
  const { data, isFetching, isLoading, error } = useSearchJobsQuery(params)
  const isSeeker = useAppSelector((s) => s.auth.user?.role === 'ROLE_JOB_SEEKER')

  /** Any filter change starts again from the first page. */
  const update = (updates: Record<string, string | undefined>) => {
    const next = updates.clear ? new URLSearchParams() : new URLSearchParams(url)
    if (!updates.clear) {
      for (const [key, value] of Object.entries(updates)) {
        if (value) next.set(key, value)
        else next.delete(key)
      }
      if (!('page' in updates)) next.delete('page')
    }
    setUrl(next)
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Find jobs</h1>
        <p className="text-muted-foreground">Open positions from verified companies.</p>
      </div>

      <div className="grid gap-6 lg:grid-cols-[280px_1fr]">
        <aside className="space-y-4">
          {isSeeker && <RecommendedJobs />}
          <JobFilters key={['keyword', 'city', 'minSalary'].map((k) => url.get(k) ?? '').join('|')}
                      params={url} onChange={update} />
        </aside>

        <section className="space-y-4" aria-busy={isFetching}>
          <div className="flex items-center justify-between gap-4">
            <p className="text-sm text-muted-foreground">
              {data ? `${data.totalElements} ${data.totalElements === 1 ? 'job' : 'jobs'} found` : ' '}
            </p>
            <label className="flex items-center gap-2 text-sm">
              Sort by
              <NativeSelect className="w-36" value={params.sort} onChange={(e) => update({ sort: e.target.value })}>
                <option value="NEWEST">Newest</option>
                <option value="SALARY">Highest salary</option>
              </NativeSelect>
            </label>
          </div>

          {isLoading ? (
            Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-36 w-full" />)
          ) : error ? (
            <p role="alert" className="text-destructive">{errorMessage(error)}</p>
          ) : data && data.content.length > 0 ? (
            <>
              <div className={isFetching ? 'space-y-3 opacity-60' : 'space-y-3'}>
                {data.content.map((job) => <JobCard key={job.id} job={job} />)}
              </div>
              <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => update({ page: String(p) })} />
            </>
          ) : (
            <EmptyState icon={SearchX} title="No jobs match these filters" text="Try fewer filters or another keyword." />
          )}
        </section>
      </div>
    </div>
  )
}
