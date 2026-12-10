# Guard node --test arguments

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2530 |
| Use Case | CU-76 |
| Branch | `fix/2530_pages-node-test-glob` |
| Gate 1 status | passed |

## Why

Pages CI on Node 22 failed because `node --test scripts/` passed a directory. Main already calls `node --test scripts/mermaid.test.mjs`. The guard that rejects a directory argument was still only on an unmerged branch, next to a redundant workflow edit and a stale plan note.

## What Changes

- Keep `workspace/tests/test_workflows_node_test_args.py`.
- Leave `pages-ci.yml` on the file argument that is already on main.
- Do not restore the plan note that claimed the step uses a glob.

## Objetivo

A later workflow edit cannot pass a directory to `node --test` without failing the guard.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| `node --test` gets files or globs, not a directory | #2530, Node 22 | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | the workflow line stays as on main |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `workspace/tests/test_workflows_node_test_args.py`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2530-node-test-args/**`

### Architecture review

No ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Replacing `scripts/mermaid.test.mjs` with a glob. Main already names the file.
