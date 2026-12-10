> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

History HTTP bodies are `DtoHistorySummary`. The application was forwarding that DTO. `HistorySummaryView` already exists from the management slice and has the same property names.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/history` imports `com.licensis.notaire.dto`.
- A history DTO round-trips through `HistorySummaryView`.

**Non-Goals:**

- Changing the OpenAPI schema name.
- Adding a second history record.

## Decisions

Jackson `convertValue` runs inside `HistoryOpsAdapter` and `HistoryController`, which already depend on `DtoHistorySummary`. `HistoryMapper` still builds the DTO.

## Riesgos / Trade-offs

- [A field is dropped] → the round-trip test includes id, date, notes, management id, and status name.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `HistoryPortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `SimpleControllersTest` |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `HistoryPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed: three application files still imported dto.

## Regression Strategy

- Existing tests affected: `SimpleControllersTest` stubs the view
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: `HistoryMapper` still builds the DTO

## Playwright Strategy

n/a - no new screen. Existing history specs run in preflight.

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
- Smoke: history list still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. The controller still returns `DtoHistorySummary`.

## Open Questions

None.
