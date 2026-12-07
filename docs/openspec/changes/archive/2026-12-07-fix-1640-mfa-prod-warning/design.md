> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The owner comment on #1640 recommends option A: keep OPTIONAL, document ENFORCE, warn from the guard.

## Goals / Non-Goals

**Goals:** a production boot with OPTIONAL or OFF logs a warning that names `NOTAIRE_MFA_POLICY=ENFORCE`. ENFORCE and non-production stay quiet. Startup still succeeds.

**Non-Goals:** no default change. No new enrolment flow.

## Decisions

- Warning, not an exception. An exception would lock the upgrade the ADR avoided.
- `OFF` warns too: it is the break-glass switch and should not be silent in production.
- Alternative discarded: default ENFORCE. The seeded admin has no enrolment.

## Riesgos / Trade-offs

- [Operators ignore the log] → the checklist is also in the auth guide and the deploy README.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| production OPTIONAL warns; ENFORCE and development do not | unit | `ProductionCredentialsGuardTest.shouldWarnWhenProductionMfaIsOptional` |

- TDD: the test failed with `Could not find field 'mfaPolicy'` before the field and the log existed.
- Coverage impact: one new branch. Floor unchanged.

## Regression Strategy

- Existing tests affected: production success cases now also log the warning because the field defaults to null, treated as OPTIONAL. They still assert no exception.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `backend-api/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: next backend image.
- Configuration or `.env` keys: none required. Production should set `NOTAIRE_MFA_POLICY=ENFORCE`.
- Feature flag: no
- Smoke test after deploy: a production log contains the warning until ENFORCE is set.

## Rollback Strategy

- Revert safe: yes. Removes the warning. Policy behaviour is unchanged.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none for login.
