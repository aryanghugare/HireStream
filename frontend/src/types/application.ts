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
