# Tasks

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2531 abierto, con CU76
- [x] 1.2 Propuesta, diseño, spec, tareas y trazabilidad completos
- [x] 1.3 `openspec validate --strict` y `validate-sdlc-plan.sh` en verde

## 2. Crear branch

- [x] 2.1 Branch `cursor/docs-2531-likec4-architecture-915c` desde `main`, publicado

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 `drift-check.test.mjs` cubre una ruta ausente, una traza indentada, el árbol real y una vista ausente
- [x] 3.2 El test del árbol real falló antes de agregar `// trace: testing` y queda en verde con el modelo
- [x] 3.3 `test_preflight_affected.py` exige el grupo `pages` y el build del sitio nuevo

## 4. Implementación

- [x] 4.1 Modelo en `architecture/likec4/src` y `likec4 validate` en verde
- [x] 4.2 Scripts de deriva, validación y exportación PNG, CLI fijado en 1.60.0
- [x] 4.3 Preflight, Pages CI y el deploy publican y validan el modelo

## 5. Actualizar tests existentes

- [x] 5.1 La ruta `/docs/architecture/code/` entra en el mapa, en las rutas traducidas y en el humo de Playwright

## 6. Ejecutar regresión

- [x] 6.1 `npm test` y `npm run validate` en `architecture/likec4`
- [x] 6.2 Vitest del sitio para el mapa y la cobertura de español
- [x] 6.3 `bash workspace/sdlc/preflight.sh --all` en verde antes del push

## 7. Ejecutar Playwright

- [x] 7.1 El humo de `github-page/e2e` corre dentro de `preflight.sh --all` (no hay UI de producto)

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 README del modelo en español
- [x] 8.2 Enlaces desde `docs/`, la arquitectura y los diagramas legado
- [x] 8.3 El modelo ADR-033 apunta al modelo completo y sigue generando Mermaid

## 9. Commits atómicos

- [x] 9.1 Commits convencionales, con el Issue

## 10. Pull Request y validación CI

- [ ] 10.1 PR abierto contra `main`, checks requeridos en verde
- [ ] 10.2 Merge cuando los checks requeridos estén verdes

## 11. Deploy

- [ ] 11.1 El deploy de Pages corre al mergear a `main` y publica `/architecture/`

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Abrir `/notaire/architecture/` en el sitio publicado después del deploy

## Definition of Done

- [ ] El PR está mergeado, el Issue puede cerrarse y el sitio publicado muestra el modelo
