> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates.

## Context

Both models were validated but not compared with the code. The kit runs `architecture/likec4/scripts/drift-check.mjs` on every branch, before it chooses groups, so that command is the one place where a check reaches every change. The error table and the analysis are in the plan record.

## Goals / Non-Goals

**Goals:** one source, one site, one specification; every number read from the repository; a check that names what is wrong.
**Non-Goals:** generating whole environments from compose; drawing every call between modules.

## Decisions

1. **Keep `architecture/likec4`** and move the generator of the second model into it. The approved kit commit expects that folder, and it has more views and the traces to the code.
2. **Facts enter as LikeC4 metadata** in one generated file, `src/facts.c4`, written from `workspace/sdlc/model_facts.py`. Typed numbers would need a hand edit for each new test class.
3. **Services are compared, images are generated.** Generating whole environments would lose names, groups and relations.
4. **A release does not make the model stale.** An image on a line marked `x-release-please-version` is shown as the product version, and its tag must equal the version of `pom.xml`.
5. **Three outcomes**: found, not checked, failed. A missing private module or no network gives "not checked", which the preflight summary lists under "skipped".
6. **Findings are read without a token** from a constant address. Only the digits of the issue come from the model.
7. **Old addresses are a page of the site.** The view is in the hash, which a server never sees. Only a known id is used and the path is built from constants.

## Riesgos / Trade-offs

| Risk | Mitigation |
|------|------------|
| An altered old address sends the reader to another site | Constant path, known ids only, test over hostile addresses |
| A missing module or no network hides an error | "Not checked" is counted apart and listed in the summary |
| A finding describes an open security item | `#security` findings publish number and state only, checked over the model, the site and the documents |
| The kit commit brings unreviewed code | Full commit id approved by the Owner; its diff is the preflight, its test, the fix of the kit's own tests (temporary files honour `TMPDIR`, the running Python, bash 3.2) and the changelog |
| The local gate becomes slower | The model is loaded once. Measured before and after in the execution notes |
| The change is larger than the 400-line guide | The model, its copies, the site and the pin depend on each other; half of it breaks links or the preflight |

## Testing Strategy

| Level | What | Where |
|-------|------|-------|
| Node | Validity, N1 to N13, environments, facts, traces, findings, generator | `architecture/likec4/scripts/*.test.mjs` |
| Python | One project, no pointer to the removed folder, language, specification, security items, SAD counts | `docs/tests/test_architecture_model.py`, `docs/tests/test_repo_facts.py` |
| Python | Facts, preflight order, summary, kit pin | `workspace/tests/` |
| Vitest | Page data, translations, redirect function | `github-page/tests/architecture-model.test.tsx` |
| Playwright | Old addresses, both languages, phone and desktop, axe | `github-page/e2e/architecture.spec.ts` |

## Regression Strategy

The earlier drift-check and Mermaid tests keep their assertions. The tests of the Pages data, the SAD facts, the kit adoption and the preflight are updated to the one model. No backend or frontend code changes, so their suites are not affected.

## Playwright Strategy

`github-page/e2e/architecture.spec.ts` in the projects `mobile` and `desktop`: each old address, an altered address, and the documentation page in English and Spanish without sideways scroll or axe violations.

## Deployment Strategy

The Pages workflow publishes the site after the merge. No product deployment.

## Rollback Strategy

Revert the PR.

## Migration Plan

None.

## Open Questions

None.
