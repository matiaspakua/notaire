# Archiving a finished change touches only that change and the specifications it updates

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan is the change record
> [`../../archive-touches-only-its-change.md`](../../archive-touches-only-its-change.md)
> (factory intent NOTA-21).

| Field | Value |
|-------|-------|
| GitHub Issue | #2633 |
| Use Case | CU76 – Quality Assurance and Testing Infrastructure |
| Branch | `factory/NOTA-21` |
| Gate 1 status | passed |

## Objetivo

`workspace/sdlc/finish_openspec_change.py` archives a finished change, then runs
`markdownlint-cli2 --fix` without `--no-globs`. The repository config adds
`**/*.md`, so the command rewrites unrelated documents and can stop with the
archive half done. After this change the command corrects and commits only the
archived change and the specifications that change updates.

## What Changes

- The archive command checks that the linter exists, refuses symbolic links, and
  refuses pending edits in a specification the change updates, before anything moves.
- Specifications come from the change deltas, including nested and newly created ones.
- The linter runs with `--no-globs` and literal paths, as the pipeline markdown-lint phase does.
- The commit contains only the move to the archive and those specifications.
- The command prints the files it corrected and the files it committed.
- A failed run commits nothing; the same command can finish the archive later.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Archiving a finished change corrects and commits only that change and the specifications it updates | #2633, CU76 | Changed |
| A missing linter, a symbolic link, or a pending specification edit stops the command before the archive | #2633, CU76 | New |

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `openspec-scaffold-markdownlint`: the archive autofix runs with `--no-globs` on the archived change and the specifications it updates, and touches no other file.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |
| `workspace/sdlc` | yes | `finish_openspec_change.py` and its tests |
| `docs` | yes | specification, OpenSpec change, changelog |

### Surface area

- Entities: none
- Endpoints: none
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `workspace/sdlc/finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change_real_tools.py`
- `docs/openspec/specs/openspec-scaffold-markdownlint/spec.md`
- `docs/openspec/changes/archive-touches-only-its-change.md`
- `docs/openspec/changes/fix-2633-archive-touches-only-its-change/**`
- `docs/openspec/changes/archive/*-fix-2633-archive-touches-only-its-change/**`
- `.claude/rules/ai-agent-workflow.md`
- `CHANGELOG.md`

### Architecture review

No product architecture change and no ADR. The command keeps its name, options, validation, commit text and the stop on a link to the old place.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/openspec-scaffold-markdownlint/spec.md` | Archive autofix touches only the change and its specifications |
| `.claude/rules/ai-agent-workflow.md` | Row 18 names `--no-globs` and the limited file set |
| `CHANGELOG.md` | Fixed entry, Refs #2633 |

## Out of Scope

- Links broken by moving one folder deeper (NOTA-18)
- Markdown rules and the linter configuration
- Findings elsewhere or in submodules
- The OpenSpec tool and the AI SDLC kit
- Issue #1192
