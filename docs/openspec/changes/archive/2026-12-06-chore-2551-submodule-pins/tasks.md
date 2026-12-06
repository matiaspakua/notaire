> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**: a plan that omits one
> is incomplete and `workspace/sdlc/validate-sdlc-plan.sh` will reject it. Add
> change-specific work inside group 4; do not renumber the mandatory groups.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #2551 exists and names CU-77
- [x] 1.2 Use Case CU-77 already covers release coordination; this change does not invent a new use case
- [x] 1.3 Acceptance Criteria are the scenarios in `specs/ai-sdlc-kit-adoption/spec.md`
- [x] 1.4 Impact Analysis is in `proposal.md`
- [x] 1.5 ADR n/a — pin move only, same submodule boundaries
- [x] 1.6 `add-issue-wip-label.sh 2551` printed SKIPPED (GraphQL `addLabelsToLabelable` 403). The issue is not marked in progress by this token

## 2. Crear branch

- [x] 2.1 `main` is `3ab028c489cd28a968fe1f2624598265c2f87970`, equal to `origin/main`
- [x] 2.2 Branch `cursor/pin-submodules-2551-de2d` (Cursor Cloud suffix; Constitution §4)
- [x] 2.3 Branch name recorded in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Case: gitlink SHA is `47d0f074a8c1d0b58ea4e324ca974e328090aded` and `__version__` is 1.2.0
- [x] 3.2 Update `workspace/tests/test_aisdlc_adoption.py` before moving the gitlink
- [x] 3.3 Integration tests n/a — no API change
- [x] 3.4 Run the adoption test and observe it fail on the old pin
- [x] 3.5 Scenarios map to that test plus `test_profile_declares_signal_stage`

## 4. Implementación

- [x] 4.1 Checkout `framework/ai-sdlc` at `47d0f074a8c1d0b58ea4e324ca974e328090aded`
- [x] 4.2 Checkout `framework/repolens` at `6f6a74cd05e75ceb4cb1d4ceae73d5d86bf26cab`
- [x] 4.3 Checkout `security` at `128865f4a6208eb0d4a5c1a28980e05b703efde7` (`security-v1.0.3`)
- [x] 4.4 Checkout `infra` at `4122adb40c1b904a0ee8c02d38542819ff9a918d` (`infra-v1.1.0`)
- [x] 4.5 Record the four gitlinks. Do not edit files inside the submodules
- [x] 4.6 Leave testing workflow SHAs on `1d7e6a19c99eff084b76b068f4a9c7bb6197168b`

## 5. Actualizar tests existentes

- [x] 5.1 `test_aisdlc_adoption.py` is the test updated in group 3; the old exact-tag expectation is wrong because 1.2.0 has no tag
- [x] 5.2 Do not weaken `test_repolens_integration`, `test_infra_submodule` or `test_security_submodule`
- [x] 5.3 No test removed

## 6. Ejecutar regresión

- [x] 6.1 `python3 -m unittest workspace.tests.test_aisdlc_adoption workspace.tests.test_repolens_integration workspace.tests.test_infra_submodule workspace.tests.test_security_submodule`
- [x] 6.2 JaCoCo n/a — no Java change
- [x] 6.3 `python3 -m unittest discover -s framework/ai-sdlc/tests` and `bash framework/repolens/verify.sh` if present
- [x] 6.4 Bruno n/a — API unchanged
- [x] 6.5 No `@Disabled` added

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI surface
- [x] 7.2 n/a — no UI surface
- [x] 7.3 n/a — no UI surface
- [x] 7.4 n/a — no UI surface; pin text on Pages is not a user flow

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Update AGENTS.md, README.md, MULTI-TEAM-CONTRACT.md, ai_sdlc_framework.md, modules.yaml, github-page/lib/docs-content.ts
- [x] 8.2 OpenAPI n/a — no endpoint change
- [x] 8.3 CHANGELOG.md `[Unreleased]`
- [x] 8.4 No document archived
- [x] 8.5 Pin text lives in those files; the proposal does not become a second copy of the table
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full` exits 0 before push

## 9. Commits atómicos

- [ ] 9.1 Conventional Commits, one subject per step
- [ ] 9.2 Final commit body uses `Closes #2551`; earlier commits use `Refs #2551`
- [ ] 9.3 No secrets and no token value
- [ ] 9.4 SHAs recorded in `traceability.md` after they exist

## 10. Pull Request y validación CI

- [ ] 10.1 `cd docs && openspec archive chore-2551-submodule-pins --yes`
- [ ] 10.2 Push only after preflight `--full` exits 0
- [ ] 10.3 PR in Spanish, linked to #2551
- [ ] 10.4 Product CI does not run on pull requests (#2001). Record the required checks that actually run
- [ ] 10.5 Owner merges: the diff touches protected paths
- [ ] 10.6 Record the PR number in the archived `traceability.md`

## 11. Deploy

- [ ] 11.1 Merge via the pull request only — the worker does not merge
- [ ] 11.2 Image publish waits for the version tag (#2001); this pin does not cut a tag
- [ ] 11.3 Record the merge commit when the owner merges

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 After merge, `git submodule status` shows the four SHAs
- [ ] 12.2 Revert of the gitlink commit is the rollback
- [ ] 12.3 Close #2551 only after that smoke, or let `Closes #2551` close it on merge and record the gap
- [ ] 12.4 Record deploy and smoke in the archived `traceability.md`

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
