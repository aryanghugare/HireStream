import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowLeft, Loader2, Plus, X } from 'lucide-react'
import { toast } from 'sonner'
import { FormField } from '@/components/form/FormField'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { useCreateCompanyMutation, useMyCompanyQuery, useUpdateCompanyMutation } from '@/features/company/companyApi'
import { errorBody, errorMessage, errorStatus } from '@/lib/errors'
import {
  COMPANY_SIZE_LABELS,
  COMPANY_TYPES,
  INDUSTRIES,
  SOCIAL_PLATFORMS,
  enumLabel,
  type Company,
  type CompanyRequest,
  type CompanySize,
  type CompanyType,
  type IndustryType,
  type SocialLink,
} from '@/types/company'

const TEXT_FIELDS: { name: keyof CompanyRequest; label: string; type?: string; max?: number; hint?: string }[] = [
  { name: 'tagline', label: 'Tagline', max: 200, hint: 'One line, shown under the name' },
  { name: 'website', label: 'Website', type: 'url', max: 500 },
  { name: 'email', label: 'Contact email', type: 'email', max: 254 },
  { name: 'phone', label: 'Phone', type: 'tel', max: 20 },
  { name: 'foundedYear', label: 'Founded in', type: 'number' },
  { name: 'registrationNumber', label: 'Registration number', max: 50, hint: 'Helps the admin verify you, e.g. CIN' },
  { name: 'logoUrl', label: 'Logo URL', type: 'url', max: 500 },
]

