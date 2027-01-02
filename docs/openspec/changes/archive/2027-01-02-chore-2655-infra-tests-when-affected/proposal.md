# The pull-request gate runs an infrastructure test only when the change can affect it

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2655 |
| Use Case | CU76 |
| Branch | `factory/NOTA-25` |
| Gate 1 status | passed |

## Objetivo

Every pull-request gate runs all 32 infrastructure test files, also when the
change cannot affect them. One of them, `test_resilience_copies.py`, waits in
real time and reads nothing outside `infra/`. This change runs an
infrastructure test only when the change touches `infra/` or a Notaire file
that test reads, and still runs every needed check.

## What Changes

- `workspace/sdlc/infra_test_inputs.json` declares, for each infrastructure
  test, the Notaire files outside `infra/` that it reads.
- `workspace/sdlc/infra_pin.json` records the pinned infra commit and its tree.
  `python3 workspace/sdlc/infra_selection.py --write-pin` writes it.
- `workspace/sdlc/infra_selection.py` chooses which infrastructure tests run
  from the change set, the pin and the declarations. Every doubt runs them all.
- `workspace/sdlc/infra_reads_guard.py` fails a test that reads a Notaire file
  its declaration lacks, and names the test and the file.
- `workspace/sdlc/run_self_tests.py` leaves out unaffected infrastructure tests
  in a gate run. Called by hand it still runs every file it is given.
- `workspace/sdlc/preflight.sh` passes the mode and a private report file.
- `workspace/sdlc/rewrite_preflight_github_summary.py` names left-out tests as
  not affected by the change, counted apart from passed and skipped.
- `docs/300-development/CI-PREFLIGHT.md`, the specification
  `preflight-change-aware` and `CHANGELOG.md` record the new rule.

No **BREAKING** change: the API, screens and database stay as they are.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| An infrastructure test runs on a pull request only when the change can affect it | CU76, #2655 | New |
| A test that reads the tracked-file list, or has no declaration, always runs | CU76, #2655 | New |
| Every doubt, and `--all`, runs every infrastructure test | CU76, #2655 | New |
| Process checks, security gates and self-tests outside infra always run | CU76 | Unchanged |
| A left-out test is named as not affected, never as passed | CU76, #2655 | New |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- `preflight-change-aware`: infrastructure tests of the pull-request gate run
  only when the change can affect them; other self-tests still always run.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | none |
| `frontend` | no | none |
| `frontend-swing` | no | none |
| `infra` / observability | no | none: the infrastructure repository stays as it is |
| CI/CD (`.github/workflows`) | no | the pull-request gate is `preflight.sh`, not a workflow |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `workspace/sdlc/preflight.sh`
- `workspace/sdlc/run_self_tests.py`
- `workspace/sdlc/rewrite_preflight_github_summary.py`
- `workspace/sdlc/infra_selection.py`
- `workspace/sdlc/infra_reads_guard.py`
- `workspace/sdlc/infra_test_inputs.json`
- `workspace/sdlc/infra_pin.json`
- `workspace/tests/test_infra_selection.py`
- `workspace/tests/test_infra_reads_guard.py`
- `workspace/tests/test_run_self_tests.py`
- `workspace/tests/test_preflight_github_checks.py`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/openspec/specs/preflight-change-aware/spec.md`
- `docs/openspec/changes/infra-tests-run-only-when-affected.md`
- `docs/openspec/changes/chore-2655-infra-tests-when-affected/**`
- `docs/openspec/changes/archive/*-chore-2655-infra-tests-when-affected/**`
- `CHANGELOG.md`

### Architecture review

This applies ADR-012 (checks block every change) and the change-aware gate that
exists. It adds no component and no contract, so no new ADR is due.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/300-development/CI-PREFLIGHT.md` | Self-tests paragraph, infra and workspace/sdlc rows, measured times, how to renew the pin |
| `docs/openspec/specs/preflight-change-aware/spec.md` | Self-tests always run, except unaffected infrastructure tests |
| `CHANGELOG.md` | Changed entry, `Refs #2655` |

## Out of Scope

- Making `test_resilience_copies.py` itself faster, and pinning that version.
- Starting later kit groups while the process self-tests still run.
- Changing the selection of the other process self-tests.
- The release CI, the infrastructure repository's own CI and the security gates.
