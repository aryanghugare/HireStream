import {
  createApi,
  fetchBaseQuery,
  type BaseQueryFn,
  type FetchArgs,
  type FetchBaseQueryError,
} from '@reduxjs/toolkit/query/react'
import type { RootState } from '@/app/store'
import { loggedOut } from '@/features/auth/authSlice'
import { API_URL } from '@/lib/config'
import type { ErrorResponse } from '@/types/api'

const rawBaseQuery = fetchBaseQuery({
  baseUrl: API_URL,
  timeout: 30_000,
  // Every call carries the token; the gateway checks it and tells the services who is calling.
  prepareHeaders: (headers, { getState }) => {
    const token = (getState() as RootState).auth.token
    if (token) headers.set('Authorization', `Bearer ${token}`)
    return headers
  },
})

/**
 * The session is over when the gateway rejects the token (401: expired or invalid) or the account
 * (403 "Account is suspended / deleted"). A 403 for a missing role is not a reason to sign out.
 */
function sessionEnded(error: FetchBaseQueryError): boolean {
  if (error.status === 401) return true
  const message = (error.data as Partial<ErrorResponse> | undefined)?.message ?? ''
  return error.status === 403 && /^Account /.test(message)
}

const baseQuery: BaseQueryFn<string | FetchArgs, unknown, FetchBaseQueryError> = async (args, api, extra) => {
  const result = await rawBaseQuery(args, api, extra)
  if (result.error && sessionEnded(result.error) && (api.getState() as RootState).auth.token) {
    api.dispatch(loggedOut())
  }
  return result
}

/**
 * One RTK Query API for the whole app. Each feature adds its endpoints with
 * baseApi.injectEndpoints(...) in its own file, so this file stays small.
 * RTK Query keeps the loading / error state and caches results, so pages need no
 * hand-written fetch code.
 */
export const baseApi = createApi({
  reducerPath: 'api',
  baseQuery,
  tagTypes: ['SavedJob', 'Application', 'Resume', 'Company', 'EmployerJob', 'Received', 'Admin', 'Metadata'],
  endpoints: () => ({}),
})
