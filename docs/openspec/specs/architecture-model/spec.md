# architecture-model Specification

## Purpose

Keep one LikeC4 model of Notaire, in `architecture/likec4`, that shows what the code does: its views, the diagrams in the
documents, the public site and the check that fails when the model and the repository differ.

## Requirements

### Requirement: One LikeC4 model is the source of the architecture views

The repository SHALL keep exactly one LikeC4 model, under `architecture/likec4/`, pinned to an exact `likec4` version and
written in English, except names the code stores in Spanish. It SHALL describe the landscape, the system context, the
containers, both hexagons, the modules, the security controls, the tests and delivery, the request flows and the five
environments. The model SHALL be built from the code and SHALL tag each measured gap as a finding linked to its GitHub
Issue.

#### Scenario: The model validates

- **WHEN** `npm run validate` runs in `architecture/likec4`
- **THEN** LikeC4 reports no syntax or semantic error and each of the 30 earlier view ids exists

#### Scenario: There is one model

- **WHEN** the LikeC4 projects of the repository are counted
- **THEN** there is one, in `architecture/likec4`, and no document or script outside the change history points at another

#### Scenario: Findings carry their Issue

- **WHEN** an element or relationship is tagged `#finding`
- **THEN** it links a `https://github.com/matiaspakua/notaire/issues/<n>` URL that the Pages findings table shows

#### Scenario: A request passes the controls in order

- **WHEN** the security view or a view of an authenticated request is read
- **THEN** the request passes token, quota, module permission and controller in that order, and no trust zone is a step

### Requirement: Markdown and Pages diagrams are generated from the model

`npm run generate` SHALL write one Mermaid file per view, the GitHub Pages data file and every
`<!-- likec4-view: <id> -->` block in the documentation; `npm run check` and `docs/tests/test_architecture_model.py`
SHALL fail when a copy drifts from the model.

#### Scenario: A hand edit of a generated diagram fails

- **WHEN** a Mermaid block between `likec4-view` markers differs from `generated/mermaid/<id>.mmd`
- **THEN** `python3 docs/tests/test_architecture_model.py` fails and names the document and the view

#### Scenario: A sequence view becomes a sequence diagram

- **WHEN** a dynamic view declares `variant sequence`
- **THEN** the generated Mermaid is a numbered `sequenceDiagram` with return arrows

### Requirement: GitHub Pages publishes the model

The Pages build SHALL publish one interactive LikeC4 site under `/architecture/` with hash routing and a docs page
`/docs/architecture/model/` (English and Spanish) that renders every view and links it into the interactive site. The
Architecture, Security and Testing docs pages SHALL show their views from the same data. `/architecture-model/` SHALL be
a page that leads to the same view and MUST NOT lead anywhere outside `/architecture/`.

#### Scenario: A view links into the interactive model

- **WHEN** the docs page renders the `containers` view
- **THEN** it links `/architecture/#/view/containers/`

#### Scenario: An old address opens the same view

- **WHEN** a reader opens `/architecture-model/#/view/containers/`
- **THEN** the browser shows `/architecture/#/view/containers/`, and an unknown view id leads to the view `index`

#### Scenario: An altered old address stays on the site

- **WHEN** a reader opens an old address whose hash or query names another site
- **THEN** the browser stays under `/architecture/`

### Requirement: Generated model data is identical in every checkout

`npm run generate` SHALL produce byte-identical `github-page/lib/architecture-model.json` and Mermaid files in any
checkout of the same commit; no generated identifier may depend on the checkout path.

#### Scenario: Two worktrees generate the same data

- **WHEN** `npm run generate` runs in two worktrees of the same commit
- **THEN** both write the same `architecture-model.json`, and relationship finding ids read `source -> target: title`

### Requirement: The model traces every module and package

The model SHALL contain a `// trace:` line for every module path in `workspace/modules.yaml` and for every direct child
directory of `backend-api/.../application/usecase`, `backend-api/.../adapter/in/web` and `frontend/src/core`. The drift
check MUST exit 1 and name the path when one is absent, or when a trace points to a path that does not exist. A path
inside a module that is not in the checkout MUST be listed as not checked and MUST NOT be counted as passed.

#### Scenario: A package the model does not trace fails the check

- **WHEN** the drift check is given a model that traces `frontend/src/core/auth` and the required list also contains `frontend/src/core/payment`
- **THEN** the result lists `frontend/src/core/payment` and no other path

#### Scenario: A trace to nothing fails the check

- **WHEN** an element traces a path that does not exist in a module that is in the checkout
- **THEN** the check fails and names the element and the path

#### Scenario: A module that is not in the checkout is not checked

- **WHEN** the model traces a path inside a private module whose folder is missing or empty
- **THEN** the path is listed as not checked, the preflight summary lists it as skipped, and found, not checked and failed add up to the traces of the model

### Requirement: Counts, pins and images come from the repository

The counts, module pins and image names that the model shows SHALL be generated from the repository. The check MUST fail
and name the value when a generated one no longer matches.

#### Scenario: A stale count or pin fails by name

- **WHEN** a count of the code or a module pin changes and the model is not regenerated
- **THEN** the check fails and names the outdated value

### Requirement: Each environment has one view that matches its files

The model SHALL have one view for each environment: `dev`, `cloud`, `prod`, `staging` and `prodKubernetes`. The services
and images of each view MUST be those of its compose files or overlay.

#### Scenario: The five views match their files

- **WHEN** each environment view is compared with its compose files or overlay
- **THEN** services and images are the same

#### Scenario: A service that differs fails by name

- **WHEN** a service or image is added, changed or removed in one environment
- **THEN** the check fails and names the environment and the service

### Requirement: Findings follow the state of their Issue

The check SHALL read the state of the Issue of each finding without a credential. A closed Issue MUST fail the check. No
answer MUST be listed as not checked. A finding that is also a security item MUST publish only its Issue number and state.

#### Scenario: A closed Issue fails and no network is not checked

- **WHEN** the check reads the Issue of a finding
- **THEN** a closed one fails and names the finding and the Issue, and no answer is listed as not checked

#### Scenario: A security item gives number and state only

- **WHEN** the published model and the documents that embed it are read
- **THEN** an open security item gives only its Issue number and state

### Requirement: The model is checked on every branch

One command SHALL check validity, copies, traces, views, facts, environments and findings, and the local gate SHALL run it
whatever the change touches.

#### Scenario: A product-only change still checks the model

- **WHEN** the local gate runs on a branch that touches only product code, an environment or a document
- **THEN** the model is validated and its copies and traces are checked
