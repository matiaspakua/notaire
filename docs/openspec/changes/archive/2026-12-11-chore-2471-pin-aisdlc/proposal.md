# Pin the AI SDLC kit to the #2471 merge

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2471 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/chore-2471-pin-aisdlc-de2d` |
| Gate 1 status | passed |

## Objetivo

`draclab/ai_sdlc#20` is merged. Notaire still records kit `47d0f074` (1.2.0). The adopter must record `12d2690` (2.0.0), which includes the factory-metrics fix.

## What Changes

- Gitlink `framework/ai-sdlc` to `12d2690f6a70bd21aaea370173c0121d690a7f84`.
- The adoption test, the kit-adoption spec, and the living pin tables follow that commit and kit version 2.0.0.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The kit pin is the owner-approved main commit | CU-76, ai-sdlc-kit-adoption | Changed |
| Factory metrics read the run worktree | #2471 | Made explicit by consuming the kit commit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- `ai-sdlc-kit-adoption`: the pin moves from `47d0f074` (kit 1.2.0) to `12d2690` (kit 2.0.0).

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `framework/ai-sdlc` | yes | gitlink only |
| `github-page` | yes | pin text |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: the kit submodule commit

### Write set

- `framework/ai-sdlc`
- `workspace/tests/test_aisdlc_adoption.py`
- `workspace/modules.yaml`
- `github-page/lib/docs-content.ts`
- `AGENTS.md`, `README.md`, `CHANGELOG.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md`
- `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md`

### Architecture review

The adopter profile stays in `.aisdlc/aisdlc.toml`. `aisdlc doctor` and `aisdlc skills` already pass on this commit.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| Pin tables in AGENTS, README, the multi-team contract, the kit report, modules.yaml, the pages content | the new SHA and 2.0.0 |
| `CHANGELOG.md` | Unreleased pin line |

## Out of Scope

- Extracting more kit slices
- Changing GitHub settings
