import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { errorBody } from './errors'

/**
 * Puts the backend's validation messages (ErrorResponse.fieldErrors) on the matching form fields.
 * Returns true if at least one field got a message.
 */
export function applyServerFieldErrors<T extends FieldValues>(
  error: Parameters<typeof errorBody>[0],
  setError: UseFormSetError<T>,
  fields: readonly Path<T>[],
): boolean {
  const fieldErrors = errorBody(error)?.fieldErrors ?? {}
  let applied = false
  for (const field of fields) {
    const message = fieldErrors[field]
    if (message) {
      setError(field, { type: 'server', message })
      applied = true
    }
  }
  return applied
}

/** Only same-site paths are followed after login (no "?from=https://evil.example"). */
export function safeRedirect(from: string | null): string | null {
  return from && from.startsWith('/') && !from.startsWith('//') ? from : null
}
