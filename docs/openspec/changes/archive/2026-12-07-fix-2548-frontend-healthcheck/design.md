> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The runner stage already installs wget and runs as `nextjs`.

## Goals / Non-Goals

**Goals:** HEALTHCHECK matches compose: 15s interval, 10s timeout, 60s start period, 5 retries, GET `/`.

**Non-Goals:** no change to the compose probe itself.

## Decisions

- Use the same wget spider as compose so Docker and Compose agree.
- Alternative discarded: a waiver in the security register. The instruction is one line and wget is already installed.

## Riesgos / Trade-offs

- [wget is not executable by nextjs] → Alpine wget is on the default PATH and world-executable. The image already comments that wget is for the healthcheck.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| runner stage probes the frontend root | unit | `workspace.tests.test_frontend_image_healthcheck` |

- TDD: the test failed with `HEALTHCHECK` not found before the instruction was added.
- Coverage impact: no Java.

## Regression Strategy

- Existing tests affected: none read the Dockerfile probe.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `frontend/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI behavior change. The probe only checks that the server answers.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: the instruction ships in the next frontend image tag.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: `docker inspect` shows a Health key on the frontend image.

## Rollback Strategy

- Revert safe: yes. Removes the instruction. Compose still has its own probe.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none for request handling.
