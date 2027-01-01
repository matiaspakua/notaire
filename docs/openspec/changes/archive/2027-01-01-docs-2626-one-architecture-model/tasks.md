> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**: a plan that omits one
> is incomplete and `workspace/sdlc/validate-sdlc-plan.sh` will reject it. Add
> change-specific work inside group 4; do not renumber the mandatory groups.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue exists, labeled, and linked to a Use Case (`CU-XX` / `RF-XX` / `RNF-XX`)
- [x] 1.2 Use Case documentation exists and is accurate — create or update it first if not
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR recorded under `docs/200-architecture/202-ADR/` if the change is architectural
- [ ] 1.6 Move the Issue to IN PROGRESS via `bash workspace/sdlc/add-issue-wip-label.sh <n>` (uses `status:in-progress`; on `addLabelsToLabelable` / `issues: write` 403 print honest SKIPPED and continue — never fake in-progress; see `docs/300-development/304-ai-sdlc-cloud/FLEET-IDENTITY.md`)

## 2. Crear branch

- [ ] 2.1 `git checkout main && git pull origin main`
- [x] 2.2 `git checkout -b <type>/<issue-number>_<description>` — the factory made `factory/NOTA-16` from `main` at `702c9aaa2`
- [x] 2.3 Record the branch name in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases: happy path, edge cases, error paths
- [x] 3.2 Write the unit tests for every scenario in the delta spec
- [ ] 3.3 Write the integration tests where applicable — n/a: no service or database takes part
- [x] 3.4 Run them and **observe them fail** — `mvn test -pl backend-api -Dtest=<NewTestClass>` — Red, commit `b03d2bb4a`: run with `unittest`, `node --test` and Vitest; no Java test is in this change
- [x] 3.5 Confirm every `#### Scenario:` in the delta spec maps to at least one test

## 4. Implementación

- [x] 4.1 Move the Mermaid generator, its tests and its output to `architecture/likec4`
- [x] 4.2 Write the one model in English and correct N1 to N13 and the further errors
- [x] 4.3 Facts: `model_facts.py` and the generated `facts.c4`
- [x] 4.4 Environments, traces and findings in `drift-check.mjs`
- [x] 4.5 List what was not checked in the preflight summary
- [x] 4.6 Remove the second model, its site and its build script
- [x] 4.7 Move the kit pin to the approved commit — the Owner staged `27918ec2326f0093613d1cbb7f4baa6ff7550a99` in person on 2027-01-01; `07a11a514` holds the commit approved before it
- [x] 4.8 Site: data, page, translations and the page for old addresses
- [x] 4.9 Regenerate the facts blocks, the Mermaid copies and the site data
- [x] 4.10 The Spanish summary of `/docs/architecture/code/` says what the page shows
- [x] 4.11 The two published texts about merging give the desired rule, and issue #2490 with its state only

## 5. Actualizar tests existentes

- [x] 5.1 Identify existing tests affected by the change (see design.md — Regression Strategy)
- [x] 5.2 Update them without weakening assertions; document why any old expectation was wrong
- [x] 5.3 Remove tests made genuinely obsolete, stating the reason — none was obsolete

## 6. Ejecutar regresión

- [ ] 6.1 `mvn test -pl backend-api` — unit + integration — not run: the change has no Java file
- [ ] 6.2 `mvn jacoco:check -pl backend-api` — coverage ratchet floor — not run: the change has no Java file
- [ ] 6.3 `mvn verify -pl backend-api` — all quality gates (Checkstyle, SpotBugs) — not run: the change has no Java file
- [ ] 6.4 `cd backend-api/api-test && npx @usebruno/cli run --env Development` — Bruno API suite — not run: no endpoint changes
- [x] 6.5 No `@Disabled` or skipped tests without documented, approved justification — none is skipped; the two tests that contradicted the approved kit were corrected with the approval of the plan

## 7. Ejecutar Playwright

- [x] 7.1 Add/update the E2E specs listed in design.md — Playwright Strategy
- [ ] 7.2 `cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test` — all green (`BASE_URL` defaults to `http://localhost:3000`) — not run: the product's screens do not change. The Pages site's own specs ran: 85 passed, and the drawer test is skipped on desktop by design
- [ ] 7.3 Verify the affected screens at 320px, 768px and 1024px — run on the site's two projects, mobile and desktop, not at the three widths
- [ ] 7.4 If the change has no UI surface, record "n/a — no UI surface" here with the reason

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Update every permanent document listed in proposal.md — Documentation Impact
- [ ] 8.2 Update OpenAPI/Swagger annotations if endpoints changed, and verify in Swagger UI — n/a: no endpoint changes
- [x] 8.3 Update `CHANGELOG.md` (`[Unreleased]`) for user-visible changes
- [ ] 8.4 Archive superseded documents into `docs/000-archive/` — n/a: the second model was deleted; git keeps it
- [x] 8.5 Confirm no information was duplicated — permanent docs remain the single source of truth
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --fix` — mirrors every CI gate — not run: the factory's gate runs it after the stage

## 9. Commits atómicos

- [ ] 9.1 Commit in small, self-contained units, Conventional Commits format
- [ ] 9.2 Every commit message ends with `Closes #<issue-number>`
- [ ] 9.3 No secrets, no commented-out code, no unrelated changes
- [ ] 9.4 Record the commit SHAs in `traceability.md`

## 10. Pull Request y validación CI

- [x] 10.1 Archive this change in the PR: `cd docs && openspec archive <change-name> --yes` (skip only if `.openspec.yaml` sets `multi_pr: true`)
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

## Deviations

- *Mechanical.* `/docs/architecture/code/` stays as a short page on how to change the model. Its address is public and
  `github-page/e2e/site.spec.ts` opens it. The views are shown only on `/docs/architecture/model/`. It changes no
  scope, contract, data or permission.
- *Asked by the Owner when approving the plan (APR-287).* The published text about merging says only what is true today.
  That adds `docs/200-architecture/208-devsecops/README.md`, `github-page/app/ai-sdlc/quality-gates/page.tsx` and its
  translation to the change; the plan had left the first two as they were.
- *Mechanical.* Some relations in the model use `->` and not a kind: the test helper `relations()` in
  `architecture/likec4/scripts/model-source.mjs` does not read a kinded relation.

## Definition of Done

<!-- Per CONSTITUTION.md §3. Every box must be checked before the change is Done. -->

- [x] Issue linked to a Use Case, with Acceptance Criteria
- [x] Specification written and reviewed (Gate 1)
- [x] Tests designed and written first, observed failing (Gate 2)
- [ ] Full suite green: unit, integration, regression, E2E
- [ ] Coverage at or above the JaCoCo ratchet floor
- [ ] Playwright E2E green for UI changes
- [x] Permanent documentation updated, consistent, not duplicated (Gate 3)
- [ ] Commits atomic and conventional, referencing the Issue
- [ ] PR created, CI green, review approved (Gate 4)
- [ ] Merged, deployed, smoke test passed, Issue closed (Gate 5)
- [ ] `traceability.md` complete from Issue through Release
