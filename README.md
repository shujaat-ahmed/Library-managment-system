# Athenaeum Library

Library catalogue and lending desk built with HTML, CSS, browser JavaScript, and a JavaScript server. No framework or runtime package dependencies required.

## Requirements

- Node.js 20 or newer

## Run locally

```powershell
npm start
```

Open <http://localhost:3000>. The server creates `.data/library.json` and seeds sample library records on first run. Set `PORT` to use another port.

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Librarian | `librarian@athenaeum.edu` | `librarian123` |
| Member | `claire.bennett@athenaeum.edu` | `member123` |

Other seeded members use `member123`.

## Project map

```text
.
├── docs/                       Architecture, API, and storage notes
├── public/                     Browser-delivered application
│   ├── assets/css/             Responsive styles
│   └── assets/js/              Browser interactions and rendering
├── server/                     JavaScript HTTP application
│   ├── api/                    Request routing and authorization
│   ├── domain/                 Shared errors and access rules
│   ├── infrastructure/         JSON file storage
│   └── services/               Authentication seed and library rules
├── .data/                      Generated JSON records and backup (ignored)
└── package.json                Runtime scripts and Node requirement
```

## Main workflows

- Browse, search, filter, sort, add, edit, and remove books.
- Manage member accounts and librarian/member roles.
- Create, renew, and return loans; track overdue loans.
- Place and cancel reservations.
- Members can review their own loans and reservations.

See [architecture](docs/architecture.md), [API reference](docs/api.md), and [storage and backup](docs/storage.md).

## Checks

```powershell
npm run check
```

This checks JavaScript syntax for the server entry points and browser app.
