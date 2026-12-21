# Storage and backup

## JSON file

First launch creates `.data/library.json` with version, ID counters, loan policy, books, members, loans, and reservations. Writes run in a queue, write to a temporary file, then rename into place. Before replacement, the previous file is copied to `.data/library.json.bak`.

Both data files are ignored by Git. Stop the server before manual edits. Keep a separate copy of `.data/` for backups; the `.bak` copy protects only against the immediately previous write.

If the primary JSON file is malformed, startup stops with its path and parse error rather than silently replacing library records. Restore the backup by copying `library.json.bak` to `library.json` while the server is stopped.

## Existing H2 project

This checkout did not contain a `data/` directory or H2 database file when the Java backend was removed. The new server therefore seeds fresh demo data. Existing Spring BCrypt password hashes cannot be checked by the built-in Node crypto APIs; importing an H2 database would need a separately exported data bundle and an explicit password-reset or compatible hashing migration step. No existing records were available to migrate in this checkout.
