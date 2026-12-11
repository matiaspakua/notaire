> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2471, CU-76
- [x] 1.2 Use Case exists
- [x] 1.3 Delta spec updates the pin
- [x] 1.4 Impact in proposal.md
- [x] 1.5 Existing kit-adoption decision stands
- [x] 1.6 Issue is open

## 2. Crear branch

- [x] 2.1 From `origin/main` `f3ec04a5f`
- [x] 2.2 `cursor/chore-2471-pin-aisdlc-de2d`
- [x] 2.3 Recorded here

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Case in design.md
- [x] 3.2 Adoption test expects `12d2690`
- [x] 3.3 n/a
- [x] 3.4 Failed first: gitlink was still `47d0f074`
- [x] 3.5 Delta spec written

## 4. Implementación

- [x] 4.1 Gitlink moved
- [x] 4.2 Living pin tables updated
- [x] 4.3 doctor and skills exit 0

## 5. Actualizar tests existentes

- [x] 5.1 Adoption test
- [x] 5.2 Version assertion is 2.0.0
- [x] 5.3 none removed

## 6. Ejecutar regresión

- [x] 6.1 Pin test passed
- [ ] 6.2 preflight
- [ ] 6.3 preflight
- [ ] 6.4 preflight
- [x] 6.5 no `@Disabled`

## 7. Ejecutar Playwright

- [x] 7.1 n/a new specs
- [x] 7.2 existing suite in preflight
- [x] 7.3 existing
- [x] 7.4 no new UI

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 pin tables and changelog
- [x] 8.2 n/a
- [x] 8.3 n/a
- [x] 8.4 n/a
- [x] 8.5 spec delta
- [ ] 8.6 preflight --full

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Closes #2471
- [ ] 9.3 No secrets
- [ ] 9.4 SHA

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push
- [ ] 10.3 PR
- [ ] 10.4 Local gates
- [ ] 10.5 Gate 4
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 n/a
- [ ] 11.3 Merge SHA

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 doctor
- [ ] 12.2 Revert safe
- [ ] 12.3 Close #2471
- [ ] 12.4 Evidence

## Definition of Done

- [x] Issue and Use Case
- [x] Specification
- [x] Tests first
- [ ] Full suite
- [ ] Coverage
- [x] Playwright via preflight
- [x] Docs
- [ ] Commits
- [ ] PR
- [ ] Merged
- [ ] Traceability
