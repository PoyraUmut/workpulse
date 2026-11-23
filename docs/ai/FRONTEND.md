# Frontend Context

## Stack and entry points

The frontend is a Vite application using React 19. It declares React Router 7, Redux Toolkit, React Query, Axios, React Hook Form, Tailwind CSS, and related UI dependencies. The entry point is `frontend/src/main.jsx`.

`AppProviders` composes the Redux provider, React Query provider, and router provider. `App.jsx` is currently a simple placeholder rather than the active application shell.

## Current routes

The router currently exposes only the authentication flow:

| Route | Component | Current behavior |
| --- | --- | --- |
| `/` | redirect | Redirects to `/login`. |
| `/login` | `LoginPage` | Contains the React Hook Form login form. |
| `/register` | `RegisterPage` | Exists in the current worktree as a partial registration UI. |

There are no implemented routes yet for dashboard, employees, departments, leave, attendance, payroll, documents, administration, or reports.

## Authentication integration

`authApi` calls `POST /api/v1/auth/login`; `authService` wraps that call; `useLogin` exposes a React Query mutation; `LoginForm` invokes it. At the current snapshot, the success and error callbacks log to the browser console. They do not persist the access token, update durable auth state, redirect to an authenticated route, or attach a bearer token to later requests.

`axios.js` reads the API base URL from `VITE_API_URL` and sets JSON content headers. It has no request interceptor for `Authorization`, response interceptor for unauthorized requests, retry policy, or centralized error mapping.

## Environment and development coupling

The frontend expects a Vite-prefixed `VITE_API_URL`. Docker Compose currently points the backend container's `env_file` to `../frontend/.env`, while older root-level documentation refers to a root `.env`. Treat the compose location as the runtime configuration and reconcile documentation only after deciding the intended deployment layout.

The backend CORS configuration allows `http://localhost:5173` with credentials. Keep that origin synchronized with Vite development configuration when changing local ports.

## Gaps to preserve in planning

- There is no protected-route mechanism.
- There is no token storage or logout flow.
- There are no feature API modules beyond login.
- The backend has both `/auth/register` and a newer `/onboarding` endpoint, but the frontend registration flow must be aligned deliberately with the chosen backend contract.
- Backend onboarding is not currently public under the security matcher; a frontend call to it would receive authentication enforcement until backend policy changes.

These are current-state observations, not a request to alter behavior. See [ROADMAP.md](ROADMAP.md) for suggested sequencing.

