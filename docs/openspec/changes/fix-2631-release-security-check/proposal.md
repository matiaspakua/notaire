# The security check of a release passes when the version is sound and fails when it is not

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2631 |
| Use Case | CU78 |
| Branch | `factory/NOTA-19` |
| Gate 1 status | passed |

## Objetivo

The Security Scan job of `ci.yml` runs the security gate on every version tag, but nothing in that job installs Trivy or its data, so SEC-IAC-01 and SEC-SBOM-01 fail whatever the version contains. After this change the job prepares the pinned scanners first, a sound version can pass, and an unsound one still fails.

## What Changes

- The security job of `ci.yml` prepares the scanners and the vulnerability data with the same two commands the process jobs already use, then runs the gate. The job's own Semgrep install goes.
- A guard reads every workflow job that runs the gate and fails when the preparation is missing, later, conditional, or allowed to fail.
- The permanent specification, CI-PREFLIGHT, the DevSecOps page and the changelog say that the release job prepares its scanners, that SEC-IAC-01 blocks on HIGH and CRITICAL, and that the summary shows scanner version and data date.
- The sibling repository `notaire-security` holds the preparation, the fail-closed gate and the summary. This change does not move Notaire's `security` pointer.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A release security job prepares Trivy and its data before the gate | CU78, SR-13 | Made explicit |
| A missing scanner or missing data fails the checks that need it | CU78, SR-13 | Made explicit |
| SEC-IAC-01 blocks on HIGH and CRITICAL | CU78, SR-13 | Changed |
| The run summary lists every check, the scanner version and the data date | CU78 | Made explicit |

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `security-report-service`: the release job prepares its scanners first; SEC-IAC-01 blocks; the summary shows scanner version and data date; CodeQL does not run on pull requests.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | yes | Security job prepares scanners before the gate |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: pinned Semgrep and Trivy installed by the existing preparation command

### Write set

- `.github/workflows/ci.yml`
- `workspace/tests/test_trivy_blocking.py`
- `docs/openspec/specs/security-report-service/spec.md`
- `docs/openspec/changes/release-security-check.md`
- `docs/openspec/changes/fix-2631-release-security-check/**`
- `docs/openspec/changes/archive/*-fix-2631-release-security-check/**`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/200-architecture/208-devsecops/README.md`
- `CHANGELOG.md`

### Architecture review

No service, store or interface moves. The release job reuses the preparation command the process jobs already use. No ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/security-report-service/spec.md` | preparation, blocking IAC, summary version and date, CodeQL triggers |
| `docs/300-development/CI-PREFLIGHT.md` | source and image scans block; preparation named |
| `docs/200-architecture/208-devsecops/README.md` | same |
| `CHANGELOG.md` | Unreleased Security, Refs #2631 |

## Out of Scope

- Moving the `security` pointer, its documented pins and `test_security_pin.py`
- Correcting the 12 HIGH problems in the infrastructure repository
- Changing when release workflows run
- Making publication wait for the checks (NOTA-14)
- Any change to the application, its API, its screens or its database
