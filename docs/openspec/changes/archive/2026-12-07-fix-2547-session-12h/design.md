> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. Both defaults were 24 hours. Logout revocation is unchanged.

## Goals / Non-Goals

**Goals:** default absolute lifetime is 12 hours for the JWT and the cookie.

**Non-Goals:** no idle timeout. No change for deployments that already set the env vars.

## Decisions

- 43200000 ms and 43200 s, both overridable.
- The Java `@Value` defaults match the properties file so a missing key is still 12 hours.
- Alternative discarded: leave 24 hours and waive the finding. The issue allows that only if the owner records the waiver. This change takes the 12 hour option.

## Riesgos / Trade-offs

- [Users are signed out after 12 hours instead of 24] → that is the ASVS absolute lifetime. They can sign in again.
- [Security submodule docs stay stale] → called out as out of scope until the next security pin.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| defaults are 12 hours | unit | `SessionLifetimeDefaultsTest` |

- TDD: the test failed looking for `jwt.expiration-ms=${JWT_EXPIRATION_MS:43200000}` before the properties change.
- Coverage impact: no new branches. Floor unchanged.

## Regression Strategy

- Existing tests affected: `AuthCookieServiceTest` still injects 86400 to prove the cookie builder. It does not read the default.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `backend-api/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change. The cookie simply expires sooner.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: next backend image. Env overrides keep the old lifetime if set.
- Configuration or `.env` keys: documented, not required.
- Feature flag: no
- Smoke test after deploy: a fresh login cookie max-age is 43200 unless overridden.

## Rollback Strategy

- Revert safe: yes. Restores 24 hours. Issued 12 hour tokens stay valid until their own exp.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: shorter sessions.
