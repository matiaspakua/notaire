# Kubernetes services run without root

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2641 |
| Use Case | CU77 — Operations Monitoring and Incident Management |
| Branch | `factory/NOTA-22` |
| Gate 1 status | passed |

## Objetivo

The four Kubernetes services start with the user and privileges of their images. An intruder who enters one of them may act as root, change its files and gain more rights. This change records the restrictions that the infrastructure repository now declares, and warns operators to copy the database before an update.

## What Changes

- The specification `staging-deploy-manifests` gains the five restrictions, the declared writable places, the lasting volume and its undo, and the cluster check.
- ADR-040 records the decision. ADR-039 is already the budget money rules.
- The deployment guide names the user and writable places of each service and points to the operation page of `infra`.
- Both architecture models describe the four pods as they now run.
- The threat model gains SR-19.
- The changelog asks operators to copy the database before updating.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Every container of the four Kubernetes services declares a user that is not root, a read-only file system, no privilege escalation, no capabilities and the default system call filter | CU77, #2641 | New |
| An operator copies and verifies the database before updating a Kubernetes installation on temporary storage | CU77, #2641 | New |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- `staging-deploy-manifests`: the four services run without root, on a read-only file system and with no extra privileges

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | — |
| `frontend` | no | — |
| `frontend-swing` | no | — |
| `infra` / observability | yes | Kubernetes manifests, cluster check, operation page; copied into `infra/` for this checkout |
| CI/CD (`.github/workflows`) | yes | infrastructure CI scans the manifests and runs the cluster check |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `infra`
- `infra/**`
- `docs/openspec/specs/staging-deploy-manifests/spec.md`
- `docs/openspec/changes/services-run-without-root.md`
- `docs/openspec/changes/feat-2641-services-run-without-root/**`
- `docs/openspec/changes/archive/*-feat-2641-services-run-without-root/**`
- `docs/100-business/102-use-cases/CU77*.md`
- `docs/200-architecture/202-ADR/ADR-040-services-without-root.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/206-security/threat-model/system.stride.yml`
- `docs/200-architecture/206-security/threat-model/notaire-system.threat-dragon.json`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/210-architecture-model/src/deployment.c4`
- `docs/200-architecture/210-architecture-model/generated/**`
- `architecture/likec4/src/deployment.c4`
- `github-page/lib/architecture-model.json`
- `docs/tests/test_deployment_restrictions.py`
- `CHANGELOG.md`

### Architecture review

Architectural. ADR-040 records the restrictions, the port 80 sysctl and the database folder choice.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/staging-deploy-manifests/spec.md` | Requirements for the five restrictions, writable places, volume undo and cluster check |
| `docs/200-architecture/202-ADR/ADR-040-services-without-root.md` | The decision |
| `docs/200-architecture/209-deployment/README.md` | Users and writable places; pointer to the operation page |
| `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md` | SR-19 |
| `docs/200-architecture/210-architecture-model/src/deployment.c4` | Staging pods run without root |
| `CHANGELOG.md` | Ask operators to copy the database before updating |

## Out of Scope

The release security check (NOTA-19). Persistent storage (NOTA-15). The same restrictions on the production compose installation. Network, resource and token limits. Admission enforcement. Automatic deployment. Notaire features, API and schema.