function CompanyForm({ company }: { company?: Company }) {
  const navigate = useNavigate()
  const [create, createState] = useCreateCompanyMutation()
  const [update, updateState] = useUpdateCompanyMutation()
  const { isLoading, error } = company ? updateState : createState
  const fieldErrors = errorBody(error)?.fieldErrors ?? {}

  const [values, setValues] = useState<Record<string, string>>(() => ({
    name: company?.name ?? '',
    description: company?.description ?? '',
    companySize: company?.companySize ?? '',
    companyType: company?.companyType ?? '',
    industryType: company?.industryType ?? '',
    ...Object.fromEntries(TEXT_FIELDS.map((f) => [f.name, company?.[f.name] == null ? '' : String(company[f.name])])),
  }))
  const [links, setLinks] = useState<SocialLink[]>(company?.socialLinks ?? [])
  const set = (name: string, value: string) => setValues((v) => ({ ...v, [name]: value }))
  const text = (name: string) => values[name].trim() || null

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const body: CompanyRequest = {
      name: values.name.trim(),
      tagline: text('tagline'),
      description: text('description'),
      website: text('website'),
      email: text('email'),
      phone: text('phone'),
      foundedYear: values.foundedYear ? Number(values.foundedYear) : null,
      registrationNumber: text('registrationNumber'),
      logoUrl: text('logoUrl'),
      coverImageUrl: company?.coverImageUrl ?? null,
      companySize: values.companySize as CompanySize,
      companyType: values.companyType as CompanyType,
      industryType: values.industryType as IndustryType,
      socialLinks: links.filter((l) => l.url.trim()).map((l) => ({ ...l, url: l.url.trim() })),
    }
    try {
      await (company ? update(body) : create(body)).unwrap()
      toast.success(company ? 'Company updated' : 'Company created: an admin will verify it')
      navigate('/employer')
    } catch {
      // shown in the form
    }
  }

  const select = (name: string, label: string, options: [string, string][]) => (
    <FormField id={name} label={`${label} *`} error={fieldErrors[name]}>
      <NativeSelect id={name} required value={values[name]} onChange={(e) => set(name, e.target.value)}>
        <option value="">Choose…</option>
        {options.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
      </NativeSelect>
    </FormField>
  )

  return (
    <form onSubmit={submit} className="space-y-6">
      <Card>
        <CardHeader><CardTitle>About the company</CardTitle></CardHeader>
        <CardContent className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <FormField id="name" label="Company name *" error={fieldErrors.name}>
              <Input id="name" required maxLength={150} value={values.name} onChange={(e) => set('name', e.target.value)} />
            </FormField>
          </div>
          {select('industryType', 'Industry', INDUSTRIES.map((i) => [i, enumLabel(i)]))}
          {select('companyType', 'Type', COMPANY_TYPES.map((t) => [t, enumLabel(t)]))}
          {select('companySize', 'Size', Object.entries(COMPANY_SIZE_LABELS))}
          {TEXT_FIELDS.map((f) => (
            <FormField key={f.name} id={f.name} label={f.label} hint={f.hint} error={fieldErrors[f.name]}>
              <Input id={f.name} type={f.type ?? 'text'} maxLength={f.max} value={values[f.name]}
                     min={f.type === 'number' ? 1800 : undefined} max={f.type === 'number' ? 2100 : undefined}
                     aria-invalid={!!fieldErrors[f.name]} onChange={(e) => set(f.name, e.target.value)} />
            </FormField>
          ))}
          <div className="sm:col-span-2">
            <FormField id="description" label="Description" error={fieldErrors.description}>
              <Textarea id="description" rows={6} maxLength={5000} value={values.description}
                        onChange={(e) => set('description', e.target.value)} />
            </FormField>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle>Social links</CardTitle>
          {links.length < 10 && (
            <Button type="button" variant="outline" size="sm"
                    onClick={() => setLinks([...links, { platform: 'LINKEDIN', url: '' }])}><Plus /> Add link</Button>
          )}
        </CardHeader>
        <CardContent className="space-y-2">
          {links.length === 0 && <p className="text-sm text-muted-foreground">No links yet.</p>}
          {links.map((link, i) => (
            <div key={i} className="flex gap-2">
              <NativeSelect className="w-40" aria-label="Platform" value={link.platform}
                            onChange={(e) => setLinks(links.map((l, j) => j === i ? { ...l, platform: e.target.value as SocialLink['platform'] } : l))}>
                {SOCIAL_PLATFORMS.map((p) => <option key={p} value={p}>{enumLabel(p)}</option>)}
              </NativeSelect>
              <Input type="url" aria-label="Link" placeholder="https://" maxLength={500} value={link.url}
                     onChange={(e) => setLinks(links.map((l, j) => j === i ? { ...l, url: e.target.value } : l))} />
              <Button type="button" variant="ghost" size="icon" aria-label="Remove link"
                      onClick={() => setLinks(links.filter((_, j) => j !== i))}><X /></Button>
            </div>
          ))}
          {Object.entries(fieldErrors).filter(([k]) => k.startsWith('socialLinks')).map(([k, v]) => (
            <p key={k} className="text-sm text-destructive">{v}</p>
          ))}
        </CardContent>
      </Card>

      {error && !Object.keys(fieldErrors).length && <p role="alert" className="text-sm text-destructive">{errorMessage(error)}</p>}
      <div className="flex justify-end gap-2">
        <Button type="button" variant="ghost" asChild><Link to="/employer">Cancel</Link></Button>
        <Button type="submit" disabled={isLoading}>
          {isLoading && <Loader2 className="animate-spin" />} {company ? 'Save changes' : 'Create company'}
        </Button>
      </div>
    </form>
  )
}

export function CompanyFormPage() {
  const { data: company, isLoading, error } = useMyCompanyQuery()
  const missing = errorStatus(error) === 404

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <Button variant="ghost" asChild className="-ml-3"><Link to="/employer"><ArrowLeft /> Dashboard</Link></Button>
        <h1 className="text-3xl font-bold">{company ? 'Edit company profile' : 'Create your company profile'}</h1>
      </div>
      {isLoading ? (
        <Skeleton className="h-96 w-full" />
      ) : company || missing ? (
        <CompanyForm key={company?.id ?? 'new'} company={company} />
      ) : (
        <p role="alert" className="text-destructive">{errorMessage(error)}</p>
      )}
    </div>
  )
}
