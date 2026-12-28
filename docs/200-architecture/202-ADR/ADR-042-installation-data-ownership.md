# ADR-042: Installation data ownership

- Status: Accepted
- Date: 2026-12-28
- Issue: #2612
- Scope: Development and production Compose installations, start, stop and reset

## Context

Deeds, folios, payments and the audit trail live in one database. `workspace/stack/start.sh` removed the data volumes on every start. Development and production share container names and, in a folder named `notaire`, the same project and volume. An operator who followed the recovery steps could erase an office's data. There is no automated backup yet (#256).

## Decision

Ownership is read from Docker itself. `workspace/stack/installation.sh` is the one library. A start keeps the data. `--reset` is the only stack option that erases it, and only when the data volume carries `notaire.installation=development` and nothing says production. Production is marked by `P_production_marker` from `docker-compose.prod.yml`. Doubt refuses. A Docker error is never read as "no installation".

What must always hold:

1. No stack script removes a volume without `--reset`.
2. A reset removes only volumes of its own project, and only when the data volume carries the development label and nothing says production.
3. A refusal changes nothing: no container, no volume, no `.env`.
4. A Docker error is never read as "no installation".

## Options weighed

| Option | Why it was not chosen |
|---|---|
| `name: notaire` in `docker-compose.prod.yml` | renames the production of every office in another folder, which would then start empty |
| A confirmation prompt | gates cannot answer it, and people answer yes |
| Another project or volume name | the scope forbids renaming production |
| `labels:` on the volume in the compose files | Compose then offers to recreate volumes that hold data |
| A file in the checkout, or `ENVIRONMENT` in `.env` | a second checkout or a copied `.env` does not say whose the volume is |
| Treat an unlabelled volume as development | every production volume of today is unlabelled |
| An option to adopt or force | it would be a second way to erase |

## Consequences

- Every start keeps existing data and names the volume.
- Gates that need an empty database ask for `--reset` themselves.
- A development volume created before this change cannot be told from an office's, so the reset refuses it until a person erases it once.
- Production stays recognisable when only its data volume is left, once the marker exists. Until the next production `up`, an unlabelled volume with no marker is unknown and is not touched.
- The next production `up` recreates the Postgres container once, because its definition gains the marker. The data volume is the same.
