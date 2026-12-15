export type ApplicationStatus =
  | 'PENDING'
  | 'REVIEWING'
  | 'SHORTLISTED'
  | 'INTERVIEW_SCHEDULED'
  | 'REJECTED'
  | 'HIRED'
  | 'WITHDRAWN'

/** ApplicationResponse as the candidate sees it (no AI or employer-only fields). */
export interface Application {
  id: number
  jobId: number
  jobTitle: string
  companyId: number
  companyName: string | null
  resumeId: number
  coverLetter: string | null
  expectedSalary: number | null
  availableFrom: string | null
  status: ApplicationStatus
  statusChangedAt: string | null
  /** Optional note from the employer with the last status change. */
  statusMessage: string | null
  withdrawnReason: string | null
  withdrawnAt: string | null
  appliedAt: string
  updatedAt: string
}

export type AiShortlistStatus = 'NOT_SCREENED' | 'AUTO_SHORTLISTED' | 'REVIEW_RECOMMENDED' | 'PENDING_REVIEW' | 'LOW_MATCH'

/** The same application as the employer sees it: candidate and AI fields included. */
export interface ReceivedApplication extends Application {
  candidateId: number
  candidateName: string | null
  candidateEmail: string | null
  starred: boolean
  aiScore: number | null
  aiShortlistStatus: AiShortlistStatus
}

/** AI screening result (ScreeningResponse). Scores are 0–100. */
export interface Screening {
  applicationId: number
  score: number
  skillsMatchScore: number
  experienceMatchScore: number
  educationMatchScore: number
  shortlistStatus: AiShortlistStatus
  matchedSkills: string[]
  missingSkills: string[]
  strengths: string[]
  concerns: string[]
  summary: string
  model: string
  screenedAt: string
}

export interface ApplicationNote {
  id: number
  authorId: number
  content: string
  createdAt: string
}

export const AI_STATUS_LABELS: Record<AiShortlistStatus, string> = {
  NOT_SCREENED: 'Not screened',
  AUTO_SHORTLISTED: 'Strong match',
  REVIEW_RECOMMENDED: 'Good match',
  PENDING_REVIEW: 'Possible match',
  LOW_MATCH: 'Low match',
}

/**
 * Status changes an employer may make, mirroring the backend (ReviewService.TRANSITIONS).
 * Withdrawn is the candidate's own action; rejected and hired are final.
 */
export const NEXT_STATUSES: Record<ApplicationStatus, ApplicationStatus[]> = {
  PENDING: ['REVIEWING', 'SHORTLISTED', 'REJECTED'],
  REVIEWING: ['SHORTLISTED', 'REJECTED'],
  SHORTLISTED: ['INTERVIEW_SCHEDULED', 'REJECTED'],
  INTERVIEW_SCHEDULED: ['HIRED', 'REJECTED'],
  REJECTED: [],
  HIRED: [],
  WITHDRAWN: [],
}

export interface ApplyRequest {
  jobId: number
  resumeId: number
  coverLetter?: string
  expectedSalary?: number
  availableFrom?: string
}

export const STATUS_LABELS: Record<ApplicationStatus, string> = {
  PENDING: 'Submitted',
  REVIEWING: 'In review',
  SHORTLISTED: 'Shortlisted',
  INTERVIEW_SCHEDULED: 'Interview',
  REJECTED: 'Not selected',
  HIRED: 'Hired',
  WITHDRAWN: 'Withdrawn',
}

/** Same rule as the backend: only applications still in progress can be withdrawn. */
export const WITHDRAWABLE: ApplicationStatus[] = ['PENDING', 'REVIEWING', 'SHORTLISTED', 'INTERVIEW_SCHEDULED']
