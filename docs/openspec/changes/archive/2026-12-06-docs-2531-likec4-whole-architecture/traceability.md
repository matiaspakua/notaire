# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2531 | open |
| Use Case | CU76 — Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/docs-2531-likec4-whole-architecture/` | written |
| Branch | `cursor/docs-2531-likec4-architecture-915c` | pushed |
| Tasks | `tasks.md` | 9/12 groups done; PR, deploy and smoke pending |
| Commits | `799c7b7d3` model; `0d3f1f324` pages and docs | committed |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| A package the model does not trace fails the check | `architecture/likec4/scripts/drift-check.test.mjs` "una ruta que el modelo no traza se informa" | passing |
| The repository model matches the tree | `architecture/likec4/scripts/drift-check.test.mjs` "el modelo del repositorio cubre módulos, paquetes y las vistas pedidas" | passing |
| A missing view is reported | `architecture/likec4/scripts/drift-check.test.mjs` "una vista que falta se informa" | passing |
| A missing submodule path is reported and does not fail the match | `node architecture/likec4/scripts/drift-check.mjs` lists `framework/ai-sdlc/factory-dashboard` and exits 0 | passing |
| Promised views compile | `npm run validate` in `architecture/likec4` | passing |

## Permanent documentation updated

| Document | Change |
|----------|--------|
| `architecture/likec4/README.md` | Creado. Cómo editar, previsualizar, validar y exportar |
| `docs/README.md` | Enlace al modelo |
| `docs/200-architecture/README.md` | El modelo es la fuente de los diagramas vigentes |
| `docs/200-architecture/204-diagrams/README.md` | Los `.puml` de arquitectura apuntan al modelo nuevo |
| `docs/200-architecture/210-architecture-model/README.md` | Sigue el Mermaid y apunta al modelo completo |

## Gate log

| Gate | Result | Evidence |
|------|--------|----------|
| Gate 1 | passed | `openspec validate` y `validate-sdlc-plan.sh` |
| Gate 2 | passed | `node --test architecture/likec4/scripts/drift-check.test.mjs` |
| Gate 3 | passed | README y enlaces de docs en este cambio |
| Gate 5 | pending | El sitio se publica al mergear |

## Exceptions

Ninguna. No se pide `sdlc-exception`.
