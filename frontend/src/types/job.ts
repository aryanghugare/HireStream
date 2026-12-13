import type { CompanyStatus } from './company'

export type WorkMode = 'REMOTE' | 'HYBRID' | 'ON_SITE'
export type JobType = 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP' | 'FREELANCE' | 'REMOTE'
export type ExperienceLevel = 'ENTRY_LEVEL' | 'JUNIOR' | 'MID_LEVEL' | 'SENIOR_LEVEL' | 'LEAD' | 'EXECUTIVE'
export type JobStatus = 'DRAFT' | 'OPEN' | 'CLOSED'

export interface JobCategory {
  id: number
  name: string
  slug: string
  description: string | null
  active: boolean
}

export interface JobSkill {
  id: number
  name: string
  slug: string
  category: string | null
  active: boolean
}

export interface JobTag {
  id: number
  name: string
  slug: string
}

/** JobResponse from job-service. Company fields are null if company-service was unreachable. */
export interface Job {
  id: number
  title: string
  description: string
  requirements: string | null
  responsibilities: string | null
  benefits: string | null
  companyId: number
  companyName: string | null
  companyLogoUrl: string | null
  companyStatus: CompanyStatus | null
  employerId: number
  category: JobCategory | null
  skills: JobSkill[]
  tags: JobTag[]
  city: string | null
  state: string | null
  country: string | null
  workMode: WorkMode | null
  jobType: JobType | null
  experienceLevel: ExperienceLevel | null
  minSalary: number | null
  maxSalary: number | null
  currency: string
  openings: number | null
  applicationDeadline: string | null
  status: JobStatus
  publishedAt: string | null
  closedAt: string | null
  createdAt: string
}

/** Query parameters of GET /api/jobs. All optional. */
export interface JobSearchParams {
  keyword?: string
  categoryId?: number
  skillIds?: number[]
  city?: string
  workMode?: WorkMode
  jobType?: JobType
  experienceLevel?: ExperienceLevel
  minSalary?: number
  sort?: 'NEWEST' | 'SALARY'
  page?: number
  size?: number
}

/** SavedJobResponse from preference-service. */
export interface SavedJob {
  id: number
  jobId: number
  jobTitle: string
  companyName: string | null
  savedAt: string
  /** true = still open, false = closed / expired / removed, null = unknown right now */
  available: boolean | null
  job: Job | null
}

export const WORK_MODE_LABELS: Record<WorkMode, string> = {
  REMOTE: 'Remote',
  HYBRID: 'Hybrid',
  ON_SITE: 'On-site',
}

export const JOB_TYPE_LABELS: Record<JobType, string> = {
  FULL_TIME: 'Full-time',
  PART_TIME: 'Part-time',
  CONTRACT: 'Contract',
  INTERNSHIP: 'Internship',
  FREELANCE: 'Freelance',
  REMOTE: 'Remote',
}

export const EXPERIENCE_LABELS: Record<ExperienceLevel, string> = {
  ENTRY_LEVEL: 'Entry level (0–1 yrs)',
  JUNIOR: 'Junior (1–3 yrs)',
  MID_LEVEL: 'Mid level (3–5 yrs)',
  SENIOR_LEVEL: 'Senior (5–8 yrs)',
  LEAD: 'Lead (8+ yrs)',
  EXECUTIVE: 'Executive',
}
