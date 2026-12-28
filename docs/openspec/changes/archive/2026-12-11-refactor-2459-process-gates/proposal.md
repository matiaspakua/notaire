# Move the generic process gates into the kit

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2459 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2459-process-gates-de2d` |
| Gate 1 status | passed |

## Objetivo

The seven process scripts and the claim protocol move into the kit. Notaire files become shims that set this repository's values. Behavior of the existing tests stays.

## What Changes

- Pin `framework/ai-sdlc` to the commit that adds `gates/` and `aisdlc/claim_protocol.py`.
- Replace the `workspace/sdlc` scripts with shims. Claim policy stays in `claim_policy.py`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| One stack lock, one changelog writer, honest WIP label | #2414, #1693, #2221 | Unchanged behavior, new home |
| The kit names no adopter | #1958 | Made explicit for these gates |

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
- Kit changelog in the submodule
