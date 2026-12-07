> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md.

## Goals / Non-Goals

**Goals:** both living docs name `NOTAIRE_GH_SECRET` and the insteadOf for `https://github.com/draclab/` only. A test rejects `ghp_` and `github_pat_` in those files.

**Non-Goals:** no token value. No change to the `matiaspakua` insteadOf.

## Decisions

- The command is shown with `${NOTAIRE_GH_SECRET}` so the document is copyable and still contains no secret.
- Alternative discarded: a second generic `github.com` insteadOf. That would replace the App token used for this repository.

## Riesgos / Trade-offs

- [An agent copies the command into a log] → the shell expands the variable; the doc tells them not to print it.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Both docs name the secret and the insteadOf, and contain no token prefix | unit | `workspace/tests/test_draclab_checkout_secret.py` |

- TDD: the test failed because `NOTAIRE_GH_SECRET` was absent from `AGENTS.md`.
- Coverage impact: process test. Floors unchanged.

## Regression Strategy

- Existing tests affected: none.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: not selected. Paths are docs, AGENTS.md and a workspace test.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change. The pages group still runs because `docs/` and `CHANGELOG.md` are in the diff.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: docs only.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: the unit test passes.

## Rollback Strategy

- Revert safe: yes. Agents lose the written rule.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none.
