> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #1640, CU-78
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs; option A from the owner comment
- [x] 1.4 Impact in proposal.md
- [x] 1.5 ADR-032 stands
- [x] 1.6 Label with the PR

## 2. Crear branch

- [x] 2.1 From main `11b9c5a05`
- [x] 2.2 `cursor/fix-1640-mfa-prod-warning-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 OPTIONAL warns, ENFORCE and development do not
- [x] 3.2 ProductionCredentialsGuardTest
- [x] 3.3 n/a
- [x] 3.4 Field mfaPolicy was missing
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 Warning in the guard
- [x] 4.2 Auth guide and deploy README

## 5. Actualizar tests existentes

- [x] 5.1 Existing production accepts still pass
- [x] 5.2 None weakened
- [x] 5.3 None removed

## 6. Ejecutar regresión

- [x] 6.1 ProductionCredentialsGuardTest: 18 tests, 0 failures
- [x] 6.2 Floor unchanged
- [x] 6.3 Checkstyle in preflight
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Stack group runs the suite
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Auth guide and deploy README
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 Default line stays OPTIONAL
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Refs #1640 (the issue stays open until the owner closes the remaining criterion)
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
- [ ] 11.2 Next backend image
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Production log shows the warning until ENFORCE
- [ ] 12.2 Revert is safe
- [ ] 12.3 Do not close #1640 if option B is still open; this PR is option A
- [ ] 12.4 After merge

## Definition of Done

- [ ] Test seen failing
- [ ] Preflight --full exit 0
- [ ] Merged only with green required checks
