> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

The Dependabot commit only changes the frontend lockfile and package manifest. `main` had moved ahead, so the branch needed a merge. The gate requires an OpenSpec path in the pull-request diff.

## Goals / Non-Goals

**Goals:**

- The pull-request diff contains an archived change.
- Frontend typecheck, tests and build still pass on the merged head.

**Non-Goals:**

- Choosing new libraries.
- Changing application code.

## Decisions

`skip_specs: true` because no product requirement changes. The versions stay the ones Dependabot selected.

## Riesgos / Trade-offs

- [A patched library changes runtime behavior] → `preflight.sh --full` runs the frontend suite and, because `frontend/` selects the stack group, the server-backed suites.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| The lockfile still installs and the frontend suite passes | preflight | `bash workspace/sdlc/preflight.sh --full` |

- New unit tests (`src/test/java/.../unit/`): none
- New integration tests (`src/test/java/.../integration/`): none
- Coverage impact (JaCoCo raise-only floor; Owner >90% target #2046): no Java change

## Regression Strategy

- Existing tests affected: the frontend suite and the stack suites selected by `frontend/`
- Full suite command: `bash workspace/sdlc/preflight.sh --full`
- HTTP/Bruno API suite: included when the stack group runs
- Legacy paths at risk (e.g. `jpa` package, `frontend-swing`): none

## Playwright Strategy

n/a for a new screen. The stack group of `--full` still runs the existing Playwright suite.

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: none
- Golden path covered: existing suite
- Edge / error paths covered: existing suite
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop): existing suite
- Command: the preflight stack group

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: frontend image only, after merge
- Configuration or `.env` keys to add (add to `.env.example`, never commit secrets): none
- Feature flag: no
- Smoke test after deploy (Gate 5): frontend CI on the final head

## Rollback Strategy

- Revert safe: yes. The lockfile revert restores the previous versions.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: the frontend runs the patched libraries

## Migration Plan

Merge `main`, archive this change, run preflight, push, dispatch `frontend-ci` on the new head.

## Open Questions

None.
