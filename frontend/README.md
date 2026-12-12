# HireStream frontend

React app for HireStream. It talks only to the API gateway.

**Stack:** React 19, TypeScript, Vite, Tailwind CSS 4, shadcn/ui, Redux Toolkit (RTK Query for API calls), React Router, React Hook Form + Zod.

## Run
```bash
cp .env.example .env.local   # VITE_API_URL = gateway URL (default http://localhost:8080)
npm install
npm run dev                  # http://localhost:5173
```
The gateway allows `http://localhost:5173` by default (`CORS_ALLOWED_ORIGINS`).

## Scripts
| Command | What it does |
|---|---|
| `npm run dev` | Dev server with hot reload |
| `npm run build` | Type-check and build to `dist/` |
| `npm run lint` | Lint with oxlint |
| `npm run preview` | Serve the built app |

## Layout
| Folder | Contents |
|---|---|
| `src/app` | Store, typed hooks, routes |
| `src/api` | RTK Query base API; features inject their endpoints |
| `src/components/ui` | shadcn/ui components |
| `src/components/layout` | Page layout |
| `src/pages` | One component per page |
| `src/lib`, `src/types` | Config, error helpers, shared API types |
