# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2641 | open |
| Use Case | CU77 — Operations Monitoring and Incident Management | updated |
| Specification | `docs/openspec/changes/feat-2641-services-run-without-root/` | passed |
| Branch | `factory/NOTA-22` | created |
| Tasks | `tasks.md` | in progress |
| Commits | branch `factory/NOTA-22` in infrastructure and in this repository | done |
| Pull Request | matiaspakua/infrastructure#15, #2643 | open |
| CI run | https://github.com/matiaspakua/infrastructure/actions/runs/52240416926 (verify, manifest-scan, cluster) | passed |
| Merge commit | infrastructure `f270e51e8afefa82c59ce7842f3aa4db631e5236` | merged |
| Release / tag | `infra-v1.2.0` | tagged |
| Smoke test | `infra/docs/reports/2026-12-28-cluster-check.md` | passed by hand on kind |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Every container declares the five restrictions | `infra/tests/_restrictions.py` | passing |
| Trivy reports no HIGH or CRITICAL | infrastructure CI manifest scan | passing |
| A running service is not root | `infra/scripts/cluster_check.py` | passing (real runs, see the report) |
| Empty cluster becomes ready | `infra/scripts/cluster_check.py` | passing (real runs, see the report) |
| A user goes through the proxy | `infra/scripts/cluster_check.py` | passing (real runs, see the report) |
| Production compose still answers on port 80 | `infra/tests/test_ingress_actuator.py` | passing |
| A volume written before the change keeps every row | `test_database_folder_is_chosen_by_what_the_volume_holds` | passing |
| Undo keeps every record | page undo tests | passing |
| The page asks for a verified copy | `test_changelog_asks_for_a_copy_before_updating` | passing |
| A missing restriction fails verification | `test_a_missing_restriction_names_service_and_restriction` | passing |
| The cluster check names FAIL or NOT RUN | `infra/tests/_cluster_check_cases.py` | passing |
| The guide matches the manifests | `docs/tests/test_deployment_restrictions.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/202-ADR/ADR-040-services-without-root.md` | yes | pending |
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | #2641, this folder |
| 2 | Failing tests written, test cases designed | yes | Red stage |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
