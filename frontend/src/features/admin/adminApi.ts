import { baseApi } from '@/api/baseApi'
import type { AdminUser, SkillCategory, UserStatus } from '@/types/admin'
import type { ApiResponse, PageResponse } from '@/types/api'
import type { Company, CompanyStatus } from '@/types/company'
import type { Job, JobCategory, JobSkill, JobStatus, JobTag } from '@/types/job'
import type { UserRole } from '@/types/user'

type CompanyAction = 'verify' | 'reject' | 'suspend' | 'reactivate'
type UserAction = 'suspend' | 'activate'

/** Admin screens. Everything here is checked again by the backend (role ADMIN only). */
export const adminApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    adminUsers: build.query<PageResponse<AdminUser>, { role?: UserRole; status?: UserStatus; page?: number }>({
      query: ({ page = 0, ...f }) => ({ url: '/api/admin/users', params: { page, size: 20, ...strip(f) } }),
      transformResponse: (res: ApiResponse<PageResponse<AdminUser>>) => res.data,
      providesTags: ['Admin'],
    }),
    userAction: build.mutation<AdminUser, { id: number; action: UserAction }>({
      query: ({ id, action }) => ({ url: `/api/admin/users/${id}/${action}`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<AdminUser>) => res.data,
      invalidatesTags: ['Admin'],
    }),
    deleteUser: build.mutation<AdminUser, number>({
      query: (id) => ({ url: `/api/admin/users/${id}`, method: 'DELETE' }),
      transformResponse: (res: ApiResponse<AdminUser>) => res.data,
      invalidatesTags: ['Admin'],
    }),

    adminCompanies: build.query<PageResponse<Company>, { status?: CompanyStatus; keyword?: string; page?: number }>({
      query: ({ page = 0, ...f }) => ({ url: '/api/admin/companies', params: { page, size: 20, ...strip(f) } }),
      transformResponse: (res: ApiResponse<PageResponse<Company>>) => res.data,
      providesTags: ['Admin'],
    }),
    companyAction: build.mutation<Company, { id: number; action: CompanyAction }>({
      query: ({ id, action }) => ({ url: `/api/admin/companies/${id}/${action}`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<Company>) => res.data,
      // a company's status decides whether its jobs show in search
      invalidatesTags: ['Admin', 'EmployerJob'],
    }),

    adminJobs: build.query<PageResponse<Job>, { status?: JobStatus; page?: number }>({
      query: ({ page = 0, ...f }) => ({ url: '/api/admin/jobs', params: { page, size: 20, ...strip(f) } }),
      transformResponse: (res: ApiResponse<PageResponse<Job>>) => res.data,
      providesTags: ['Admin'],
    }),

    /** Includes inactive categories (the public list hides them). */
    adminCategories: build.query<JobCategory[], void>({
      query: () => '/api/admin/job-categories',
      transformResponse: (res: ApiResponse<JobCategory[]>) => res.data,
      providesTags: ['Admin'],
    }),
    saveCategory: build.mutation<JobCategory, { id?: number; name: string; description?: string | null; active?: boolean }>({
      query: ({ id, ...body }) => ({ url: `/api/admin/job-categories${id ? `/${id}` : ''}`, method: id ? 'PUT' : 'POST', body }),
      transformResponse: (res: ApiResponse<JobCategory>) => res.data,
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),
    deleteCategory: build.mutation<void, number>({
      query: (id) => ({ url: `/api/admin/job-categories/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),

    adminSkills: build.query<JobSkill[], void>({
      query: () => '/api/admin/job-skills',
      transformResponse: (res: ApiResponse<JobSkill[]>) => res.data,
      providesTags: ['Admin'],
    }),
    saveSkill: build.mutation<JobSkill, { id?: number; name: string; category?: SkillCategory | null; active?: boolean }>({
      query: ({ id, ...body }) => ({ url: `/api/admin/job-skills${id ? `/${id}` : ''}`, method: id ? 'PUT' : 'POST', body }),
      transformResponse: (res: ApiResponse<JobSkill>) => res.data,
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),
    deleteSkill: build.mutation<void, number>({
      query: (id) => ({ url: `/api/admin/job-skills/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),

    adminTags: build.query<JobTag[], void>({
      query: () => '/api/job-tags',
      transformResponse: (res: ApiResponse<JobTag[]>) => res.data,
      providesTags: ['Admin'],
    }),
    saveTag: build.mutation<JobTag, { id?: number; name: string }>({
      query: ({ id, ...body }) => ({ url: `/api/admin/job-tags${id ? `/${id}` : ''}`, method: id ? 'PUT' : 'POST', body }),
      transformResponse: (res: ApiResponse<JobTag>) => res.data,
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),
    deleteTag: build.mutation<void, number>({
      query: (id) => ({ url: `/api/admin/job-tags/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Admin', 'Metadata'],   // also refreshes the public lists in the job forms
    }),
  }),
})

function strip<T extends object>(filters: T): Partial<T> {
  return Object.fromEntries(Object.entries(filters).filter(([, v]) => v !== undefined && v !== '')) as Partial<T>
}

export const {
  useAdminUsersQuery,
  useUserActionMutation,
  useDeleteUserMutation,
  useAdminCompaniesQuery,
  useCompanyActionMutation,
  useAdminJobsQuery,
  useAdminCategoriesQuery,
  useSaveCategoryMutation,
  useDeleteCategoryMutation,
  useAdminSkillsQuery,
  useSaveSkillMutation,
  useDeleteSkillMutation,
  useAdminTagsQuery,
  useSaveTagMutation,
  useDeleteTagMutation,
} = adminApi
