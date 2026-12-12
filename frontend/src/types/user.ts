export type UserRole = 'ROLE_JOB_SEEKER' | 'ROLE_EMPLOYER' | 'ROLE_ADMIN'
export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED' | 'DELETED'

/** UserResponse from user-service. */
export interface User {
  id: number
  fullName: string
  email: string
  phone: string | null
  profileImage: string | null
  role: UserRole
  status: UserStatus
  lastLoginAt: string | null
  createdAt: string
}

/** AuthResponse from POST /auth/login and /auth/signup. */
export interface AuthResponse {
  token: string
  tokenType: string
  expiresInSeconds: number
  user: User
}

export const ROLE_LABELS: Record<UserRole, string> = {
  ROLE_JOB_SEEKER: 'Job seeker',
  ROLE_EMPLOYER: 'Employer',
  ROLE_ADMIN: 'Admin',
}
