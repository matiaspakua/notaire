# openspec-scaffold-markdownlint — delta

## MODIFIED Requirements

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
