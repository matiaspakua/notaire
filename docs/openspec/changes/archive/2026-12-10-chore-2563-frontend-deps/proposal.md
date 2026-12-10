# Frontend minor and patch dependency updates

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2563 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `dependabot/npm_and_yarn/frontend/frontend-minor-patch-7311e12f52` |
| Gate 1 status | passed |

## Objetivo

Dependabot updated fourteen frontend packages. The branch had no OpenSpec change, so the local pull-request gate rejected it. This change records the bump and brings the branch onto current `main`.

## What Changes

- Keep the Dependabot updates in `frontend/package.json` and `frontend/package-lock.json`.
- Merge `main` into the Dependabot branch.
- Record the bump with `skip_specs: true`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A pull request carries an OpenSpec change or an owner exception | CONSTITUTION §12 | Made explicit |
| Minor and patch frontend updates do not change a product requirement | #2563 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`. Package versions only.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | yes | fourteen minor or patch dependency versions |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: the frontend minor-patch group listed on #2563

### Write set

- `frontend/package.json`
- `frontend/package-lock.json`
- `docs/openspec/changes/chore-2563-frontend-deps/**`

### Architecture review

No architecture change. No ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | n/a - dependency patch, not a user-visible product change |

## Out of Scope

- JVM heap (#2549), MFA policy (#1640), the license, and the kit pin (#2471).
