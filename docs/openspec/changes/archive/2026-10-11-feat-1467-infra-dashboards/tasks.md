> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5, §6.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #1467 exists and is linked to CU77
- [x] 1.2 CU77 documentation exists
- [x] 1.3 Acceptance Criteria are scenarios in `specs/infra-dashboards/spec.md`
- [x] 1.4 Impact Analysis confirmed in `proposal.md`
- [x] 1.5 No new ADR (ADR-016 covers it, no new ADR)
- [x] 1.6 Issue moved to IN PROGRESS (`in-progress` label + claim comment)

## 2. Create branch

- [x] 2.1 `git fetch origin` and branch from `origin/main`
- [x] 2.2 `feat/1467_infra_dashboards`
- [x] 2.3 Branch recorded in `traceability.md`

## 3. Gate 2 — Write tests (TDD, failing first)

- [x] 3.1 Enumerate cases from the spec scenarios
- [x] 3.2 Write `infra/tests/test_infra_dashboards.py`
- [x] 3.3 Run it and observe it fail
- [x] 3.4 Every scenario maps to a test (`traceability.md`)

## 4. Implementation

- [x] 4.1 Scrape jobs for Tempo, Alertmanager, Promtail; collector internal metrics
- [x] 4.2 Dashboards `notaire-infra-resources` and `notaire-frontend`
- [x] 4.3 Dashboards `notaire-observability-health` and `notaire-traces`
- [x] 4.4 Register the guard in `infra/verify.sh`

## 5. Update existing tests

- [x] 5.1 Existing `infra/tests/test_*.py` still pass

## 6. Run regression

- [x] 6.1 `bash infra/verify.sh`
- [ ] 6.2 `bash workspace/sdlc/preflight.sh`
- [x] 6.3 Live run of every panel query via the Grafana datasource proxy

## 7. Playwright

- [x] 7.1 Not applicable (no product UI change)

## 8. Gate 3 — Update permanent documentation

- [x] 8.1 `infra/MODULE.md`, `infra/docs/DEFINITION.md`, `infra/docs/OPERATION.md`
- [x] 8.2 `infra/docs/DEFINITION.md`
- [x] 8.3 `docs/200-architecture/207-monitoring/README.md`

## 9. Atomic commits

- [ ] 9.1 Conventional Commits; the final commit carries `Closes #1467`

## 10. Pull Request and CI validation

- [ ] 10.1 Push and open the PR targeting `main`
- [ ] 10.2 PR is `MERGEABLE`, CI green

## 11. Deploy

- [ ] 11.1 Reload Prometheus, restart the collector

## 12. Gate 5 — Smoke and close

- [ ] 12.1 Every panel query runs without error
- [ ] 12.2 Close #1467 after merge and smoke test

## Definition of Done

- [ ] Guards green, live panel queries verified, docs updated
