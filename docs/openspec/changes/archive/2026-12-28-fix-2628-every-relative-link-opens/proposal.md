# Every relative link in Notaire's documentation opens a file that exists

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2628 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `factory/NOTA-18` |
| Gate 1 status | passed |

## Objetivo

Archived changes explain why Notaire is the way it is, and each one names the Constitution that governs it. About 2,700 of those links open nothing, and the present check reports success because it skips the archives. This change repairs each link from the document's real folder and keeps every pull request checking every tracked Markdown document.

## What Changes

- One module, `workspace/sdlc/markdown_links.py`, reads, resolves and repairs relative Markdown links against git's tracked paths.
- The check in `docs/tests/test_docs_links.py` reads every tracked Markdown document, archives included, and fails with document, line, target and the repair command.
- The repair rewrites a broken link only when exactly one candidate is found, changes link targets only, and changes nothing on a second run.
- Four gone targets in `docs/000-archive/300-development/303-testing/INDEX.md` become plain text. One archived example link is exempt, with reason and issue #2628.
- `seed-openspec-change.sh` corrects links copied from the templates. `finish_openspec_change.py` stops on a broken link in the active change and rewrites links that leave the folder when it archives.
- Permanent documentation: docs-quality specification, `NOTAIRE-ADAPTATIONS.md`, the 2026-11 audit page, `workspace/MODULE.md` and `CHANGELOG.md`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Every relative link in a tracked Markdown document opens a tracked file, or the pull-request check fails | CU-76 | Made explicit |
| A repair works out each target from the document's real folder and never adds a fixed number of `../` | CU-76 | New |
| An exemption covers one link, with a reason and an issue, and fails when it is no longer needed | CU-76 | New |

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `docs-quality`: every relative Markdown link opens a tracked file, and the check reads every tracked document.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | The existing preflight already runs every `docs/tests/test_*.py` |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none. The module uses the Python standard library only.

### Write set

- `workspace/sdlc/markdown_links.py`
- `workspace/sdlc/finish_openspec_change.py`
- `workspace/sdlc/seed-openspec-change.sh`
- `workspace/tests/test_markdown_links.py`
- `workspace/tests/test_finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change_real_tools.py`
- `workspace/tests/test_validate_sdlc_plan.py`
- `workspace/tests/test_openspec_archive_hygiene.py`
- `workspace/MODULE.md`
- `docs/tests/test_docs_links.py`
- `docs/openspec/specs/docs-quality/spec.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/300-development/DOCUMENTATION-AUDIT-2026-11.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/every-relative-link-opens.md`
- `docs/openspec/changes/fix-2628-every-relative-link-opens/**`
- `docs/openspec/changes/archive/**`
- `docs/000-archive/**`
- `CHANGELOG.md`

### Architecture review

This extends an existing check and two existing commands. It is not an architecture change, so no ADR is recorded.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/docs-quality/spec.md` | Add the requirement that every relative Markdown link opens a tracked file |
| `docs/openspec/NOTAIRE-ADAPTATIONS.md` | Section 4.6 records that archiving now corrects links that leave the folder |
| `docs/300-development/DOCUMENTATION-AUDIT-2026-11.md` | The link-check rows report the new rule |
| `workspace/MODULE.md` | Name `markdown_links.py` |
| `CHANGELOG.md` | Fixed, Refs #2628 |

## Out of Scope

- External web addresses, section anchors, the text of archived changes, `CONSTITUTION.md`, the templates, and the documents of other repositories.
