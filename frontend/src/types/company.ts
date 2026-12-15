export type CompanyStatus = 'PENDING_VERIFICATION' | 'ACTIVE' | 'SUSPENDED' | 'REJECTED'
export type CompanySize = 'MICRO' | 'SMALL' | 'MEDIUM' | 'LARGE' | 'ENTERPRISE'
export type CompanyType =
  | 'STARTUP' | 'PRIVATE' | 'PUBLIC_LISTED' | 'GOVERNMENT' | 'NON_PROFIT' | 'EDUCATIONAL' | 'SELF_EMPLOYED'
export type IndustryType =
  | 'TECHNOLOGY' | 'FINANCE_BANKING' | 'HEALTHCARE' | 'EDUCATION' | 'MANUFACTURING' | 'RETAIL_ECOMMERCE'
  | 'HOSPITALITY_TOURISM' | 'REAL_ESTATE' | 'MEDIA_ENTERTAINMENT' | 'TRANSPORTATION_LOGISTICS' | 'ENERGY_UTILITIES'
  | 'AGRICULTURE' | 'CONSULTING' | 'LEGAL' | 'TELECOMMUNICATIONS' | 'AUTOMOTIVE' | 'PHARMACEUTICAL'
  | 'CONSTRUCTION' | 'HUMAN_RESOURCES' | 'MARKETING_ADVERTISING' | 'OTHER'
export type SocialPlatform = 'LINKEDIN' | 'TWITTER' | 'FACEBOOK' | 'GITHUB' | 'INSTAGRAM' | 'YOUTUBE' | 'WEBSITE'

export interface SocialLink {
  platform: SocialPlatform
  url: string
}

export interface Company {
  id: number
  ownerId: number
  name: string
  slug: string
  tagline: string | null
  description: string | null
  logoUrl: string | null
  coverImageUrl: string | null
  website: string | null
  email: string | null
  phone: string | null
  foundedYear: number | null
  companySize: CompanySize
  companyType: CompanyType
  industryType: IndustryType
  status: CompanyStatus
  registrationNumber: string | null
  socialLinks: SocialLink[]
  verifiedAt: string | null
  createdAt: string
}

export type CompanyRequest = Omit<Company, 'id' | 'ownerId' | 'slug' | 'status' | 'verifiedAt' | 'createdAt'>

/** "FINANCE_BANKING" → "Finance banking" for the long enums. */
export function enumLabel(value: string): string {
  const text = value.toLowerCase().replaceAll('_', ' ')
  return text.charAt(0).toUpperCase() + text.slice(1)
}

export const COMPANY_STATUS_LABELS: Record<CompanyStatus, string> = {
  PENDING_VERIFICATION: 'Waiting for verification',
  ACTIVE: 'Verified',
  SUSPENDED: 'Suspended',
  REJECTED: 'Rejected',
}

export const COMPANY_SIZE_LABELS: Record<CompanySize, string> = {
  MICRO: '1–10 people',
  SMALL: '11–50 people',
  MEDIUM: '51–200 people',
  LARGE: '201–1000 people',
  ENTERPRISE: '1000+ people',
}

export const COMPANY_TYPES: CompanyType[] = ['STARTUP', 'PRIVATE', 'PUBLIC_LISTED', 'GOVERNMENT', 'NON_PROFIT', 'EDUCATIONAL', 'SELF_EMPLOYED']
export const INDUSTRIES: IndustryType[] = [
  'TECHNOLOGY', 'FINANCE_BANKING', 'HEALTHCARE', 'EDUCATION', 'MANUFACTURING', 'RETAIL_ECOMMERCE',
  'HOSPITALITY_TOURISM', 'REAL_ESTATE', 'MEDIA_ENTERTAINMENT', 'TRANSPORTATION_LOGISTICS', 'ENERGY_UTILITIES',
  'AGRICULTURE', 'CONSULTING', 'LEGAL', 'TELECOMMUNICATIONS', 'AUTOMOTIVE', 'PHARMACEUTICAL', 'CONSTRUCTION',
  'HUMAN_RESOURCES', 'MARKETING_ADVERTISING', 'OTHER',
]
export const SOCIAL_PLATFORMS: SocialPlatform[] = ['LINKEDIN', 'TWITTER', 'FACEBOOK', 'GITHUB', 'INSTAGRAM', 'YOUTUBE', 'WEBSITE']
