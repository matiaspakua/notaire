> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Issue #2549 records one sample: 674.1 MiB RSS against a 300 MB line. The container limit is 1024 MiB.

## Goals / Non-Goals

**Goals:**

- The use case and the sample agree.
- The 300 MB line stays attached to the notary's computer.

**Non-Goals:**

- A new load run.
- Changing `mem_limit` or JVM flags.

## Decisions

See ADR-035.

## Riesgos / Trade-offs

- [A reader still applies 300 MB to the API] → CU74 step 3 names the container and the sample.

## Testing Strategy

| Scenario | Test level | Test class / file |
|----------|------------|-------------------|
| CU74 and #70 name both budgets | unit | `docs/tests/test_memory_budget.py` |

## Regression Strategy

`python3 docs/tests/test_docs_links.py` and `python3 docs/tests/test_adr_index_complete.py`.

## Playwright Strategy

No screen changes. No Playwright spec.

## Deployment Strategy

Docs only. No deploy.

## Rollback Strategy

Revert the commit. CU74 again requires 300 MB per process and the test fails.
