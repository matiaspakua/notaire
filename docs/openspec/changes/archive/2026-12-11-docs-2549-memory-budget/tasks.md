## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2549 is open and names CU-74
- [x] 1.2 ADR-035 records the memory decision

## 2. Crear branch

- [x] 2.1 Branch `cursor/docs-2549-memory-budget-de2d` from `main`

## 3. Gate 2 — Escribir tests

- [x] 3.1 `docs/tests/test_memory_budget.py` failed on the 300 MB per-process sentence

## 4. Implementación

- [x] 4.1 CU74, the catalog, and the SRS name the container limit

## 5. Actualizar tests existentes

- [x] 5.1 Doc-link and ADR-index tests still apply

## 6. Ejecutar regresión

- [x] 6.1 `python3 docs/tests/test_memory_budget.py` passes

## 7. Ejecutar Playwright

- [x] 7.1 No product screen changes, so no new Playwright spec

## 8. Gate 3 — Documentación permanente

- [x] 8.1 ADR-035 indexed and CHANGELOG Unreleased updated

## 9. Commits atómicos

- [x] 9.1 One conventional commit for the decision and the use-case text

## 10. Pull Request y validación CI

- [x] 10.1 Local preflight `--full` is the gate while Actions is disabled

## 11. Deploy

- [x] 11.1 No deploy. Docs only.

## 12. Gate 5 — Smoke test y cierre

- [x] 12.1 Archive this change and close #2549 when the PR merges

## Definition of Done

- [x] CU74 and the 674.1 MiB sample agree
- [x] `docs/tests/test_memory_budget.py` passes
