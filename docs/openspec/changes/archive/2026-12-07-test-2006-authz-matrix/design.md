> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The representative GET for each module is a collection that already returns 200 for an authorized caller: users and audit-log require `ADMIN` because those paths are admin-only; the other modules use an `EMPLEADO`. The denied caller has the same user type and every module except the one under test, so a 403 is the module gate.

## Goals / Non-Goals

**Goals:** the registry's module set and the test rows stay the same. SR-16 and anonymous 401 stay covered.

**Non-Goals:** no change to who is allowed. No second tenant.

## Decisions

- Reflection reads the private rule list so a new module key fails the test without a public registry API.
- `administracion` is probed with `GET /api/v1/concepts`, which is not an admin-only path, so the module gate is visible without the role gate. Users, roles and audit stay in the Escribano test.
- Alternative discarded: a markdown table. It would drift from the code. The test is the matrix.

## Riesgos / Trade-offs

- [A collection GET starts returning 4xx for an empty database] → the allow row fails and the path has to move to another collection of the same module.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Every registry module is allowed and denied | integration | `ModuleAuthorizationMatrixIntegrationTest` |
| Escribano cannot call users, roles or audit | integration | same class |
| Anonymous protected path is 401 | integration | same class |

- TDD: the consistency assertion failed first with `IllegalAccessException` on the private rule record. The HTTP rows passed on the first run. The accessor is now opened with `setAccessible`.
- Coverage impact: test only. Floors unchanged.

## Regression Strategy

- Existing tests affected: none. `RbacIntegrationTest` still covers the role families.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: included because `backend-api/` selects the stack group.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: none. Test only.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: the matrix test.

## Rollback Strategy

- Revert safe: yes. Removes the test.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none.
