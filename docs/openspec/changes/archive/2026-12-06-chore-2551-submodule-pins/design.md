> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

See proposal.md — Objetivo. Los gitlinks actuales son `framework/ai-sdlc` `e8d7e1b5` (`aisdlc-v1.1.0`), `framework/repolens` `8e52b452` (`repolens-v0.9.1`), `infra` `aaab5b15` e `security` `9e849f20` (`security-v1.0.2`). `workspace/tests/test_aisdlc_adoption.py` exige el tag `aisdlc-v1.1.0` y la versión 1.1.0. `git ls-remote` de `draclab/ai_sdlc` y `draclab/repolens` ya responde con `NOTAIRE_GH_SECRET` solo en el `insteadOf` de `https://github.com/draclab/`.

## Goals / Non-Goals

**Goals:**

- Dejar los cuatro gitlinks en los commits nombrados en el proposal.
- Hacer que el test de adopción falle contra el pin viejo y pase contra el commit 1.2.0.
- Actualizar los documentos vivos que todavía citan los pines anteriores.
- Dejar escrito que `testing-v1.1.0` no está en el remoto.

**Non-Goals:**

- No se inventa un tag que el remoto no publica.
- No se mueve el SHA `1d7e6a19c99eff084b76b068f4a9c7bb6197168b` de los workflows de testing.
- No se cambia código de producto ni OpenAPI.

## Decisions

- Pin por SHA, no por nombre de rama. `main` se mueve; el gitlink queda en el SHA observado el 2026-12-06 (`47d0f074` y `6f6a74cd`).
- El test de adopción deja de llamar a `git describe --tags --exact-match`. Ese comando falla en 1.2.0 porque no hay tag. La aserción pasa a ser el SHA del gitlink y `__version__ = "1.2.0"`.
- Infra y security sí tienen tag. El gitlink usa el commit pelado del tag (`^{}`), no el objeto del tag anotado.
- Los README dentro de `infra/` y `security/` viajan con el submódulo. No se editan desde Notaire.
- Alternativa descartada: quedarse en `aisdlc-v1.1.0` hasta que exista un tag 1.2.0. El owner pidió `main` porque incluye ai_sdlc#1.

## Riesgos / Trade-offs

- [El kit 1.2.0 cambia gates o tests y preflight falla] → correr `python3 -m unittest discover -s framework/ai-sdlc/tests` y el test de adopción antes del preflight; corregir solo el perfil adopter si el fallo es de Notaire.
- [RepoLens 0.12.0 cambia la salida de `repolens setup --dry-run`] → correr `workspace.tests.test_repolens_integration` y ajustar el cableado commiteado si el generador pide un cambio real.
- [Rutas protegidas (`framework/ai-sdlc`, `infra`, `security`, `AGENTS.md`)] → el worker no fusiona; el PR queda listo para el owner.
- [Sin tag 1.2.0 / 0.12.0] → los docs citan el SHA y la versión del paquete, no un tag inventado.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| gitmodules points at the kit product | unit | `workspace/tests/test_aisdlc_adoption.py` `test_framework_is_submodule_pinned_to_owner_approved_main` |
| pin matches the owner-approved 1.2.0 main commit | unit | el mismo test (SHA + `__version__`) |
| profile invocation path unchanged | unit | `test_profile_declares_signal_stage` |

- New unit tests (`src/test/java/.../unit/`): ninguno. El guardia es Python.
- New integration tests (`src/test/java/.../integration/`): ninguno.
- TDD: se cambia la aserción al SHA nuevo mientras el gitlink sigue en `e8d7e1b5`, se observa el fallo, y después se mueve el gitlink.
- Coverage impact (JaCoCo raise-only floor; Owner >90% target #2046): sin cambio de Java. El piso no se toca.

## Regression Strategy

- Existing tests affected: `test_aisdlc_adoption.py` (la expectativa del tag 1.1.0 deja de ser cierta porque el owner aprobó main 1.2.0). `test_repolens_integration.py`, `test_infra_submodule.py`, `test_security_submodule.py` siguen exigiendo el gitlink, no un SHA viejo.
- Full suite command: `bash workspace/sdlc/preflight.sh --full` antes del push.
- HTTP/Bruno API suite: n/a — no cambia la API.
- Legacy paths at risk (e.g. `jpa` package, `frontend-swing`): ninguno.

## Playwright Strategy

n/a - no UI surface. El cambio no toca pantallas ni el cliente. Pages solo actualiza el texto del pin en `docs-content.ts`; no hay flujo que ejercer en el navegador.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: un merge actualiza el checkout. Las imágenes de producto no se publican hasta el tag de release (#2001).
- Configuration or `.env` keys to add (add to `.env.example`, never commit secrets): ninguna.
- Feature flag: no
- Smoke test after deploy (Gate 5): `git submodule status` en un checkout de `main` muestra los cuatro SHA, y `python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate --list` sale 0.

## Rollback Strategy

- Revert safe: yes. Revertir el commit devuelve los cuatro gitlinks. No hay migración ni datos nuevos.
- Database rollback: none needed
- Data written under the new behavior after revert: no hay datos de producto.
- Blast radius if rollback is delayed: los agentes usan el kit 1.2.0 y RepoLens 0.12.0 hasta el revert.

## Migration Plan

1. Observar el test de adopción en rojo contra el pin 1.1.0.
2. Hacer checkout de los cuatro commits y registrar los gitlinks.
3. Actualizar documentos vivos.
4. Archivar el cambio OpenSpec.
5. `preflight.sh --full` con salida 0 y recién ahí push.
