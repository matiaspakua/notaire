> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

Archive, markdownlint, and the commit were separate. ADR-033 once linked a change path that archive had moved.

## Goals / Non-Goals

**Goals:**

- One command for an active change, and the same command again if archive already happened and the commit did not.
- The commit says `Closes #<issue>` and, when given, the test name.

**Non-Goals:**

- A new `aisdlc` subcommand in the kit. The issue allows a workspace script.
- Linting the whole repository.

## Decisions

`finish` validates and archives only while `docs/openspec/changes/<change>` exists. It then runs `markdownlint-cli2 --fix` on the archived notes and on synced specs already in `git diff`. It commits only `docs/openspec/changes` and `docs/openspec/specs`.

A Markdown link whose target contains the change name and does not resolve is a failure, printed, and the commit does not run. Links inside the moved folder stay valid because the files move with it.

The change name must be a slug so it cannot change the command arguments.

## Riesgos / Trade-offs

- [markdownlint is not installed] → the command fails on that step instead of skipping the lint. The unit test supplies the runner.
- [A second archive directory ends with the same slug] → the newest dated directory is the one that is linted.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| A link to the active folder fails after archive and does not commit | unit | `workspace/tests/test_finish_openspec_change.py` |
| A resolved archive link is committed with Closes and the test name | unit | same |
| A missing change does not archive | unit | same |

- New unit tests (`src/test/java/.../unit/`): none
- New integration tests (`src/test/java/.../integration/`): none
- Coverage impact (JaCoCo raise-only floor; Owner >90% target #2046): no Java change

The tests failed with `FileNotFoundError` before `finish_openspec_change.py` existed.

## Regression Strategy

- Existing tests affected: none
- Full suite command: `python3 workspace/tests/test_finish_openspec_change.py`, then `bash workspace/sdlc/preflight.sh --full`
- HTTP/Bruno API suite: n/a - no API change
- Legacy paths at risk (e.g. `jpa` package, `frontend-swing`): none

## Playwright Strategy

n/a - no UI surface. The change is a Python command and two short doc lines.

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: none
- Golden path covered: n/a
- Edge / error paths covered: n/a
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop): n/a
- Command: n/a

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: no image change
- Configuration or `.env` keys to add (add to `.env.example`, never commit secrets): none
- Feature flag: no
- Smoke test after deploy (Gate 5): `python3 workspace/tests/test_finish_openspec_change.py`

## Rollback Strategy

- Revert safe: yes. No data is written.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: agents keep using the four manual steps

## Migration Plan

Use the command on the next change. This change is archived with the OpenSpec CLI because the linter binary is not installed in the worktree that wrote it.

## Open Questions

None.
