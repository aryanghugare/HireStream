export type ResumeVisibility = 'PUBLIC' | 'PRIVATE' | 'LINK_ONLY'

/** ResumeSummary from GET /api/resumes/my (no sections). */
export interface ResumeSummary {
  id: number
  title: string
  headline: string | null
  template: string | null
  visibility: ResumeVisibility
  isDefault: boolean
  updatedAt: string
}
