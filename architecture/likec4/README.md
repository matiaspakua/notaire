# Notaire architecture (LikeC4)

The one model of the architecture, written from the code. Every architecture diagram comes from it: none is drawn by hand. Use case CU76; the decision is [ADR-033](../../docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md).

## Files

| File | Holds |
|------|-------|
| `src/spec.c4` | Kinds, tags and relationship types |
| `src/landscape.c4` | People, the product, observability, GitHub and the repositories of the split |
| `src/backend.c4`, `src/frontend.c4` | The two hexagons (ADR-030), with one component per context |
| `src/security.c4` | Threat artifacts, data controls and what each control reads (CU78) |
| `src/delivery.c4` | Test suites, quality gates, security scans and workflows |
| `src/factory.c4` | The AI SDLC kit (`framework/ai-sdlc`) and RepoLens (`framework/repolens`), with their pins |
| `src/deployment.c4` | Development, production, staging, production on Kubernetes and Cursor Cloud |
| `src/views.c4` | The views. Their ids are public addresses: never rename one |
| `src/facts.c4` | Generated: counts, pins and images. Do not edit |
| `generated/mermaid/*.mmd` | Generated: one Mermaid file per view. Do not edit |

An element exists because code, configuration or a document names it. `planned` is specified and not built. `finding` is a gap with an open Issue: the drift check fails when that Issue is closed.

## Commands

From this folder, with Node 22 or later.

```bash
npm ci
npm run dev              # live preview at http://localhost:5173
npm run validate         # syntax and semantics
npm run generate         # facts.c4, the .mmd files, the blocks in docs/ and the GitHub Pages data
npm run generate:check   # exit 1 when a generated file is out of date
npm run drift            # the model against the repository
npm test                 # the tests of these scripts
npm run check            # validate, test and drift
npm run build            # static site in dist/site
npm run export:png       # one image per view in dist/png (downloads Chromium the first time)
```

## The drift check

`npm run drift` runs in the local preflight of every branch. It fails when:

- the model does not load, or a generated file is out of date;
- a module of `workspace/modules.yaml`, a package of `application/usecase` or `adapter/in/web`, or a context of `frontend/src/core` has no `// trace:` line;
- a `// trace:` line points to nothing;
- a count, pin or image differs from the repository, or an environment has other services than its compose files or overlay;
- a finding links a closed Issue. GitHub is read without a token.

What a checkout cannot verify, such as an empty submodule or GitHub out of reach, is listed as **not checked**. The preflight summary shows it under `skipped`, never under `passed`.

## Editing

1. Change the `.c4` file, never an exported diagram.
2. Put `// trace: <path>` above the element that a module, package or file describes.
3. Do not type a count, a pin or an image: `workspace/sdlc/model_facts.py` reads them, and `scripts/facts.mjs` says which element shows each one.
4. A new compose service or Kubernetes workload needs a deployment node with `metadata { service '<name>' }` in each environment that runs it.
5. Run `npm run generate` and commit what it writes.

To show a view in a Markdown file under `docs/`, write its markers around an empty block and run `npm run generate`:

````markdown
<!-- likec4-view: containers -->
```mermaid
```
<!-- /likec4-view -->
````

## Published

GitHub Pages serves the interactive model at `/notaire/architecture/`, where a view is `#/view/<id>/`, and every view as Mermaid at `/notaire/docs/architecture/model/`. Addresses under the earlier `/notaire/architecture-model/` open the same view.

## Upgrading LikeC4

Pin an exact version that is at least two weeks old, run `npm run generate` and review the diff of `generated/`: a new release can change how views are computed.

## Outside the model

Domain life cycles, single use cases, their sequences and the data model stay in Mermaid ([ADR-027](../../docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md)). The `.puml` files of [`204-diagrams`](../../docs/200-architecture/204-diagrams/README.md) are legacy.
