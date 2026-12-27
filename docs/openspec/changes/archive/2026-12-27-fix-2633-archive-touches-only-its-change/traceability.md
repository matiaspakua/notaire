# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2633 | in-progress |
| Use Case | CU76 – Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/fix-2633-archive-touches-only-its-change/` | Gate 1 passed |
| Branch | `factory/NOTA-21` | created by the factory |
| Tasks | `tasks.md` | implementation done; archive and merge pending |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Archive autofix stays inside the change and its specs | `workspace/tests/test_finish_openspec_change_real_tools.py::RealToolsTest.test_2633_archive_does_not_rewrite_unrelated_markdown` | passing |
| Archive is followed by markdownlint autofix | `workspace/tests/test_finish_openspec_change_real_tools.py::RealToolsTest.test_modified_and_created_specs_have_no_findings_left` | passing |
| Missing linter stops before the archive | `workspace/tests/test_finish_openspec_change.py::FinishChangeTest.test_missing_linter_stops_before_the_archive` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/openspec-scaffold-markdownlint/spec.md` | yes | pending |
| `.claude/rules/ai-agent-workflow.md` | pending if the edit is refused | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | passed | `bash workspace/sdlc/validate-sdlc-plan.sh fix-2633-archive-touches-only-its-change` |
| 2 | Failing tests written, test cases designed | passed | factory stage Red |
| 3 | Suite green, coverage held, docs updated | pending | factory gates after this stage |
| 4 | CI green, review approved, no conflicts | pending | |
| 5 | Deployed, smoke test passed, Issue closed | pending | |

## Exceptions

None.
