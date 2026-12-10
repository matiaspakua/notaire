> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**: a plan that omits one
> is incomplete and `workspace/sdlc/validate-sdlc-plan.sh` will reject it. Add
> change-specific work inside group 4; do not renumber the mandatory groups.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue exists, labeled, and linked to a Use Case (`CU-XX` / `RF-XX` / `RNF-XX`)
- [x] 1.2 Use Case documentation exists and is accurate — create or update it first if not
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec — `skip_specs: true`; the criteria are the command, the dangling-link failure, and the two docs that name it
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR recorded under `docs/200-architecture/202-ADR/` if the change is architectural — n/a, not architectural
- [x] 1.6 Move the Issue to IN PROGRESS via `bash workspace/sdlc/add-issue-wip-label.sh <n>` — labeled `status:in-progress`

## 2. Crear branch

- [x] 2.1 `git checkout main && git pull origin main` — worktree from `origin/main` `3236f844f`
- [x] 2.2 `git checkout -b <type>/<issue-number>_<description>` — `cursor/chore-2503-finish-change-de2d`
- [x] 2.3 Record the branch name in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases: happy path, edge cases, error paths
- [x] 3.2 Write the unit tests for every scenario in the delta spec — `workspace/tests/test_finish_openspec_change.py`
- [x] 3.3 Write the integration tests where applicable — n/a, no service
- [x] 3.4 Run them and **observe them fail** — `FileNotFoundError` for `finish_openspec_change.py`
- [x] 3.5 Confirm every `#### Scenario:` in the delta spec maps to at least one test — no delta spec

## 4. Implementación

- [x] 4.1 Validate, archive, lint, dangling-link check, and commit
- [x] 4.2 Name the command in the agent card and the workflow rule

## 5. Actualizar tests existentes

- [x] 5.1 Identify existing tests affected by the change (see design.md — Regression Strategy) — none
- [x] 5.2 Update them without weakening assertions; document why any old expectation was wrong — n/a
- [x] 5.3 Remove tests made genuinely obsolete, stating the reason — n/a

## 6. Ejecutar regresión

- [x] 6.1 `mvn test -pl backend-api` — n/a, no Java change; the Python test is the suite
- [x] 6.2 `mvn jacoco:check -pl backend-api` — n/a, no Java change
- [x] 6.3 `mvn verify -pl backend-api` — n/a, no Java change
- [x] 6.4 Bruno API suite — n/a, no API change
- [x] 6.5 No `@Disabled` or skipped tests without documented, approved justification

## 7. Ejecutar Playwright

- [x] 7.1 Add/update the E2E specs listed in design.md — n/a
- [x] 7.2 Playwright — n/a, no UI surface
- [x] 7.3 Viewports — n/a
- [x] 7.4 If the change has no UI surface, record "n/a — no UI surface" here with the reason — a Python command and two doc lines

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Update every permanent document listed in proposal.md — Documentation Impact
- [x] 8.2 OpenAPI — n/a, no endpoints
- [x] 8.3 `CHANGELOG.md` — n/a, not user visible
- [x] 8.4 Archive superseded documents — n/a
- [x] 8.5 Confirm no information was duplicated — permanent docs remain the single source of truth
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --fix` — mirrors every CI gate

## 9. Commits atómicos

- [ ] 9.1 Commit in small, self-contained units, Conventional Commits format
- [ ] 9.2 Every commit message ends with `Closes #<issue-number>`
- [ ] 9.3 No secrets, no commented-out code, no unrelated changes
- [ ] 9.4 Record the commit SHAs in `traceability.md`

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change in the PR: `cd docs && openspec archive <change-name> --yes`
- [ ] 10.2 `git push -u origin <branch-name>`
- [ ] 10.3 Open the PR
- [ ] 10.4 Wait for every required check
- [ ] 10.5 Gate 4 — CI green, code review approved, no merge conflicts, docs complete
- [ ] 10.6 Record the PR number in the archived `traceability.md`

## 11. Deploy

- [ ] 11.1 Merge via the Pull Request only — never push to `main`
- [ ] 11.2 Confirm the CD pipeline — n/a until merge; this change ships no image
- [ ] 11.3 Record the merge commit and release/tag in `traceability.md`

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Run the smoke test
- [ ] 12.2 Verify the rollback path is still available as described in design.md
- [ ] 12.3 Close the GitHub Issue, referencing the PR
- [ ] 12.4 Record deploy and smoke evidence in the archived `traceability.md`

## Definition of Done

- [x] Issue linked to a Use Case, with Acceptance Criteria
- [x] Specification written and reviewed (Gate 1)
- [x] Tests designed and written first, observed failing (Gate 2)
- [ ] Full suite green: unit, integration, regression, E2E
- [x] Coverage at or above the JaCoCo ratchet floor — n/a, no Java change
- [x] Playwright E2E green for UI changes — n/a, no UI
- [x] Permanent documentation updated, consistent, not duplicated (Gate 3)
- [ ] Commits atomic and conventional, referencing the Issue
- [ ] PR created, CI green, review approved (Gate 4)
- [ ] Merged, deployed, smoke test passed, Issue closed (Gate 5)
- [ ] `traceability.md` complete from Issue through Release
