# Generated repo-facts blocks

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2505 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/docs-2505-repo-facts-de2d` |
| Gate 1 status | passed |

## Objetivo

The SAD and the test plan repeated suite counts, context counts and baseline sizes by hand, and those numbers drifted (the SAD still said 148 Vitest files and 107 Playwright specs). One generator writes a marked block, and `docs/verify.sh` fails when the block no longer matches the tree.

## What Changes

- Add `workspace/sdlc/repo_facts.py` and `workspace/sdlc/generate-repo-facts.py`.
- Put the same `<!-- repo-facts -->` block in the SAD §8.8 and in `TEST-PLAN.md`.
- Drop the November 2026 size column and the hardcoded R8 line count from the SAD.
- Run `docs/tests/test_repo_facts.py` from `docs/verify.sh`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Repeated counts in the SAD and the test plan come from the tree, not from a typed sentence | CU-76, #2505 | New |
| Playwright count uses vendored specs when present, otherwise `testing-fleet-facts.json` | #2515, #2505 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`. The change does not alter a product requirement.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | `docs/verify.sh` already runs in preflight |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none. The block reads the highest existing migration id.
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `workspace/sdlc/repo_facts.py`
- `workspace/sdlc/generate-repo-facts.py`
- `docs/tests/test_repo_facts.py`
- `docs/verify.sh`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/docs-2505-repo-facts/**`

### Architecture review

Follows the LikeC4 pattern: a marked block, a generator, a drift test. No ADR. The long inventory report stays uncommitted (#2117).

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/201-SAD/sad.md` | §8.8 holds the generated block; the typed size column is gone |
| `docs/300-development/303-testing/TEST-PLAN.md` | the same block, next to the pointer at `INVENTORY.md` |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- Regenerating `INVENTORY.md` on pull requests (#2117).
- Measuring worktree disk (#2504) or recording worker cost (#2506).
- Moving legacy packages (#2485, #2486).
