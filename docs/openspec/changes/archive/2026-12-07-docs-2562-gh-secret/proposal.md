# Document NOTAIRE_GH_SECRET

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2562 |
| Use Case | CU-76 |
| Branch | `cursor/docs-gh-secret-de2d` |
| Gate 1 status | passed |

## Why

Cloud agents clone `draclab/ai_sdlc` and `draclab/repolens`. The credential for that host was unnamed in the agent docs, so a later run can print it or replace the `matiaspakua` insteadOf.

## What Changes

- `AGENTS.md` and the cloud environment checklist name `NOTAIRE_GH_SECRET` and the exact insteadOf scope: `https://github.com/draclab/` only.
- A unit test fails if either document drops the name or contains a token prefix.

## Objetivo

The value stays out of git. The `matiaspakua` insteadOf is left alone.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The PAT is only an insteadOf for draclab | owner instruction, #2562 | Made explicit |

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
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: no new key in `.env`. The variable is a Cloud secret.
- Dependencies: ninguna.

### Write set

- `AGENTS.md`
- `docs/300-development/304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md`
- `workspace/tests/test_draclab_checkout_secret.py`
- `CHANGELOG.md`
- `docs/openspec/changes/docs-2562-gh-secret/**`

### Architecture review

No ADR. `AGENTS.md` is an owner path. Merge only after required checks are green.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `AGENTS.md` | the insteadOf note |
| `docs/300-development/304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md` | the same note |
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Changing git config on a machine.
- Printing or rotating the token.
