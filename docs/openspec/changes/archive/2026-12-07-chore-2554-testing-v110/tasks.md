> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #2554 exists and names CU-77
- [x] 1.2 CU-77 already covers release coordination
- [x] 1.3 Acceptance criteria are in the issue; `skip_specs: true` because the SHA-pin requirement does not change
- [x] 1.4 Impact analysis is in `proposal.md`
- [x] 1.5 ADR n/a
- [x] 1.6 Issue created with `status:in-progress`

## 2. Crear branch

- [x] 2.1 `main` fast-forwarded to `4158c0667` (includes #2552 and #2553)
- [x] 2.2 Branch `cursor/pin-testing-v1-1-0-de2d`
- [x] 2.3 Recorded here

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Assert both callers contain `769896822a658bd5d87a8b0b91054977ca617a6c` and not the old SHA
- [x] 3.2 `workspace/tests/test_testing_workflow_pin.py`
- [x] 3.3 Integration n/a
- [x] 3.4 Observed `AssertionError: '76989682…' not found` in `playwright-e2e.yml`
- [x] 3.5 The pin scenario maps to that test

## 4. Implementación

- [x] 4.1 Update both workflow callers and `testing/README.md`
- [x] 4.2 Update living docs and Pages facts (108 spec files at the tag)
- [x] 4.3 Leave archived OpenSpec and the 2026-12-05 maintenance note unchanged

## 5. Actualizar tests existentes

- [x] 5.1 The pin test is the updated guard
- [x] 5.2 No assertion weakened
- [x] 5.3 No test removed

## 6. Ejecutar regresión

- [x] 6.1 `python3 -m unittest workspace.tests.test_testing_workflow_pin` green
- [x] 6.2 JaCoCo n/a
- [x] 6.3 Checkstyle n/a
- [x] 6.4 Bruno runs inside `preflight.sh --full` when the stack starts
- [x] 6.5 No `@Disabled` added

## 7. Ejecutar Playwright

- [x] 7.1 TS-0160 is in notaire-testing at the tag; this repo does not vendor it
- [x] 7.2 TS-0160 chromium passed in 741 ms (`expected: 1`, `unexpected: 0`) at tag `76989682`
- [x] 7.3 n/a — no layout change
- [x] 7.4 n/a — no product UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Living pin docs listed in the proposal
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG `[Unreleased]`
- [x] 8.4 No document archived
- [x] 8.5 No second copy of the pin table inside this proposal
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full` exits 0 before push

## 9. Commits atómicos

- [ ] 9.1 Conventional Commits
- [ ] 9.2 `Closes #2554` on the commit
- [ ] 9.3 No secrets
- [ ] 9.4 SHA recorded after the commit exists

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change
- [ ] 10.2 Push only after preflight `--full` exits 0
- [ ] 10.3 PR in Spanish linked to #2554
- [ ] 10.4 Do not self-merge
- [ ] 10.5 Owner merges because `AGENTS.md` is protected
- [ ] 10.6 Record the PR number

## 11. Deploy

- [ ] 11.1 Merge via the pull request only
- [ ] 11.2 Workflow callers apply on the next version tag
- [ ] 11.3 Merge commit recorded when the owner merges

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 After merge, a tag run uses `76989682`
- [ ] 12.2 Revert of the pin commit is the rollback
- [ ] 12.3 Close #2554 on merge via `Closes #2554`
- [ ] 12.4 Record smoke after deploy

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
