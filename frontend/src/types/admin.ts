import type { UserRole } from './user'

export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED' | 'DELETED'
export type SkillCategory =
  | 'PROGRAMMING_LANGUAGE' | 'FRAMEWORK' | 'DATABASE' | 'CLOUD_PLATFORM' | 'DEVOPS' | 'DESIGN' | 'SOFT_SKILL' | 'TOOL' | 'LANGUAGE'

/** UserResponse as the admin list returns it. */
export interface AdminUser {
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

export const SKILL_CATEGORIES: SkillCategory[] = [
  'PROGRAMMING_LANGUAGE', 'FRAMEWORK', 'DATABASE', 'CLOUD_PLATFORM', 'DEVOPS', 'DESIGN', 'SOFT_SKILL', 'TOOL', 'LANGUAGE',
]
