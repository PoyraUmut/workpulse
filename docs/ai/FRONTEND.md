# Frontend Architecture and UX

## Current implementation
React 19 + Vite 8 + React Router 7; Redux Toolkit, TanStack Query, Axios, React Hook Form, Tailwind, Lucide, Recharts and Sonner. Providers, guest/protected route wrappers, Login/Register pages, auth session and Axios interceptors exist. Session uses browser `sessionStorage`; explicit logout calls the server-side revocation endpoint before clearing local state. Dashboard displays active employees, present, pending leave, absent, recent activity and quick links. Employee, leave, attendance, shifts, payroll, branches, departments, documents, notifications, subscription/payment review and support have connected feature pages. Subscription payment history displays the approved billing period and the employee-count snapshot captured at period start (or indicates when a future period is awaiting capture). The notification inbox supports all/unread filters, mark-as-read and delete actions; the app header displays unread count. Document workspace supports employee self-upload and own-document access, manager direct-report access excluding contract/identity categories, and administrator organization-wide upload/list/delete. Employee editing supports primary department and branch selection. Admins can record termination date/reason, rehire an inactive employee with a new hire date/salary/organization assignment, send a fresh activation invitation, and view employment periods plus effective-dated branch/department/manager assignment timelines. Pre-V46 assignment data is shown as a marked legacy snapshot, not reconstructed history. CI runs Node regression tests, production build, route smoke checks, Playwright Chromium browser tests and lint. Browser scenarios mock API responses; they do not prove backend persistence or server-side authorization. Dedicated Vitest/React Testing Library component tests are not configured. Frontend is not in Compose.

## Target navigation
Role-aware: Overview; People (employees/branches/departments); Time (attendance/shifts/schedules/calendar); Leave (requests/balances/policies); Compensation (own summary or authorized administration); Documents; Reports/exports; Notifications; Organization settings; Subscription/support for Owner/Admin. Employee sees only own profile, shifts, attendance, leave, permitted documents, published pay summary and notifications.

## Dashboard
Fixed role-specific layout; no drag/drop.
- Owner: organization-wide operations, all branches and comparisons.
- Admin/HR: organization operations.
- Manager: explicitly assigned direct reports only; branch/department membership alone does not grant access.
- Employee: own next shift, attendance, leave, published pay summary and notifications.
Metrics use shared backend calculations; include pending requests, corrections, shift coverage, incomplete attendance and overtime where relevant.

## UX rules
Turkish UI, English identifiers; light theme, dark navy/anthracite navigation, light content and restrained accents. Responsive web; no native app in MVP. Clear loading/empty/validation/error/success states. Basic filters: date, branch, department, employee, status/type. No advanced universal search. Confirm destructive actions; never mask API errors with demo data.

## Onboarding
Resumable wizard: company/timezone/currency; branches (skip if single); departments (General fallback); work mode/standard schedule; optional shifts; leave policies; manager invitations; manual or spreadsheet employee entry. Persist progress and allow partial completion. Standard-hours customers are not forced through shift setup.

## Completion and security
A route/placeholder is not a feature. Completion includes API integration, states, permissions, responsive UI, validation and tests. UI visibility is not authorization. Vite env values are public. The current access-token session is stored in sessionStorage and refresh uses an HttpOnly cookie; the bounded MVP authentication scope is considered sufficient and must not be expanded without a concrete release-blocking defect. Verify HTTPS, exact CORS origins and secret configuration in the real deployment. Clear session on unauthorized response; do not silently retry sensitive mutations. Do not log credentials, tokens or personal data.

\n## Documents vertical slice\n- `/documents` is connected for Admin, Manager and Employee roles.\n- Employee uploads are bound to the authenticated employee on the server; the client does not choose an employee ID.\n- Admin can upload for active employees, list organization documents, download and delete. Manager can upload for direct reports, list/download their documents, and cannot select restricted Contract/Identity categories.\n- File type and size are validated by the API; the UI surfaces upload/list/download errors and empty/loading states.\n- Frontend unit and E2E tests are still not configured; verify these flows in a PostgreSQL + private object storage environment before production.\n

## Notifications vertical slice
- `/notifications` displays the authenticated user's notifications with all/unread filters, read state, mark-as-read and delete actions.
- Navbar unread count is refreshed every 60 seconds; notification list refreshes at the same interval.
- The backend owns notification visibility by user identity. The UI does not supply a target user for read/delete operations.
- Leave approval and rejection generate in-app notifications. A transactional email outbox exists for email workflows, including invitations; real SMTP provider delivery, retry/backoff and permanent-failure monitoring still require live verification. Push delivery and user notification preferences are not in the MVP.


## Subscription and payments
- Organization admins use `/subscription` to view trial/paid subscription state, submit monthly/yearly bank-transfer payment notices and review payment history.
- A payment notice includes plan code, period, amount, transfer reference and optional note. It remains pending until a platform Super Admin verifies and approves it.
- Super Admin uses `/platform/payments` to review pending payment notices and approve/reject them. Approval activates the paid subscription; the API remains the authorization boundary.
- Admins can schedule cancellation at the end of an active trial or paid period.
- Pricing catalog, bank account instructions and proof-of-transfer upload are not implemented yet.


## Expired subscription data export
- When the tenant subscription is EXPIRED or CANCELLED, the `/subscription` page displays a company data archive download action.
- The action downloads a streamed ZIP archive from the owner-only export endpoint. The backend checks both ADMIN role and the persisted organization-owner marker; the UI is not the security boundary.
- The archive contains CSV exports for organization structure, users, employees, leave and balance ledger, attendance and corrections, shifts, payroll and payroll periods, plus original uploaded documents.
- Only subscription management and the exact organization export API remain available after expiry; ordinary application APIs continue to be blocked.


## Support tickets
- Admin users can create organization support tickets, list their organization's tickets, open message history and reply.
- Platform Super Admin can review the cross-organization queue, read conversations, reply and update ticket status.
- The /support page adapts to the authenticated role. Employees and managers are directed to contact their organization administrator.
- Ticket data and message access are enforced by backend role checks and organization-scoped repository queries; hiding the navigation item is not the authorization boundary.


## Session revocation
- The logout action calls `POST /api/v1/auth/logout` before clearing the browser session.
- The backend increments the user's persisted token version, so all existing access tokens for that user are rejected on subsequent requests.
- If the network call fails, the frontend still clears its local session and informs the user that server-side revocation could not be confirmed.
