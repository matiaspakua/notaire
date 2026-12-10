> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Audit queries already map the JPA entity to `DtoAuditRecord` inside the persistence adapter. The application was forwarding that DTO. The HTTP body is that DTO.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/audit` imports `com.licensis.notaire.dto`.
- The controller test still sees the same JSON paths.

**Non-Goals:**

- A new audit aggregate with behavior.
- Changing OpenAPI schema name `DtoAuditRecord`.

## Decisions

`AuditRecordView` copies the JSON names (`idAuditRecord`, `users`, `persons`) so `ObjectMapper.convertValue` rebuilds `DtoAuditRecord` inside classes that already depend on that DTO. A new class depending on `dto` would be a new R8 line, and the baseline only shrinks.

## Riesgos / Trade-offs

- [Jackson drops a nested field] → the controller test asserts `users.name` and `users.persons.firstName`.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Audit application sources do not import dto | unit | `AuditPortDoesNotSpeakDtoTest` |
| The view lives in the domain | unit | same |
| HTTP JSON is unchanged | unit | `AuditRecordControllerTest` |
| R8 shrinks and does not grow | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `AuditPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: no new branch logic beyond the existing mapping

The source test failed before the view existed.

## Regression Strategy

- Existing tests affected: `AuditRecordControllerTest` stubs the domain view
- Full suite command: the three test classes, then `bash workspace/sdlc/preflight.sh --full`
- HTTP/Bruno API suite: included when preflight runs the stack group
- Legacy paths at risk: the persistence service still builds the DTO

## Playwright Strategy

n/a - no UI surface. The JSON document does not change.

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: none
- Golden path covered: n/a
- Edge / error paths covered: n/a
- Viewports: n/a
- Command: n/a

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: backend image only
- Configuration or `.env` keys: none
- Feature flag: no
- Smoke test after deploy: `GET /api/v1/audit-log` still returns the same keys

## Rollback Strategy

- Revert safe: yes. No column change.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: none for stored data

## Migration Plan

One change moves the application boundary. The DTO remains the HTTP document.

## Open Questions

None.
