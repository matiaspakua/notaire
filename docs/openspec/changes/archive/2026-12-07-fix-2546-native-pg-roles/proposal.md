# native.sh crea el rol notaire aunque postgres ya esté arriba

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**.

| Field | Value |
|-------|-------|
| GitHub Issue | #2546 |
| Use Case | CU-76 |
| Branch | `cursor/fix-2546-native-pg-roles-de2d` |
| Gate 1 status | passed |

## Objetivo

En una cuenta que no es root, `initdb -A trust` crea un superusuario con el nombre del usuario del sistema. `pg_up` conectaba como `postgres` y, si el servidor ya estaba arriba, volvía sin crear el rol ni la base `notaire`.

## What Changes

- `pg_superuser` es `postgres` si el proceso es root y `id -un` si no.
- La creación del rol y de la base corre siempre, también cuando el servidor ya responde.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| El helper nativo deja usable la base `notaire` para el backend | CU-76; #2546 | Made explicit |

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
- Database (Flyway `V{n}`): no. El script crea el rol y la base vacía; Flyway sigue aplicando el esquema.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `workspace/stack/native.sh`
- `workspace/tests/test_native_pg_roles.py`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2546-native-pg-roles/**`

### Architecture review

Sigue el helper local de #1665. No hay ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | entrada en `[Unreleased]` |

## Out of Scope

- Cambiar la contraseña `notaire` del helper. Es la que ya usa el script para el stack local.
