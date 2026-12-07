> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The base compose interpolates `OTEL_METRICS_URL` and `OTEL_TRACES_URL`, defaulting to the bridge hostname.

## Goals / Non-Goals

**Goals:** the cloud file sets those variables and the frontend endpoint to 127.0.0.1:4318.

**Non-Goals:** no change to `docker-compose.yml`.

## Decisions

- Set the variables the base file already reads, plus the frontend endpoint named in the issue.
- Alternative discarded: change the base default. That would break the bridge stack, where the DNS name resolves.

## Riesgos / Trade-offs

- [The collector is not listening on 127.0.0.1] → export fails closed the same way an unknown host did. Infra publishes 4318 when `INFRA_CLOUD=1`.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| cloud override uses localhost | unit | `workspace.tests.test_cloud_otel_host` |
| bridge file keeps the DNS name | unit | same |

- TDD: the cloud assertion failed before the override. The bridge assertion already passed.
- Coverage impact: no Java.

## Regression Strategy

- Existing tests affected: none parsed the cloud OTEL URLs.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `docker-compose` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: next cloud boot picks up the override.
- Configuration or `.env` keys: none required.
- Feature flag: no
- Smoke test after deploy: a cloud compose config shows 127.0.0.1:4318.

## Rollback Strategy

- Revert safe: yes. Restores bridge DNS on the host network, which does not resolve.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: cloud traces reach the local collector.
