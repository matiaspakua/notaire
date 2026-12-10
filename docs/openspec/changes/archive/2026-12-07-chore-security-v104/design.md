> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The security repository merged PR #8 and the annotated tag `security-v1.0.4` points at `f586a6dacb92eb28eca848e159807b7e54eb2191`.

## Goals / Non-Goals

**Goals:** the product gitlink and the living pin sentences match that tag.

**Non-Goals:** no idle timeout. No product session change.

## Decisions

- Pin the merge commit the tag peels to, the same way `security-v1.0.3` was pinned to its peeled commit.
- Alternative discarded: pinning the tag object id. Notaire records the peeled commit.

## Riesgos / Trade-offs

- [The submodule docs and the product disagree again] → `test_security_pin.py` reads both.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Docs and gitlink name security-v1.0.4 and the peeled commit | unit | `workspace/tests/test_security_pin.py` |

- TDD: the test failed because `AGENTS.md` still said `security-v1.0.3`.
- Coverage impact: process test. Floors unchanged.

## Regression Strategy

- Existing tests affected: none.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: not selected. Paths are docs, AGENTS.md and a workspace test.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change. The pages group runs because docs and CHANGELOG change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: submodule only.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: the pin test.

## Rollback Strategy

- Revert safe: yes. Returns the gitlink to `security-v1.0.3`.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none for runtime. The docs would describe 12 hours while the submodule copy describes 24.
