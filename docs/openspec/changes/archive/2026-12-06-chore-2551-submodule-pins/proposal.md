# Pin de submódulos a las revisiones pedidas

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2551 |
| Use Case | CU-77 |
| Branch | `cursor/pin-submodules-2551-de2d` |
| Gate 1 status | passed |

## Objetivo

Notaire sigue apuntando a revisiones viejas de `infra`, `security`, `framework/ai-sdlc` y `framework/repolens`. El owner pidió consumir `infra-v1.1.0`, `security-v1.0.3` y la punta de `main` de los dos productos de draclab, porque `ai_sdlc` main ya incluye el arreglo del checkout superficial (ai_sdlc#1).

## What Changes

- Gitlink `infra` a `4122adb40c1b904a0ee8c02d38542819ff9a918d` (tag `infra-v1.1.0`). Cierra #2551.
- Gitlink `security` a `128865f4a6208eb0d4a5c1a28980e05b703efde7` (tag `security-v1.0.3`).
- Gitlink `framework/ai-sdlc` a `47d0f074a8c1d0b58ea4e324ca974e328090aded` (`main`, kit 1.2.0). No hay tag git posterior a `aisdlc-v1.1.0`.
- Gitlink `framework/repolens` a `6f6a74cd05e75ceb4cb1d4ceae73d5d86bf26cab` (`main`, versión 0.12.0). No hay tag git `v0.12.0`.
- El requisito de adopción del kit deja de exigir el tag `aisdlc-v1.1.0` y pasa a exigir ese commit.
- Los documentos vivos que nombran el pin actual se actualizan. `testing-v1.1.0` no existe en `matiaspakua/notaire-testing`; los callers siguen en `testing-v1.0.2` (`1d7e6a19c99eff084b76b068f4a9c7bb6197168b`).

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| El checkout del producto consume el kit en el commit de main aprobado por el owner (1.2.0), no en el tag 1.1.0 | CU-77; pedido del owner en este cambio; spec `ai-sdlc-kit-adoption` | Changed |
| Infra y security se consumen por tag publicado (`infra-v1.1.0`, `security-v1.0.3`) | #2551; CU-77 | Changed |
| QA sigue en el SHA de `testing-v1.0.2` mientras no exista `testing-v1.1.0` | spec `testing-reusable-workflows` | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `ai-sdlc-kit-adoption`: el pin deja de ser el tag `aisdlc-v1.1.0` y pasa a ser el commit de main `47d0f074a8c1d0b58ea4e324ca974e328090aded` (kit 1.2.0).

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | sin cambio de API ni de esquema |
| `frontend` | no | sin cambio de UI |
| `frontend-swing` | no | retirado del repo |
| `infra` / observability | yes | solo el gitlink, al tag `infra-v1.1.0` |
| CI/CD (`.github/workflows`) | no | los callers de testing no cambian |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna clave nueva. El secreto de runtime no se escribe en git.
- Dependencies: los cuatro gitlinks. No hay dependencia Maven ni npm nueva.

### Write set

- `framework/ai-sdlc`
- `framework/repolens`
- `infra`
- `security`
- `workspace/tests/test_aisdlc_adoption.py`
- `workspace/modules.yaml`
- `AGENTS.md`
- `README.md`
- `CHANGELOG.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md`
- `github-page/lib/docs-content.ts`
- `docs/openspec/changes/chore-2551-submodule-pins/**`
- `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md`

### Architecture review

Sigue el modelo de submódulos ya adoptado (ADR del extract, #2512). No hace falta un ADR nuevo: no cambia el límite entre producto y satélites, solo la revisión consumida. `framework/ai-sdlc`, `infra` y `security` son rutas de owner; este PR queda para que lo fusione el owner.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `AGENTS.md` | tabla de pines: infra `infra-v1.1.0`, security `security-v1.0.3`, ai-sdlc `47d0f074` (main, 1.2.0, sin tag), repolens `6f6a74cd` (main, 0.12.0, sin tag); testing sigue en `testing-v1.0.2` |
| `README.md` | los mismos pines y el enlace al system contract de `infra-v1.1.0` |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | columna de pin de cada flota |
| `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md` | pin del kit |
| `workspace/modules.yaml` | responsabilidad de ai-sdlc y repolens |
| `github-page/lib/docs-content.ts` | pines visibles en Pages, salvo testing |
| `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md` | propósito y requisito del pin (vía el delta archivado) |
| `CHANGELOG.md` | entrada en `[Unreleased]` |

## Out of Scope

- Crear el tag `testing-v1.1.0` o mover los workflows de `notaire-testing`. `git ls-remote` no devolvió ese tag.
- Publicar tags `aisdlc-v1.2.0` o `repolens-v0.12.0` desde Notaire. Esos repos no los tienen en el remoto.
- El arreglo de numeración de escrituras (#2545): otra rama y otro PR.
- Documentar `NOTAIRE_GH_SECRET` en el setup de agentes: recomendación, sin implementar en este cambio.
