import { baseApi } from '@/api/baseApi'
import { markdownToPlain } from '@/lib/format'
import type { ApiResponse } from '@/types/api'

interface AiText {
  content: string
  generatedAt: string
}

export const aiApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    /** Cover letter written by the AI from the real job and the candidate's own résumé. */
    draftCoverLetter: build.mutation<string, { jobId: number; resumeId: number; notes?: string }>({
      query: (body) => ({ url: '/api/ai/applications/cover-letter', method: 'POST', body }),
      transformResponse: (res: ApiResponse<AiText>) => markdownToPlain(res.data.content),
    }),
    /** Professional summary for a résumé, written from its own sections. */
    draftResumeSummary: build.mutation<string, { resumeId: number; targetJobTitle?: string }>({
      query: (body) => ({ url: '/api/ai/resume/summary', method: 'POST', body }),
      transformResponse: (res: ApiResponse<AiText>) => markdownToPlain(res.data.content),
    }),
    /** Job description from the title, level, type and skills the employer chose. */
    draftJobDescription: build.mutation<string, {
      title: string
      skills?: string[]
      experienceLevel?: string
      jobType?: string
      workMode?: string
      category?: string
    }>({
      query: (body) => ({ url: '/api/ai/jobs/description', method: 'POST', body }),
      transformResponse: (res: ApiResponse<AiText>) => markdownToPlain(res.data.content),
    }),
  }),
})

export const { useDraftCoverLetterMutation, useDraftResumeSummaryMutation, useDraftJobDescriptionMutation } = aiApi
