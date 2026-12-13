import { useState, type FormEvent } from 'react'
import { Search, X } from 'lucide-react'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { useJobCategoriesQuery, useJobSkillsQuery } from '@/features/jobs/jobsApi'
import { EXPERIENCE_LABELS, JOB_TYPE_LABELS, WORK_MODE_LABELS } from '@/types/job'

/**
 * The filters live in the URL (?keyword=java&workMode=REMOTE...), so a search can be shared or bookmarked.
 * The parent gives this component a key made of the text filters, so it starts fresh when they change
 * from outside (back button, "Clear filters").
 */
export function JobFilters({ params, onChange }: {
  params: URLSearchParams
  onChange: (updates: Record<string, string | undefined>) => void
}) {
  const { data: categories = [] } = useJobCategoriesQuery()
  const { data: skills = [] } = useJobSkillsQuery()

  // Text fields are applied on "Search", not on every key press.
  const [text, setText] = useState(() => ({
    keyword: params.get('keyword') ?? '',
    city: params.get('city') ?? '',
    minSalary: params.get('minSalary') ?? '',
  }))

  const submit = (e: FormEvent) => {
    e.preventDefault()
    onChange({ keyword: text.keyword.trim(), city: text.city.trim(), minSalary: text.minSalary.trim() })
  }

  const select = (name: string, label: string, options: [string, string][]) => (
    <div className="space-y-1.5">
      <Label htmlFor={name}>{label}</Label>
      <NativeSelect id={name} value={params.get(name) ?? ''} onChange={(e) => onChange({ [name]: e.target.value })}>
        <option value="">Any</option>
        {options.map(([value, text]) => <option key={value} value={value}>{text}</option>)}
      </NativeSelect>
    </div>
  )

  const hasFilters = [...params.keys()].some((k) => k !== 'page' && k !== 'sort')

  return (
    <form onSubmit={submit} className="space-y-4 rounded-lg border bg-background p-4" aria-label="Job filters">
      <div className="space-y-1.5">
        <Label htmlFor="keyword">Keyword</Label>
        <Input id="keyword" placeholder="Title or description" value={text.keyword}
               onChange={(e) => setText({ ...text, keyword: e.target.value })} />
      </div>
      <div className="space-y-1.5">
        <Label htmlFor="city">City</Label>
        <Input id="city" placeholder="e.g. Pune" value={text.city}
               onChange={(e) => setText({ ...text, city: e.target.value })} />
      </div>
      <div className="space-y-1.5">
        <Label htmlFor="minSalary">Minimum yearly salary (₹)</Label>
        <Input id="minSalary" type="number" min={0} step={50000} placeholder="e.g. 800000" value={text.minSalary}
               onChange={(e) => setText({ ...text, minSalary: e.target.value })} />
      </div>
      <Button type="submit" className="w-full"><Search /> Search</Button>

      {select('categoryId', 'Category', categories.filter((c) => c.active).map((c) => [String(c.id), c.name]))}
      {select('skillIds', 'Skill', skills.filter((s) => s.active).map((s) => [String(s.id), s.name]))}
      {select('workMode', 'Work mode', Object.entries(WORK_MODE_LABELS))}
      {select('jobType', 'Job type', Object.entries(JOB_TYPE_LABELS))}
      {select('experienceLevel', 'Experience', Object.entries(EXPERIENCE_LABELS))}

      {hasFilters && (
        <Button type="button" variant="ghost" className="w-full" onClick={() => onChange({ clear: '1' })}>
          <X /> Clear filters
        </Button>
      )}
    </form>
  )
}
