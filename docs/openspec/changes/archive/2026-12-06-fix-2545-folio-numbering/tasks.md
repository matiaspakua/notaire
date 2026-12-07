> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #2545 exists and names CU86
- [x] 1.2 CU86 is the numbering use case; this change does not create a new one
- [x] 1.3 Acceptance Criteria are the scenario in the delta spec
- [x] 1.4 Impact Analysis is in `proposal.md`
- [x] 1.5 ADR n/a
- [x] 1.6 Issue #2545 labeled `status:in-progress`

## 2. Crear branch

- [x] 2.1 Branched from `main` at the same commit as `origin/main`
- [x] 2.2 Branch `cursor/fix-2545-folio-numbering-de2d`
- [x] 2.3 Recorded in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Case: create with folio id 15 passes that id to `save`
- [x] 3.2 `DeedOpsAdapterStatusTest.createCopiesFolioIdBeforeSave`
- [x] 3.3 Integration n/a — `DeedServiceTest` already rejects a duplicate when `idFolio` is set
- [x] 3.4 Maven reported `Tests run: 3, Failures: 1` and `Expecting actual not to be null`
- [x] 3.5 The scenario maps to that test

## 4. Implementación

- [x] 4.1 `applyCommand` calls `setIdFolio(command.idFolio())` before `save`

## 5. Actualizar tests existentes

- [x] 5.1 `createDefaultsStatus` still uses a null folio
- [x] 5.2 No assertion weakened
- [x] 5.3 No test removed

## 6. Ejecutar regresión

- [x] 6.1 `mvn -pl backend-api test -Dtest=DeedOpsAdapterStatusTest` green, then `preflight.sh --full`
- [x] 6.2 JaCoCo floor unchanged
- [x] 6.3 Checkstyle runs inside preflight when the backend group is selected
- [x] 6.4 Bruno runs inside `preflight.sh --full` when the stack is up
- [x] 6.5 No `@Disabled` added

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI surface in this repository
- [x] 7.2 TS-0160 is in notaire-testing; preflight runs the suite when that checkout exists
- [x] 7.3 n/a — no layout change
- [x] 7.4 n/a — no UI surface in this repository

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Spec archived into `docs/openspec/specs/numeracion-escrituras/spec.md`
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG `[Unreleased]`
- [x] 8.4 No document archived
- [x] 8.5 The use case text stays in CU86; this change only names the behavior
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full` exits 0 before push

## 9. Commits atómicos

- [ ] 9.1 Conventional Commits
- [ ] 9.2 `Closes #2545` on the commit that contains the fix
- [ ] 9.3 No secrets
- [ ] 9.4 SHAs recorded after they exist

## 10. Pull Request y validación CI

- [ ] 10.1 Archive `fix-2545-folio-numbering`
- [ ] 10.2 Push only after preflight `--full` exits 0
- [ ] 10.3 PR in Spanish
- [ ] 10.4 Product CI does not run on pull requests (#2001)
- [ ] 10.5 Worker does not merge
- [ ] 10.6 PR number recorded when the PR exists

## 11. Deploy

- [ ] 11.1 Merge via the pull request only
- [ ] 11.2 Images publish on the version tag, not on this merge
- [ ] 11.3 Merge commit recorded when the owner merges

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 After merge, a duplicate folio-linked create returns 409
- [ ] 12.2 Revert of the adapter commit is the rollback
- [ ] 12.3 Close #2545 after that smoke, or by `Closes #2545` on merge
- [ ] 12.4 Record the smoke in the archived traceability

## Definition of Done

- [ ] Issue linked to a Use Case, with Acceptance Criteria
- [ ] Specification written and reviewed (Gate 1)
- [ ] Tests designed and written first, observed failing (Gate 2)
- [ ] Full suite green: unit, integration, regression, E2E
- [ ] Coverage at or above the JaCoCo ratchet floor
- [ ] Playwright E2E green for UI changes
- [ ] Permanent documentation updated, consistent, not duplicated (Gate 3)
- [ ] Commits atomic and conventional, referencing the Issue
- [ ] PR created, CI green, review approved (Gate 4)
- [ ] Merged, deployed, smoke test passed, Issue closed (Gate 5)
- [ ] `traceability.md` complete from Issue through Release
