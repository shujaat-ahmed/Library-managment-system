# API reference

All request and response bodies use JSON. Session cookie is sent automatically by same-origin browser requests. Errors return `{ "error": "message" }` with an HTTP status.

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/api/session` | Public | Current signed-in user or `null` |
| POST | `/api/auth/login` | Public | Sign in with email and password |
| POST | `/api/auth/logout` | Public | Clear current session |
| GET | `/api/bootstrap` | Signed in | Role-filtered dashboard data and policy |
| GET | `/api/books?q=&category=&availability=&sort=` | Public | Search and filter catalogue |
| POST | `/api/books` | Librarian | Create book |
| PUT / DELETE | `/api/books/:id` | Librarian | Update or remove book |
| GET | `/api/members?q=&status=` | Librarian | Search member accounts |
| GET | `/api/active-members` | Librarian | Members eligible for loans and holds |
| POST | `/api/members` | Librarian | Create member account |
| PUT / DELETE | `/api/members/:id` | Librarian | Update or remove member |
| POST | `/api/loans` | Librarian | Check out a book |
| POST | `/api/loans/:id/return` | Librarian | Record a return |
| POST | `/api/loans/:id/renew` | Librarian or owner | Renew active loan |
| POST | `/api/reservations` | Signed in | Place a reservation |
| POST | `/api/reservations/:id/cancel` | Librarian or owner | Cancel waiting reservation |

Book and member form values are validated in server services. Book records expose IDs, catalogue metadata, copy counts, and accent color. Member responses omit password hashes.
