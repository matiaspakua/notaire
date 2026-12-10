> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

Management list, case, financial, and history-status HTTP bodies are DTOs. The application was forwarding those DTOs. Nested case deeds and documents are domain records with the same property names, including `LocalDate`.

## Goals / Non-Goals

**Goals:**

- No file under `application/**/management` imports `com.licensis.notaire.dto`.
- A summary, a history row, a financial summary, and a case with a deed and a document round-trip through the views.
- `HistorySummaryView` lives in `domain.history` so the history slice reuses it.

**Non-Goals:**

- Changing the OpenAPI schema names.
- Moving the history application ports in this change.

## Decisions

Jackson `convertValue` runs inside `ManagementOpsAdapter`, `ManagementController`, `ManagementCaseSummaryController`, and `CompleteCaseWebMapper`, which already depend on the DTOs. The case mapper registers `JavaTimeModule` so `LocalDate` survives. A new class depending on `dto` would grow R8.

## Riesgos / Trade-offs

- [A nested case field is dropped] → the round-trip test includes testimony state, copy count, and document due date.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Application sources do not import dto | unit | `ManagementPortDoesNotSpeakDtoTest` |
| DTO round-trips | unit | same |
| Controller happy paths | unit | `AdditionalControllersTest`, complete-case controller tests |
| R8 | unit | `LegacyPackageArchitectureTest` |

- New unit tests: `ManagementPortDoesNotSpeakDtoTest`
- New integration tests: none
- Coverage impact: mapping only

The source assertion failed before the ports changed: three application files still imported dto.

## Regression Strategy

- Existing tests affected: controller stubs return views
- Full suite: those tests, then `bash workspace/sdlc/preflight.sh --full`
- Bruno and Playwright: the stack group of that preflight, on a rebuilt stack
- Legacy paths: query services and `HistoryMapper` still build the DTOs

## Playwright Strategy

n/a - no new screen. Existing management specs run in preflight.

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
- Smoke: management list still returns the same keys

## Rollback Strategy

- Revert safe: yes
- Database rollback: none
- Data after revert: none
- Blast radius: none for stored rows

## Migration Plan

One change. Controllers still return the DTOs.

## Open Questions

None.
