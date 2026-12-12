import { baseApi } from '@/api/baseApi'
import type { ApiResponse } from '@/types/api'
import type { AuthResponse, User, UserRole } from '@/types/user'
import { loggedIn, loggedOut, userLoaded } from './authSlice'

export interface LoginRequest {
  email: string
  password: string
}

export interface SignupRequest {
  fullName: string
  email: string
  password: string
  phone?: string
  role: Exclude<UserRole, 'ROLE_ADMIN'>
}

export const authApi = baseApi.injectEndpoints({
  endpoints: (build) => ({
    login: build.mutation<AuthResponse, LoginRequest>({
      query: (body) => ({ url: '/auth/login', method: 'POST', body }),
      transformResponse: (res: ApiResponse<AuthResponse>) => res.data,
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        const { data } = await queryFulfilled.catch(() => ({ data: null }))
        if (data) dispatch(loggedIn(data))
      },
    }),
    signup: build.mutation<AuthResponse, SignupRequest>({
      query: (body) => ({ url: '/auth/signup', method: 'POST', body }),
      transformResponse: (res: ApiResponse<AuthResponse>) => res.data,
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        const { data } = await queryFulfilled.catch(() => ({ data: null }))
        if (data) dispatch(loggedIn(data))   // signing up also signs in
      },
    }),
    /** The signed-in user, fresh from the server. Also proves the saved token still works. */
    me: build.query<User, void>({
      query: () => '/api/users/me',
      transformResponse: (res: ApiResponse<User>) => res.data,
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          const { data } = await queryFulfilled
          dispatch(userLoaded(data))
        } catch (e) {
          // 404 = the account was deleted (the gateway may not know yet: it caches status for 30s)
          if ((e as { error?: { status?: unknown } }).error?.status === 404) dispatch(loggedOut())
        }
      },
    }),
  }),
})

export const { useLoginMutation, useSignupMutation, useMeQuery } = authApi
