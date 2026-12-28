# Record that Notaire stays proprietary

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #1226 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/docs-1226-license-de2d` |
| Gate 1 status | passed |

## Objetivo

The README claims MIT and links a file that does not exist, while the license section says the project is proprietary. ADR-034 chooses proprietary and the README follows it.

## What Changes

- Remove the MIT badge and the link to a missing `LICENSE`.
- Add ADR-034 and list it in the ADR index.
- Add `docs/tests/test_license_decision.py`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The application is proprietary | README license section, #1226 | Made explicit in ADR-034 |
| The README does not link a missing license file | #1226 | Changed |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none

## Impact Analysis

### Módulos afectados

| Module | Affected | Why |
|--------|----------|-----|
| docs | yes | ADR-034 and the license test |
| README | yes | badge removed |

## Documentation Impact

- `docs/200-architecture/202-ADR/ADR-034-proprietary-license.md`
- `docs/200-architecture/202-ADR/README.md`
- `CHANGELOG.md`
