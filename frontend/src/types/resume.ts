import type { JobType } from './job'

export type ResumeVisibility = 'PUBLIC' | 'PRIVATE' | 'LINK_ONLY'
export type ResumeTemplate = 'PROFESSIONAL' | 'CLASSIC' | 'MODERN' | 'CREATIVE' | 'MINIMAL'
export type ProficiencyLevel = 'BEGINNER' | 'ELEMENTARY' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT'
export type LanguageProficiency = 'BASIC' | 'CONVERSATIONAL' | 'PROFESSIONAL' | 'FLUENT' | 'NATIVE'

/** ResumeSummary from GET /api/resumes/my (no sections). */
export interface ResumeSummary {
  id: number
  title: string
  headline: string | null
  template: ResumeTemplate | null
  visibility: ResumeVisibility
  isDefault: boolean
  updatedAt: string
}

export interface PersonalInfo {
  firstName: string | null
  lastName: string | null
  headline: string | null
  email: string | null
  phone: string | null
  city: string | null
  country: string | null
  linkedinUrl: string | null
  githubUrl: string | null
  portfolioUrl: string | null
}

export interface WorkExperience {
  id: number
  companyName: string
  jobTitle: string
  employmentType: JobType | null
  location: string | null
  startDate: string
  endDate: string | null
  currentJob: boolean
  description: string | null
  technologies: string[]
  displayOrder: number
}

export interface Education {
  id: number
  institutionName: string
  degree: string
  fieldOfStudy: string | null
  grade: string | null
  startDate: string
  endDate: string | null
  current: boolean
  description: string | null
  displayOrder: number
}

export interface ResumeProject {
  id: number
  title: string
  description: string | null
  projectUrl: string | null
  sourceCodeUrl: string | null
  startDate: string | null
  endDate: string | null
  technologies: string[]
  displayOrder: number
}

export interface ResumeSkill {
  id: number
  name: string
  proficiency: ProficiencyLevel | null
  yearsOfExperience: number | null
}

export interface ResumeLanguage {
  id: number
  name: string
  proficiency: LanguageProficiency
}

/** Full résumé (ResumeResponse). */
export interface Resume {
  id: number
  candidateId: number
  title: string
  summary: string | null
  template: ResumeTemplate | null
  visibility: ResumeVisibility
  shareToken: string | null
  isDefault: boolean
  personalInfo: PersonalInfo | null
  workExperiences: WorkExperience[]
  educations: Education[]
  projects: ResumeProject[]
  skills: ResumeSkill[]
  languages: ResumeLanguage[]
  createdAt: string
  updatedAt: string
}

/** URL segment of each section under /api/resumes/{id}/... */
export type SectionPath = 'work-experiences' | 'educations' | 'projects' | 'skills' | 'languages'

export const VISIBILITY_LABELS: Record<ResumeVisibility, string> = {
  PUBLIC: 'Public: any employer',
  PRIVATE: 'Private: only jobs I apply to',
  LINK_ONLY: 'Link only: people with the link',
}

export const TEMPLATE_LABELS: Record<ResumeTemplate, string> = {
  PROFESSIONAL: 'Professional (ATS-friendly)',
  CLASSIC: 'Classic',
  MODERN: 'Modern',
  CREATIVE: 'Creative',
  MINIMAL: 'Minimal',
}

export const PROFICIENCY_LABELS: Record<ProficiencyLevel, string> = {
  BEGINNER: 'Beginner',
  ELEMENTARY: 'Elementary',
  INTERMEDIATE: 'Intermediate',
  ADVANCED: 'Advanced',
  EXPERT: 'Expert',
}

export const LANGUAGE_LABELS: Record<LanguageProficiency, string> = {
  BASIC: 'Basic',
  CONVERSATIONAL: 'Conversational',
  PROFESSIONAL: 'Professional',
  FLUENT: 'Fluent',
  NATIVE: 'Native',
}
