> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Registration-draft HTTP bodies are `DtoRegistrationDraft`. The application was forwarding that DTO. The document is flat: ids, dates, price, and registry strings.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/registrationdraft` imports `com.licensis.notaire.dto`.
- A registration draft round-trips through `RegistrationDraftView`.

**Non-Goals:**

- Changing the OpenAPI schema name.

## Decisions

Jackson `convertValue` runs inside `RegistrationDraftOpsAdapter` and `RegistrationDraftController`, which already depend on `DtoRegistrationDraft`. `RegistrationDraftLegacyMapper` still builds the DTO.

## Riesgos / Trade-offs

- [A field is dropped] → the round-trip test includes number, price, dates, registry entry, notes, and deed id.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `RegistrationDraftPortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `RegistrationDraftControllerTest` |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `RegistrationDraftPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed: three application files still imported dto.

## Regression Strategy

- Existing tests affected: controller stubs return views
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: the legacy mapper still builds the DTO

## Playwright Strategy

n/a - no new screen. Existing registration-draft specs run in preflight.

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
- Smoke: registration-draft get still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. The controller still returns `DtoRegistrationDraft`.

## Open Questions

None.
