import { useState, type FormEvent } from 'react'
import { Check, Pencil, Plus, Trash2, X } from 'lucide-react'
import { ConfirmButton } from '@/components/ConfirmButton'
import { NativeSelect } from '@/components/form/NativeSelect'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import {
  useAdminCategoriesQuery,
  useAdminSkillsQuery,
  useAdminTagsQuery,
  useDeleteCategoryMutation,
  useDeleteSkillMutation,
  useDeleteTagMutation,
  useSaveCategoryMutation,
  useSaveSkillMutation,
  useSaveTagMutation,
} from '@/features/admin/adminApi'
import { SKILL_CATEGORIES, type SkillCategory } from '@/types/admin'
import { enumLabel } from '@/types/company'
import { runAction } from '@/lib/actions'

interface Item {
  id: number
  name: string
  active?: boolean
  extra?: string | null
}

/**
 * One editable list (categories, skills or tags): add, rename, turn on/off, delete.
 * Deleting something jobs still use fails on the backend; turning it off is the safe way.
 */
function MetadataList({ title, description, items, loading, extraOptions, extraLabel, onSave, onDelete }: {
  title: string
  description: string
  items: Item[] | undefined
  loading: boolean
  extraOptions?: [string, string][]
  extraLabel?: string
  onSave: (item: { id?: number; name: string; active?: boolean; extra?: string | null }) => Promise<unknown>
  onDelete: (id: number) => Promise<unknown>
}) {
  const [name, setName] = useState('')
  const [extra, setExtra] = useState('')
  const [editing, setEditing] = useState<{ id: number; name: string } | null>(null)
  const togglable = items?.some((i) => i.active !== undefined) ?? false

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim()) return
    await runAction(() => onSave({ name: name.trim(), extra: extra || null }), `${name.trim()} added`)
    setName('')
  }
  const rename = async (item: Item) => {
    if (!editing?.name.trim()) return
    await runAction(() => onSave({ id: item.id, name: editing.name.trim(), active: item.active, extra: item.extra }), 'Renamed')
    setEditing(null)
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>{title} {items && <span className="text-sm font-normal text-muted-foreground">({items.length})</span>}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        <form onSubmit={add} className="flex gap-2">
          <Input placeholder={`New ${title.toLowerCase().replace(/s$/, '')}`} aria-label={`New ${title}`} maxLength={100}
                 value={name} onChange={(e) => setName(e.target.value)} />
          {extraOptions && (
            <NativeSelect className="w-44" aria-label={extraLabel} value={extra} onChange={(e) => setExtra(e.target.value)}>
              <option value="">{extraLabel}</option>
              {extraOptions.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
            </NativeSelect>
          )}
          <Button type="submit" variant="outline" disabled={!name.trim()} aria-label={`Add to ${title}`}><Plus /></Button>
        </form>
        {loading ? <Skeleton className="h-24 w-full" /> : (
          <ul className="max-h-96 divide-y overflow-y-auto rounded-md border">
            {items?.map((item) => (
              <li key={item.id} className="flex items-center gap-2 px-3 py-1.5 text-sm">
                {editing?.id === item.id ? (
                  <>
                    <Input className="h-8" autoFocus aria-label="New name" value={editing.name}
                           onChange={(e) => setEditing({ id: item.id, name: e.target.value })}
                           onKeyDown={(e) => { if (e.key === 'Enter') rename(item); if (e.key === 'Escape') setEditing(null) }} />
                    <Button size="icon" variant="ghost" aria-label="Save name" onClick={() => rename(item)}><Check /></Button>
                    <Button size="icon" variant="ghost" aria-label="Cancel" onClick={() => setEditing(null)}><X /></Button>
                  </>
                ) : (
                  <>
                    <span className={item.active === false ? 'text-muted-foreground line-through' : ''}>{item.name}</span>
                    {item.extra && <Badge variant="outline" className="text-xs">{enumLabel(item.extra)}</Badge>}
                    <span className="flex-1" />
                    {togglable && (
                      <Button size="sm" variant="ghost" className="h-7 text-xs"
                              onClick={() => runAction(() => onSave({ id: item.id, name: item.name, active: !item.active, extra: item.extra }),
                                item.active ? `${item.name} turned off` : `${item.name} turned on`)}>
                        {item.active ? 'Turn off' : 'Turn on'}
                      </Button>
                    )}
                    <Button size="icon" variant="ghost" className="size-7" aria-label={`Rename ${item.name}`}
                            onClick={() => setEditing({ id: item.id, name: item.name })}><Pencil /></Button>
                    <ConfirmButton title={`Delete ${item.name}?`} action="Delete"
                                   text={togglable ? 'If jobs still use it, deleting fails: turn it off instead.' : 'It is removed from every job that uses it.'}
                                   onConfirm={() => runAction(() => onDelete(item.id), `${item.name} deleted`)}>
                      <Button size="icon" variant="ghost" className="size-7" aria-label={`Delete ${item.name}`}><Trash2 /></Button>
                    </ConfirmButton>
                  </>
                )}
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  )
}

export function AdminMetadataPage() {
  const categories = useAdminCategoriesQuery()
  const skills = useAdminSkillsQuery()
  const tags = useAdminTagsQuery()
  const [saveCategory] = useSaveCategoryMutation()
  const [deleteCategory] = useDeleteCategoryMutation()
  const [saveSkill] = useSaveSkillMutation()
  const [deleteSkill] = useDeleteSkillMutation()
  const [saveTag] = useSaveTagMutation()
  const [deleteTag] = useDeleteTagMutation()

  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <MetadataList title="Categories" description="Every job has one. Turned-off categories are hidden from new jobs and search."
                    loading={categories.isLoading}
                    items={categories.data?.map((c) => ({ id: c.id, name: c.name, active: c.active, extra: null }))}
                    onSave={({ id, name, active }) => {
                      const old = categories.data?.find((c) => c.id === id)
                      return saveCategory({ id, name, active, description: old?.description ?? null }).unwrap()
                    }}
                    onDelete={(id) => deleteCategory(id).unwrap()} />
      <MetadataList title="Skills" description="Employers pick these on job posts; search filters on them." loading={skills.isLoading}
                    items={skills.data?.map((s) => ({ id: s.id, name: s.name, active: s.active, extra: s.category }))}
                    extraLabel="Kind" extraOptions={SKILL_CATEGORIES.map((c) => [c, enumLabel(c)])}
                    onSave={({ id, name, active, extra }) => saveSkill({ id, name, active, category: (extra as SkillCategory) || null }).unwrap()}
                    onDelete={(id) => deleteSkill(id).unwrap()} />
      <MetadataList title="Tags" description="Optional labels on job posts, like #urgent or #fresher." loading={tags.isLoading}
                    items={tags.data?.map((t) => ({ id: t.id, name: t.name }))}
                    onSave={({ id, name }) => saveTag({ id, name }).unwrap()}
                    onDelete={(id) => deleteTag(id).unwrap()} />
    </div>
  )
}
