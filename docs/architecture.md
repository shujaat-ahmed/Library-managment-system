# Architecture

## Runtime shape

The application uses Node's built-in HTTP server. It serves static files from `public/` and JSON endpoints under `/api/`. The browser uses native `fetch` and renders the library screens from API responses. No frontend or server framework is required.

```text
Browser (HTML/CSS/JS)
        │ same-origin JSON API
        ▼
HTTP server → API routes → domain services → JSON store
```

## Boundaries

- `server/api/routes.js` maps HTTP requests to operations, checks session and role, and returns JSON.
- `server/services/` owns sign-in and library operations such as copy counts, loan renewals, and reservation state.
- `server/domain/` owns shared errors and authorization checks.
- `server/infrastructure/store.js` serializes writes and atomically replaces `.data/library.json`, keeping the prior file as `.bak`.
- `public/` contains static browser assets only. It has no server-side template syntax.

## Identity and access

Sign-in uses an HTTP-only, same-site cookie with an in-memory session that expires after eight hours. Passwords for seeded and newly created accounts use PBKDF2-SHA-256. API routes enforce librarian/member roles on the server; client-side hiding is only a navigation convenience.

The local demo credentials are public by design. Change them before sharing a deployment. Production deployments should use HTTPS so the server sets secure cookies.

## Library rules

- A loan requires an active member and an available copy.
- Returning an active loan restores one available copy.
- A book cannot be removed while it has an active loan or waiting reservation.
- A loan can be renewed up to the configured limit if it is active and not overdue.
- A reservation is allowed only for a checked-out title; duplicate waiting holds are rejected.
- Member accounts with active loans cannot be removed.

Default policy: 14-day loans, 7-day renewals, two renewals maximum, three-day hold period, and $0.50 per overdue day. Current screens show overdue state; late-fee calculation can be added to member/loan details.
