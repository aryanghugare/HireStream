import { Link, useSearchParams } from 'react-router-dom'
import { Briefcase } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { JobStatusBadge } from '@/components/JobStatusBadge'
import { Pagination } from '@/components/Pagination'
import { Skeleton } from '@/components/ui/skeleton'
import { useAdminJobsQuery } from '@/features/admin/adminApi'
import { errorMessage } from '@/lib/errors'
import { timeAgo } from '@/lib/format'
import type { JobStatus } from '@/types/job'
import { FilterSelect, Table } from './adminShared'

/** Every job on the platform, drafts included (read-only: employers manage their own jobs). */
export function AdminJobsPage() {
  const [url, setUrl] = useSearchParams()
  const status = (url.get('status') as JobStatus) || undefined
  const page = Math.max(0, Number(url.get('page')) || 0)
  const { data, isLoading, error } = useAdminJobsQuery({ status, page })

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-3">
        <FilterSelect label="Status" value={status ?? ''} options={[['DRAFT', 'Draft'], ['OPEN', 'Open'], ['CLOSED', 'Closed']]}
                      onChange={(v) => setUrl(v ? { status: v } : {})} />
        {data && <p className="pb-2 text-sm text-muted-foreground">{data.totalElements} jobs</p>}
      </div>
      {isLoading ? <Skeleton className="h-40 w-full" />
        : error ? <p role="alert" className="text-destructive">{errorMessage(error)}</p>
        : !data?.content.length ? <EmptyState icon={Briefcase} title="No jobs match" />
        : (
          <>
            <Table head={['Job', 'Company', 'Status', 'Category', 'Created']}>
              {data.content.map((j) => (
                <tr key={j.id}>
                  <td className="px-3 py-2">
                    {j.status === 'OPEN'
                      ? <Link to={`/jobs/${j.id}`} className="font-medium hover:underline">{j.title}</Link>
                      : <span className="font-medium">{j.title}</span>}
                  </td>
                  <td className="px-3 py-2">{j.companyName ?? `#${j.companyId}`}</td>
                  <td className="px-3 py-2"><JobStatusBadge status={j.status} /></td>
                  <td className="px-3 py-2">{j.category?.name ?? '—'}</td>
                  <td className="px-3 py-2 text-muted-foreground">{timeAgo(j.createdAt)}</td>
                </tr>
              ))}
            </Table>
            <Pagination page={data.page} totalPages={data.totalPages}
                        onChange={(p) => setUrl({ ...(status ? { status } : {}), page: String(p) })} />
          </>
        )}
    </div>
  )
}
