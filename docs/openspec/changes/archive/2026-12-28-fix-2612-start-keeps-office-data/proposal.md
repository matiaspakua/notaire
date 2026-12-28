# Starting or recovering Notaire keeps the office's data

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2612 |
| Use Case | CU77 — Operations Monitoring and Incident Management |
| Branch | `factory/NOTA-2` |
| Gate 1 status | passed |

## Objetivo

The development start script erased the database on every start, and the recovery documents sent operators to that script or to `down -v`. An office that followed those steps under pressure could lose deeds, folios, payments and the audit trail, with no automated backup to restore.

## What Changes

- `start.sh` keeps existing data. `--reset` is the only stack option that erases a labelled development installation.
- Production, unknown data, and a Docker error refuse before anything is changed.
- The gates that need an empty database ask for `--reset` themselves.
- Operating documents no longer erase a volume as a step to start, stop, recover or roll back.
- The installation manual sends an office to the production start command.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A start or a recovery keeps the office's data | CU77, #2612 | New |
| Erasing data is a separate explicit reset that production refuses | CU76, CU77, #2612 | New |
| An unknown option starts, stops and removes nothing | CU76, #2612 | New |

## Capabilities

### New Capabilities

- `installation-data-safety`: start keeps data; reset is explicit; production refuses

### Modified Capabilities

- `compose-project-name-worktree`: `stop.sh` uses the same default project name as start

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | — |
| `frontend` | no | — |
| `frontend-swing` | no | — |
| `infra` / observability | yes | recovery documents and start-infra message; copied for the recovery test |
| CI/CD (`.github/workflows`) | no | gates ask for `--reset` through the shims |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `workspace/stack/**`
- `workspace/sdlc/empty_stack.sh`
- `workspace/sdlc/run_pipeline.sh`
- `workspace/sdlc/preflight.sh`
- `.cursor/start.sh`
- `docker-compose.prod.yml`
- `workspace/tests/test_stack_installation.py`
- `workspace/tests/test_stack_data_lifecycle.py`
- `workspace/tests/test_gates_reset_stack.py`
- `workspace/tests/test_volume_removal_is_scoped.py`
- `workspace/tests/_fake_docker.py`
- `workspace/tests/test_cloud_start_actuator.py`
- `workspace/tests/test_prod_reverse_proxy_healthcheck_calls_localhost.py`
- `docs/tests/test_operating_documents.py`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/208-devsecops/DOCKER-STARTUP-GUIDE.md`
- `docs/300-development/301-setup/README.md`
- `docs/300-development/DEPLOYMENT-PLAN.md`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/100-business/105-manuals/A_Manual de Instalación/Manual de Instalacion.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/openspec/specs/installation-data-safety/spec.md`
- `docs/openspec/specs/compose-project-name-worktree/spec.md`
- `docs/openspec/changes/start-keeps-office-data.md`
- `docs/openspec/changes/fix-2612-start-keeps-office-data/**`
- `docs/openspec/changes/archive/*-fix-2612-start-keeps-office-data/**`
- `docs/100-business/102-use-cases/CU76*.md`
- `docs/100-business/102-use-cases/CU77*.md`
- `docs/200-architecture/202-ADR/ADR-042-installation-data-ownership.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/206-security/threat-model/system.stride.yml`
- `docs/200-architecture/206-security/threat-model/notaire-system.threat-dragon.json`
- `docs/200-architecture/210-architecture-model/src/deployment.c4`
- `docs/200-architecture/210-architecture-model/generated/**`
- `architecture/likec4/src/deployment.c4`
- `github-page/lib/architecture-model.json`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `CHANGELOG.md`
- `infra`
- `infra/**`

### Architecture review

Architectural. ADR-042 records who owns an installation's data.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/installation-data-safety/spec.md` | New capability |
| `docs/200-architecture/202-ADR/ADR-042-installation-data-ownership.md` | The decision |
| `docs/200-architecture/209-deployment/README.md` | Rollback keeps volumes; Kubernetes warning |
| `docs/300-development/301-setup/README.md` | Troubleshooting keeps data; erase heading |
| `docs/100-business/105-manuals/A_Manual de Instalación/Manual de Instalacion.md` | Production start command |
| `CHANGELOG.md` | Warn operators of older versions |

## Out of Scope

Backup (#256). Kubernetes persistent storage (#2489). On-call rota (#288). Renaming production. A scripted way to erase production. Application, API, screens and schema.
