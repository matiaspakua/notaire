> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Notaire consumes `draclab/ai_sdlc` as `framework/ai-sdlc`. The recorded commit is `47d0f074` and reports kit 1.2.0. Pull request #20 merged as `12d2690` and that tree reports kit 2.0.0. The commit is not pointed at by `aisdlc-v1.1.0`, `aisdlc-v1.2.0`, or `aisdlc-v2.0.0`.

## Goals / Non-Goals

**Goals:**

- The gitlink and the adoption test name `12d2690f6a70bd21aaea370173c0121d690a7f84`.
- The checked-out kit reports `__version__ = "2.0.0"`.
- `aisdlc doctor` and `aisdlc skills` pass on the Notaire profile.

**Non-Goals:**

- Publishing a new kit tag from Notaire.

## Decisions

Pin the merge commit, not a branch name. The adoption test failed first: it expected `12d2690` while the gitlink was still `47d0f074`.

## Riesgos / Trade-offs

- [Kit 2.0 breaks the adopter] → doctor and skills were run on this checkout and both exited 0.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Pin matches 2.0.0 | unit | `test_aisdlc_adoption.py` |
| Profile still doctors | command | `aisdlc doctor` |

- New unit tests: the expected SHA in the existing adoption test
- New integration tests: none
- Coverage impact: none

The pin assertion failed before the gitlink moved.

## Regression Strategy

- Existing tests affected: `WiringTest.test_framework_is_submodule_pinned_to_owner_approved_main`
- Full suite: `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight
- Legacy paths: none

## Playwright Strategy

n/a - no new screen. Pages typecheck covers `docs-content.ts`.

- Specs: none added
- Golden path: existing
- Edge: existing
- Viewports: existing
- Command: preflight

## Deployment Strategy

- Flyway migration required: no
- Deployment order: none
- Configuration: none
- Feature flag: no
- Smoke: doctor on the pinned kit

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: the kit checkout only

## Migration Plan

One gitlink move.

## Open Questions

None.
