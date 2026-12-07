# Producción avisa si MFA queda en OPTIONAL

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #1640 |
| Use Case | CU-78 |
| Branch | `cursor/fix-1640-mfa-prod-warning-de2d` |
| Gate 1 status | passed |

## Why

A production deploy can stay on the upgrade-safe default `OPTIONAL` and never require a second factor. Operators need a startup warning and a written checklist that names `ENFORCE`, without changing the default that would lock out an unenrolled admin.

## Objetivo

ADR-032 deja el default en `OPTIONAL` para no encerrar al admin sin enrolamiento. El criterio de producción es `ENFORCE`. Hoy un despliegue de producción puede quedarse en `OPTIONAL` en silencio.

## What Changes

- `ProductionCredentialsGuard` escribe un warning si `ENVIRONMENT=production` y la política es `OPTIONAL` u `OFF`. No aborta el arranque.
- La guía de autenticación y el README de deploy dicen que el checklist de producción es `ENFORCE`.
- El default de `notaire.mfa.policy` no cambia.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| El default sigue OPTIONAL; producción debe poner ENFORCE | ADR-032 decision 8; comentario del owner en #1640 opción A | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | warning del guard |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna clave nueva.
- Dependencies: ninguna.

### Write set

- `backend-api/src/main/java/com/licensis/notaire/config/ProductionCredentialsGuard.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/ProductionCredentialsGuardTest.java`
- `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md`
- `docs/200-architecture/209-deployment/README.md`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-1640-mfa-prod-warning/**`

### Architecture review

Sigue ADR-032. No hay ADR nuevo.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md` | checklist ENFORCE |
| `docs/200-architecture/209-deployment/README.md` | la misma frase |
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Cambiar el default a `ENFORCE` (opción B). No hay camino de break-glass más allá de `OFF`.
