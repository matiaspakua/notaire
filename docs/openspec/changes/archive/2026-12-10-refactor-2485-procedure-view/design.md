> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Procedure-type and procedure-folder HTTP bodies are `DtoProcedureType` and `DtoProcedureFolder`. The application was forwarding those DTOs. Nested templates stay maps so the domain stays JDK-only.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/procedure` imports `com.licensis.notaire.dto`.
- A procedure type with a template, and a folder, round-trip through the views.

**Non-Goals:**

- Changing the OpenAPI schema names.

## Decisions

Jackson `convertValue` runs inside `ProcedureTypeOpsAdapter`, `ProcedureFolderOpsAdapter`, `ProcedureTypeController`, and `ProcedureFolderController`, which already depend on the DTOs. Unknown properties (`data`, `description`, `budgetTemplates`, `valid`) are ignored. A new class depending on `dto` would grow R8. The caching catalog only delegates, so it drops its DTO import.

## Riesgos / Trade-offs

- [A nested template field is dropped] → the round-trip test includes template notes, archived, workflow id, and folder number.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `ProcedurePortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `SimpleControllersTest`, `ProcedureFolderControllerTest`, `ProcedureTypeWorkflowAssignmentTest` |
| List cache | unit | `ProcedureTypeCatalogCacheTest` |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `ProcedurePortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed: eight application files still imported dto.

## Regression Strategy

- Existing tests affected: controller stubs and the catalog fake return views
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: the legacy mappers still build the DTOs

## Playwright Strategy

n/a - no new screen. Existing procedure specs run in preflight.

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
- Smoke: procedure-type list still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. Controllers still return the DTOs.

## Open Questions

None.
