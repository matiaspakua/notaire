> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2485, CU-76
- [x] 1.2 Use Case exists
- [x] 1.3 Tests are the criteria; `skip_specs: true`
- [x] 1.4 Impact in proposal.md
- [x] 1.5 ADR-030 already covers this
- [x] 1.6 Issue already in progress

## 2. Crear branch

- [x] 2.1 From `origin/main` `f9d89d6ef`
- [x] 2.2 `cursor/refactor-2485-registrationdraft-de2d`
- [x] 2.3 Recorded here

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Cases in design.md
- [x] 3.2 `RegistrationDraftPortDoesNotSpeakDtoTest`
- [x] 3.3 n/a
- [x] 3.4 Failed first: three application files still imported dto
- [x] 3.5 No delta spec

## 4. Implementación

- [x] 4.1 Domain view
- [x] 4.2 Application signatures
- [x] 4.3 Edge conversion and R8 shrink

## 5. Actualizar tests existentes

- [x] 5.1 `RegistrationDraftControllerTest`
- [x] 5.2 JSON path assertions kept
- [x] 5.3 none removed

## 6. Ejecutar regresión

- [x] 6.1 Targeted tests passed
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

- [x] 8.1 facts blocks
- [x] 8.2 OpenAPI schema name unchanged; the controller still returns the DTO
- [x] 8.3 n/a
- [x] 8.4 n/a
- [x] 8.5 counts only in the facts block
- [ ] 8.6 preflight --full

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Does not close #2485 until the PR is merged
- [ ] 9.3 No secrets
- [ ] 9.4 SHA

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push
- [ ] 10.3 PR
- [ ] 10.4 Green checks
- [ ] 10.5 Gate 4
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 CD
- [ ] 11.3 Merge SHA

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke
- [ ] 12.2 Revert safe
- [ ] 12.3 Close #2485 after this merge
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
