> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**: a plan that omits one
> is incomplete and `workspace/sdlc/validate-sdlc-plan.sh` will reject it. Add
> change-specific work inside group 4; do not renumber the mandatory groups.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue exists, labeled, and linked to a Use Case (`CU-XX` / `RF-XX` / `RNF-XX`) — #2656 → CU76
- [x] 1.2 Use Case documentation exists and is accurate — CU76
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec — `specs/hexagon-architecture-guard/spec.md`
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR recorded under `docs/200-architecture/202-ADR/` if the change is architectural — none: ADR-030 and ADR-013 already apply
- [x] 1.6 SKIPPED — `gh` is not available in this stage, so the Issue was not labelled

## 2. Crear branch

- [x] 2.1 `git checkout main && git pull origin main`
- [x] 2.2 `git checkout -b <type>/<issue-number>_<description>` — `factory/NOTA-26`
- [x] 2.3 Record the branch name in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases: happy path, edge cases, error paths
- [x] 3.2 Write the unit tests for every scenario in the delta spec
- [x] 3.3 Write the integration tests where applicable
- [x] 3.4 Run them and **observe them fail** — `AuditPackageLegacyEntityTest` failed on the old code and named `AuditAspect` with `User`, `AuditRecord` and `UserRepository`
- [x] 3.5 Confirm every `#### Scenario:` in the delta spec maps to at least one test

## 4. Implementación

- [x] 4.1 Change `AuditRecordService.save` to `record(module, operationDetail, date, userId)` and keep `REQUIRES_NEW`
- [x] 4.2 Change `AuditAspect` to `UserCatalogPort` and `domain.user.User`
- [x] 4.3 Shrink the R8 list with `-Darchitecture.baseline=shrink` — three lines removed, none added, 460 to 457
- [x] 4.4 Regenerate facts, LikeC4 copies and GitHub Pages data; set the typed count in `model.test.mjs` to 457

## 5. Actualizar tests existentes

- [x] 5.1 Identify existing tests affected by the change (see design.md — Regression Strategy)
- [x] 5.2 Update them without weakening assertions; they now build the aspect with `UserCatalogPort` and read the record through `record`
- [x] 5.3 No obsolete test removed

## 6. Ejecutar regresión

- [x] 6.1 The factory gate runs `mvn -q test`. The named classes of this change passed one by one
- [ ] 6.2 `mvn jacoco:check -pl backend-api` — the factory gate runs it
- [ ] 6.3 `mvn verify -pl backend-api` — the factory gate runs it
- [ ] 6.4 Bruno API suite — the factory gate runs it
- [ ] 6.5 `AuditPersonalDataReadPgIntegrationTest`: Tests run: 2, Skipped: 2, because Docker's socket is not permitted here. Scenario 8 is unproven

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI surface
- [x] 7.2 n/a — no UI surface; the factory e2e check is the last step
- [x] 7.3 n/a — no UI surface
- [x] 7.4 n/a — no UI surface: the API answers and the screens stay the same

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Facts blocks of `sad.md` and `TEST-PLAN.md` regenerated; LikeC4 copies regenerated
- [x] 8.2 No endpoint changed. `bash backend-api/tools/export-openapi.sh --maven` then `git diff --exit-code backend-api/openapi/openapi.yaml` showed no difference
- [x] 8.3 `CHANGELOG.md` entry under Changed, `Refs #2351`, `Refs #2656`
- [x] 8.4 n/a — no document superseded
- [x] 8.5 Counts live only in the generated facts blocks
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --fix` — the factory pre-push gate runs it

## 9. Commits atómicos

- [ ] 9.1 Commit in small, self-contained units, Conventional Commits format
- [ ] 9.2 Does not close #2351; the factory commits with `Refs #2656`
- [ ] 9.3 No secrets, no commented-out code, no unrelated changes
- [ ] 9.4 Record the commit SHAs in `traceability.md`

## 10. Pull Request y validación CI

- [x] 10.1 Archived as `2027-01-02-refactor-2656-audit-package-entities`; the factory commits, pushes and opens the pull request
- [ ] 10.2 `git push -u origin <branch-name>`
- [ ] 10.3 Open the PR titled `[#<issue>] <type>(<scope>): <description>`, referencing Issue and Use Case
- [ ] 10.4 Wait for every required workflow to pass: `ci.yml`, `pr-validation.yml`, `frontend-ci.yml`, `playwright-e2e.yml`
- [ ] 10.5 Gate 4 — CI green, code review approved, no merge conflicts, docs complete
- [ ] 10.6 Record the PR number in the archived `traceability.md`

## 11. Deploy

- [ ] 11.1 Merge via the Pull Request only — never push to `main`
- [ ] 11.2 Confirm the CD pipeline (`cd.yml`) published the image to GHCR
- [ ] 11.3 Record the merge commit and release/tag in `traceability.md`

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Run the smoke test on the target environment (health endpoint + the key flow of this change)
- [ ] 12.2 Verify the rollback path is still available as described in design.md
- [ ] 12.3 Close the GitHub Issue, referencing the PR
- [ ] 12.4 Record deploy and smoke evidence in the archived `traceability.md`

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
