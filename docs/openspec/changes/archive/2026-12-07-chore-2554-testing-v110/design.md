> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

See proposal.md — Objetivo. `git ls-remote` of `refs/tags/testing-v1.1.0^{}` is `769896822a658bd5d87a8b0b91054977ca617a6c`. That commit contains `e2e/tests/TS-0160-deed-numbering-correlative.spec.ts` and 108 `*.spec.ts` files.

## Goals / Non-Goals

**Goals:**

- Callers and living docs name that tag and SHA.
- The pin test fails on `1d7e6a19` and passes on `76989682`.
- TS-0160 runs against the product checkout.

**Non-Goals:**

- No product code change. #2545 stays closed.
- Archived OpenSpec and the 2026-12-05 maintenance note stay as history.

## Decisions

- Pin the peeled commit, not the annotated tag object `2b111f63`.
- `skip_specs: true` because `testing-reusable-workflows` already requires a SHA pin and does not name the tag.
- Alternative discarded: float `main`. The spec forbids a branch tip as the only pin.

## Riesgos / Trade-offs

- [The new workflow YAML is incompatible] → the tag is published and TS-0160 is on that commit; preflight `--full` runs the suite from that checkout.
- [Pages Spanish coverage] → the version token change does not add English prose.
- [`AGENTS.md` is owner-only] → the worker does not merge.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| callers pin the v1.1.0 SHA | unit | `workspace.tests.test_testing_workflow_pin` |
| TS-0160 exists and passes | E2E | `TS-0160-deed-numbering-correlative.spec.ts` at the tag |

- New unit tests: the SHA assertion in the existing pin test.
- New integration tests: none.
- TDD: the assertion failed with the SHA not found in `playwright-e2e.yml` before the callers moved.
- Coverage impact: no Java change. JaCoCo floor unchanged.

## Regression Strategy

- Existing tests affected: `test_testing_workflow_pin` now requires this SHA. `artifacts.test.ts` reads `e2eSpecCount` from the facts file (108).
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno API suite: included when the stack group runs.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI surface in this repository. TS-0160 is an API spec in notaire-testing. It runs with `NOTAIRE_TESTING_ROOT` pointed at `testing-v1.1.0`.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: workflow callers apply on the next version tag, not on this merge (#2001).
- Configuration or `.env` keys to add: none.
- Feature flag: no
- Smoke test after deploy (Gate 5): a tag run uses the new reusable workflow SHA.

## Rollback Strategy

- Revert safe: yes. Restores the `testing-v1.0.2` SHA. No schema and no stored data.
- Database rollback: none needed
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: release CI calls the v1.1.0 workflows.
