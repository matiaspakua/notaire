# The backup check leaves no copy of the office's data behind, however it ends

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan is the change record
> [`../backup-check-leaves-no-copy.md`](../../backup-check-leaves-no-copy.md)
> (factory intent NOTA-20).

| Field | Value |
|-------|-------|
| GitHub Issue | #2632 |
| Use Case | CU75 – Database Management and Migrations |
| Branch | `factory/NOTA-20` |
| Gate 1 status | passed |

## Objetivo

The backup check can leave a full copy of the office database when it fails or is interrupted. After this change the check leaves no copy, however it ends, and Notaire names the infrastructure version that carries that correction.

## What Changes

- The infrastructure backup check pipes the dump into the restore, removes the test database on every ending, and refuses a second check while one is running.
- A document check fails when README, the multi-team contract or the public page names another infrastructure version than `AGENTS.md`.
- The permanent specification `system-infrastructure-contract` gains one requirement: the backup check leaves no copy of the office's data, however it ends.
- `CHANGELOG.md` records the correction under Security, Refs #2632.
- The `infra` pointer and the six places that name the version move together in a later commit by a person.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The backup check leaves no copy of the office's data, however it ends | #2632, CU75 | New |
| Every current document names the infrastructure version that `AGENTS.md` names | #2632, CU75 | New |

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `system-infrastructure-contract`: the backup check leaves no copy of the office's data, however it ends.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | yes | backup check, operation guide, CI |
| CI/CD (`.github/workflows`) | yes | `REQUIRE_DOCKER=1` on the infrastructure verify step |
| `docs` | yes | specification, OpenSpec change, version check, changelog |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `infra`
- `infra/**`
- `AGENTS.md`
- `README.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`
- `docs/tests/test_fleet_pins_match_submodules.py`
- `docs/openspec/specs/system-infrastructure-contract/spec.md`
- `docs/openspec/changes/backup-check-leaves-no-copy.md`
- `docs/openspec/changes/fix-2632-backup-check-leaves-no-copy/**`
- `docs/openspec/changes/archive/*-fix-2632-backup-check-leaves-no-copy/**`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `CHANGELOG.md`

### Architecture review

No product architecture change and no ADR. The check stays one operator script. The decision is recorded in the infrastructure change record.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/system-infrastructure-contract/spec.md` | New requirement: the backup check leaves no copy |
| `CHANGELOG.md` | Security entry, Refs #2632 |
| `AGENTS.md`, `README.md`, `MULTI-TEAM-CONTRACT.md`, `docs-content.ts` | Name `infra-v1.1.2` after a person moves the pointer |

## Out of Scope

- Daily encrypted backups and recovery on an empty server (NOTA-12)
- Changing the restart exercise or how recovery times are measured
- Erasing disk blocks so deleted data cannot be recovered
- Any change to the application, its screens, its API or its schema
- Comparing every table after the restore
