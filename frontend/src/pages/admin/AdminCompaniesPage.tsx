import { useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Building2, ExternalLink, Search } from 'lucide-react'
import { CompanyStatusBadge } from '@/components/CompanyStatusBadge'
import { ConfirmButton } from '@/components/ConfirmButton'
import { EmptyState } from '@/components/EmptyState'
import { Pagination } from '@/components/Pagination'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { useAdminCompaniesQuery, useCompanyActionMutation } from '@/features/admin/adminApi'
import { errorMessage } from '@/lib/errors'
import { timeAgo } from '@/lib/format'
import { COMPANY_STATUS_LABELS, enumLabel, type Company, type CompanyStatus } from '@/types/company'
import { FilterSelect, Table } from './adminShared'
import { runAction } from '@/lib/actions'

function Actions({ company }: { company: Company }) {
  const [act, { isLoading }] = useCompanyActionMutation()
  const go = (action: 'verify' | 'reject' | 'suspend' | 'reactivate', done: string) =>
    runAction(() => act({ id: company.id, action }).unwrap(), done)

  switch (company.status) {
    case 'PENDING_VERIFICATION':
      return (
        <div className="flex justify-end gap-1">
          <Button size="sm" disabled={isLoading} onClick={() => go('verify', `${company.name} verified`)}>Verify</Button>
          <ConfirmButton title={`Reject ${company.name}?`} action="Reject" onConfirm={() => go('reject', `${company.name} rejected`)}
                         text="The employer cannot post jobs. You can reactivate it later.">
            <Button size="sm" variant="outline" disabled={isLoading}>Reject</Button>
          </ConfirmButton>
        </div>
      )
    case 'ACTIVE':
      return (
        <ConfirmButton title={`Suspend ${company.name}?`} action="Suspend" onConfirm={() => go('suspend', `${company.name} suspended`)}
                       text="All its jobs disappear from search at once and it cannot post new ones.">
          <Button size="sm" variant="outline" disabled={isLoading}>Suspend</Button>
        </ConfirmButton>
      )
    default:
      return <Button size="sm" variant="outline" disabled={isLoading} onClick={() => go('reactivate', `${company.name} reactivated`)}>Reactivate</Button>
  }
}

export function AdminCompaniesPage() {
  const [url, setUrl] = useSearchParams({ status: 'PENDING_VERIFICATION' })
  const status = (url.get('status') as CompanyStatus) || undefined
  const keyword = url.get('keyword') ?? ''
  const page = Math.max(0, Number(url.get('page')) || 0)
  const [search, setSearch] = useState(keyword)
  const { data, isLoading, error } = useAdminCompaniesQuery({ status, keyword: keyword || undefined, page })

  const set = (updates: Record<string, string>) => {
    const next = new URLSearchParams(url)
    for (const [k, v] of Object.entries(updates)) next.set(k, v)   // an empty status means "All"
    if (!('page' in updates)) next.delete('page')
    setUrl(next)
  }
  const submit = (e: FormEvent) => {
    e.preventDefault()
    set({ keyword: search.trim() })
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-3">
        <FilterSelect label="Status" value={status ?? ''} options={Object.entries(COMPANY_STATUS_LABELS)}
                      onChange={(v) => set({ status: v })} />
        <form onSubmit={submit} className="flex gap-2">
          <Input className="w-56" placeholder="Company name" aria-label="Search companies" value={search}
                 onChange={(e) => setSearch(e.target.value)} />
          <Button type="submit" variant="outline"><Search /> Search</Button>
        </form>
      </div>

      {isLoading ? <Skeleton className="h-40 w-full" />
        : error ? <p role="alert" className="text-destructive">{errorMessage(error)}</p>
        : !data?.content.length ? (
          <EmptyState icon={Building2} title={status === 'PENDING_VERIFICATION' ? 'No companies waiting for verification' : 'No companies match'} />
        ) : (
          <>
            <Table head={['Company', 'Industry', 'Details', 'Status', 'Registered', '']}>
              {data.content.map((c) => (
                <tr key={c.id}>
                  <td className="px-3 py-2">
                    <p className="font-medium">{c.name}</p>
                    {c.website && (
                      <a href={c.website} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 text-xs underline">
                        {c.website.replace(/^https?:\/\//, '')} <ExternalLink className="size-3" />
                      </a>
                    )}
                  </td>
                  <td className="px-3 py-2">{enumLabel(c.industryType)}</td>
                  <td className="px-3 py-2 text-xs text-muted-foreground">
                    {[c.registrationNumber && `Reg. ${c.registrationNumber}`, c.email, c.foundedYear && `Founded ${c.foundedYear}`]
                      .filter(Boolean).join(' · ') || '—'}
                  </td>
                  <td className="px-3 py-2"><CompanyStatusBadge status={c.status} /></td>
                  <td className="px-3 py-2 text-muted-foreground">{timeAgo(c.createdAt)}</td>
                  <td className="px-3 py-2"><Actions company={c} /></td>
                </tr>
              ))}
            </Table>
            <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => set({ page: String(p) })} />
          </>
        )}
    </div>
  )
}
