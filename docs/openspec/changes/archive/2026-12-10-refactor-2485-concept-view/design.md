> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Concept HTTP bodies are `DtoConcept`. The application was forwarding that DTO. Nested budget templates stay maps. `isValid()` stays the DTO method, which always returns true.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/concept` imports `com.licensis.notaire.dto`.
- A concept with a budget template round-trips through `ConceptView`.

**Non-Goals:**

- Changing the OpenAPI schema name.

## Decisions

Jackson `convertValue` runs inside `ConceptOpsAdapter` and `ConceptController`, which already depend on `DtoConcept`. Unknown properties, including `valid`, are ignored. The caching catalog only delegates.

## Riesgos / Trade-offs

- [A field is dropped] → the round-trip test includes value, percentage, fixed, and template notes.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `ConceptPortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `ConceptControllerTest` |
| List cache | unit | `ConceptCatalogCacheTest` |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `ConceptPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed: five application files still imported dto.

## Regression Strategy

- Existing tests affected: controller stubs and the catalog fake return views
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: `ConceptLegacyMapper` still builds the DTO

## Playwright Strategy

n/a - no new screen. Existing concept specs run in preflight.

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
- Smoke: concept list still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. The controller still returns `DtoConcept`.

## Open Questions

None.
