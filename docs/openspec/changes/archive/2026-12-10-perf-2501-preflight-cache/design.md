> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. Pass markers today are per commit (#2493).

## Goals / Non-Goals

**Goals:** skip a group when its tree hash and the gate scripts match a stored pass of equal or stronger mode.

**Non-Goals:** `--all` still runs every group. A failed preflight does not write the cache.

## Decisions

- Strength is fast < default < full < all. `--all` never skips. A full pass covers default and fast.
- The cache file lives in the git common directory, not in the commit.
- Alternative discarded: hashing only the commit. That is the #2493 marker and does not skip a docs commit that leaves the backend tree alone.

## Riesgos / Trade-offs

- [A dirty worktree differs from HEAD] → the hash is `git ls-tree HEAD`. Uncommitted edits are not in the hash. Run preflight on the commit that will be pushed, which is already the pass-marker rule.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Same hash skips; full covers default; default does not cover full; `--all` never skips; a file or gate script change alters the digest | unit | `workspace/tests/test_preflight_group_cache.py` |

- TDD: the tests errored with `FileNotFoundError` for the module, then 8 tests passed.
- Coverage impact: process test. Floors unchanged.

## Regression Strategy

- Existing tests affected: `test_preflight_affected.py` still passes.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: not selected. The diff is workspace/sdlc, a test, changelog and this folder. Pages is selected by docs and CHANGELOG.
- Legacy paths at risk: a cache hit must not hide a real group failure. Failures do not write the cache.

## Playwright Strategy

Pages Playwright runs because docs and CHANGELOG change. No product UI change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: none.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: a second preflight of an unchanged group prints `cached content hash`.

## Rollback Strategy

- Revert safe: yes. Groups run every time again.
- Database rollback: none.
- Data written under the new behavior after revert: the cache file can be deleted; it is not in git.
- Blast radius if rollback is delayed: a stale skip if the hash missed a path. The prefixes are the same table as `preflight_affected.py`.
