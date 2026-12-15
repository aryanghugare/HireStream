import { ExternalLink, Mail, MapPin, Phone } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { formatPlace } from '@/lib/format'
import { JOB_TYPE_LABELS } from '@/types/job'
import { LANGUAGE_LABELS, PROFICIENCY_LABELS, type Resume } from '@/types/resume'
import { dateRange } from './sections'

function Block({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="space-y-3">
      <h3 className="border-b pb-1 text-sm font-semibold tracking-wide text-muted-foreground uppercase">{title}</h3>
      {children}
    </section>
  )
}

function Link({ href, label }: { href: string | null; label: string }) {
  if (!href) return null
  return (
    <a href={href} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 underline">
      {label} <ExternalLink className="size-3" />
    </a>
  )
}

/** Read-only résumé, used for the candidate's preview and for employers reviewing an application. */
export function ResumeView({ resume }: { resume: Resume }) {
  const p = resume.personalInfo
  const name = [p?.firstName, p?.lastName].filter(Boolean).join(' ')
  const place = formatPlace(p?.city, p?.country)

  return (
    <article className="space-y-6">
      <header className="space-y-2">
        <h2 className="text-2xl font-bold">{name || resume.title}</h2>
        {p?.headline && <p className="text-muted-foreground">{p.headline}</p>}
        <div className="flex flex-wrap gap-x-4 gap-y-1 text-sm text-muted-foreground">
          {p?.email && <span className="flex items-center gap-1"><Mail className="size-4" /> {p.email}</span>}
          {p?.phone && <span className="flex items-center gap-1"><Phone className="size-4" /> {p.phone}</span>}
          {place && <span className="flex items-center gap-1"><MapPin className="size-4" /> {place}</span>}
          <Link href={p?.linkedinUrl ?? null} label="LinkedIn" />
          <Link href={p?.githubUrl ?? null} label="GitHub" />
          <Link href={p?.portfolioUrl ?? null} label="Portfolio" />
        </div>
      </header>

      {resume.summary && (
        <Block title="Summary"><p className="whitespace-pre-line text-sm leading-relaxed">{resume.summary}</p></Block>
      )}

      {resume.workExperiences.length > 0 && (
        <Block title="Experience">
          {resume.workExperiences.map((w) => (
            <div key={w.id} className="space-y-1">
              <div className="flex flex-wrap justify-between gap-2">
                <p className="font-medium">{w.jobTitle} · {w.companyName}</p>
                <p className="text-sm text-muted-foreground">{dateRange(w.startDate, w.endDate, w.currentJob)}</p>
              </div>
              <p className="text-sm text-muted-foreground">
                {[w.employmentType && JOB_TYPE_LABELS[w.employmentType], w.location].filter(Boolean).join(' · ')}
              </p>
              {w.description && <p className="whitespace-pre-line text-sm">{w.description}</p>}
              {w.technologies.length > 0 && (
                <div className="flex flex-wrap gap-1">{w.technologies.map((t) => <Badge key={t} variant="secondary">{t}</Badge>)}</div>
              )}
            </div>
          ))}
        </Block>
      )}

      {resume.educations.length > 0 && (
        <Block title="Education">
          {resume.educations.map((e) => (
            <div key={e.id} className="space-y-1">
              <div className="flex flex-wrap justify-between gap-2">
                <p className="font-medium">{e.degree}{e.fieldOfStudy && `, ${e.fieldOfStudy}`}</p>
                <p className="text-sm text-muted-foreground">{dateRange(e.startDate, e.endDate, e.current)}</p>
              </div>
              <p className="text-sm text-muted-foreground">{[e.institutionName, e.grade].filter(Boolean).join(' · ')}</p>
              {e.description && <p className="whitespace-pre-line text-sm">{e.description}</p>}
            </div>
          ))}
        </Block>
      )}

      {resume.projects.length > 0 && (
        <Block title="Projects">
          {resume.projects.map((pr) => (
            <div key={pr.id} className="space-y-1">
              <div className="flex flex-wrap items-center gap-3">
                <p className="font-medium">{pr.title}</p>
                <span className="text-sm"><Link href={pr.projectUrl} label="Live" /></span>
                <span className="text-sm"><Link href={pr.sourceCodeUrl} label="Code" /></span>
              </div>
              {pr.description && <p className="whitespace-pre-line text-sm">{pr.description}</p>}
              {pr.technologies.length > 0 && (
                <div className="flex flex-wrap gap-1">{pr.technologies.map((t) => <Badge key={t} variant="secondary">{t}</Badge>)}</div>
              )}
            </div>
          ))}
        </Block>
      )}

      {resume.skills.length > 0 && (
        <Block title="Skills">
          <div className="flex flex-wrap gap-1.5">
            {resume.skills.map((s) => (
              <Badge key={s.id} variant="outline">
                {s.name}{s.proficiency && ` · ${PROFICIENCY_LABELS[s.proficiency]}`}
              </Badge>
            ))}
          </div>
        </Block>
      )}

      {resume.languages.length > 0 && (
        <Block title="Languages">
          <p className="text-sm">{resume.languages.map((l) => `${l.name} (${LANGUAGE_LABELS[l.proficiency]})`).join(', ')}</p>
        </Block>
      )}
    </article>
  )
}
