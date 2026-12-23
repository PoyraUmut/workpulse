# Frontend Architecture and UX

## Current implementation
React 19 + Vite 8 + React Router 7; Redux Toolkit, TanStack Query, Axios, React Hook Form, Tailwind, Lucide, Recharts and Sonner. Providers, guest/protected route wrappers, Login/Register pages, auth session and Axios interceptors exist. Session uses browser `sessionStorage`. Dashboard displays active employees, present, pending leave, absent, recent activity and quick links. Employee and Leave routes render `FeatureUnavailablePage`; other core workflows incomplete. Scripts are dev/build/lint/preview; no dedicated Vitest/RTL/Playwright setup. Frontend is not in Compose.

## Target navigation
Role-aware: Overview; People (employees/branches/departments); Time (attendance/shifts/schedules/calendar); Leave (requests/balances/policies); Compensation (own summary or authorized administration); Documents; Reports/exports; Notifications; Organization settings; Subscription/support for Owner/Admin. Employee sees only own profile, shifts, attendance, leave, permitted documents, published pay summary and notifications.

## Dashboard
Fixed role-specific layout; no drag/drop.
- Owner: all branches and comparisons.
- Admin/HR: organization operations.
- Manager: assigned scope only.
- Employee: own next shift, attendance, leave, published pay summary and notifications.
Metrics use shared backend calculations; include pending requests, corrections, shift coverage, incomplete attendance and overtime where relevant.

## UX rules
Turkish UI, English identifiers; light theme, dark navy/anthracite navigation, light content and restrained accents. Responsive web; no native app in MVP. Clear loading/empty/validation/error/success states. Basic filters: date, branch, department, employee, status/type. No advanced universal search. Confirm destructive actions; never mask API errors with demo data.

## Onboarding
Resumable wizard: company/timezone/currency; branches (skip if single); departments (General fallback); work mode/standard schedule; optional shifts; leave policies; manager invitations; manual or spreadsheet employee entry. Persist progress and allow partial completion. Standard-hours customers are not forced through shift setup.

## Completion and security
A route/placeholder is not a feature. Completion includes API integration, states, permissions, responsive UI, validation and tests. UI visibility is not authorization. Vite env values are public. Current sessionStorage is not final security decision; evaluate HttpOnly cookie/session design before production. Clear session on unauthorized response; do not silently retry sensitive mutations. Do not log credentials, tokens or personal data.
