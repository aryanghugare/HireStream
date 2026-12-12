/** Base URL of the API gateway (all backend calls go through it). */
export const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')
