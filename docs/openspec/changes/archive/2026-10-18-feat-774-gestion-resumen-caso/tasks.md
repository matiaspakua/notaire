> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #774 exists, labeled, linked to CU07
- [x] 1.2 Use Case documentation exists
- [x] 1.3 Acceptance Criteria defined as scenarios (or `skip_specs` justified)
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR — n/a unless the design says otherwise
- [ ] 1.6 Move the Issue to IN PROGRESS (comment with the branch link)

## 2. Crear branch

- [x] 2.1 `git fetch origin main`
- [x] 2.2 `git checkout -b feat/774_gestion_workflow_links`
- [x] 2.3 Branch name recorded in `traceability.md`
- [x] 2.4 Run `bash workspace/sdlc/validate-sdlc-plan.sh feat-774-gestion-resumen-caso`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases: deed with testimony and copy, no movements, withdrawn, no deed, unknown id, dialog
- [x] 3.2 Add the failing unit, integration and hook tests; observed failing
- [x] 3.3 Every scenario maps to a test

## 4. Implementación

- [x] 4.1 Add DTOs and service
- [x] 4.2 Add the endpoint and regenerate OpenAPI
- [x] 4.3 Add the hook, dialog and i18n
- [x] 4.4 Tests green

## 5. Actualizar tests existentes

- [x] 5.1 Existing affected tests updated without weakening assertions
- [x] 5.2 No dead code or references remain

## 6. Ejecutar regresión

- [x] 6.1 `mvn test -pl backend-api -Dtest=ManagementCaseSummary*`
- [x] 6.2 Coverage gate — `mvn verify -pl backend-api` keeps the ratchet floor
- [x] 6.3 `bash workspace/sdlc/preflight.sh` (or the subset the environment allows)
- [x] 6.4 No `@Disabled` tests

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 `CHANGELOG.md` — one entry
- [x] 8.2 `backend-api/openapi/openapi.yaml` — regenerated
- [x] 8.3 `docs/300-development/303-testing/CU-API-MATRIX.csv` — row for the new endpoint

## 9. Commits atómicos

- [ ] 9.1 One logical change per commit, Conventional Commits
- [ ] 9.2 Only the final commit carries `Closes #774`; others `Refs #774`
- [ ] 9.3 No secrets, no commented-out code

## 10. Pull Request y validación CI

- [ ] 10.1 `git push -u origin feat/774_gestion_workflow_links`
- [ ] 10.2 Open PR `[#774] feat(managements): add a case summary of deeds, testimonies, copies and payments (slice of #774)`
- [ ] 10.3 Wait for all required workflows
- [ ] 10.4 Gate 4 — CI green, review approved, no conflicts

## 11. Deploy

- [ ] 11.1 Owner merges via the PR — never push to `main`
- [ ] 11.2 Confirm `cd.yml` ran green on `main`

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke: CI green on the merge commit; the case summary opens from the managements screen
- [ ] 12.2 Rollback path (revert PR) still valid
- [ ] 12.3 Close Issue #774 referencing the PR
- [ ] 12.4 Archive the change: `openspec archive feat-774-gestion-resumen-caso`

## Definition of Done

- [ ] Issue linked to a Use Case, with Acceptance Criteria
- [ ] Specification written (Gate 1)
- [ ] Failing tests observed (Gate 2)
- [ ] Implementation passes tests and required CI (Gate 3–4)
- [ ] Permanent documentation updated and consistent
- [ ] Commits atomic, Conventional Commits, `Closes #774` on the last
- [ ] Merged via PR; smoke evidence recorded; Issue closed (Gate 5)
