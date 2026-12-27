# openspec-scaffold-markdownlint Specification

## Purpose

Keep OpenSpec Gate 1 scaffolds free of markdownlint debt so the local pipeline's
markdown-lint phase does not fail on generated files.

## Requirements

### Requirement: Scaffolded change lints clean

The OpenSpec scaffold and notaire-sdlc templates SHALL emit Markdown that passes
`frontend/node_modules/.bin/markdownlint-cli2 --no-globs` with zero findings.

#### Scenario: Fresh scaffold has zero lint findings

- **WHEN** an agent scaffolds a change with a valid spec.json via
  `scaffold-openspec-change.py`
- **THEN** markdownlint-cli2 on that change's Markdown files reports zero issues

#### Scenario: Schema templates lint clean

- **WHEN** markdownlint-cli2 lints `docs/openspec/schemas/notaire-sdlc/templates/*.md`
- **THEN** it reports zero issues

### Requirement: Archived main specs get a documented autofix

`openspec archive` MAY strip blank lines around headings when writing
`docs/openspec/specs/<cap>/spec.md`. After archive,
`workspace/sdlc/finish_openspec_change.py` SHALL run
`frontend/node_modules/.bin/markdownlint-cli2 --fix --no-globs` on the archived
change and the main spec(s) that change updates, and SHALL correct and commit
only those files.

#### Scenario: Archive autofix stays inside the change and its specs

- **WHEN** a finished change is archived with `finish_openspec_change.py`
- **THEN** every file outside that change and the specifications it updates is identical to before

#### Scenario: Archive is followed by markdownlint autofix

- **WHEN** a change is archived with `openspec archive <name> --yes`
- **THEN** the command runs markdownlint-cli2 `--fix --no-globs` on the archived
  change and each updated `docs/openspec/specs/<cap>/spec.md`, those files report
  zero lint issues, and no other file is changed

#### Scenario: Missing linter stops before the archive

- **WHEN** `frontend/node_modules/.bin/markdownlint-cli2` is not installed
- **THEN** the command fails, names the missing path and `cd frontend && npm ci`,
  commits nothing, and leaves the change active
