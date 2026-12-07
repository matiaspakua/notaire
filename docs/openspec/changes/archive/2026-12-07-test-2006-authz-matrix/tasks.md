> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2006, CU-78
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 ADR-029 stands
- [x] 1.6 Label status:in-progress

## 2. Crear branch

- [x] 2.1 From main, then fast-forward to `fe33459bf`
- [x] 2.2 `cursor/test-2006-authz-matrix-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Allow, deny, Escribano, anonymous, registry consistency
- [x] 3.2 ModuleAuthorizationMatrixIntegrationTest
- [x] 3.3 n/a
- [x] 3.4 Consistency assertion threw IllegalAccessException
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 Test only. `setAccessible` on the private record accessor

## 5. Actualizar tests existentes

- [x] 5.1 None
- [x] 5.2 None weakened
- [x] 5.3 None removed

## 6. Ejecutar regresión

- [x] 6.1 Tests run: 19, Failures: 0, Errors: 0
- [x] 6.2 Floors unchanged
- [x] 6.3 Checkstyle in preflight
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Stack group runs the suite
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 The matrix is the test
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 None
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Closes #2006
- [ ] 9.3 No secrets
- [ ] 9.4 SHA later

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 PR
- [ ] 10.4 Merge only after submit-maven is success
- [ ] 10.5 No force-push
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 Test only
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Matrix test
- [ ] 12.2 Revert is safe
- [ ] 12.3 Close via Closes
- [ ] 12.4 After merge

## Definition of Done

- [ ] Test seen failing
- [ ] Preflight --full exit 0
- [ ] Merged only with green required checks
