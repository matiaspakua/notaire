> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

`ItemOpsPort` already returns records instead of entities. The remaining legacy type on those records is `dto.TypeItem`, an enum of three stored codes. `ChargeLine` stays free of this enum; translating the code is still the adapter's job.

## Goals / Non-Goals

**Goals:**

- The item port's source does not mention `com.licensis.notaire.dto`.
- Persisted values stay `NORMAL`, `DESCUENTO` and `RECARGO`.

**Non-Goals:**

- A new item domain model beyond the enum.
- The other contexts listed on #2485.

## Decisions

The enum keeps the name `TypeItem` and moves to `domain.item`. `@Enumerated(EnumType.STRING)` stores the constant name, so the column values do not change. Call sites change the import only.

R8 lines that named `dto.TypeItem` are removed. No line is added. `business.Item` depending on the domain enum is a legacy package depending outward, which R8 does not forbid.

## Riesgos / Trade-offs

- [A client sent the simple class name] → Jackson and JPA use the constant name, which did not change.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| The item port does not import the dto package | unit | `ItemPortDoesNotSpeakDtoTest` |
| The enum lives in the domain and keeps the stored names | unit | same |
| R8 does not grow | unit | `LegacyPackageArchitectureTest` |

- New unit tests (`src/test/java/.../unit/`): `ItemPortDoesNotSpeakDtoTest`
- New integration tests (`src/test/java/.../integration/`): none
- Coverage impact (JaCoCo raise-only floor; Owner >90% target #2046): the enum moved; no logic added

The tests failed first: the port still imported `dto.TypeItem`, and `domain/item/TypeItem.java` was missing.

## Regression Strategy

- Existing tests affected: `DtoOwnershipTest` now loads `domain.item.TypeItem`
- Full suite command: `mvn -pl backend-api test -Dtest=ItemPortDoesNotSpeakDtoTest,DtoOwnershipTest,LegacyPackageArchitectureTest`, then `bash workspace/sdlc/preflight.sh --full`
- HTTP/Bruno API suite: included when preflight runs the stack group
- Legacy paths at risk (e.g. `jpa` package, `frontend-swing`): `business.Item` now imports the domain enum

## Playwright Strategy

n/a - no UI surface. The JSON field values do not change.

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: none
- Golden path covered: n/a
- Edge / error paths covered: n/a
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop): n/a
- Command: n/a

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: backend image only
- Configuration or `.env` keys to add (add to `.env.example`, never commit secrets): none
- Feature flag: no
- Smoke test after deploy (Gate 5): item list still returns `NORMAL`, `DESCUENTO` or `RECARGO`

## Rollback Strategy

- Revert safe: yes. The column values match either package.
- Database rollback: none needed
- Data written under the new behavior after revert: the same three codes
- Blast radius if rollback is delayed: none for stored data

## Migration Plan

One commit moves the enum, updates imports, shrinks the baseline and regenerates the facts block.

## Open Questions

None.
