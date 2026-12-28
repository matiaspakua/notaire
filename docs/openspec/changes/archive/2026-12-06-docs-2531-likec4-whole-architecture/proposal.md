# Modelo LikeC4 de toda la arquitectura

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2531 |
| Use Case | CU76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/docs-2531-likec4-architecture-915c` |
| Gate 1 status | passed |

## Objetivo

El modelo LikeC4 de ADR-033 no cubre el paisaje posterior al split ni los flujos que el código ya implementa. Hace falta un modelo generado desde el código, que se valide y se publique, para que los diagramas no se desactualicen a mano.

## What Changes

- Nuevo modelo LikeC4 en `architecture/likec4/`: paisaje, contexto, contenedores, componentes, despliegue, seguridad, pruebas, fábrica y cinco flujos dinámicos.
- CLI `likec4@1.60.0` fijado, con scripts de validación, sitio estático, exportación PNG y chequeo de deriva. Esta versión del CLI no exporta SVG.
- El preflight corre la deriva siempre y `likec4 validate` cuando el cambio toca el sitio o el modelo.
- GitHub Pages publica el sitio en `/architecture/` y lo enlaza desde la documentación técnica, en inglés y en español.
- Los diagramas PlantUML de arquitectura quedan apuntando a este modelo. El modelo de ADR-033 sigue generando sus copias Mermaid.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Los diagramas de arquitectura salen del modelo, no de un dibujo editado a mano | CU76, ADR-033 | Made explicit |
| Un módulo o paquete nuevo del código tiene que aparecer en el modelo | CU76 | New |
| Lo que el código no confirma se marca y no se presenta como hecho | CU76 | Made explicit |

## Capabilities

### New Capabilities

- `architecture-as-code`: el modelo LikeC4 del sistema completo, su validación y el chequeo de deriva contra módulos y paquetes.

### Modified Capabilities

- Ninguna. No cambia un requisito de un spec ya publicado.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | Solo se lee para trazar paquetes |
| `frontend` | no | Solo se lee para trazar contextos |
| `frontend-swing` | no | Retirado. No se modela como cliente vigente |
| `infra` / observability | no | Se lee el compose y Kustomize. No se edita el submódulo |
| CI/CD (`.github/workflows`) | yes | Pages CI y el deploy publican el sitio nuevo |
| `docs` | yes | Enlaces y el cambio OpenSpec |
| `github-page` | yes | Sección de arquitectura y build del sitio |
| `workspace` | yes | Preflight y el mapa de suites afectadas |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): ninguno.
- Configuration / `.env`: ninguno.
- Dependencies: `likec4@1.60.0` como devDependency del proyecto `architecture/likec4`, aislado del sitio (React 19.2).

### Write set

- `architecture/likec4/**`
- `docs/openspec/changes/docs-2531-likec4-whole-architecture/**`
- `docs/README.md`
- `docs/200-architecture/README.md`
- `docs/200-architecture/204-diagrams/README.md`
- `docs/200-architecture/210-architecture-model/README.md`
- `github-page/**`
- `.github/workflows/pages-ci.yml`
- `.github/workflows/deploy-github-page.yml`
- `workspace/sdlc/preflight.sh`
- `workspace/sdlc/preflight_affected.py`
- `workspace/tests/test_preflight_affected.py`

### Architecture review

Sigue ADR-033 (LikeC4 como modelo) y ADR-030 (hexágono). No hace falta un ADR nuevo: este cambio extiende el modelo a los repos del split y a los flujos, sin cambiar la decisión. El modelo de `210-architecture-model` se deja en su lugar porque todavía alimenta las copias Mermaid.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `architecture/likec4/README.md` | Cómo editar, previsualizar, validar y exportar, en español |
| `docs/README.md` | Enlace al modelo |
| `docs/200-architecture/README.md` | El modelo es la fuente de los diagramas vigentes |
| `docs/200-architecture/204-diagrams/README.md` | Los `.puml` de arquitectura apuntan al modelo nuevo |
| `docs/200-architecture/210-architecture-model/README.md` | Apunta al modelo completo y aclara que este folder sigue generando Mermaid |
| `CHANGELOG.md` | n/a. release-please arma el changelog desde los commits |

## Out of Scope

- Regenerar los bloques Mermaid del modelo ADR-033 desde este modelo nuevo.
- Reescribir el SAD ni archivar los `.puml` de dominio, casos de uso o secuencias por CU (ADR-027).
- Cambiar código de producto, esquema o contratos de API.
- Leer el interior de `draclab/ai_sdlc` y `draclab/repolens`: esos elementos quedan con etiqueta `todo`.
