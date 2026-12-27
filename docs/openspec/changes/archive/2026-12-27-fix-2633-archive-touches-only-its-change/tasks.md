# Tasks

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2633 exists with acceptance criteria
- [x] 1.2 Specification written in this change

## 2. Crear branch

- [x] 2.1 `factory/NOTA-21` from `main` (factory)

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Tests of the change record's Test plan written and observed failing at base

## 4. Implementación

- [x] 4.1 Correct `workspace/sdlc/finish_openspec_change.py` so it touches only the change and its specifications

## 5. Actualizar tests existentes

- [x] 5.1 Existing archive tests kept; fixtures plant the linter the command now requires

## 6. Ejecutar regresión

- [x] 6.1 `python3 -m unittest workspace/tests/test_finish_openspec_change.py workspace/tests/test_finish_openspec_change_real_tools.py`

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI surface

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Specification, changelog, and the workflow rule text of row 18

## 9. Commits atómicos

- [ ] 9.1 Commits by the factory, referencing #2633

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change in the PR after review, with the corrected command
- [ ] 10.2 Open the pull request

## 11. Deploy

- [ ] 11.1 Deploy

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke test and close issue

## Definition of Done

- [ ] All gates passed
