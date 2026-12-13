import { createSlice, type PayloadAction } from '@reduxjs/toolkit'
import type { AuthResponse, User, UserRole } from '@/types/user'

const STORAGE_KEY = 'hirestream.auth'

export interface AuthState {
  token: string | null
  /** When the token expires (ms since epoch); the backend says how long it is valid. */
  expiresAt: number | null
  user: User | null
}

const signedOut: AuthState = { token: null, expiresAt: null, user: null }

/**
 * The session survives a page reload: it is kept in localStorage. An expired one is dropped on load.
 * (localStorage is readable by any script on the page, so the app must not render untrusted HTML.)
 */
function loadSession(): AuthState {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? 'null') as AuthState | null
    if (saved?.token && saved.user && saved.expiresAt && saved.expiresAt > Date.now()) return saved
  } catch {
    // unreadable value: start signed out
  }
  localStorage.removeItem(STORAGE_KEY)
  return signedOut
}

export function saveSession(state: AuthState) {
  if (state.token) localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  else localStorage.removeItem(STORAGE_KEY)
}

const authSlice = createSlice({
  name: 'auth',
  initialState: loadSession,
  reducers: {
    loggedIn(_state, action: PayloadAction<AuthResponse>) {
      const { token, expiresInSeconds, user } = action.payload
      return { token, user, expiresAt: Date.now() + expiresInSeconds * 1000 }
    },
    /** Fresh copy of the user, e.g. from GET /api/users/me. */
    userLoaded(state, action: PayloadAction<User>) {
      if (state.token) state.user = action.payload
    },
    loggedOut() {
      return signedOut
    },
  },
})

export const { loggedIn, userLoaded, loggedOut } = authSlice.actions
export const authReducer = authSlice.reducer

/** Where each role lands after logging in. */
export function homePathFor(role: UserRole | undefined): string {
  switch (role) {
    case 'ROLE_EMPLOYER':
      return '/employer'
    case 'ROLE_ADMIN':
      return '/admin'
    default:
      return '/jobs'
  }
}
