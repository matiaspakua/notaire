# Move OpenSpec checks into the kit plugin

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2460 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2460-openspec-plugin-de2d` |
| Gate 1 status | passed |

## Objetivo

The OpenSpec checkers and the seeder move into `plugins/openspec`. Notaire scripts become shims that set this repository's schema name.

## What Changes

- Pin `framework/ai-sdlc` to the commit that adds the plugin scripts.
- Replace the six `workspace/sdlc` OpenSpec scripts with shims. `validate-sdlc-plan.sh` stays.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Delta operations match the main spec | #1623 | Unchanged behavior, new home |
| The kit names no adopter | #1958 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none

## Impact Analysis

### Módulos afectados

| Module | Affected | Why |
|--------|----------|-----|
| ai-sdlc-framework | yes | new gitlink |
| workspace | yes | shims |

## Documentation Impact

- `CHANGELOG.md`
