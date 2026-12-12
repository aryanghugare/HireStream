// Shapes shared by every backend service (see common-lib in the backend).

/** Wrapper of every successful response: { success, message, data, timestamp }. */
export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
  timestamp: string
}

/** One page of a list. page is 0-based. */
export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

/** Body of every error response. fieldErrors only for validation failures. */
export interface ErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
  fieldErrors?: Record<string, string>
}
