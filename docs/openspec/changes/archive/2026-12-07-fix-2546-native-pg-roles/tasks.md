> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2546, CU-76
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 ADR n/a
- [x] 1.6 Labeled status:in-progress

## 2. Crear branch

- [x] 2.1 From updated main
- [x] 2.2 `cursor/fix-2546-native-pg-roles-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Two cases
- [x] 3.2 test_native_pg_roles.py
- [x] 3.3 n/a
- [x] 3.4 Observed both failures
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 pg_superuser
- [x] 4.2 Role and database setup after the server is up, including the already-running path

## 5. Actualizar tests existentes

- [x] 5.1 test_native_stack still passes
- [x] 5.2 No weakened assertion
- [x] 5.3 None removed

## 6. Ejecutar regresión

- [x] 6.1 Unit tests green
- [x] 6.2 JaCoCo n/a
- [x] 6.3 n/a
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Stack group runs the suite in preflight --full
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI surface

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CHANGELOG
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG [Unreleased]
- [x] 8.4 None
- [x] 8.5 No duplicate guide
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Closes #2546
- [ ] 9.3 No secrets
- [ ] 9.4 SHA later

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 PR
- [ ] 10.4 Merge only when required checks are green, no admin override
- [ ] 10.5 No force-push
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 No image on this merge
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Non-root native up creates the role
- [ ] 12.2 Revert is safe
- [ ] 12.3 Closes #2546
- [ ] 12.4 After merge

## Definition of Done

- [ ] Tests seen failing first
- [ ] Preflight --full exit 0
- [ ] PR merged without bypassing protection
