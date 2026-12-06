# El alta de una escritura ligada a un folio valida la numeración

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2545 |
| Use Case | CU86 |
| Branch | `cursor/fix-2545-folio-numbering-de2d` |
| Gate 1 status | passed |

## Objetivo

`POST /api/v1/deeds` con `idFolio` guarda un número duplicado (HTTP 201). CU86 exige rechazarlo. El folio no llega a la validación porque el adaptador no copia `idFolio` antes de `save`.

## What Changes

- `DeedOpsAdapter.applyCommand` copia `command.idFolio()` al campo transitorio del deed antes de `deedService.save`.
- Test de unidad que falla si ese id es null en el argumento de `save`.
- No cambia el contrato OpenAPI: `idFolio` ya está en el body.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Un alta ligada a un folio no puede repetir el número del protocolo, año y escribano | CU86; spec `numeracion-escrituras` | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `numeracion-escrituras`: el alta con id de folio entra en la validación de duplicado antes de persistir.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | el adaptador de escrituras copia `idFolio` antes de guardar |
| `frontend` | no | el cliente ya envía `idFolio` |
| `frontend-swing` | no | retirado |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: `Deed.idFolio` sigue siendo `@Transient`. No hay columna nueva.
- Endpoints: `POST /api/v1/deeds` pasa a responder 409 en el duplicado con folio. No es un campo nuevo. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: no.
- Dependencies: no.

### Write set

- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/deed/DeedOpsAdapter.java`
- `backend-api/src/test/java/com/licensis/notaire/adapter/out/persistence/deed/DeedOpsAdapterStatusTest.java`
- `docs/openspec/changes/fix-2545-folio-numbering/**`
- `docs/openspec/specs/numeracion-escrituras/spec.md`
- `CHANGELOG.md`

### Architecture review

El caso de uso sigue en el servicio. El adaptador solo deja el dato que la validación ya sabe leer. No hace falta un ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/numeracion-escrituras/spec.md` | escenario del alta con folio |
| `CHANGELOG.md` | el 409 del duplicado en el alta |

## Out of Scope

- CU88 (asistente).
- k6 semanal.
- TS-0160 vive en `notaire-testing`. Este repo no lo edita. El preflight `--full` lo corre si el checkout de testing está presente.
