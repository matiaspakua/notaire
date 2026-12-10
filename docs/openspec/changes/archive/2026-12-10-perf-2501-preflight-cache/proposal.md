# Cache preflight groups by content hash

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2501 |
| Use Case | CU-76 |
| Branch | `cursor/perf-2501-preflight-cache-de2d` |
| Gate 1 status | passed |

## Why

A new commit re-runs every suite group the branch touches, even when that group's files did not change. A docs follow-up was re-running the Pages build.

## What Changes

- Each group's result is keyed by `git ls-tree` of its prefixes plus the preflight scripts.
- A group whose hash passed in the same or a stronger mode is skipped and reported as cached.
- `--all` does not read the cache.
- A weaker pass does not satisfy `--full`.

## Objetivo

Repeat runs skip unchanged groups.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Unchanged group hash skips the suite | #2501, CU-76 | New |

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
| CI/CD (`.github/workflows`) | no | local preflight only |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `workspace/sdlc/preflight_group_cache.py`
- `workspace/sdlc/preflight.sh`
- `workspace/tests/test_preflight_group_cache.py`
- `CHANGELOG.md`
- `docs/openspec/changes/perf-2501-preflight-cache/**`

### Architecture review

No ADR. `preflight.sh` is an owner path. Merge only after required checks are green.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Caching the process self-tests. They are not a suite group.
