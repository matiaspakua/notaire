# Protocol numbers upgrade (V56)

Issue #2614. ADR-041.

Before the upgrade, run the read-only check:

```bash
psql "$DATABASE_URL" -f backend-api/tools/check-protocol-numbers.sql
```

If it lists rows, stop. This change does not renumber or correct duplicates. Correct them outside this upgrade, then run the check again.

Confirm the database allows the extension:

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;
```

Apply Flyway through V56 outside office hours. The migration locks `deeds`, `folios` and `folio_types` against writes while it runs. If duplicates remain, it stops with `V56 aborted` and a list of every duplicated row, and leaves schema and data as they were.

The previous application images run on the new schema, because the trigger fills the new columns. `R56__protocol_number_rules.sql` is needed only to remove the rules. It keeps every row.
