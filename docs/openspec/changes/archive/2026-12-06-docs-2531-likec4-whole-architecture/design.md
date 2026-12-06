# Design — modelo LikeC4 completo

## Context

Notaire quedó partido en el producto y los submódulos `infra`, `security`, `framework/ai-sdlc` y `framework/repolens`, más el repo `matiaspakua/notaire-testing`. ADR-033 ya eligió LikeC4 y dejó un modelo en `docs/200-architecture/210-architecture-model` que alimenta Mermaid y `/architecture-model/`. Ese modelo no nombra el split ni los flujos pedidos (login con revocación, alta de gestión, archivo con carpeta en espera, PDF, bucle de la fábrica).

## Goals / Non-Goals

**Goals:**

- Un modelo en `architecture/likec4/` derivado de código, compose, Kustomize y docs de amenazas.
- Vistas de paisaje, contexto, contenedores, componentes, despliegue y flujos dinámicos, con `navigateTo` hacia los flujos.
- `likec4 validate`, exportación PNG y un chequeo de deriva sin dependencias de red. El CLI 1.60.0 no tiene exportación SVG.
- Publicar el sitio estático en GitHub Pages bajo `/architecture/`.

**Non-Goals:**

- Reemplazar el generador Mermaid de ADR-033 en este cambio.
- Afirmar el interior de un submódulo que este entorno no pudo clonar.

## Decisions

1. El modelo nuevo vive en `architecture/likec4/` y no mueve el de ADR-033. Así el generador Mermaid y `/architecture-model/` siguen igual, y el sitio gana una sección.
2. LikeC4 queda en `1.60.0`, la misma versión que ya valida el otro modelo y con más de dos semanas de publicada (2026-10-15).
3. La deriva compara `// trace: <ruta>` contra `workspace/modules.yaml` y los directorios de `application/usecase`, `adapter/in/web` y `frontend/src/core`. No llama a LikeC4, así el preflight puede correrla siempre.
4. `likec4 validate` corre en el preflight cuando el grupo `pages` está afectado. `architecture/` entra en ese grupo porque el sitio publica el modelo.
5. Los flujos son vistas `dynamic`, no `variant sequence`: LikeC4 1.60 rechaza actores anidados en la variante secuencia.
6. `navigateTo` solo apunta a vistas dinámicas. El lenguaje no resuelve una vista de elementos como destino.

## Riesgos / Trade-offs

- Dos modelos conviven hasta que alguien regenere el Mermaid desde este. El README del modelo viejo lo dice.
- Un paquete nuevo rompe el preflight hasta que se agrega su `// trace:`. Es el punto del chequeo.
- La exportación PNG/SVG necesita Chromium. El script está; el preflight no la exige.
- El submódulo de la fábrica no se pudo leer. Esos nodos llevan `todo` para no inventar el interior.

## Testing Strategy

- `architecture/likec4/scripts/drift-check.test.mjs`: una ruta ausente se informa, una traza indentada cuenta, el repo real no tiene faltantes, una vista ausente se informa.
- `npm run validate` en `architecture/likec4` compila el modelo.
- `python3 workspace/tests/test_preflight_affected.py` cubre que un cambio del modelo selecciona el grupo `pages` y que el preflight construye el sitio nuevo antes del chequeo de links.
- Vitest del sitio (`github-page`) cubre el mapa y que la ruta nueva está traducida.

## Regression Strategy

No cambia runtime del producto. La regresión es el preflight del grupo `pages`: typecheck, lint, Vitest, build, el modelo ADR-033 y el chequeo de links, más el modelo nuevo. `--all` agrega Playwright del sitio.

## Playwright Strategy

No hay UI de producto. `github-page/e2e/site.spec.ts` incluye `docs/architecture/code/`. `github-page/e2e/spanish-coverage.spec.ts` recorre las rutas traducidas, incluida esta. Corren con `preflight.sh --all` (y en el tag, `pages-ci.yml`).

## Deployment Strategy

`deploy-github-page.yml` (push a `main`) y `pages-ci.yml` (tag `v*` / `notaire-v*` o dispatch) instalan el modelo, corren `npm run check` y copian el sitio a `github-page/out/architecture` con base `/notaire/architecture/`. No hay migración ni flag.

## Rollback Strategy

Revertir el PR saca el directorio, el enlace y el paso de build. `/architecture-model/` no depende de este sitio. No hay datos que migrar.

## Migration Plan

No hay migración. El primer deploy después del merge publica `/architecture/`. Los `.puml` de arquitectura no se borran: el README dice que no son la fuente.

## Open Questions

Ninguna que bloquee. Un cambio posterior puede hacer que el generador Mermaid lea este modelo y retirar el duplicado de ADR-033.
