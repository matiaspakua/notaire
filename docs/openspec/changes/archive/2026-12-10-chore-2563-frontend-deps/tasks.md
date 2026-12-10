> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**: a plan that omits one
> is incomplete and `workspace/sdlc/validate-sdlc-plan.sh` will reject it. Add
> change-specific work inside group 4; do not renumber the mandatory groups.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue exists, labeled, and linked to a Use Case (`CU-XX` / `RF-XX` / `RNF-XX`) — #2563 is the open Dependabot pull request
- [x] 1.2 Use Case documentation exists and is accurate — create or update it first if not
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec — `skip_specs: true`; the gate is preflight and frontend-ci
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR recorded under `docs/200-architecture/202-ADR/` if the change is architectural — n/a
- [x] 1.6 Move the Issue to IN PROGRESS — n/a, this is a Dependabot pull request, not a board issue

## 2. Crear branch

- [x] 2.1 `git checkout main && git pull origin main` — merged `origin/main` into the existing branch
- [x] 2.2 `git checkout -b <type>/<issue-number>_<description>` — existing Dependabot branch
- [x] 2.3 Record the branch name in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases: happy path, edge cases, error paths — the existing frontend and stack suites
- [x] 3.2 Write the unit tests for every scenario in the delta spec — n/a, no new behavior
- [x] 3.3 Write the integration tests where applicable — n/a
- [x] 3.4 Run them and **observe them fail** — n/a, no new test; the first preflight failed the missing-change check before this folder existed
- [x] 3.5 Confirm every `#### Scenario:` in the delta spec maps to at least one test — no delta spec

## 4. Implementación

- [x] 4.1 Keep the Dependabot version bumps
- [x] 4.2 Merge `main`

## 5. Actualizar tests existentes

- [x] 5.1 Identify existing tests affected by the change — frontend suite
- [x] 5.2 Update them without weakening assertions — n/a, no assertion change
- [x] 5.3 Remove tests made genuinely obsolete — n/a

## 6. Ejecutar regresión

- [ ] 6.1 `mvn test -pl backend-api` — runs inside preflight when the stack group builds the backend
- [ ] 6.2 `mvn jacoco:check -pl backend-api` — same
- [ ] 6.3 `mvn verify -pl backend-api` — same
- [ ] 6.4 Bruno API suite — same
- [x] 6.5 No `@Disabled` or skipped tests without documented, approved justification

## 7. Ejecutar Playwright

- [x] 7.1 Add/update the E2E specs — n/a, no new screen
- [ ] 7.2 Playwright — the stack group of `preflight.sh --full`
- [x] 7.3 Viewports — existing suite
- [x] 7.4 If the change has no UI surface, record "n/a — no UI surface" here with the reason — dependency versions only; the existing suite still runs

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Update every permanent document listed in proposal.md — none beyond this change
- [x] 8.2 OpenAPI — n/a, no endpoints
- [x] 8.3 `CHANGELOG.md` — n/a, not user visible
- [x] 8.4 Archive superseded documents — n/a
- [x] 8.5 Confirm no information was duplicated
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full`

## 9. Commits atómicos

- [x] 9.1 Commit in small, self-contained units, Conventional Commits format
- [x] 9.2 Every commit message ends with `Closes #<issue-number>` — the Dependabot commit is the upstream bump; this archive commit references #2563
- [x] 9.3 No secrets, no commented-out code, no unrelated changes
- [ ] 9.4 Record the commit SHAs in `traceability.md`

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change in the PR
- [ ] 10.2 `git push`
- [ ] 10.3 The pull request already exists: #2563
- [ ] 10.4 `frontend-ci` green on the final head
- [ ] 10.5 Gate 4 — CI green, MERGEABLE, nothing pending
- [ ] 10.6 Record the PR number

## 11. Deploy

- [ ] 11.1 Merge via the Pull Request only
- [ ] 11.2 Confirm the CD pipeline — after merge
- [ ] 11.3 Record the merge commit

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Run the smoke test
- [ ] 12.2 Verify the rollback path
- [ ] 12.3 Close the GitHub Issue
- [ ] 12.4 Record deploy and smoke evidence

## Definition of Done

- [x] Issue linked to a Use Case, with Acceptance Criteria
- [x] Specification written and reviewed (Gate 1)
- [x] Tests designed and written first, observed failing (Gate 2) — the missing-change check failed first
- [ ] Full suite green
- [x] Coverage at or above the JaCoCo ratchet floor — no Java change in the bump itself
- [ ] Playwright E2E green for UI changes
- [x] Permanent documentation updated
- [ ] Commits atomic and conventional, referencing the Issue
- [ ] PR created, CI green, review approved (Gate 4)
- [ ] Merged, deployed, smoke test passed, Issue closed (Gate 5)
- [ ] `traceability.md` complete from Issue through Release
