import { useState, type FormEvent } from 'react'
import { Loader2, Pencil, Plus, Trash2 } from 'lucide-react'
import { toast } from 'sonner'
import { NativeSelect } from '@/components/form/NativeSelect'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import {
  useAddSectionItemMutation,
  useDeleteSectionItemMutation,
  useUpdateSectionItemMutation,
  type SectionBody,
} from '@/features/resumes/resumesApi'
import { errorBody, errorMessage } from '@/lib/errors'
import { cn } from '@/lib/utils'
import type { SectionPath } from '@/types/resume'

type FieldType = 'text' | 'textarea' | 'date' | 'month' | 'select' | 'checkbox' | 'list' | 'number' | 'url'

export interface SectionField {
  name: string
  label: string
  type: FieldType
  required?: boolean
  options?: [string, string][]
  maxLength?: number
  /** Takes a full row in the two-column form. */
  wide?: boolean
  /** Hidden (and sent empty) while this checkbox is ticked, e.g. end date of the current job. */
  hiddenWhen?: string
  hint?: string
}

export interface SectionConfig<T extends { id: number }> {
  path: SectionPath
  title: string
  addLabel: string
  empty: string
  fields: SectionField[]
  /** How one saved item is shown in the list. */
  describe: (item: T) => { title: string; subtitle?: string; meta?: string }
}

type Values = Record<string, string | boolean>

function toValues(fields: SectionField[], item?: Record<string, unknown>): Values {
  const values: Values = {}
  for (const f of fields) {
    const v = item?.[f.name]
    if (f.type === 'checkbox') values[f.name] = v === true
    else if (f.type === 'list') values[f.name] = Array.isArray(v) ? v.join(', ') : ''
    else values[f.name] = v == null ? '' : String(v)
  }
  return values
}

/** Form values → request body. Empty text becomes null so the backend clears it. */
function toBody(fields: SectionField[], values: Values): SectionBody {
  const body: SectionBody = {}
  for (const f of fields) {
    const v = values[f.name]
    const hidden = f.hiddenWhen && values[f.hiddenWhen] === true
    if (f.type === 'checkbox') body[f.name] = v === true
    else if (hidden) body[f.name] = null
    else if (f.type === 'list') body[f.name] = String(v).split(',').map((s) => s.trim()).filter(Boolean)
    else if (f.type === 'number') body[f.name] = v === '' ? null : Number(v)
    else body[f.name] = String(v).trim() === '' ? null : String(v).trim()
  }
  return body
}

