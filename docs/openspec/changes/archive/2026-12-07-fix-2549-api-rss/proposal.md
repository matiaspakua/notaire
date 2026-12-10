# Menos RSS en la imagen de la API

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2549 |
| Use Case | CU-74 |
| Branch | `cursor/fix-2549-api-rss-de2d` |
| Gate 1 status | passed |

## Why

The API container limit is 1 GiB. With G1 and `MaxRAMPercentage=70` the process sat near the top of that limit while idle. CU74 names 300 MB. This change records a smaller JVM budget that still served the k6 smoke.

## What Changes

- The runtime image uses Serial GC, `MaxRAMPercentage=30`, `MaxMetaspaceSize=192m`, `ReservedCodeCacheSize=64m` and `Xms64m`.
- A test locks those flags and rejects G1 in the runner stage.
- The container limit stays 1 GiB. CU74 is not rewritten. 300 MB was not reached.

## Objetivo

Lower the resident set without failing the smoke profile.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The API should fit a small container | CU-74, #2549 | Changed JVM flags only |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | Dockerfile flags |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `backend-api/Dockerfile`
- `workspace/tests/test_backend_image_jvm.py`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2549-api-rss/**`

### Architecture review

No ADR. The compose memory limit is unchanged.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Rewriting CU74 or moving the 300 MB line.
- Changing the 1 GiB compose limit.
- `MaxRAMPercentage=20`: login responses were dropped.
