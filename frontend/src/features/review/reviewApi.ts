import { baseApi } from '@/api/baseApi'
import type { ApiResponse, PageResponse } from '@/types/api'
import type {
  AiShortlistStatus,
  ApplicationNote,
  ApplicationStatus,
  ReceivedApplication,
  Screening,
} from '@/types/application'
import type { Resume } from '@/types/resume'

export interface ReceivedFilters {
  jobId?: number
  status?: ApplicationStatus
  starred?: boolean
  aiStatus?: AiShortlistStatus
  sort?: 'NEWEST' | 'AI_SCORE'
  page?: number
  size?: number
}

/** Applications received by the signed-in employer, and the review actions on them. */
export const reviewApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    received: build.query<PageResponse<ReceivedApplication>, ReceivedFilters>({
      query: ({ page = 0, size = 20, ...filters }) => ({
        url: '/api/applications/received',
        params: { page, size, ...Object.fromEntries(Object.entries(filters).filter(([, v]) => v !== undefined)) },
      }),
      transformResponse: (res: ApiResponse<PageResponse<ReceivedApplication>>) => res.data,
      providesTags: ['Received'],
    }),
    receivedOne: build.query<ReceivedApplication, number>({
      query: (id) => `/api/applications/received/${id}`,
      transformResponse: (res: ApiResponse<ReceivedApplication>) => res.data,
      providesTags: ['Received'],
    }),
    /** 404 until the background screening after "apply" has finished (or if it failed). */
    screening: build.query<Screening, number>({
      query: (id) => `/api/applications/received/${id}/screening`,
      transformResponse: (res: ApiResponse<Screening>) => res.data,
      providesTags: ['Received'],
    }),
    rescreen: build.mutation<Screening, number>({
      query: (id) => ({ url: `/api/applications/received/${id}/screening`, method: 'POST' }),
      transformResponse: (res: ApiResponse<Screening>) => res.data,
      invalidatesTags: ['Received'],
    }),
    /** The résumé exactly as it was when the candidate applied. */
    receivedResume: build.query<Resume, number>({
      query: (id) => `/api/applications/received/${id}/resume`,
      transformResponse: (res: ApiResponse<Resume>) => res.data,
    }),
    changeStatus: build.mutation<ReceivedApplication, { id: number; status: ApplicationStatus; message?: string }>({
      query: ({ id, ...body }) => ({ url: `/api/applications/received/${id}/status`, method: 'PATCH', body }),
      transformResponse: (res: ApiResponse<ReceivedApplication>) => res.data,
      invalidatesTags: ['Received'],
    }),
    toggleStar: build.mutation<ReceivedApplication, number>({
      query: (id) => ({ url: `/api/applications/received/${id}/star`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<ReceivedApplication>) => res.data,
      invalidatesTags: ['Received'],
    }),
    notes: build.query<ApplicationNote[], number>({
      query: (id) => `/api/applications/received/${id}/notes`,
      transformResponse: (res: ApiResponse<ApplicationNote[]>) => res.data,
      providesTags: ['Received'],
    }),
    addNote: build.mutation<ApplicationNote, { id: number; content: string }>({
      query: ({ id, content }) => ({ url: `/api/applications/received/${id}/notes`, method: 'POST', body: { content } }),
      transformResponse: (res: ApiResponse<ApplicationNote>) => res.data,
      invalidatesTags: ['Received'],
    }),
  }),
})

export const {
  useReceivedQuery,
  useReceivedOneQuery,
  useScreeningQuery,
  useRescreenMutation,
  useReceivedResumeQuery,
  useChangeStatusMutation,
  useToggleStarMutation,
  useNotesQuery,
  useAddNoteMutation,
} = reviewApi
