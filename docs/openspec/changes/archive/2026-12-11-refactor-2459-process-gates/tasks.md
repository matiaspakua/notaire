## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2459 is open and names CU-76

## 2. Crear branch

- [x] 2.1 Branch `cursor/refactor-2459-process-gates-de2d` from `main`

## 3. Gate 2 — Escribir tests

- [x] 3.1 Kit `tests/test_process_gates.py` failed before `gates/` existed

## 4. Implementación

- [x] 4.1 Kit gates and Notaire shims

## 5. Actualizar tests existentes

- [x] 5.1 Heavy-CI and changelog tests read the kit file

## 6. Ejecutar regresión

- [x] 6.1 Adopter unit tests of the shims pass

## 7. Ejecutar Playwright

- [x] 7.1 No product screen changes

## 8. Gate 3 — Documentación permanente

- [x] 8.1 CHANGELOG Unreleased names the move

## 9. Commits atómicos

- [x] 9.1 Kit commit, then the adopter pin commit

## 10. Pull Request y validación CI

- [x] 10.1 Local kit verify and preflight `--full`

## 11. Deploy

- [x] 11.1 No deploy

## 12. Gate 5 — Smoke test y cierre

- [x] 12.1 Archive this change and close #2459 when the pin merges

## Definition of Done

- [x] Shims exec the kit
- [x] Kit tests reject an adopter name in `gates/`
