import { baseApi } from '@/api/baseApi'
import type { ApiResponse, PageResponse } from '@/types/api'
import type { Job, JobCategory, JobSearchParams, JobSkill, JobTag } from '@/types/job'

/** Drops empty filters and joins lists, so the URL only carries what was chosen. */
function searchQuery(params: JobSearchParams): Record<string, string | number> {
  const query: Record<string, string | number> = {}
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null || value === '') continue
    if (Array.isArray(value)) {
      if (value.length) query[key] = value.join(',')
    } else {
      query[key] = value as string | number
    }
  }
  return query
}

export const jobsApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    searchJobs: build.query<PageResponse<Job>, JobSearchParams>({
      query: (params) => ({ url: '/api/jobs', params: searchQuery(params) }),
      transformResponse: (res: ApiResponse<PageResponse<Job>>) => res.data,
      providesTags: ['EmployerJob'],   // refetched after an employer publishes, edits or closes a job
    }),
    job: build.query<Job, number>({
      query: (id) => `/api/jobs/${id}`,
      transformResponse: (res: ApiResponse<Job>) => res.data,
      providesTags: ['EmployerJob'],
    }),
    jobCategories: build.query<JobCategory[], void>({
      query: () => '/api/job-categories',
      transformResponse: (res: ApiResponse<JobCategory[]>) => res.data,
      keepUnusedDataFor: 600,   // metadata rarely changes
      providesTags: ['Metadata'],
    }),
    jobSkills: build.query<JobSkill[], void>({
      query: () => '/api/job-skills',
      transformResponse: (res: ApiResponse<JobSkill[]>) => res.data,
      keepUnusedDataFor: 600,
      providesTags: ['Metadata'],
    }),
    jobTags: build.query<JobTag[], void>({
      query: () => '/api/job-tags',
      transformResponse: (res: ApiResponse<JobTag[]>) => res.data,
      keepUnusedDataFor: 600,
      providesTags: ['Metadata'],
    }),
  }),
})

export const { useSearchJobsQuery, useJobQuery, useJobCategoriesQuery, useJobSkillsQuery, useJobTagsQuery } = jobsApi
