import { baseApi } from '@/api/baseApi'
import type { ApiResponse, PageResponse } from '@/types/api'
import type { Application, ApplicationStatus, ApplyRequest } from '@/types/application'

export const applicationsApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    myApplications: build.query<PageResponse<Application>, { status?: ApplicationStatus; page?: number; size?: number }>({
      query: ({ status, page = 0, size = 10 }) => ({
        url: '/api/applications/my',
        params: { page, size, ...(status ? { status } : {}) },
      }),
      transformResponse: (res: ApiResponse<PageResponse<Application>>) => res.data,
      providesTags: ['Application'],
    }),
    apply: build.mutation<Application, ApplyRequest>({
      query: (body) => ({ url: '/api/applications', method: 'POST', body }),
      transformResponse: (res: ApiResponse<Application>) => res.data,
      invalidatesTags: ['Application'],
    }),
    withdraw: build.mutation<Application, { id: number; reason?: string }>({
      query: ({ id, reason }) => ({ url: `/api/applications/${id}/withdraw`, method: 'PATCH', body: { reason } }),
      transformResponse: (res: ApiResponse<Application>) => res.data,
      invalidatesTags: ['Application'],
    }),
  }),
})

export const { useMyApplicationsQuery, useApplyMutation, useWithdrawMutation } = applicationsApi

/**
 * The candidate's application to one job, if any. Reads the newest 50 applications, which covers
 * any realistic candidate; the backend still refuses a second application either way.
 */
export function useMyApplicationFor(jobId: number, skip: boolean) {
  const { data, isLoading } = useMyApplicationsQuery({ page: 0, size: 50 }, { skip })
  return { application: data?.content.find((a) => a.jobId === jobId), isLoading }
}
