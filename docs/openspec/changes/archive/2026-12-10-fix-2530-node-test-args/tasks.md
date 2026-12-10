> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2530, CU-76
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 No ADR
- [x] 1.6 Existing PR #2568

## 2. Crear branch

- [x] 2.1 Existing `fix/2530_pages-node-test-glob`, merged with main
- [x] 2.2 Same branch
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Directory argument is rejected
- [x] 3.2 test_workflows_node_test_args.py
- [x] 3.3 n/a
- [x] 3.4 The test already failed on `scripts/` before main named the file
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 No workflow change. Main already names the file

## 5. Actualizar tests existentes

- [x] 5.1 None
- [x] 5.2 None weakened
- [x] 5.3 The stale plan note is removed

## 6. Ejecutar regresión

- [x] 6.1 2 tests, OK
- [x] 6.2 Floors unchanged
- [x] 6.3 n/a
- [x] 6.4 Not selected
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Pages group runs
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CHANGELOG. No plan note
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 None
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 The original commit says Fixes #2530
- [ ] 9.3 No secrets
- [ ] 9.4 SHA later

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 Existing PR #2568
- [ ] 10.4 Merge only after submit-maven is success
- [ ] 10.5 No force-push
- [ ] 10.6 #2568

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 None
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Guard test
- [ ] 12.2 Revert removes the guard
- [ ] 12.3 Close #2530
- [ ] 12.4 After merge

## Definition of Done

- [ ] Guard test passing
- [ ] Preflight --full exit 0
- [ ] Merged only with green required checks
