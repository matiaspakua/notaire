# Module Ownership Map — Four-Repository Topology and Pinned Boundaries

> **Status:** Authoritative for Notaire module boundaries and pinned repository locations.  
> **Topology parent:** Live Owner tracker [#1445](https://github.com/matiaspakua/notaire/issues/1445).
>
> **Source of truth:** [`workspace/modules.yaml`](../../workspace/modules.yaml) (ADR-026).  
> **Topology:** The four product repositories are `notaire`, `infrastructure`, `notaire-security`, and `notaire-testing`. `infra` and `security` are product gitlinks; `notaire-testing` is workflow-pinned. `framework/ai-sdlc` and `framework/repolens` are additional pinned tool gitlinks. See [ADR-024](../200-architecture/202-ADR/ADR-024-repository-topology.md) and [the split assessment](REPO-SPLIT-ASSESSMENT.md).  
> **Use Case:** CU76.

Each manifest module has one responsibility, one fleet, a `MODULE.md` contract, and a
`verify.sh` that checks that module only. The Foreman discovers modules with:

```bash
python3 workspace/modules.py list
python3 workspace/modules.py affected <changed-path>
python3 workspace/modules.py verify <module>|--all
```

## Dependency map

```mermaid
flowchart LR
  subgraph notaire [notaire — primary repository]
    subgraph product [Product]
    BE[backend-api]
    FE[frontend]
    end
    subgraph control [Control plane and knowledge]
    DOC[docs]
    CTR[contracts]
    WS[workspace]
    LAI[local-ai]
    end
    subgraph stubs [Repository-local stubs]
    QA[testing workflow pins]
    end
  end
  subgraph gitlinks [Framework/tool gitlink dependencies]
    INF[infra]
    SEC[security]
    KIT[framework/ai-sdlc]
    REP[framework/repolens]
  end
  subgraph satellite [notaire-testing — workflow-pinned QA satellite]
    E2E[Playwright / database V&V / QA scripts]
  end
  FE --> BE
  INF --> BE
  QA --> BE
  QA --> FE
  WS --> BE
  WS --> FE
  WS --> INF
  WS --> QA
  WS --> LAI
  WS --> DOC
  WS --> CTR
  WS --> SEC
  WS --> KIT
  WS --> REP
  QA -. workflows .-> E2E
```

## Modules

| Module | Path | Repository boundary | Fleet | Responsibility | Verify | Depends on |
|--------|------|---------------------|-------|----------------|--------|------------|
| backend-api | `backend-api/` | Notaire in-tree | backend | REST API, business rules, persistence, Flyway | `bash backend-api/verify.sh` | — |
| frontend | `frontend/` | Notaire in-tree | frontend | Next.js web client (HTTP to API only) | `bash frontend/verify.sh` | backend-api |
| infra | `infra/` | `infrastructure` git submodule | infrastructure | Observability, quality stack, K8s, k6 | `bash infra/verify.sh` | backend-api |
| testing | `testing/` | Notaire stub; workflows pin `notaire-testing` | qa | QA satellite contract and workflow pins | `bash testing/verify.sh` | backend-api, frontend |
| local-ai | `local-ai/` | Notaire in-tree | ai | Local AI SDLC engine (not Cursor Cloud fleet) | `bash local-ai/verify.sh` | — |
| ai-sdlc-framework | `framework/ai-sdlc/` | `draclab/ai_sdlc` git submodule | ai | Stack-agnostic AI SDLC kit | `bash framework/ai-sdlc/verify.sh` | — |
| factory-dashboard | `framework/ai-sdlc/factory-dashboard/` | Inside ai-sdlc submodule | ai | Optional factory dashboard | `bash framework/ai-sdlc/factory-dashboard/verify.sh` | ai-sdlc-framework |
| repolens | `framework/repolens/` | `draclab/repolens` git submodule | ai | Local code knowledge graph | `bash framework/repolens/verify.sh` | — |
| docs | `docs/` | Notaire in-tree | knowledge | Business + architecture knowledge; OpenSpec root | `bash docs/verify.sh` | — |
| security | `security/` | `notaire-security` git submodule | security | Rulesets-as-code and security control map | `bash security/verify.sh` | — |
| contracts | `contracts/` | Notaire in-tree | foreman | Seams between modules and contract guards | `bash contracts/verify.sh` | — |
| workspace | `workspace/` | Notaire in-tree | foreman | Unifier, manifest, cross-module guards (+ `.github`) | `bash workspace/verify.sh` | all others |

Retired (not a live module): `notaire-shared` — ADR-025 / #1255. DTOs live in `backend-api`.

## Contracts

Every module’s `MODULE.md` states purpose, what others may rely on, seams it reads, and what it
must not do. A module may read another **only** through `contracts/` seams; only `workspace`
reads all modules.

## Relationship to extraction

The four product repositories are Notaire, infrastructure, notaire-security, and notaire-testing;
the two framework gitlinks are additional shared-tool dependencies. The four gitlinks are pinned by
`.gitmodules` and the release table in `AGENTS.md`. The `testing/` directory remains a small in-tree workflow
contract; QA suites live in `notaire-testing` and are checked out separately when local
test commands need them. Optional gitlinks may be uninitialised; `workspace/modules.py`
reports their module checks as skips rather than failures.

## Public rendering

GitHub Pages Docs tab: `/docs/modules/` (site basePath `/notaire` in production).

## Related

- [REPO-METRICS-BASELINE.md](REPO-METRICS-BASELINE.md)
- [REPO-SPLIT-PLAN.md](REPO-SPLIT-PLAN.md)
- [ADR-026](../200-architecture/202-ADR/ADR-026-module-separation.md)
- [ADR-027 Mermaid diagrams](../200-architecture/202-ADR/ADR-027-mermaid-diagrams.md)
