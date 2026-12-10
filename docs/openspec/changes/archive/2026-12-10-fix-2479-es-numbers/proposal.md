# Spanish grouping for build-time numbers

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2479 |
| Use Case | CU-76 |
| Branch | `cursor/fix-2479-es-numbers-de2d` |
| Gate 1 status | passed |

## Why

Spanish pages showed build-time counts with `en-US` grouping (`1,135`, `0.904`) next to hand-written Spanish numbers. A few translations were keyed on an English sentence that contained a live count, so they fell back to English when the count changed.

## What Changes

- `formatNumber` uses `es-AR` or `en-US`.
- Counts on the home page, factory pages, results, case study, outcomes, charts and the artifact cabinet render with the reader's locale.
- `Fill` formats numeric placeholders.
- The case-study note and the history-chart description are built from a stable phrase plus a number, not from a snapshot sentence.

## Objetivo

Spanish pages use `1.135` and `0,904`. English pages stay `en-US`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Spanish pages use Spanish grouping | #2479, CU-76 | Changed |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`. Display of existing counts.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `github-page/lib/format-number.ts` and the pages that print counts
- `github-page/tests/format-number.test.ts`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2479-es-numbers/**`

### Architecture review

No ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Dates. They stay ISO.
