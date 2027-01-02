# Notaire's build stops a new possible null failure

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2653 |
| Use Case | CU76 |
| Branch | `factory/NOTA-24` |
| Gate 1 status | passed |

## Objetivo

A missing value that the backend does not expect ends in a server error for a
notary office. SpotBugs can find that pattern (`NP_NULL_ON_SOME_PATH`), but no
gate stops on it: the recorded limit counts every finding together, and the
pull request gate runs SpotBugs as a warning. This change makes each silenced
case name its place and its reason, and makes one new null path fail both the
pull request gate and the release checks. It closes #573.

## What Changes

- `backend-api/spotbugs-exclude.xml` keeps no entry. None is a proven false
  alarm. A comment shows the form of a later entry: one exact class, its method
  when it has one, one exact pattern, and the reason as a comment inside the
  `<Match>`.
- `backend-api/pom.xml` passes that file to SpotBugs (`excludeFilterFile`).
- `workspace/ci/enforce-quality-ratchet.py --tool spotbugs` fails, in this
  order, on a loose filter entry, an incomplete report, any unsuppressed
  `NP_NULL_ON_SOME_PATH`, then a total above the recorded maximum (1183).
- `workspace/sdlc/preflight.sh` runs that command before the stack step and the
  kit runner, except for `--fast`, `--list` and `--help`.
- Permanent pages and the wave9 specification say that a null path fails apart
  from the total, in both gates.
- `CHANGELOG.md` records the change under Changed, `Refs #2653`.

No **BREAKING** change: the API, screens and database stay as they are.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A possible null path fails the pull request gate and the release checks, whatever the total | CU76, #573, #2653 | New |
| A silenced SpotBugs case names one class and a written reason | CU76, #573 | New |
| SpotBugs still fails when the total exceeds the recorded maximum | CU76, #566 | Unchanged |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- `wave9-critical-platform`: CI scanners fail the build — a null path fails
  apart from the total, in both gates.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | SpotBugs plugin reads the filter; the unused broad entries go |
| `frontend` | no | none |
| `frontend-swing` | no | none |
| `infra` / observability | no | none |
| CI/CD (`.github/workflows`) | no | `ci.yml` already runs the enforcer and blocks |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none. SpotBugs plugin stays 4.10.5.0

### Write set

- `workspace/ci/enforce-quality-ratchet.py`
- `workspace/sdlc/preflight.sh`
- `workspace/tests/test_quality_ratchet_ci.py`
- `workspace/tests/test_gates_reset_stack.py`
- `backend-api/spotbugs-exclude.xml`
- `backend-api/pom.xml`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/200-architecture/208-devsecops/README.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/openspec/specs/wave9-critical-platform/spec.md`
- `docs/openspec/changes/spotbugs-stops-new-null-paths.md`
- `docs/openspec/changes/fix-2653-spotbugs-null-gate/**`
- `docs/openspec/changes/archive/*-fix-2653-spotbugs-null-gate/**`
- `CHANGELOG.md`

### Architecture review

This applies ADR-012 (checks block every change) and the SpotBugs limit of #566.
It adds no component and no contract, so no new ADR is due.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/300-development/CI-PREFLIGHT.md` | SpotBugs blocks the pull request gate and the Code Quality job |
| `docs/200-architecture/208-devsecops/README.md` | Job 7 is no longer report-only |
| `docs/openspec/NOTAIRE-ADAPTATIONS.md` | The SpotBugs row names the ratchet and the null-path check |
| `docs/openspec/specs/wave9-critical-platform/spec.md` | A null path fails apart from the total |
| `CHANGELOG.md` | Changed entry, `Refs #2653` |

## Out of Scope

- Triage of the other SpotBugs findings, and making every correctness and
  security finding block the build (#711).
- Lowering the recorded SpotBugs and Checkstyle maximums to the measured
  numbers (left open by PR 1972).
- Other SpotBugs null patterns: they still count in the total.
- Running the GitHub product checks on pull requests again (#2001).
- Screens, database schema and the published API contract.
