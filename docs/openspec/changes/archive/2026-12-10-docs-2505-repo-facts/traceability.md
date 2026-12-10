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
| Issue | #2505 | in-progress |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/docs-2505-repo-facts/` | skip_specs |
| Branch | `cursor/docs-2505-repo-facts-de2d` | created |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| One generator, marked blocks in the SAD and TEST-PLAN | `docs/tests/test_repo_facts.py` `DriftTest.test_marked_blocks_match_the_tree` | passing |
| Counts are read from the tree | `CollectTest.test_counts_come_from_the_tree` | passing |
| Playwright uses the fleet file when suites are not vendored | `CollectTest.test_playwright_count_uses_the_fleet_file_when_suites_are_not_vendored` | passing |
| Drift test in `docs/verify.sh` | `docs/verify.sh` calls `test_repo_facts.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/201-SAD/sad.md` | yes | pending |
| `docs/300-development/303-testing/TEST-PLAN.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | `skip_specs: true`; issue #2505 |
| 2 | Failing tests written, test cases designed | yes | `FileNotFoundError` before `repo_facts.py` existed |
| 3 | Suite green, coverage held, docs updated | pending | `python3 docs/tests/test_repo_facts.py` |
| 4 | CI green, review approved, no conflicts | pending | |
| 5 | Deployed, smoke test passed, Issue closed | pending | |

## Exceptions

No exception. Groups 6 and 7 are n/a because the change does not touch Java, the API, or a screen.
