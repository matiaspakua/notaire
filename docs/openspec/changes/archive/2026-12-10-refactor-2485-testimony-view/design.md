> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Testimony HTTP bodies are `DtoTestimony` and `DtoTestimonyMovement`, including nested deed and movement documents. The application was forwarding those DTOs.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/testimony` imports `com.licensis.notaire.dto`.
- A DTO with a deed and a movement round-trips through the views.

**Non-Goals:**

- Changing the OpenAPI schema names.

## Decisions

Views use maps for nested documents so Jackson `convertValue` rebuilds the DTO inside classes that already depend on it. Unknown properties are ignored. A new class depending on `dto` would grow R8.

## Riesgos / Trade-offs

- [A nested field is dropped] → the round-trip test includes deed id, movement card number, and entry date.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `TestimonyPortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `SimpleControllersTest` |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `TestimonyPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed.

## Regression Strategy

- Existing tests affected: `SimpleControllersTest` stubs views
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: the legacy mappers still build the DTOs

## Playwright Strategy

n/a - no new screen. Existing testimony specs run in preflight.

- Specs: none added
- Golden path: existing
- Edge: existing
- Viewports: existing
- Command: preflight stack group

## Deployment Strategy

- Flyway migration required: no
- Deployment order: backend image
- Configuration: none
- Feature flag: no
- Smoke: testimony list still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. Controllers still return the DTOs.

## Open Questions

None.
