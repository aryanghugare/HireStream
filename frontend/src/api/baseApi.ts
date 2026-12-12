import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react'
import { API_URL } from '@/lib/config'

/**
 * One RTK Query API for the whole app. Each feature adds its endpoints with
 * baseApi.injectEndpoints(...) in its own file, so this file stays small.
 * RTK Query keeps the loading / error state and caches results, so pages need no
 * hand-written fetch code.
 */
export const baseApi = createApi({
  reducerPath: 'api',
  baseQuery: fetchBaseQuery({ baseUrl: API_URL, timeout: 30_000 }),
  tagTypes: [],
  endpoints: () => ({}),
})
