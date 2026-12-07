# Matriz de autorización por módulo

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2006 |
| Use Case | CU-78 |
| Branch | `cursor/test-2006-authz-matrix-de2d` |
| Gate 1 status | passed |

## Why

`RoleModuleAuthorizationFilter` already denies a caller who lacks the module of the path. The integration tests covered two payment cases. A new module could land without an allow and a deny.

## What Changes

- `ModuleAuthorizationMatrixIntegrationTest` walks every module declared by `ApiModulePathRegistry`.
- For each module, one caller who holds it gets 200 and one caller of the same user type whose grants omit it gets 403.
- An `ESCRIBANO` who holds every module still gets 403 on users, roles and the audit log (SR-16).
- An anonymous call to `/api/v1/people` stays 401.
- The class comment states that cross-notary IDOR is excluded by deployment (ADR-029), not by an object-level check. The test plants no second tenant and no production credential.

## Objetivo

The matrix is derived from the registry. Adding a module key without a row fails the consistency test.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Each module has an allow and a deny | #2006, ADR-029 | Made explicit |
| Escribano is not an administrator | SR-16, #1638 | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`. No production behavior change.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | integration test only |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `backend-api/src/test/java/com/licensis/notaire/integration/ModuleAuthorizationMatrixIntegrationTest.java`
- `CHANGELOG.md`
- `docs/openspec/changes/test-2006-authz-matrix/**`

### Architecture review

No new ADR. ADR-029 stands.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- A second notary office or an object-level IDOR check.
- Changing grants or `SecurityAndCorsConfig`.
