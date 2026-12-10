# La sesión por defecto dura 12 horas

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2547 |
| Use Case | CU-78 |
| Branch | `cursor/fix-2547-session-12h-de2d` |
| Gate 1 status | passed |

## Objetivo

ASVS 3.3.2 nivel 2 pide reautenticación a las 12 horas. El JWT y la cookie duraban 24 horas.

## What Changes

- Default `jwt.expiration-ms` = 43200000.
- Default `auth.cookie.max-age-seconds` = 43200.
- La guía de autenticación y `.env.example` dicen 12 horas.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| La vida absoluta de la sesión por defecto es 12 horas | CU-78; ASVS 3.3.2; #2547 | Changed |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`. No hay un requisito OpenSpec que fije 24 horas.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | defaults de JWT y cookie |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia. El token expira antes.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: `JWT_EXPIRATION_MS` y `AUTH_COOKIE_MAX_AGE_SECONDS` documentados en `.env.example`. Quien ya los exporta no cambia.
- Dependencies: ninguna.

### Write set

- `backend-api/src/main/resources/application.properties`
- `backend-api/src/main/java/com/licensis/notaire/config/JwtTokenService.java`
- `backend-api/src/main/java/com/licensis/notaire/config/AuthCookieService.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/SessionLifetimeDefaultsTest.java`
- `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md`
- `.env.example`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2547-session-12h/**`

### Architecture review

No hay ADR. Logout sigue revocando el token.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md` | 12 horas |
| `.env.example` | los dos overrides |
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Timeout por inactividad de 30 minutos. El criterio del issue pide la vida absoluta de 12 horas o una dispensa.
- Actualizar `security/docs/FINDINGS.md` y `ASVS-L2.md`: viven en el submódulo y en el pin publicado todavía dicen 24 horas. Eso es un release de notaire-security, no este PR.