function ItemForm({ fields, initial, saving, fieldErrors, onSubmit, onCancel }: {
  fields: SectionField[]
  initial: Values
  saving: boolean
  fieldErrors: Record<string, string>
  onSubmit: (values: Values) => void
  onCancel: () => void
}) {
  const [values, setValues] = useState(initial)
  const set = (name: string, value: string | boolean) => setValues((v) => ({ ...v, [name]: value }))

  const submit = (e: FormEvent) => {
    e.preventDefault()
    onSubmit(values)
  }

  return (
    <form onSubmit={submit} className="space-y-4 rounded-lg border bg-muted/30 p-4">
      <div className="grid gap-4 sm:grid-cols-2">
        {fields.map((f) => {
          if (f.hiddenWhen && values[f.hiddenWhen] === true) return null
          const id = `field-${f.name}`
          const common = { id, 'aria-invalid': !!fieldErrors[f.name] }
          if (f.type === 'checkbox') {
            return (
              <label key={f.name} className="flex items-center gap-2 self-end pb-2 text-sm">
                <input type="checkbox" className="size-4" checked={values[f.name] === true}
                       onChange={(e) => set(f.name, e.target.checked)} />
                {f.label}
              </label>
            )
          }
          const label = f.required ? `${f.label} *` : f.label
          let control
          if (f.type === 'textarea') {
            control = <Textarea {...common} rows={4} maxLength={f.maxLength} value={String(values[f.name])}
                                onChange={(e) => set(f.name, e.target.value)} />
          } else if (f.type === 'select') {
            control = (
              <NativeSelect {...common} value={String(values[f.name])} required={f.required}
                            onChange={(e) => set(f.name, e.target.value)}>
                <option value="">{f.required ? 'Choose…' : 'Not set'}</option>
                {f.options?.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
              </NativeSelect>
            )
          } else {
            const type = f.type === 'list' ? 'text' : f.type
            control = <Input {...common} type={type} required={f.required} maxLength={f.maxLength}
                             min={f.type === 'number' ? 0 : undefined} value={String(values[f.name])}
                             onChange={(e) => set(f.name, e.target.value)} />
          }
          return (
            <div key={f.name} className={cn((f.wide || f.type === 'textarea') && 'sm:col-span-2')}>
              <FormField id={id} label={label} error={fieldErrors[f.name]}
                         hint={f.hint ?? (f.type === 'list' ? 'Separate with commas' : undefined)}>
                {control}
              </FormField>
            </div>
          )
        })}
      </div>
      <div className="flex justify-end gap-2">
        <Button type="button" variant="ghost" onClick={onCancel}>Cancel</Button>
        <Button type="submit" disabled={saving}>{saving && <Loader2 className="animate-spin" />} Save</Button>
      </div>
    </form>
  )
}

/**
 * One résumé section (experience, education, ...): a list of items with add, edit and delete.
 * Every section uses this one component; only the field list differs.
 */
export function SectionEditor<T extends { id: number }>({ resumeId, items, config }: {
  resumeId: number
  items: T[]
  config: SectionConfig<T>
}) {
  const [editing, setEditing] = useState<number | 'new' | null>(null)
  const [add, addState] = useAddSectionItemMutation()
  const [update, updateState] = useUpdateSectionItemMutation()
  const [remove] = useDeleteSectionItemMutation()
  const active = editing === 'new' ? addState : updateState
  const fieldErrors = editing !== null ? errorBody(active.error)?.fieldErrors ?? {} : {}

  const save = async (values: Values) => {
    const body = toBody(config.fields, values)
    try {
      if (editing === 'new') await add({ resumeId, section: config.path, body }).unwrap()
      else if (editing !== null) await update({ resumeId, section: config.path, id: editing, body }).unwrap()
      setEditing(null)
      toast.success('Saved')
    } catch (e) {
      if (!errorBody(e as Parameters<typeof errorBody>[0])?.fieldErrors) {
        toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
      }
    }
  }

  const del = async (id: number) => {
    try {
      await remove({ resumeId, section: config.path, id }).unwrap()
      toast.success('Removed')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }

  const startEdit = (target: number | 'new') => {
    addState.reset()
    updateState.reset()
    setEditing(target)
  }

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between gap-2">
        <CardTitle>{config.title}</CardTitle>
        {editing !== 'new' && (
          <Button variant="outline" size="sm" onClick={() => startEdit('new')}><Plus /> {config.addLabel}</Button>
        )}
      </CardHeader>
      <CardContent className="space-y-3">
        {editing === 'new' && (
          <ItemForm fields={config.fields} initial={toValues(config.fields)} saving={addState.isLoading}
                    fieldErrors={fieldErrors} onSubmit={save} onCancel={() => setEditing(null)} />
        )}
        {items.length === 0 && editing !== 'new' && <p className="text-sm text-muted-foreground">{config.empty}</p>}
        {items.map((item) =>
          editing === item.id ? (
            <ItemForm key={item.id} fields={config.fields}
                      initial={toValues(config.fields, item as unknown as Record<string, unknown>)}
                      saving={updateState.isLoading} fieldErrors={fieldErrors} onSubmit={save}
                      onCancel={() => setEditing(null)} />
          ) : (
            <div key={item.id} className="flex items-start justify-between gap-3 rounded-lg border p-3">
              <div className="min-w-0">
                <p className="font-medium">{config.describe(item).title}</p>
                {config.describe(item).subtitle && (
                  <p className="text-sm text-muted-foreground">{config.describe(item).subtitle}</p>
                )}
                {config.describe(item).meta && (
                  <p className="text-xs text-muted-foreground">{config.describe(item).meta}</p>
                )}
              </div>
              <div className="flex shrink-0 gap-1">
                <Button variant="ghost" size="icon" aria-label="Edit" onClick={() => startEdit(item.id)}><Pencil /></Button>
                <Button variant="ghost" size="icon" aria-label="Delete" onClick={() => del(item.id)}><Trash2 /></Button>
              </div>
            </div>
          ),
        )}
      </CardContent>
    </Card>
  )
}
