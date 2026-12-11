# ADR-035: API memory budget versus the desktop 300 MB line

**Status:** Accepted — 2026-12-11
**Date:** 2026-12-11
**Deciders:** Decided under the 2026-12-11 policy that pending design decisions are recorded and implemented without a further owner reply. Issue #2549. Use case CU74.
**Related:** CU74, requirement #70, `docker-compose.yml` memory limit `1024m`, ADR-017 (container images)

## Context

Requirement #70 and CU74 step 3 said the system stays under 300 MB of RAM per process, and under 50% CPU, so it does not slow the computer. Requirements #88 and #89 are a desktop PC and a notebook. The SRS states that 300 MB line in that same desktop wording.

The process that ships is the API container. `docker-compose.yml` and `docker-compose.prod.yml` set its memory limit to `1024m`. On 2026-12-06, after a k6 load profile (901 iterations, thresholds met) against `main` `3ab028c48`, `docker stats --no-stream` reported `notary-backend` at 674.1 MiB of 1 GiB. That sample is above 300 MB and inside the container limit. It was taken after the load run, not at the peak during it. This decision does not add a new measurement.

## Decision

1. The 300 MB RAM line and the 50% CPU line apply to a process running on the notary's computer. No such desktop process ships. The Swing client was removed (#1046).
2. The API process is bounded by the container memory limit of 1024 MiB. The recorded sample remains 674.1 MiB RSS. This change does not lower the limit and does not claim the API fits in 300 MB.
3. CU74, requirement #70 in `requerimientos.csv`, and the SRS memory paragraph name both lines so a reader can see which process each number applies to.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| Keep 300 MB as the API budget and shrink the JVM until a new sample is under it | Engineering time, with no profile that shows a path from 674.1 MiB to 300 MB. Risk of tighter GC and slower responses. | The use case would stay numerically stricter than the one sample we have. | The API keeps serving, possibly with more GC pressure. | Rejected |
| Replace 300 MB with 1024 MB for every process | A wording change. | Erases the desktop constraint that #88 and #89 still name. | No runtime change. | Rejected |
| Keep 300 MB for a process on the notary's computer, and keep 1024 MiB as the API container limit, citing the existing 674.1 MiB sample | A documentation change. No new measurement and no compose change. | The use case and the sample agree, and the desktop line stays attached to the computer it was written for. | The API behavior does not change. | Accepted |

## Consequences

- A future sample over 1024 MiB is a new issue. It does not reopen the question of whether 300 MB binds the API.
- A desktop client, if one is ever shipped again, inherits the 300 MB and 50% CPU lines.
- The container limit stays `1024m`.

## Security

No authentication, authorization, or data-handling change.

## Operational / testing

`python3 docs/tests/test_memory_budget.py` fails while CU74 still requires 300 MB per process, and passes when the use case, the catalog, and the SRS name the container limit and the 674.1 MiB sample.
