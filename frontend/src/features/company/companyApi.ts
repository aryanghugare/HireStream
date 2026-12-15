import { baseApi } from '@/api/baseApi'
import type { ApiResponse } from '@/types/api'
import type { Company, CompanyRequest } from '@/types/company'

export const companyApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    /** The employer's own company; the backend answers 404 until they create one. */
    myCompany: build.query<Company, void>({
      query: () => '/api/companies/my',
      transformResponse: (res: ApiResponse<Company>) => res.data,
      providesTags: ['Company'],
    }),
    createCompany: build.mutation<Company, CompanyRequest>({
      query: (body) => ({ url: '/api/companies', method: 'POST', body }),
      transformResponse: (res: ApiResponse<Company>) => res.data,
      invalidatesTags: ['Company'],
    }),
    updateCompany: build.mutation<Company, CompanyRequest>({
      query: (body) => ({ url: '/api/companies/my', method: 'PUT', body }),
      transformResponse: (res: ApiResponse<Company>) => res.data,
      invalidatesTags: ['Company'],
    }),
  }),
})

export const { useMyCompanyQuery, useCreateCompanyMutation, useUpdateCompanyMutation } = companyApi
