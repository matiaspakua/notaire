> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. `pages-ci.yml` on main runs `node --test scripts/mermaid.test.mjs`.

## Goals / Non-Goals

**Goals:** the guard fails if any workflow passes a directory (an argument ending in `/`) to `node --test`.

**Non-Goals:** no workflow edit. No plan note.

## Decisions

- Keep main's file argument. A glob would also be legal on Node 22, and it is not needed while one test file exists.
- Alternative discarded: shipping the glob from the old branch. It duplicates the fix already on main.

## Riesgos / Trade-offs

- [A new test file is added and the workflow is not updated] → the guard does not require every test file to be listed. It only rejects a directory. Adding a file still needs a workflow edit.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| No workflow passes a directory; a directory is reported and a glob is not | unit | `workspace/tests/test_workflows_node_test_args.py` |

- The test was already on the branch and passes against main's workflow: 2 tests, OK.
- Coverage impact: process test. Floors unchanged.

## Regression Strategy

- Existing tests affected: none.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: not selected. The diff is the test, the changelog and this change folder.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change. The pages group runs because `docs/` and `CHANGELOG.md` are in the diff.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: none.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: the unit test.

## Rollback Strategy

- Revert safe: yes. Removes the guard.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none.
