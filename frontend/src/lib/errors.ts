import type { FetchBaseQueryError } from '@reduxjs/toolkit/query'
import type { SerializedError } from '@reduxjs/toolkit'
import type { ErrorResponse } from '@/types/api'

type QueryError = FetchBaseQueryError | SerializedError | undefined

function isFetchError(error: QueryError): error is FetchBaseQueryError {
  return !!error && typeof error === 'object' && 'status' in error
}

/** The backend's ErrorResponse body, if the error came with one. */
export function errorBody(error: QueryError): ErrorResponse | undefined {
  if (!isFetchError(error) || typeof error.data !== 'object' || error.data === null) return undefined
  return 'message' in error.data ? (error.data as ErrorResponse) : undefined
}

/** A message that can be shown to the user for any failed API call. */
export function errorMessage(error: QueryError, fallback = 'Something went wrong, please try again'): string {
  if (!error) return fallback
  if (isFetchError(error)) {
    if (error.status === 'FETCH_ERROR') return 'Cannot reach the server. Is the backend running?'
    if (error.status === 'TIMEOUT_ERROR') return 'The server took too long to answer, please try again'
    return errorBody(error)?.message ?? fallback
  }
  return error.message ?? fallback
}

/** HTTP status of a failed call, if there was one. */
export function errorStatus(error: QueryError): number | undefined {
  return isFetchError(error) && typeof error.status === 'number' ? error.status : undefined
}
