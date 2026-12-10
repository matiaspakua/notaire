# One command finishes an OpenSpec change

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2503 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/chore-2503-finish-change-de2d` |
| Gate 1 status | passed |

## Objetivo

Closing a change was four manual steps, and a missed step left ADR-033 pointing at a folder that had moved. One command validates, archives, lints, and commits, and it refuses a link to the change that does not resolve.

## What Changes

- Add `workspace/sdlc/finish_openspec_change.py`.
- Name that command in `CONSTITUTION-AGENT-CARD.md` and `.claude/rules/ai-agent-workflow.md`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A pull request archives the OpenSpec change it implements | CONSTITUTION, #1623 | Made explicit |
| A link that names the change and does not resolve blocks the archive commit | #2503 | New |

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
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none. The command calls the OpenSpec CLI and `markdownlint-cli2` already used by the pipeline.

### Write set

- `workspace/sdlc/finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change.py`
- `CONSTITUTION-AGENT-CARD.md`
- `.claude/rules/ai-agent-workflow.md`
- `docs/openspec/changes/chore-2503-finish-change/**`

### Architecture review

A workspace script, not a kit release. No ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CONSTITUTION-AGENT-CARD.md` | step 6 names the command |
| `.claude/rules/ai-agent-workflow.md` | the archive row names the command |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- Shared `node_modules` for worktrees (#2504).
- Generated count blocks (#2505).
- Routing slices to a cheap worker (#2506).
