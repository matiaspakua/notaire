# Pin security-v1.0.4

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2547 |
| Use Case | CU-78 |
| Branch | `cursor/chore-security-v104-de2d` |
| Gate 1 status | passed |

## Why

The product session default is 12 hours. The security submodule still described 24 hours at `security-v1.0.3`. Tag `security-v1.0.4` records the 12 hour absolute lifetime and leaves the idle timeout unclaimed.

## What Changes

- Gitlink `security` moves to `f586a6dacb92eb28eca848e159807b7e54eb2191`.
- `AGENTS.md`, `README.md` and the multi-team contract name `security-v1.0.4`.
- A test fails if those docs or the gitlink go back to `security-v1.0.3`.

## Objetivo

Notaire consumes the tag that matches the code already on main.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Security is consumed by a published tag | #2514, #2547 | Changed pin |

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
- Configuration / `.env`: ninguna.
- Dependencies: ninguna. The gitlink changes.

### Write set

- `security` gitlink
- `AGENTS.md`
- `README.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `workspace/tests/test_security_pin.py`
- `CHANGELOG.md`
- `docs/openspec/changes/chore-security-v104/**`

### Architecture review

No ADR. `AGENTS.md` and `security` are owner paths. Merge only after required checks are green.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `AGENTS.md` | pin table |
| `README.md` | the same pin |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | the same pin |
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- An idle timeout.
- Changing product session code. That shipped in #2560.
