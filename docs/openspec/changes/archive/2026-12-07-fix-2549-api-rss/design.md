> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. Measurements on 2026-12-07, container `notary-backend`, limit 1 GiB, k6 v1.6.1 `K6_PROFILE=smoke` (exit 0 on the shipped flags).

| Flags | Idle docker / VmRSS | After smoke docker / VmRSS | k6 |
|-------|---------------------|----------------------------|----|
| G1, MaxRAMPercentage=70, Xms128m | 694.6–695 MiB / 682332–682692 kB | 722.5 MiB / 709840 kB (peak sample 709764 kB) | exit 0 |
| Serial GC, MaxRAMPercentage=30, MaxMetaspaceSize=192m, ReservedCodeCacheSize=64m, Xms64m | 448.7–449 MiB / 431044–431176 kB | 470.3 MiB / 451984 kB (peak sample 451956 kB) | exit 0 |
| Serial GC, MaxRAMPercentage=20, MaxMetaspaceSize=128m | 434.2 MiB / 416040 kB | not completed | exit 107, login body null |

## Goals / Non-Goals

**Goals:** ship the 30% Serial GC budget. The image test keeps the flags from drifting back to G1 at 70%.

**Non-Goals:** hitting 300 MB. A second tenant or a CU74 edit.

## Decisions

- Serial GC and a 30% heap cap. G1 at 70% committed most of the 1 GiB limit before any load.
- 20% was discarded because login did not return a body.
- Alternative discarded: lowering the compose limit. That would kill the process instead of leaving headroom.

## Riesgos / Trade-offs

- [A larger heap is needed under the full load profile] → the compose limit is still 1 GiB, so the process can be raised with `JAVA_OPTS` without a schema change. The k6 smoke passed. The full `K6_PROFILE=load` was not re-run.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Runner flags are the measured budget and not G1 | unit | `workspace/tests/test_backend_image_jvm.py` |

- TDD: the test failed because the Dockerfile still said `MaxRAMPercentage=70.0` and `UseG1GC`.
- Coverage impact: process test. Floors unchanged.
- k6 smoke exit 0 against a container started with these flags. That run is not a unit test.

## Regression Strategy

- Existing tests affected: none.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `backend-api/Dockerfile` selects backend and stack.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change. The stack group still runs the suite.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: next backend image.
- Configuration or `.env` keys: none. `JAVA_OPTS` stays inside the image.
- Feature flag: no
- Smoke test after deploy: `K6_PROFILE=smoke` and `docker stats`.

## Rollback Strategy

- Revert safe: yes. Restores G1 at 70%.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: higher GC pauses under load are possible. The smoke profile did not show them.
