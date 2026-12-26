# Design

## Context

See the change record [`../gate-passes-closed-in-boot-4-2-1.md`](../../gate-passes-closed-in-boot-4-2-1.md) (Why, Decision, Threats). Closed-in self-test run at base `0ec78d2e04ac`: 385 files, 4 failed (`test_fleet_token`, `test_validate_sdlc_plan` SeedOpenspecChangeTest, `security/tests/test_security_cases` RealSemgrepTest, `infra/tests/test_prometheus_actuator_credentials`).

## Goals / Non-Goals

Goal: the gate passes on a clean main and gives the same verdict closed in. Non-goals: the release gate closed in, scheduled refresh of vulnerability data, failing on stale overrides (their own intents); any change to Factory Control's containment, the API, the database or screens.

## Decisions

The gate reads only prepared data on every run (with or without network), so the verdict is the same by construction. The kit's bare `mktemp` is handled by a Notaire-owned adapter on `PATH` inside the shims (answered by the Owner); the kit is not changed, vendored or bumped, and an upstream kit fix is a follow-up.

## Riesgos / Trade-offs

Prepared vulnerability data ages: the report gives its date and CI refreshes it. Maven `-o` closed in needs the preparation command first; a missing artifact fails naming it.

## Testing Strategy

New tests are written first and observed failing at base (list in the change record's Test plan); `PatchedDependencyFloorTest` observed failing on Tomcat 11.0.26 / Jackson 2.21.7 / 3.1.7.

## Regression Strategy

Full backend suite with the JaCoCo floor, the self-test runner over every test folder, the OpenAPI contract diff, and the factory's e2e check on the full system in Docker.

## Playwright Strategy

No UI change; the full Playwright suite runs in the factory's e2e check on the new backend.

## Deployment Strategy

Backend dependency change only; no migration. infrastructure and notaire-security merge first, with merge commits.

## Rollback Strategy

Revert the merge commit of notaire (the follow-up pointer commit and the Boot parent go back together); the satellite commits are harmless on their own.
