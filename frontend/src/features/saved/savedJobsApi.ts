import { baseApi } from '@/api/baseApi'
import type { ApiResponse, PageResponse } from '@/types/api'
import type { SavedJob } from '@/types/job'

export const savedJobsApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    /** Ids of all saved jobs: lets every job card show its "saved" state without extra calls. */
    savedJobIds: build.query<number[], void>({
      query: () => '/api/preferences/saved-jobs/ids',
      transformResponse: (res: ApiResponse<number[]>) => res.data,
      providesTags: ['SavedJob'],
    }),
    savedJobs: build.query<PageResponse<SavedJob>, { page: number; size?: number }>({
      query: ({ page, size = 20 }) => ({ url: '/api/preferences/saved-jobs', params: { page, size } }),
      transformResponse: (res: ApiResponse<PageResponse<SavedJob>>) => res.data,
      providesTags: ['SavedJob'],
    }),
    saveJob: build.mutation<SavedJob, number>({
      query: (jobId) => ({ url: `/api/preferences/saved-jobs/${jobId}`, method: 'POST' }),
      transformResponse: (res: ApiResponse<SavedJob>) => res.data,
      invalidatesTags: ['SavedJob'],
    }),
    unsaveJob: build.mutation<void, number>({
      query: (jobId) => ({ url: `/api/preferences/saved-jobs/${jobId}`, method: 'DELETE' }),
      invalidatesTags: ['SavedJob'],
    }),
  }),
})

export const { useSavedJobIdsQuery, useSavedJobsQuery, useSaveJobMutation, useUnsaveJobMutation } = savedJobsApi
