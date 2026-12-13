import { baseApi } from '@/api/baseApi'
import type { ApiResponse } from '@/types/api'
import type { ResumeSummary } from '@/types/resume'

export const resumesApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    myResumes: build.query<ResumeSummary[], void>({
      query: () => '/api/resumes/my',
      transformResponse: (res: ApiResponse<ResumeSummary[]>) => res.data,
      providesTags: ['Resume'],
    }),
    /** A résumé with only a title and summary (the full editor comes later). The first one becomes the default. */
    createResume: build.mutation<{ id: number }, { title: string; summary?: string }>({
      query: (body) => ({ url: '/api/resumes', method: 'POST', body }),
      transformResponse: (res: ApiResponse<{ id: number }>) => res.data,
      invalidatesTags: ['Resume'],
    }),
  }),
})

export const { useMyResumesQuery, useCreateResumeMutation } = resumesApi
