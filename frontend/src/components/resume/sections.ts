import type { SectionConfig } from '@/components/resume/SectionEditor'
import { formatDate } from '@/lib/format'
import { JOB_TYPE_LABELS } from '@/types/job'
import {
  LANGUAGE_LABELS,
  PROFICIENCY_LABELS,
  type Education,
  type ResumeLanguage,
  type ResumeProject,
  type ResumeSkill,
  type WorkExperience,
} from '@/types/resume'

/** "Jan 2024 – Present" style range. */
export function dateRange(start: string | null, end: string | null, current = false): string {
  if (!start) return ''
  return `${formatDate(start)} – ${current ? 'Present' : end ? formatDate(end) : ''}`.trim()
}

export const EXPERIENCE: SectionConfig<WorkExperience> = {
  path: 'work-experiences',
  title: 'Work experience',
  addLabel: 'Add job',
  empty: 'No work experience added yet.',
  fields: [
    { name: 'jobTitle', label: 'Job title', type: 'text', required: true, maxLength: 150 },
    { name: 'companyName', label: 'Company', type: 'text', required: true, maxLength: 150 },
    { name: 'employmentType', label: 'Type', type: 'select', options: Object.entries(JOB_TYPE_LABELS) },
    { name: 'location', label: 'Location', type: 'text', maxLength: 150 },
    { name: 'startDate', label: 'Start date', type: 'date', required: true },
    { name: 'endDate', label: 'End date', type: 'date', hiddenWhen: 'currentJob' },
    { name: 'currentJob', label: 'I work here now', type: 'checkbox' },
    { name: 'technologies', label: 'Technologies', type: 'list', wide: true },
    { name: 'description', label: 'What you did', type: 'textarea', maxLength: 5000 },
  ],
  describe: (w) => ({
    title: `${w.jobTitle} · ${w.companyName}`,
    subtitle: [w.employmentType && JOB_TYPE_LABELS[w.employmentType], w.location].filter(Boolean).join(' · '),
    meta: dateRange(w.startDate, w.endDate, w.currentJob),
  }),
}

export const EDUCATION: SectionConfig<Education> = {
  path: 'educations',
  title: 'Education',
  addLabel: 'Add education',
  empty: 'No education added yet.',
  fields: [
    { name: 'degree', label: 'Degree', type: 'text', required: true, maxLength: 120 },
    { name: 'institutionName', label: 'Institution', type: 'text', required: true, maxLength: 200 },
    { name: 'fieldOfStudy', label: 'Field of study', type: 'text', maxLength: 120 },
    { name: 'grade', label: 'Grade', type: 'text', maxLength: 40, hint: 'e.g. 8.4 CGPA' },
    { name: 'startDate', label: 'Start date', type: 'date', required: true },
    { name: 'endDate', label: 'End date', type: 'date', hiddenWhen: 'current' },
    { name: 'current', label: 'I study here now', type: 'checkbox' },
    { name: 'description', label: 'Details', type: 'textarea', maxLength: 3000 },
  ],
  describe: (e) => ({
    title: `${e.degree}${e.fieldOfStudy ? `, ${e.fieldOfStudy}` : ''}`,
    subtitle: [e.institutionName, e.grade].filter(Boolean).join(' · '),
    meta: dateRange(e.startDate, e.endDate, e.current),
  }),
}

export const PROJECTS: SectionConfig<ResumeProject> = {
  path: 'projects',
  title: 'Projects',
  addLabel: 'Add project',
  empty: 'No projects added yet.',
  fields: [
    { name: 'title', label: 'Title', type: 'text', required: true, maxLength: 150, wide: true },
    { name: 'projectUrl', label: 'Live link', type: 'url', maxLength: 300 },
    { name: 'sourceCodeUrl', label: 'Source code', type: 'url', maxLength: 300 },
    { name: 'startDate', label: 'Start date', type: 'date' },
    { name: 'endDate', label: 'End date', type: 'date' },
    { name: 'technologies', label: 'Technologies', type: 'list', wide: true },
    { name: 'description', label: 'Description', type: 'textarea', maxLength: 5000 },
  ],
  describe: (p) => ({
    title: p.title,
    subtitle: p.technologies.join(', '),
    meta: dateRange(p.startDate, p.endDate),
  }),
}

export const SKILLS: SectionConfig<ResumeSkill> = {
  path: 'skills',
  title: 'Skills',
  addLabel: 'Add skill',
  empty: 'No skills added yet.',
  fields: [
    { name: 'name', label: 'Skill', type: 'text', required: true, maxLength: 60 },
    { name: 'proficiency', label: 'Level', type: 'select', options: Object.entries(PROFICIENCY_LABELS) },
    { name: 'yearsOfExperience', label: 'Years', type: 'number' },
  ],
  describe: (s) => ({
    title: s.name,
    subtitle: [s.proficiency && PROFICIENCY_LABELS[s.proficiency],
      s.yearsOfExperience != null && `${s.yearsOfExperience} ${s.yearsOfExperience === 1 ? 'year' : 'years'}`]
      .filter(Boolean).join(' · '),
  }),
}

export const LANGUAGES: SectionConfig<ResumeLanguage> = {
  path: 'languages',
  title: 'Languages',
  addLabel: 'Add language',
  empty: 'No languages added yet.',
  fields: [
    { name: 'name', label: 'Language', type: 'text', required: true, maxLength: 60 },
    { name: 'proficiency', label: 'Level', type: 'select', required: true, options: Object.entries(LANGUAGE_LABELS) },
  ],
  describe: (l) => ({ title: l.name, subtitle: LANGUAGE_LABELS[l.proficiency] }),
}
