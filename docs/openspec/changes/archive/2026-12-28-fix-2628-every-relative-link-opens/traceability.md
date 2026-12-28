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
| Issue | #2628 | in-progress |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/fix-2628-every-relative-link-opens/` | Gate 1 |
| Branch | `factory/NOTA-18` | created |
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
| Every tracked document is read | `docs/tests/test_docs_links.py` | pending |
| Constitution links one or two folders short | `workspace/tests/test_markdown_links.py` | pending |
| Gone target becomes plain text | `workspace/tests/test_markdown_links.py` | pending |
| Repair changes only link targets | `workspace/tests/test_markdown_links.py` | pending |
| Second repair changes nothing | `workspace/tests/test_markdown_links.py` | pending |
| No match or several matches | `workspace/tests/test_markdown_links.py` | pending |
| Failure names document, line, target and repair | `docs/tests/test_docs_links.py` | pending |
| Moved or deleted target | `workspace/tests/test_markdown_links.py` | pending |
| Case, outside, untracked | `workspace/tests/test_markdown_links.py` | pending |
| Addresses, anchors, code, spaces, accents | `workspace/tests/test_markdown_links.py` | pending |
| No document or unreadable document | `workspace/tests/test_markdown_links.py` | pending |
| Exemption faults | `docs/tests/test_docs_links.py` | pending |
| Seeded change has working links | `workspace/tests/test_validate_sdlc_plan.py` | pending |
| Archive keeps links open | `workspace/tests/test_finish_openspec_change.py` | pending |
| Hand archive is repaired by the named command | `workspace/tests/test_markdown_links.py` | pending |
| Missing submodule is not verified | `workspace/tests/test_markdown_links.py` | pending |
| Large archive repair reopens no change | `workspace/tests/test_openspec_archive_hygiene.py` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/docs-quality/spec.md` | yes | pending |
| `docs/openspec/NOTAIRE-ADAPTATIONS.md` | yes | pending |
| `docs/300-development/DOCUMENTATION-AUDIT-2026-11.md` | yes | pending |
| `workspace/MODULE.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this folder |
| 2 | Failing tests written, test cases designed | yes | Red |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
