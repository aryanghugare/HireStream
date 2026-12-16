import { baseApi } from '@/api/baseApi'
import type { ApiResponse } from '@/types/api'
import type { Job } from '@/types/job'

/** A job found by meaning (pgvector), with how close it is: 0–100. */
export interface JobMatch {
  job: Job
  matchPercent: number
}

export const matchingApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    /** Jobs closest to the candidate's default résumé. 404 = no résumé yet. */
    recommendedJobs: build.query<JobMatch[], { limit?: number } | void>({
      query: (args) => ({ url: '/api/ai/match/jobs', params: { limit: args?.limit ?? 5 } }),
      transformResponse: (res: ApiResponse<JobMatch[]>) => res.data,
      providesTags: ['Resume'],
    }),
    /** Open jobs closest to this one. */
    similarJobs: build.query<JobMatch[], number>({
      query: (jobId) => ({ url: `/api/ai/match/jobs/${jobId}/similar`, params: { limit: 4 } }),
      transformResponse: (res: ApiResponse<JobMatch[]>) => res.data,
    }),
  }),
})

export const { useRecommendedJobsQuery, useSimilarJobsQuery } = matchingApi
