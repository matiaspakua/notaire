# Gate passes on a clean main and gives the same verdict closed in; Spring Boot 4.2.1 (#2611)

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan (scenarios, tests, write set, decision, threats) is the change record
> [`../gate-passes-closed-in-boot-4-2-1.md`](../../gate-passes-closed-in-boot-4-2-1.md) (factory intent NOTA-1).

| Field | Value |
|-------|-------|
| GitHub Issue | #2611 |
| Use Case | CU78 – Seguridad, Privacidad y Cumplimiento; CU76 – quality / methodology (the local gate) |
| Branch | `factory/NOTA-1` |
| Gate 1 status | passed |

## Objetivo

The pull-request gate fails on an unchanged `main`: `pom.xml` holds Tomcat at 11.0.26 by hand, which carries CVE-2026-118028, so SEC-SCA-01 fails. Closed in as Factory Control runs it (macOS, no network, writes only in the checkout and `TMPDIR`), the gate cannot run at all: bare `mktemp` ignores `TMPDIR` on macOS, Semgrep and Trivy reach the network and write in the home folder, and the pass record is outside the checkout in a git worktree. Nothing can be merged until the gate passes, and a gate that gives another verdict closed in would block good work or let a defect through.

## What Changes

- Spring Boot parent 4.2.0 → 4.2.1; the three hand-made overrides (`tomcat.version`, `jackson-2-bom.version`, `jackson-bom.version`) and their comment are deleted.
- `PatchedDependencyFloorTest` and the `patched-dependencies` spec raise the floors to Tomcat 11.0.29, Jackson 2.21.9 and 3.1.9.
- The backend tests run headless and load Mockito as a `-javaagent` (no self-attach).
- Every gate temp file goes in `TMPDIR`; a Notaire-owned `workspace/sdlc/bin/mktemp` adapter is put first on `PATH` only inside the gate's shims, for the kit's bare `mktemp` calls.
- Semgrep and Trivy read only prepared data; one preparation command, `bash workspace/sdlc/prepare-gate.sh` (reuses `security/tools/ensure_local_tools.sh`), fetches everything with network.
- The gate passes when it cannot write its pass record and says so; a GitHub check is "not checked" closed in, never passed.
- The build copies the files it changes in infrastructure and notaire-security into `infra/` and `security/` (not recorded by git); the `infra` and `security` pointers and the fleet pins in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` move together in a person's follow-up commit.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The runtime classpath carries no HIGH/CRITICAL CVE that has a fixed release on the line in use, without hand-made overrides | #2611, CU78 | Changed |
| The gate gives the same verdict with network and closed in | #2611, CU76 | New |

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `patched-dependencies`: floors raised; no hand-made override of a Boot-managed version.
- `preflight-environment`: the gate gives the same verdict closed in; every gate temp file honours `TMPDIR`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| root `pom.xml` | yes | Boot parent 4.2.1, three overrides removed |
| `backend-api` | yes | surefire `argLine`, floor test, `tools/spotless-fallback.sh` temp file |
| `workspace/sdlc` | yes | shims, `bin/mktemp`, `prepare-gate.sh`, pass record |
| `infra`, `security` | copies only | changed sibling files copied in, not recorded; pointers move in a follow-up commit |
| `frontend` | no | |
| `docs` | yes | CI-PREFLIGHT, CHANGELOG (pins move in the follow-up commit) |

### Surface area

- Endpoints: none changed (`openapi.yaml` byte-identical)
- Dependencies: only what Spring Boot 4.2.1 manages (Tomcat ≥ 11.0.29, Jackson 2 ≥ 2.21.9, Jackson 3 ≥ 3.1.9)
- Entities / Flyway / Configuration: none

### Architecture review

No product architecture change; no LikeC4 change. The gate's own scripts change, not the kit (`framework/ai-sdlc` stays at its pin).

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/300-development/CI-PREFLIGHT.md` | Preparation command; running closed in |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | fleet pins (SHA), in the follow-up commit with the pointers |
| `AGENTS.md` | fleet pins (SHA), in the follow-up commit with the pointers |
| `CHANGELOG.md` | Security entry |
