> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. `pg_running && return 0` skipped the two `psql` statements that create the role and the database.

## Goals / Non-Goals

**Goals:** connect as the initdb superuser and always ensure role and database.

**Non-Goals:** no Docker path change. `start.sh` is a different issue.

## Decisions

- Non-root superuser is `id -un`, because that is the name `initdb -A trust` creates.
- Root keeps `postgres`, matching `su postgres` and `as_pg_user`.
- Alternative discarded: always `CREATE ROLE postgres`. That hides the real superuser and fails when the OS user is the only one.

## Riesgos / Trade-offs

- [An already-initialized data directory owned by another superuser] → the script connects as the account that ran initdb on this machine.
- [create role fails if the name exists with different options] → the select guards the create.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| role setup runs when the server is already up | unit | `workspace.tests.test_native_pg_roles` |
| connection uses the initdb superuser | unit | same |

- TDD: both tests failed before the edit (`pg_running && return 0` present, `pg_superuser` absent).
- Coverage impact: no Java.

## Regression Strategy

- Existing tests affected: `workspace.tests.test_native_stack` still passes.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `workspace/stack/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI surface.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: local native helper only.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: `bash workspace/stack/native.sh up` as a non-root user reaches role creation.

## Rollback Strategy

- Revert safe: yes.
- Database rollback: none. A created role stays; that is the desired local database.
- Data written under the new behavior after revert: the local `notaire` role.
- Blast radius if rollback is delayed: non-root native boots can start the API.
