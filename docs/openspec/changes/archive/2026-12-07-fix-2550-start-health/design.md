> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md — Objetivo. The script waits 90 × 2 seconds on `/actuator/health`. Compose marked the API unhealthy at `start_period: 90s` plus five 15s retries, and `set -e` aborted before that loop.

## Goals / Non-Goals

**Goals:**

- A non-zero `compose up` does not skip the actuator wait.
- After the API is UP, the frontend container exists.
- Backend `start_period` is at least the script wait.

**Non-Goals:**

- No change to Flyway or the image.
- Prod compose is unchanged.

## Decisions

- Capture `compose_rc` instead of `|| true`, and print the code, so the operator still sees the flap.
- `up -d frontend` after the API loop is idempotent when the first up already created it.
- Alternative discarded: remove `depends_on: service_healthy`. The frontend would start against a dead API.

## Riesgos / Trade-offs

- [A truly dead API still waits 180s] → that wait already existed; the script then exits 1 with logs.
- [start_period 180s delays an unhealthy signal] → it matches the script budget the operator already waits.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| compose failure still reaches the actuator wait | unit | `workspace.tests.test_start_sh_health_wait` |
| frontend starts after the API is ready | unit | same |
| start_period covers the script wait | unit | same |

- TDD: the three tests failed before the script and compose edits (`compose_rc` missing, `up -d frontend` missing, start_period parser then 90s < 180s).
- Coverage impact: no Java. Floor unchanged.

## Regression Strategy

- Existing tests affected: none assert `start_period: 90s`.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno API suite: included because `workspace/stack/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI surface. The script only changes when the frontend container is created.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: local and cloud `start.sh` only.
- Configuration or `.env` keys to add: none.
- Feature flag: no
- Smoke test after deploy (Gate 5): `bash workspace/stack/start.sh --skip-build` exits 0 when `/actuator/health` is UP.

## Rollback Strategy

- Revert safe: yes. Restores the early exit and the 90s start_period.
- Database rollback: none needed
- Data written under the new behavior after revert: none from this script change.
- Blast radius if rollback is delayed: cold starts wait out Flyway instead of exiting 1 early.
