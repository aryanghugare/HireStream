import { baseApi } from '@/api/baseApi'
import type { ApiResponse } from '@/types/api'
import type { PersonalInfo, Resume, ResumeSummary, ResumeTemplate, ResumeVisibility, SectionPath } from '@/types/resume'

export interface ResumeBasics {
  title: string
  summary?: string
  template?: ResumeTemplate
  visibility?: ResumeVisibility
}

/** Body of a section item: the fields differ per section, the backend validates them. */
export type SectionBody = Record<string, unknown>

export const resumesApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    myResumes: build.query<ResumeSummary[], void>({
      query: () => '/api/resumes/my',
      transformResponse: (res: ApiResponse<ResumeSummary[]>) => res.data,
      providesTags: ['Resume'],
    }),
    resume: build.query<Resume, number>({
      query: (id) => `/api/resumes/${id}`,
      transformResponse: (res: ApiResponse<Resume>) => res.data,
      providesTags: ['Resume'],
    }),
    /** The first résumé becomes the default automatically. */
    createResume: build.mutation<Resume, ResumeBasics>({
      query: (body) => ({ url: '/api/resumes', method: 'POST', body }),
      transformResponse: (res: ApiResponse<Resume>) => res.data,
      invalidatesTags: ['Resume'],
    }),
    updateResume: build.mutation<Resume, { id: number } & ResumeBasics>({
      query: ({ id, ...body }) => ({ url: `/api/resumes/${id}`, method: 'PUT', body }),
      transformResponse: (res: ApiResponse<Resume>) => res.data,
      invalidatesTags: ['Resume'],
    }),
    updatePersonalInfo: build.mutation<Resume, { id: number; info: Partial<PersonalInfo> }>({
      query: ({ id, info }) => ({ url: `/api/resumes/${id}/personal-info`, method: 'PUT', body: info }),
      transformResponse: (res: ApiResponse<Resume>) => res.data,
      invalidatesTags: ['Resume'],
    }),
    makeDefaultResume: build.mutation<Resume, number>({
      query: (id) => ({ url: `/api/resumes/${id}/default`, method: 'PATCH' }),
      transformResponse: (res: ApiResponse<Resume>) => res.data,
      invalidatesTags: ['Resume'],
    }),
    deleteResume: build.mutation<void, number>({
      query: (id) => ({ url: `/api/resumes/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Resume'],
    }),
    addSectionItem: build.mutation<unknown, { resumeId: number; section: SectionPath; body: SectionBody }>({
      query: ({ resumeId, section, body }) => ({ url: `/api/resumes/${resumeId}/${section}`, method: 'POST', body }),
      invalidatesTags: ['Resume'],
    }),
    updateSectionItem: build.mutation<unknown, { resumeId: number; section: SectionPath; id: number; body: SectionBody }>({
      query: ({ resumeId, section, id, body }) => ({ url: `/api/resumes/${resumeId}/${section}/${id}`, method: 'PUT', body }),
      invalidatesTags: ['Resume'],
    }),
    deleteSectionItem: build.mutation<void, { resumeId: number; section: SectionPath; id: number }>({
      query: ({ resumeId, section, id }) => ({ url: `/api/resumes/${resumeId}/${section}/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Resume'],
    }),
  }),
})

export const {
  useMyResumesQuery,
  useResumeQuery,
  useCreateResumeMutation,
  useUpdateResumeMutation,
  useUpdatePersonalInfoMutation,
  useMakeDefaultResumeMutation,
  useDeleteResumeMutation,
  useAddSectionItemMutation,
  useUpdateSectionItemMutation,
  useDeleteSectionItemMutation,
} = resumesApi
