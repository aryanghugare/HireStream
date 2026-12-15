import { baseApi } from '@/api/baseApi'
import type { ApiResponse, PageResponse } from '@/types/api'
import type { ExperienceLevel, Job, JobStatus, JobType, WorkMode } from '@/types/job'

/** Body of POST/PUT /api/jobs. */
export interface JobRequest {
  title: string
  description: string
  requirements?: string | null
  responsibilities?: string | null
  benefits?: string | null
  categoryId: number
  skillIds: number[]
  tagIds: number[]
  city?: string | null
  state?: string | null
  country?: string | null
  workMode: WorkMode
  jobType: JobType
  experienceLevel: ExperienceLevel
  minSalary?: number | null
  maxSalary?: number | null
  currency?: string
  openings?: number | null
  applicationDeadline?: string | null
}

export const employerJobsApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    myJobs: build.query<PageResponse<Job>, { status?: JobStatus; page?: number; size?: number }>({
      query: ({ status, page = 0, size = 20 }) => ({ url: '/api/jobs/my', params: { page, size, ...(status ? { status } : {}) } }),
      transformResponse: (res: ApiResponse<PageResponse<Job>>) => res.data,
      providesTags: ['EmployerJob'],
    }),
    createJob: build.mutation<Job, JobRequest>({
      query: (body) => ({ url: '/api/jobs', method: 'POST', body }),
      transformResponse: (res: ApiResponse<Job>) => res.data,
      invalidatesTags: ['EmployerJob'],
    }),
    updateJob: build.mutation<Job, { id: number; body: JobRequest }>({
      query: ({ id, body }) => ({ url: `/api/jobs/${id}`, method: 'PUT', body }),
      transformResponse: (res: ApiResponse<Job>) => res.data,
      invalidatesTags: ['EmployerJob'],
    }),
    publishJob: build.mutation<Job, number>({
      query: (id) => ({ url: `/api/jobs/${id}/publish`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<Job>) => res.data,
      invalidatesTags: ['EmployerJob'],
    }),
    closeJob: build.mutation<Job, number>({
      query: (id) => ({ url: `/api/jobs/${id}/close`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<Job>) => res.data,
      invalidatesTags: ['EmployerJob'],
    }),
    deleteJob: build.mutation<void, number>({
      query: (id) => ({ url: `/api/jobs/${id}`, method: 'DELETE' }),
      invalidatesTags: ['EmployerJob'],
    }),
  }),
})

export const {
  useMyJobsQuery,
  useCreateJobMutation,
  useUpdateJobMutation,
  usePublishJobMutation,
  useCloseJobMutation,
  useDeleteJobMutation,
} = employerJobsApi
