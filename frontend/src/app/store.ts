import { configureStore, createListenerMiddleware, isAnyOf } from '@reduxjs/toolkit'
import { baseApi } from '@/api/baseApi'
import { authReducer, loggedIn, loggedOut, saveSession, userLoaded } from '@/features/auth/authSlice'

const listeners = createListenerMiddleware()

// Keep the saved session in step with the store.
listeners.startListening({
  matcher: isAnyOf(loggedIn, userLoaded, loggedOut),
  effect: (_action, api) => saveSession((api.getState() as RootState).auth),
})

// After logging out nothing cached for the previous user may be shown to the next one.
listeners.startListening({
  actionCreator: loggedOut,
  effect: (_action, api) => {
    api.dispatch(baseApi.util.resetApiState())
  },
})

export const store = configureStore({
  reducer: {
    auth: authReducer,
    [baseApi.reducerPath]: baseApi.reducer,
  },
  middleware: (getDefault) => getDefault().prepend(listeners.middleware).concat(baseApi.middleware),
})

export type RootState = ReturnType<typeof store.getState>
export type AppDispatch = typeof store.dispatch
