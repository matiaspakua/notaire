# One architecture model, in English, that shows what the code does

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2626 |
| Use Case | CU76 — Quality Assurance and Testing Infrastructure |
| Branch | `factory/NOTA-16` |
| Gate 1 status | passed |

## Objetivo

Notaire has two LikeC4 models of the same system: `architecture/likec4` (Spanish, 24 views) and `docs/200-architecture/210-architecture-model` (English, 15 views). Each has its own site, specification and checks, and both say things the code does not do (errors N1 to N13). A reader cannot tell which one is right, and the checks let a wrong one pass.

The plan record is [one-architecture-model.md](../../one-architecture-model.md).

## What Changes

- One model, `architecture/likec4`, in English except names the code stores in Spanish. It takes over the Mermaid generator and the six views that only the second model had. The 30 earlier view ids stay and `prodKubernetes` is added.
- The second model goes, with its site, its build script and its npm project.
- Errors N1 to N13, and the further errors of the plan record, are corrected.
- Counts, module pins and images are generated from the repository. A stale value fails the check by name.
- Five environments have one view each, compared with their compose files or overlay.
- The check fails on a trace to nothing, an environment that differs and a closed finding. What it cannot check is listed as not checked.
- One public site at `/architecture/`. `/architecture-model/` leads to the same view.
- The kit pin is at `27918ec2326f0093613d1cbb7f4baa6ff7550a99`, the approved commit, whose preflight knows one model.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| An open security item is published as its issue number and state only | Intent NOTA-16, security constraints; CONSTITUTION.md §9 | New |

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `architecture-model`: one model, its checks, its site and its old addresses
- `architecture-as-code`: removed, merged into `architecture-model`
- `ai-sdlc-kit-adoption`: the approved kit commit

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | — |
| `frontend` | no | — |
| `frontend-swing` | no | — |
| `infra` / observability | no | — |
| CI/CD (`.github/workflows`) | yes | `pages-ci.yml` and `deploy-github-page.yml` install and check one model |
| `workspace` (harness) | yes | `repo_facts.py`, new `model_facts.py`, the preflight summary lists what was not checked; kit pin; `github-page/` and `architecture/likec4/` |

### Surface area

- Entities: none; no product code changes
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: one `likec4` npm project instead of two; kit commit `27918ec`

### Write set

- `architecture/likec4/**`
- `docs/200-architecture/210-architecture-model/**`
- `docs/200-architecture/README.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md`
- `docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/204-diagrams/README.md`
- `docs/200-architecture/204-diagrams/Diagrama de Clases/README.md`
- `docs/200-architecture/206-security/README.md`
- `docs/200-architecture/207-monitoring/README.md`
- `docs/200-architecture/208-devsecops/README.md`
- `docs/200-architecture/209-deployment/README.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `docs/README.md`
- `docs/openspec/changes/one-architecture-model.md`
- `docs/openspec/changes/docs-2626-one-architecture-model/**`
- `docs/openspec/changes/archive/*-docs-2626-one-architecture-model/**`
- `docs/openspec/specs/architecture-model/spec.md`
- `docs/openspec/specs/architecture-as-code/spec.md`
- `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md`
- `docs/tests/test_architecture_model.py`
- `docs/tests/test_repo_facts.py`
- `workspace/sdlc/repo_facts.py`
- `workspace/sdlc/model_facts.py`
- `workspace/sdlc/generate-repo-facts.py`
- `workspace/sdlc/rewrite_preflight_github_summary.py`
- `workspace/tests/test_model_facts.py`
- `workspace/tests/test_preflight_affected.py`
- `workspace/tests/test_preflight_github_checks.py`
- `workspace/tests/test_aisdlc_adoption.py`
- `workspace/tests/test_gate_scripts_honour_tmpdir.py`
- `workspace/modules.yaml`
- `framework/ai-sdlc`
- `AGENTS.md`
- `README.md`
- `CHANGELOG.md`
- `.github/workflows/deploy-github-page.yml`
- `.github/workflows/pages-ci.yml`
- `github-page/README.md`
- `github-page/package.json`
- `github-page/scripts/build-architecture-model.mjs`
- `github-page/scripts/build-architecture-site.mjs`
- `github-page/app/architecture-model/page.tsx`
- `github-page/app/docs/architecture/**`
- `github-page/components/docs/ModelView.tsx`
- `github-page/components/docs/ModelRedirect.tsx`
- `github-page/lib/architecture-model.ts`
- `github-page/lib/architecture-model.json`
- `github-page/lib/docs-content.ts`
- `github-page/lib/site.ts`
- `github-page/lib/i18n.ts`
- `github-page/lib/i18n/**`
- `github-page/app/ai-sdlc/quality-gates/page.tsx`
- `github-page/tests/architecture-model.test.tsx`
- `github-page/e2e/architecture.spec.ts`

### Architecture review

ADR-033 is amended: one source, one public address, generated facts and what makes the check fail. ADR-027 points to the one model. No product architecture changes.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md` | Amendment: one source, one address, what fails |
| `docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md` | Point to `architecture/likec4` |
| `docs/200-architecture/201-SAD/sad.md` | Generated counts instead of typed ones, views from the one model, v4.1 |
| `docs/200-architecture/206-security/README.md` | Security views without trust zones as steps |
| `docs/200-architecture/207-monitoring/README.md` | Observability view with Promtail, probes and the collector |
| `docs/200-architecture/208-devsecops/README.md` | The merge rule: the desired ruleset, and issue #2490 with its state |
| `docs/200-architecture/209-deployment/README.md` | Environment views from the one model |
| `docs/300-development/303-testing/TEST-PLAN.md` | Testing and delivery views, generated counts |
| `architecture/likec4/README.md` | English, commands of the one model |
| `AGENTS.md` | Kit pin only, as the Owner asked |
| `CHANGELOG.md` | Two lines under `[Unreleased]` |

## Out of Scope

- Call arrows in the module views, and contracts between repositories.
- The HTTPS runbook in `notaire-security`.
- The debts of #2486, #2489 and #2490.
- The diagrams that ADR-027 keeps in Mermaid.
- New GitHub checks for pull requests (#2001).
- The code of the kit.
