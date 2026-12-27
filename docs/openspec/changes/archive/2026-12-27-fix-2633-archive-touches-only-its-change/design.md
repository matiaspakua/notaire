# Design

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

See the change record [`../../archive-touches-only-its-change.md`](../../archive-touches-only-its-change.md).
The current command calls the linter without `--no-globs`, stages whole folders,
reads specifications from `git diff HEAD`, and matches archives by suffix.

## Goals / Non-Goals

**Goals:**

- Correct and commit only the archived change and the specifications it updates.
- Leave every other file, including pending edits, as it was.
- Fail with a named cause and allow the same command to finish later.

**Non-Goals:**

- Repairing links broken by the archive move (NOTA-18).
- Changing Markdown rules or cleaning findings elsewhere.

## Decisions

- Specifications come from the change deltas, so a rerun sees the same set after the archive.
- `git commit --only` with exact literal paths leaves other staged edits staged.
- Every symbolic link in the change is refused before anything moves.
- Pending edits in a specification the change updates stop the command before the archive.
- A lint or link failure leaves the archive in place; the rerun finishes it.

## Riesgos / Trade-offs

- If `openspec archive` fails after writing a specification, a person restores that specification before the rerun.
- A rerun lists only what it corrected itself.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Archive autofix stays inside the change and its specs | integration | `workspace/tests/test_finish_openspec_change_real_tools.py` |
| Archive is followed by markdownlint autofix | integration | `workspace/tests/test_finish_openspec_change_real_tools.py` |
| Missing linter stops before the archive | unit | `workspace/tests/test_finish_openspec_change.py` |

Tests were written first and observed failing on the base command (factory stage Red).

## Regression Strategy

- Existing tests affected: `workspace/tests/test_finish_openspec_change.py` (fixtures now use a real git repository; assertions kept, linter planted where the command now requires it).
- Full suite command: the two unittest files above; `mvn verify -pl backend-api` is unchanged.
- HTTP/Bruno API suite: n/a — no API change.
- Legacy paths at risk: none.

## Playwright Strategy

n/a — no UI surface.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: none
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): run the archive command on a sample change

## Rollback Strategy

- Revert safe: yes — revert the pull request
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: the old command can rewrite unrelated Markdown again
