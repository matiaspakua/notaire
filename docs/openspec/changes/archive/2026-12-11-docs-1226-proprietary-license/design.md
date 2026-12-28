> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Issue #1226 is the license decision. The README badge and the license section disagree.

## Goals / Non-Goals

**Goals:**

- One statement: the application is proprietary.
- A test that fails if the MIT badge or a root `LICENSE` link returns.

**Non-Goals:**

- Relicensing submodules.
- Adding an open-source LICENSE file.

## Decisions

Stay proprietary. See ADR-034 for the cost, quality, and functionality comparison.

## Riesgos / Trade-offs

- [Someone expected MIT because of the badge] → the license section already said proprietary. The badge was the inconsistency.

## Testing Strategy

| Scenario | Test level | Test class / file |
|----------|------------|-------------------|
| README matches the proprietary decision | unit | `docs/tests/test_license_decision.py` |

## Regression Strategy

`python3 docs/tests/test_docs_links.py` and `python3 docs/tests/test_adr_index_complete.py`.

## Playwright Strategy

No screen in `frontend/` or `github-page/` changes. No Playwright spec.

## Deployment Strategy

Docs only. No deploy.

## Rollback Strategy

Revert the commit. The README badge returns and the test fails again.
