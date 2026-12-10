> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2550, CU-77
- [x] 1.2 Use case exists
- [x] 1.3 Acceptance criteria are on the issue; skip_specs
- [x] 1.4 Impact analysis in proposal.md
- [x] 1.5 ADR n/a
- [x] 1.6 Labeled status:in-progress

## 2. Crear branch

- [x] 2.1 main fast-forwarded to origin/main
- [x] 2.2 `cursor/fix-2550-start-health-de2d`
- [x] 2.3 Recorded here

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Three cases in `test_start_sh_health_wait.py`
- [x] 3.2 Written before the script edit
- [x] 3.3 Integration n/a
- [x] 3.4 Observed `compose_rc` missing and `up -d frontend` missing
- [x] 3.5 Mapped above

## 4. Implementación

- [x] 4.1 Capture compose_rc and keep the actuator loop
- [x] 4.2 `up -d frontend` after the API is ready
- [x] 4.3 Backend start_period 180s

## 5. Actualizar tests existentes

- [x] 5.1 No other test named the 90s period
- [x] 5.2 No assertion weakened
- [x] 5.3 No test removed

## 6. Ejecutar regresión

- [x] 6.1 Unit test green
- [x] 6.2 JaCoCo n/a
- [x] 6.3 Checkstyle n/a
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 No tests disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI change
- [x] 7.2 The stack group of preflight --full runs the suite
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI surface

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CHANGELOG
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG [Unreleased]
- [x] 8.4 Nothing archived
- [x] 8.5 No duplicated runbook
- [ ] 8.6 preflight --full exit 0 before push

## 9. Commits atómicos

- [ ] 9.1 Conventional commit
- [ ] 9.2 Closes #2550
- [ ] 9.3 No secrets
- [ ] 9.4 SHA after commit

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 PR
- [ ] 10.4 Required checks green, then merge without admin override
- [ ] 10.5 No force-push
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via the pull request
- [ ] 11.2 No image publish on this merge
- [ ] 11.3 Merge commit when GitHub accepts it

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Cold start exit matches API health
- [ ] 12.2 Revert is safe
- [ ] 12.3 Close via Closes #2550
- [ ] 12.4 Record after merge

## Definition of Done

- [ ] Issue linked to a Use Case
- [ ] Tests written first and seen failing
- [ ] Preflight --full exit 0
- [ ] PR merged without bypassing protection
- [ ] Issue closed by the merge
