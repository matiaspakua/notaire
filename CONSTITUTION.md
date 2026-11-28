# Notaire Engineering Constitution

> **The official, mandatory development process for this repository.**
>
> This document is the single source of truth for how any change is made in
> Notaire — by a human or by an AI coding agent. It is **agent-agnostic**: it
> applies equally to Claude Code, OpenCode, GitHub Copilot, Cursor, Codex, and
> any other tool or person touching this codebase.
>
> Existing project documents (`AGENTS.md`, `.claude/rules/*`,
> `.claude/skills/`, `.claude/agents/`, `docs/`) implement this Constitution. Where a lower-level
> document contradicts this Constitution, **this document prevails**.

---

## Table of Contents

1. [Purpose and Scope](#1-purpose-and-scope)
2. [Engineering Principles](#2-engineering-principles)
3. [Definition of Done](#3-definition-of-done)
4. [Mandatory Conventions](#4-mandatory-conventions)
5. [Official SDLC Workflow](#5-official-sdlc-workflow)
6. [Quality Gates](#6-quality-gates)
7. [Testing Rules](#7-testing-rules)
8. [Documentation Rules](#8-documentation-rules)
9. [Git Rules](#9-git-rules)
10. [Rules for AI Agents](#10-rules-for-ai-agents)
11. [Release Rules](#11-release-rules)
12. [Governance, Exceptions and Enforcement](#12-governance-exceptions-and-enforcement)
13. [Tooling Map](#13-tooling-map)

---

## 1. Purpose and Scope

This Constitution defines the mandatory engineering process for the Notaire
repository: a multi-module modernization of a Java Swing monolith into a
three-tier system (PostgreSQL 16 + Spring Boot 4.1 REST API + Next.js 16
frontend). The legacy Swing client has been removed from the repository;
all client work belongs in `frontend/`.

It applies to **every change** in the repository:

- New features and bug fixes
- Refactors, tests, and documentation changes
- CI/CD, infrastructure, and configuration changes
- Database schema changes (Flyway migrations)

No change is "done" unless it has passed the full process defined here.

---

## 2. Engineering Principles

| # | Principle | Meaning |
|---|-----------|---------|
| P1 | **TDD first** | Write failing tests before implementation. A test you never saw fail proves nothing. |
| P2 | **KISS — Keep It Simple** | The simplest solution that satisfies the Specification and passes all tests. Reject unnecessary complexity. |
| P11 | **Boy Scout — leave it cleaner (bounded)** | Clean up only files and functions the change already modifies, in the same PR, with tests green and no behavior change; larger cleanup, architectural moves, or cross-module changes need their own Issue; P10 (adapt, do not replace) prevails. |
| P3 | **SRP — Single Responsibility** | Each class, method, test, and module does exactly one thing. |
| P4 | **Traceability** | Every change traces from Issue → Use Case (Caso de Uso) → Specification → tests → code → docs → PR → deploy. Every finding raised by exploration (`docs/openspec/explore*.md`) must resolve to a real GitHub Issue before it can become a change — a finding with no Issue is unfinished triage, not a rejected one (see §4, §13). |
| P5 | **Clean code** | Self-explanatory code; comments only explain *why*, never *what*. Remove dead and duplicate code. |
| P6 | **Flyway is the single source of truth** | For the database schema; never alter old migrations — add a new `V{n}` migration. |
| P7 | **Documentation is part of the change** | Permanent docs are updated before merge, never duplicated. |
| P8 | **Quality gates are absolute** | No skipping, no "it works on my machine". |
| P9 | **Least privilege & no secrets** | Credentials only in the git-ignored `.env`; never hardcode secrets. |
| P10 | **Adapt, don't replace** | Follow existing architecture (`repository` over legacy `jpa`, design system tokens, etc.). |
| P12 | **Self-improve while delivering** | Every agent improves the AI SDLC and the system as it works: when a gate, tool, doc, test, security check, UX path or infra step fails or wastes time, capture the lesson (*what happened → rule → check*), fix it in the same PR when Boy Scout–bounded (P11), or open a follow-on Issue when not; prefer mechanizing the lesson as a gate or ratchet over prose-only advice. Applies to product code, documentation, QA, security, UI/UX, infra and the process harness itself (CONSTITUTION, `framework/ai-sdlc`, skills, scripts). |

---

## 3. Definition of Done

A change is **Done** only when **all** of the following are true:

- [ ] Associated GitHub Issue exists, linked to a Use Case (`CU-XX`), with Acceptance Criteria
- [ ] Specification written and reviewed (Gate 1)
- [ ] Test cases designed; Unit + Integration tests written first (Gate 2)
- [ ] Implementation passes the full test suite: unit, integration, regression, E2E (Gate 3)
- [ ] Coverage gate satisfied (JaCoCo / Vitest raise-only floors; Owner **>90%** target — #2046)
- [ ] Playwright E2E passed for UI changes
- [ ] Permanent documentation updated and consistent (no duplication)
- [ ] Commits atomic, Conventional Commits format, `Closes #<issue>`
- [ ] Pull Request created, CI/CD green, code review approved (Gate 4)
- [ ] Merged to `main` via PR, deployed, smoke test passed, Issue closed (Gate 5)

---

## 4. Mandatory Conventions

| Concern | Convention |
|---------|------------|
| Issue | One GitHub Issue per change; labeled; linked to a Use Case (`CU-XX`), Functional Requirement (`RF-XX`) or Non-Functional Requirement (`RNF-XX`) |
| Branch | Canonical: `<type>/<issue-number>_<description>` — e.g. `feat/253_user_auth`. Cursor Cloud fleet agents may use `cursor/<description>-<fleet-suffix>` when Process Checks / Owner allow; still one Issue per branch and `Closes #<n>` on the closing commit/PR. |
| Commit | Conventional Commits: `<type>(<scope>): <description>`, ending with `Closes #<issue-number>` (use `Refs #<n>` on intermediate stacked slices; only the final slice closes) |
| PR title | `[#<issue-number>] type(scope): description` |
| Code style | Checkstyle: 120-char lines, 4-space indent, no wildcard imports, ordered imports (java → javax → third-party → own) |
| DTOs | `DtoEntityName` (e.g. `DtoUser`) |
| REST URLs | `/api/v1/resource` (plural nouns) |
| Test names | `shouldXxxYyy` with `@DisplayName`; AssertJ assertions |
| Test folders | `src/test/java/.../unit/` and `integration/`; Playwright in matiaspakua/notaire-testing (NOTAIRE_TESTING_ROOT, e2e/tests) |
| Database | New Flyway migration `V{n}__description.sql`; never edit applied migrations |
| Frontend | Centralized design system: `src/theme/tokens.ts` + `FormContainer → FormSection → FormField → FormActions` |
| Endpoints | Every REST endpoint must be invoked from the UI at least once (UI traceability) and documented in OpenAPI/Swagger |
| Exploration finding | Every finding ("hallazgo") in an exploration report (`docs/openspec/explore*.md`) must carry a real, verifiable GitHub Issue reference — via the `openspec-triage` skill — before `/opsx:propose` may scaffold a change from it; see §13 and `docs/openspec/NOTAIRE-ADAPTATIONS.md` |

---

## 5. Official SDLC Workflow

The workflow below is **mandatory and sequential**. No step may be skipped
(see [Exceptions](#12-governance-exceptions-and-enforcement)). The Quality
Gates in [section 6](#6-quality-gates) are checked at the marked points.

```text
Issue
  │
  ▼
Refine requirement
  │
  ▼
Specification                              ◄── GATE 1
  │
  ▼
Impact Analysis
  │
  ▼
Architecture Review (ADR if architectural change)
  │
  ▼
Create branch (<type>/<issue-number>_<description>)
  │
  ▼
Define acceptance criteria
  │
  ▼
Design test cases                          ◄── GATE 2
  │
  ▼
Write unit tests (failing)
  │
  ▼
Write integration tests (failing)
  │
  ▼
Implement (make tests pass)
  │
  ▼
Update existing tests
  │
  ▼
Run tests (unit + integration)
  │
  ▼
Full regression
  │
  ▼
Playwright E2E
  │
  ▼
Actualizar documentación permanente         ◄── GATE 3
  │
  ▼
Atomic Commits
  │
  ▼
Create pull request
  │
  ▼
Wait for green CI/CD
  │
  ▼
Code Review                                ◄── GATE 4
  │
  ▼
Merge
  │
  ▼
Deploy
  │
  ▼
Smoke Test                                 ◄── GATE 5
  │
  ▼
Close the issue
```

### Step-by-step detail

**1. Issue.** Create/verify a GitHub Issue (`.github/ISSUE_TEMPLATE/issue.md`)
with: Description, mandatory Use Case reference, Context, Acceptance Criteria,
Technical Notes, Definition of Done, and appropriate labels.

**2. Refine the requirement.** Clarify the requirement with the requester and
affected areas. Confirm the Use Case is accurate or must be created/updated.

**3. Specification.** Produce a written Specification describing **only this
change**: behavior, boundary, inputs/outputs, and constraints. Specifications
are produced with **OpenSpec** using the project schema `notaire-sdlc`, which
encodes this Constitution:

```bash
openspec new change "<kebab-case-name>"      # scaffolds the mandatory artifacts
bash workspace/sdlc/validate-sdlc-plan.sh "<name>"  # rejects an incomplete plan
```

The schema produces `proposal.md`, `traceability.md`, `specs/<capability>/spec.md`,
`design.md` and `tasks.md`. `docs/300-development/templates/specification-template.md`
maps every requirement of this Constitution to the artifact that carries it.
Acceptance Criteria are the delta spec's `#### Scenario:` blocks. → **Gate 1.**

**4. Impact Analysis.** Identify affected modules from
`workspace/modules.yaml` / [`MODULE-OWNERSHIP.md`](docs/300-development/MODULE-OWNERSHIP.md)
(ADR-026) — typically `backend-api` and/or `frontend`, plus `docs`, `testing`,
`infra`, `security`, `contracts`, or `workspace` when those areas change.
Retired modules (e.g. `notaire-shared`, ADR-025) are not live. List entities,
endpoints, database schema, tests, and documentation risks and dependencies.
Run `python3 workspace/modules.py affected <path>` when unsure.

**5. Architecture Review.** Verify the design follows the existing
architecture and conventions. If the change is architectural, record it in an
ADR (`docs/200-architecture/202-ADR/`).

**6. Create the branch.** From an updated `main`:

```bash
git checkout main && git pull origin main
git checkout -b <type>/<issue-number>_<short-description>
```

**7. Define acceptance criteria.** Formalize testable criteria (Given-When-Then
where useful) in the Issue and the Specification.

**8. Design test cases.** Enumerate the test cases: happy path, edge
cases, error paths — at the unit, integration, and E2E level. → **Gate 2.**

**9–10. Write unit and integration tests (TDD).** Write the tests first and
**watch them fail** before implementing:

```bash
mvn test -pl backend-api -Dtest=YourNewTestClass   # must FAIL at this point
```

**11. Implement.** Write the minimum code to make the tests pass, following
project conventions and the Specification.

**12. Update existing tests.** Update any existing tests affected by the
change. Never weaken assertions to force green.

**13. Run the tests.**

```bash
mvn test -pl backend-api                 # unit + integration
mvn jacoco:check -pl backend-api         # coverage gate
mvn verify -pl backend-api               # all quality checks
```

**14. Full regression.** Run the full suite, including HTTP/Bruno API tests
(`backend-api/api-test`) and any affected legacy paths. No
`@Disabled` or skipped tests without documented, approved justification.

**15. Playwright E2E.** For any UI change, run the Playwright suite from the QA
satellite matiaspakua/notaire-testing (set NOTAIRE_TESTING_ROOT to a local clone)
— golden path and edge cases, on mobile/tablet/desktop widths.

**16. Actualizar documentación permanente.** Update the permanent documentation
affected by the change (see [section 8](#8-documentation-rules)). → **Gate 3.**

**17. Atomic Commits.** Commit in small, focused, self-contained units using
Conventional Commits; each commit references the issue (`Closes #<issue-number>`).

**17.5 Run the full pipeline.** Before a release, and before a PR only when the change is
high-risk (authentication, Flyway on existing rows, a consumed contract), run
`bash workspace/sdlc/run_pipeline.sh` — the dashboarded complete gate (#2493). It brings
the Docker stack up itself and composes `validate-sdlc-plan.sh` +
`python3 security/run_gates.py --profile local` (threat-model, secret, SAST, and SCA
cases, then the DAST baseline once the API is up) + `preflight.sh --full` + a
markdown-lint pass, writing one HTML dashboard under
`reports/pipeline/<timestamp>/index.html`.
The case catalog is `security/cases/catalog.yml`. CI runs the same catalog and
adds CodeQL and OWASP ZAP.

**18. Create the pull request.** Open a PR from the branch to `main` using
`.github/PULL_REQUEST_TEMPLATE.md`, referencing the Issue and Use Case.

**19. Local preflight.** A pull request is ready when
`bash workspace/sdlc/preflight.sh` (the pull-request gate the pre-push hook runs:
format, lint, compile, typecheck, process checks, and the unit tests and builds
of the suite groups the branch touches) has passed on the branch (#2493). GitHub
Actions does not re-run it on the pull request or on push to `main` (#2001).
The server-backed suites (Playwright, Bruno, Docker, database V&V) gate the
**release**: `bash workspace/sdlc/preflight.sh --all` must pass on the release
commit before release-please is dispatched, and the version-tag CI repeats the
heavy workflows. A high-risk change may opt in at the PR with
`PREFLIGHT_FULL=1 git push`. CodeQL stays on GitHub (weekly Monday and on
version tags) and is not replicated locally.

**20. Code Review.** Address review feedback in new commits. The PR is ready to
merge when it is reviewed by the code owner **or** passes the Foreman's Gate 4
review (review notes written, no unresolved finding). A separate formal GitHub
"Approve" review is not required: the act of merging by the code owner, or by
the Foreman under the rule below, **is** the approval. Record who merged in
`traceability.md` (e.g. "merged by Foreman under the Foreman merge rule" or
"merged by code owner directly") — this is the expected shape of review in a
solo-maintainer repo with an AI fleet, not an exception. → **Gate 4.**

**21. Merge.** Merge via the PR only (squash or merge commit consistent with
repo history). Never push directly to `main`.

**Foreman merge rule.** The Owner delegates merge authority to the Foreman
(#1624). The Foreman may merge a Worker's PR only when
`bash workspace/sdlc/preflight.sh` has passed on the head,
`bash workspace/sdlc/check-heavy-ci.sh <pr>` exits 0, the PR is `MERGEABLE`,
and Gate 4 has no open item. Product CI does not run on the pull request
(#2001); `check-heavy-ci.sh` fails only when a heavy workflow was actually
started on that head and is pending or red. The Owner alone merges PRs that
amend this Constitution, PRs that carry the `sdlc-exception` label, and PRs
that change the Foreman's own harness or merge path. A Worker never merges.
The Owner must keep `protect-main` aligned with checks pull requests still
report (#1040). Until that ruleset drops `CI`, `Frontend CI`, `Playwright E2E`,
`Code Lint`, and `PR Validation`, GitHub refuses every merge.

**Archive in the PR (#1623).** The PR that implements an OpenSpec change also
archives it (`cd docs && openspec archive <change> --yes`) before it merges, so
no active change outlives its merge and blocks other PRs. A change that later
PRs continue declares `multi_pr: true` in its `.openspec.yaml` and is archived
by its last PR. Deploy and smoke evidence (steps 22–23) is then recorded in the
archived `traceability.md`. Enforced by `check-openspec-archive-hygiene.py`;
`main` and a daily run fail on any leftover (`sdlc-process.yml`, Main Health).

**22. Deploy.** A merge to `main` updates GitHub Pages. Product images publish
on the next version tag (Release Please dispatches `cd.yml`), not on the merge
(see [Release Rules](#11-release-rules)).

**23. Smoke Test.** Verify the deployed change on the target environment
(endpoint health, key flow of the change). → **Gate 5.**

**24. Close the issue.** Close the GitHub Issue only after deploy + smoke test
succeeded, referencing the PR.

### Skill-assisted SDLC operating model

Skills are reusable execution guidance, not a second policy layer. The
Constitution is authoritative; OpenSpec is the change record; permanent
documentation under `docs/` is the durable source of business and engineering
knowledge. Use the narrowest project-specific skill for implementation details
and compose it with the generic lifecycle skill when the work crosses a
quality, security, delivery or operations boundary.

| SDLC stage | Required capability | Notaire skills | Primary output |
|---|---|---|---|
| Strategy and discovery | Baseline, value and backlog | `delivery-maturity-roadmap`, `analyst`, `product-owner` | roadmap hypothesis, Issue, Use Case, acceptance criteria |
| Traceability | Evidence chain and impact | `devsecops-traceability`, `openspec-triage` | IDs, traceability ledger, impact map |
| Specification | Behavior contract | `openspec-propose`, `openspec` schema `notaire-sdlc` | proposal, delta specs, scenarios |
| Architecture | Decisions and quality attributes | `architecture-decision-design`, Mermaid for active diagrams (ADR-027; `plantuml` only for legacy migration), `java-architect`, `hexagonal-arch` (Ports & Adapters, e.g. ADR-021) | design, ADR, Mermaid/C4 views |
| Security design | Threats, privacy and controls | `secure-threat-modeling`, `backend`, `devops` | threat model, risk register, `SR-*` requirements |
| Test design | Risk-based verification | `qa-automation-strategy`, `testing`, `api-rest` | MTP/test plan, test cases, fixtures, vectors |
| Implementation | TDD and project conventions | `openspec-apply-change`, `programming`, `java`, `frontend-design` | failing tests, implementation, updated traceability |
| Contract and integration | Consumer/provider compatibility | `api-contract-testing`, `api-rest` | OpenAPI/Swagger, Bruno/contract evidence |
| Delivery | Quality, security and release gates | `ci-cd-quality-gates`, `devops`, `maven-build` | gate log, reports, immutable artifact, promotion decision |
| Production | Operability and learning | `operations-observability-readiness`, `devops` | SLOs, telemetry, runbook, smoke/incident evidence |
| Completion | Evidence and knowledge closure | `devsecops-traceability`, `openspec-archive-change` | complete ledger, permanent docs, archived change |

#### Skill contracts

Each lifecycle skill must declare its scope, inputs, outputs, validation and
residual risks. It must preserve existing IDs and conventions, report unknowns
instead of inventing evidence, and avoid copying permanent documentation into
OpenSpec artifacts. When a skill produces an artifact, the artifact must carry
the Issue/Use Case IDs and be linked from the change's `traceability.md`.

The minimum cross-cutting artifact chain is:

```text
Issue + CU -> proposal -> scenario/spec -> design/ADR/threat model
  -> tests -> code/change -> CI/security evidence -> release/deploy
  -> smoke/SLO/incident evidence -> permanent documentation
```

Use `delivery-maturity-roadmap` for prioritization, not as a substitute for a
product decision. Use `secure-threat-modeling` before recommending security
controls for a new design. Use `qa-automation-strategy` before adding tests so
test level, data, evidence and ownership are explicit. Use
`ci-cd-quality-gates` and `operations-observability-readiness` before release
or production changes. For API changes, `api-contract-testing` is mandatory.

Project-specific skills remain authoritative for local commands and framework
patterns. The generic skills remain reusable and provider-neutral; they must not
be changed to encode Notaire-only paths or credentials.

#### Sub-agent delegation is the default for multi-part work

When a task decomposes into independent parts (a rename sweep across modules, a
triage of many unrelated test failures, an audit crossing several layers), the
default is to **delegate to specialized sub-agents in parallel**, not to work
through the list serially in one context. A single agent burning its whole
context on a mechanical or wide-surface task is the exception to justify, not
the default.

Each sub-agent dispatched this way must be:

- **Specialized**: scoped to one lifecycle concern or module, briefed with the
  narrowest relevant skill(s) from `.claude/skills/` (see the composition table
  above and `.claude/skills/README.md`'s selection rule) rather than given the
  whole Constitution to re-derive from scratch.
- **Cost-matched to task complexity**: assign a model tier by what the task
  actually demands, not by default:
  - **Low-complexity / mechanical** (find-and-replace renames, applying a known
    pattern across files, running a fixed script and reporting output) → the
    cheapest capable model (e.g. `haiku`).
  - **Test, validation, and standard implementation** (writing/fixing tests,
    running and interpreting suites, routine bug fixes, consistency checks) →
    the mid-tier model (e.g. `sonnet`).
  - **Complex or critical analysis** (architecture decisions, ambiguous
    judgment calls, cross-cutting design, anything with real business or
    security consequence if wrong) → the top-tier model (e.g. `opus`).
- **Bounded**: given an explicit scope (files/modules in, what's out, what
  another concurrent sub-agent already owns) to avoid duplicate or conflicting
  work when run in parallel.

This applies to every agent or tool operating under this Constitution, not
just one provider's implementation of "sub-agents" — the principle is
delegation-by-default with cost-matched, specialized workers, however a given
tool names the mechanism.

---

## 6. Quality Gates

The five gates are **hard stops**. Work does not progress past a gate until
every condition is satisfied.

### Gate 1 — Do not start implementation without

- [ ] GitHub Issue exists (linked to a Use Case, with Acceptance Criteria)
- [ ] Specification written (approved for complex changes)
- [ ] Acceptance Criteria defined

### Gate 2 — Do not implement without

- [ ] Unit Tests written (and observed failing)
- [ ] Test cases designed (happy path + edge + error paths)
- [ ] Integration Tests written where applicable

### Gate 3 — Do not create a PR if

- [ ] Permanent documentation is not updated and consistent
- [ ] Any test is failing (unit, integration, regression)
- [ ] Coverage is reduced below the JaCoCo ratchet floor (Owner **>90%** target; #2046)
- [ ] Playwright E2E is failing for UI changes
- [ ] Checkstyle / Spotless / lint gates fail
- [ ] `bash workspace/sdlc/run_pipeline.sh` has not been run, or last failed
- [ ] Local security cases fail (`python3 security/run_gates.py --profile local`)

### Gate 4 — Do not merge if

- [ ] CI/CD is failing or not yet green
- [ ] Code review is pending or unresolved (the code owner merging, or the
      Foreman merging under the Foreman merge rule — see steps 20–21 — counts
      as review approval; it is not "pending")
- [ ] Merge conflicts exist
- [ ] Documentation updates are pending

### Gate 5 — Do not consider the change finished until

- [ ] Deploy succeeded
- [ ] Smoke test passed on the target environment
- [ ] Issue closed
- [ ] **Board Status / label coherence:** Issue `state`, Delivery Board
      Status (Todo / In Progress / Done), and workflow labels stay aligned —
      see [§10 Issue ↔ board ↔ labels](#10-rules-for-ai-agents) and
      `python3 workspace/sdlc/check-board-status-label-coherence.py`

---

## 7. Testing Rules

**Master Test Plan (MTP)**: [`docs/300-development/303-testing/TEST-PLAN.md`](docs/300-development/303-testing/TEST-PLAN.md)  
**Process architecture**: [`docs/300-development/303-testing/PROCESS-ARCHITECTURE.md`](docs/300-development/303-testing/PROCESS-ARCHITECTURE.md)  
**Living inventory**: [`docs/300-development/303-testing/INVENTORY.md`](docs/300-development/303-testing/INVENTORY.md) (generated; regenerate after suite changes)

Every modification must produce or update:

| Test level | Required for | Location | Coverage note |
|------------|--------------|----------|---------------|
| **Unit Tests** | All changes | `backend-api/src/test/java/.../unit/` | Counts in INVENTORY |
| **Component Tests** | React/frontend changes | `frontend/src/**/*.test.tsx` (Vitest) | Raise-only floors in `vitest.config.ts` |
| **Integration Tests** | Data/API impact | `backend-api/src/test/java/.../integration/` (H2 + Testcontainers/PostgreSQL) | Counts in INVENTORY |
| **API Contract Tests** | Contract (DTO/schema) changes | `backend-api/api-test/` (Bruno) + OpenAPI | Matrix + oasdiff |
| **Playwright E2E** | Any UI change; new workflows | matiaspakua/notaire-testing (TS-nnnn spec files under NOTAIRE_TESTING_ROOT) | 1+ suite per critical CU |
| **Regression Tests** | All changes — full suite must stay green | entire suite | — |

### Testing Fixtures & Patterns

All tests must follow fixture patterns documented in:

- **[`TESTING-PATTERNS.md`](docs/300-development/303-testing/TESTING-PATTERNS.md)**: Concrete code examples
  - Unit: AAA pattern, Test Data Builders, Mockito
  - Component: React Testing Library, QueryClient wrappers, hook testing
  - API: Contract validation, error scenarios, idempotency
  - E2E: GherkinSteps (Given-When-Then), API helpers, global setup/teardown

### Test Pyramid & Execution Strategy

Fail-fast pyramid (volume from INVENTORY — never hard-code suite counts here):

```text
        +-------------------------------+
        | Security / Performance        |
        +-------------------------------+
      +-----------------------------------+
      | Playwright E2E (TS-nnnn)          |
      +-----------------------------------+
    +---------------------------------------+
    | Bruno API + OpenAPI contract          |
    +---------------------------------------+
  +-------------------------------------------+
  | Integration (Spring) + Database V&V       |
  +-------------------------------------------+
+-----------------------------------------------+
| Unit (JUnit) + Component (Vitest)             |
+-----------------------------------------------+

Execution Strategy:
1. Per Commit: Unit / component tests (instant feedback)
2. Per PR: Unit + Integration + Vitest + path-scoped Bruno/Playwright
3. Pre-merge / heavy CI: Integration + Coverage + Bruno + Playwright must pass
```

### Rules

- **TDD is mandatory**: failing test first, then implementation, then refactor.
- **No change is accepted without appropriate coverage**. Coverage must never
  decrease; the JaCoCo ratchet floor is enforced by `mvn verify`.
- **Never skip or `@Disabled` tests** without documented justification.
- **Test the happy path, edge cases, and error paths**.
- **For a bug fix**: first write a test that reproduces the bug, then fix.
- **For a new endpoint**: controller + integration tests, OpenAPI documentation,
  and UI traceability (the endpoint is called from the UI at least once).
- **E2E tests must be self-contained** (not depend on other tests) except where
  clearly justified and documented.
- **E2E test nomenclature**: `TS-nnnn-<workflow-name>.spec.ts` with CU traceability.
  Drift guard: `python3 workspace/sdlc/validate-testing-inventory.py`.
  See [`E2E-TEST-MAPPING.md`](docs/300-development/303-testing/E2E-TEST-MAPPING.md).

### Coverage Enforcement

| Tool | Check | Enforced at | Ratchet Floor / Owner target |
|------|-------|-------------|------------------------------|
| JaCoCo | Line + branch coverage (backend) | `mvn verify` (Gate 3) | Floor **85% line / 70% branch**; Owner target **>90%** (#2046) |
| Vitest | Coverage thresholds (frontend) | CI job `frontend-ci` | Floor raise-only in `vitest.config.ts` (statements **87%**, branches **79%**, functions **85%**, lines **88%**); Owner target **>90%** (#2046; #2047; #1246 superseded for target) |
| Bruno | REST endpoint coverage | CI job `playwright-e2e` + CU matrix | Matrix complete or `MISSING`+#953; Owner target **>90%** endpoint/CU coverage |
| Playwright | E2E workflow coverage | CI job `playwright-e2e` | 1+ test per critical Use Case; TS-nnnn naming; Owner target **>90%** critical CU coverage |
| Security / Perf | SAST/SCA/DAST + k6 | `security/run_gates.py`, weekly ZAP/k6 | Gates green; coverage of critical surfaces tracked under #2046 |

---

## 8. Documentation Rules

Every change must declare which permanent documentation it affects. Update the
permanent documentation **before merge**. Never duplicate documentation —
centralize information in the most coherent place; move outdated documents to
`docs/000-archive/`.

An implementation validates the specific documents its own traceability names:
the Use Case, the lifecycle section, the SAD or ADR, and the diagram that
describes the behaviour it changes. The ledger is the OpenSpec
`traceability.md` section **Permanent documentation updated**. A row marked
yes is a claim that the path is in the same diff.
`workspace/sdlc/check-doc-traceability.py` rejects a claim whose file is absent.
Do not add a second copy of a state machine or a sequence to satisfy the check;
point at the permanent document and edit that one.

| Type | Where it lives | When it changes |
|------|----------------|-----------------|
| README | `README.md` | Project-level overview, quick start, badges |
| Architecture | `docs/200-architecture/` (SAD, ADRs, design, diagrams) | Architectural or structural changes |
| ADRs | `docs/200-architecture/202-ADR/` | Architectural decisions |
| Business rules & Use Cases | `docs/100-business/` (`CU-XX`, `RF-XX`, `RNF-XX`) | Business behavior changes; new Use Cases |
| API | `docs/200-architecture/203-design/` + OpenAPI/Swagger | Endpoint changes |
| Development | `docs/300-development/` | Build, test, contribution process |
| Operations / Runbooks | `docs/200-architecture/` (`206-security`, `207-monitoring`, `208-devsecops`, `209-deployment`) | Deploy, monitoring, security |
| Diagrams | Active docs: **Mermaid only** (ADR-027). Sources and policy in `docs/200-architecture/204-diagrams/README.md`; legacy `.puml` migrate on touch | Architecture or data-model changes |
| Module ownership | `docs/300-development/MODULE-OWNERSHIP.md` + `workspace/modules.yaml` | Module boundary / Foreman / #1197 Phase 0 prep |
| Public tech docs | GitHub Pages `/docs/` (`github-page/`) | When architecture, testing, or DevSecOps process docs change for public readers |
| Changelog | `CHANGELOG.md` (Keep a Changelog) | Every user-visible change |

Specifications describe **only the change** (they are not permanent
documentation) and are stored as OpenSpec changes under `docs/openspec/changes/`;
`openspec archive` moves them to `docs/openspec/changes/archive/` in the PR
that implements them (§5, Archive in the PR).

---

## 9. Git Rules

Mandatory:

- One Issue per change; one branch per Issue.
- Never work on `main`. `main` is always stable.
- Branches: `<type>/<issue-number>_<description>`, created from an updated `main`.
- Commits: atomic, descriptive, Conventional Commits, referencing the issue.
- PRs: mandatory for every change; merge only via Pull Request.
- Merge requires: `bash workspace/sdlc/preflight.sh` passed, code review
  approval, no conflicts (Gate 4); the Owner or, under the Foreman merge rule
  (§5 step 21), the Foreman merges. GitHub does not re-run that suite on the PR.
- No secrets in commits; `.env` is git-ignored.
- Before pushing or opening a pull request, run
  `bash workspace/sdlc/preflight.sh` (the `pre-push` hook does this after
  `bash workspace/sdlc/install-git-hooks.sh`). Before a release, run
  `bash workspace/sdlc/preflight.sh --all` (#2493).
- **Continuous publication (#1681):** work lives on GitHub, not only on a disk. Push
  the branch **immediately** after creating it; after **each group of atomic commits**
  (spec, failing tests, implementation, docs) push the commits **and** comment on the
  Issue with the branch, last commit, stage reached and what remains. Use
  `bash workspace/sdlc/publish-progress.sh <issue> "<stage; what remains>"`, which pushes,
  verifies the remote head and posts the comment. If an agent stops suddenly, the remote
  branch and the Issue comment are the only state another person or agent resumes from.

---

## 10. Rules for AI Agents

This Constitution applies to any AI coding agent. An AI agent **must** follow
the full workflow in [section 5](#5-official-sdlc-workflow) and may **never**:

- ❌ Omit or skip steps of the workflow
- ❌ Implement directly from a prompt without an Issue + Specification
- ❌ Generate code without a Specification (Gate 1)
- ❌ Write code before its failing tests (Gate 2)
- ❌ Ignore any Quality Gate
- ❌ Create a PR before `bash workspace/sdlc/preflight.sh` passes, or cut a release before `--all` passes, or with missing/outdated docs or reduced coverage
- ❌ Skip the documentation update step
- ❌ Commit to `main`, skip tests, or leave failing tests
- ❌ Mark an Issue closed before deploy + smoke test (Gate 5)

An AI agent **must**:

- ✅ **Self-improve while delivering (P12):** treat every friction, flake, false red,
  redundant gate, stale doc or security near-miss as input. In the same tip when
  bounded (P11), update the gate/script/skill/doc that would have prevented the
  mistake; otherwise file a follow-on Issue before moving on. Do not leave tribal
  knowledge only in chat. The stack-agnostic kit (`framework/ai-sdlc`) Learning
  loop and this Constitution stay aligned.
- ✅ **Continuous publication (§9, #1681):** push a new branch at once and, after every
  group of atomic commits, push and comment on the Issue
  (`bash workspace/sdlc/publish-progress.sh`); never leave a stage only on local disk
- ✅ Read and follow this Constitution at the start of any task
- ✅ Adapt to the existing project architecture and conventions (do not replace them)
- ✅ Reference the existing rule files (`AGENTS.md`, `.claude/rules/*`) for operational detail
- ✅ Treat human review as authoritative when conflicts arise
- ✅ **Stop with a decision packet, record deviations, bound corrections, state the risk**
  (cross-repo assessment 2026-11): a question for the Owner is a packet (context,
  alternatives with consequences, a recommendation marked as a proposal; ≤3 questions);
  a deviation from the approved OpenSpec change is recorded as *mechanical* (with what
  was checked) or stopped as a *decision*; review corrections run one batch plus one
  re-check, then stop; every PR states `Risk: <item> (<reason>)` or `Risk: none`. Operational detail:
  `.claude/rules/ai-agent-workflow.md` § Decisions, deviations, corrections and risk
- ✅ **Merge authority:** only the Foreman merges, and only under the Foreman
  merge rule (§5 step 21). A PR is ready when `bash workspace/sdlc/preflight.sh`
  has passed. `bash workspace/sdlc/check-heavy-ci.sh <pr>` must exit 0; it does
  not wait for GitHub jobs that no longer run on pull requests. The `merge` stage of
  `.aisdlc/aisdlc.toml` runs `aisdlc protected`: a PR that touches an owner-only path
  (policy, gates, harness, merge path) fails it and goes to the Owner. Details:
  [`docs/300-development/304-ai-sdlc-cloud/CI-MERGE-GATE.md`](docs/300-development/304-ai-sdlc-cloud/CI-MERGE-GATE.md)
- ✅ **Serialize** Playwright-heavy PRs (one at a time on shared runners); draft
  Dependabot PRs when they starve the queue
- ✅ **Englishize** touched non-i18n Spanish (code, comments, logs, PR titles/bodies);
  leave Spanish only in `messages/es.json` or terms deferred by a rename ADR
- ✅ **Issue status sync** with sibling agents: prefer `in-progress` / board Status
  when the token allows; if Issues write is 403, keep status in the PR body and
  use `Closes #<n>` / `Refs #<n>` as the sync channel — never invent a parallel tracker
- ✅ **Issue ↔ board Status ↔ labels coherence (#1550 / CU76):** one coherent
  state per work item. Project Status options are **Todo / In Progress / Done**
  only (no Blocked column — use the `blocked` label). Rules:
  - `CLOSED` ⇒ Status **Done**; remove `in-progress` / `blocked` WIP labels
  - `OPEN` + active WIP ⇒ Status **In Progress** ⇔ `in-progress` label
  - Blocked work ⇒ `blocked` label; Status must not be Done while OPEN
  - Acceptance criteria met ⇒ prefer **CLOSED** + Done (no WIP labels)
  - Do not invent Owner product scope (#1445 / #1438 / #1226) — hygiene only
  - Validate:
    `python3 workspace/sdlc/check-board-status-label-coherence.py`
    (`--scope pr` in Process Checks / preflight; `--scope wip` / `--scope all`
    for board hygiene). Skips with a clear message when `gh` is not
    authenticated / `GH_TOKEN` is absent (`SKIP_BOARD_COHERENCE=1` forces skip)
- ✅ **Release-only GitHub CI (#2001):** product workflows do not run on
  pull requests or on push to a branch. They run on tags `v*` / `notaire-v*`
  and on `workflow_dispatch`. A tag run is the full suite (path filters apply
  only to a `pull_request` event, which these workflows no longer use). Never
  add workflow-level `on.paths` on a tag trigger: GitHub does not apply paths
  to tag pushes and the release run would be skipped. Guards:
  `workspace/tests/test_ci_workflow_invariants.py`.

Before acting, the agent must select the applicable skills using
`.claude/skills/README.md`, load their references only when needed, and state
which lifecycle stage and Gate the work is addressing. If the task crosses
stages, compose skills rather than repeating their instructions. Skill guidance
cannot override this Constitution, an approved OpenSpec artifact, or human
direction.

**Spec-Driven Development is the mechanism.** This Constitution is wired into
OpenSpec through the project schema `docs/openspec/schemas/notaire-sdlc` and
`docs/openspec/config.yaml`. Because both are read by the `openspec` CLI rather than
by any one assistant, every agent receives the same context, the same mandatory
sections and the same task groups — no agent-proprietary feature is involved.
An agent that never reads `AGENTS.md` still gets this Constitution.

**Central catalogs.** `.claude/skills/` is the only catalog of skills and
`.claude/agents/` the only catalog of agents. Every tool reads them from there;
no per-tool copy (for example under `.agents`, `.opencode`, `.codex` or the
Copilot folders of `.github`) may exist. OpenSpec is configured for Claude Code only,
so `openspec update` regenerates its skills into `.claude/skills/` and nowhere
else. A new skill or agent is added to the catalog, never beside it.

Agent-specific entry points:

- **Claude Code** → `AGENTS.md` (imported by `CLAUDE.md`) + `.claude/rules/ai-agent-workflow.md`
- **OpenCode** → `opencode.json` (loads `AGENTS.md`, `.claude/rules/*` and `.claude/skills/*`)
- **GitHub Copilot** → `AGENTS.md`; agents from `.claude/agents/`
- **Any agent** → `AGENTS.md` at repo root; `.claude/skills/openspec-*`
- **Any agent, via the CLI** → `openspec instructions <artifact> --change <name>`
- **Local-AI SDLC harness** → `local-ai/sdlc/` (`foreman.sh`, see `local-ai/sdlc/AI-SDLC.md`)

### Roles

| Role | Who | Responsibilities |
|------|-----|------------------|
| **Owner** | The human code owner (`CODEOWNERS`) | Approves specifications; merges Constitution amendments, `sdlc-exception` PRs and harness/merge-path PRs; may merge any PR; the only role that may grant an exception ([section 12](#12-governance-exceptions-and-enforcement)) |
| **Foreman** | Supervising AI agent | Runs and validates the gates, writes review notes, merges Worker PRs under the Foreman merge rule (§5 step 21), and changes the harness only through its own Issue and PR (Owner-merged); does not implement the change under review |
| **Worker** | Implementing AI agent | Implements the change phase by phase and answers review notes; never merges, pushes to `main` or grants itself an exception |

---

## 11. Release Rules

- Versioning follows **Semantic Versioning** (SemVer): `MAJOR.MINOR.PATCH`.
  One tag is the product. It includes the backend (Maven), the frontend (npm),
  and the database (Flyway schema id recorded beside the tag, not equal to it).
- Milestones are version-first release trains (`vX.Y · <Theme> (<YYYY-MM>)`),
  one per minor; every `vX.Y.z` tag advances its train, and tags do not
  close milestones. History is `H<n> · <Stage>`. See
  [MILESTONE-NOMENCLATURE.md](docs/300-development/305-project-management/MILESTONE-NOMENCLATURE.md)
  and [RELEASES.md](docs/300-development/305-project-management/RELEASES.md).
- `CHANGELOG.md` follows **Keep a Changelog** and is updated with every
  user-visible change; the `[Unreleased]` section is curated per release.
- Releases are tagged `vX.Y.Z`. Tags through `notaire-v0.1.2` keep that
  legacy prefix; CD accepts both.
- The product SBOM is CycloneDX: composition, database schema, and the two
  image dependency bills. See [SBOM.md](docs/300-development/SBOM.md).
- The running system shows the product version on `/actuator/info`, in the
  OpenAPI document, and in the frontend shell. GitHub Pages lists the cut history.
- The CD pipeline (`cd.yml`) publishes the backend and frontend images to GHCR
  **only** on version tags (`v*` / `notaire-v*`) or manual dispatch. A merge to
  `main` does not publish images (#2001).
- GitHub Pages documentation deployment is handled by `deploy-github-page.yml`
  on every push to `main` (and on manual dispatch). It does not wait for product CI.
- Every release/deploy must pass a **smoke test** before the associated Issues
  are closed (Gate 5).
- Emergency hotfixes still follow this workflow, with the minimum viable
  Specification and the same gates; document the exception in the commit.

---

## 12. Governance, Exceptions and Enforcement

- **Authority:** This Constitution is the highest authority for the
  development process. Conflicts with lower-level documents are resolved in
  favor of this document.
- **Amending the Constitution:** Changes to this document require a dedicated
  PR reviewed by the code owner; they are themselves subject to this workflow.
- **Exceptions:** Only in extreme circumstances and with explicit human
  approval: emergency security hotfixes, one-time migration scripts, and
  trivial documentation-only typo fixes. The exception must be documented in
  the commit and the PR, and the Owner marks it with the `sdlc-exception`
  label. A PR that carries no OpenSpec change must have that label, and the
  label is only valid on such a PR (`workspace/sdlc/check-sdlc-exception.sh`).
- **Enforcement:**
  - Local: `workspace/sdlc/preflight.sh` + pre-push git hook is the PR gate; it
    runs the unit-level suites of the groups the branch touches compared with
    origin/main (#2413, #2493). `--full` adds the server-backed suites for those
    groups; `--all` runs every group and is the release gate. A pass is recorded
    per commit and mode, and the hook does not run again for a commit that
    passed the same or a more complete mode.
    `workspace/sdlc/run_pipeline.sh` is the dashboarded complete check before a
    release and includes `preflight.sh --full`.
  - Release CI: GitHub Actions product workflows run on version tags and
    manual dispatch, not on pull requests. `sdlc-process.yml` checks the
    process on a tag; the same checks run in preflight on every PR.
  - GitHub: the `protect-main` ruleset requires PRs. Desired state no longer
    requires the product-CI check names (#2001). The Owner applies it
    (`security/apply-protect-main-ruleset.sh`); `security/assert-protect-main-ruleset.sh`
    confirms the live ruleset.
  - Review: the code owner (`CODEOWNERS`), or the Foreman under the Foreman
    merge rule, before merge.

---

## 13. Tooling Map

Operational tools implement the Constitution. When adding or changing a CI
gate, update `workspace/sdlc/preflight.sh` in the same PR so local and CI never
drift.

| Process step / gate | Tooling |
|---------------------|---------|
| Issue + Use Case | GitHub Issues; `.github/ISSUE_TEMPLATE/issue.md`; `gh` CLI; multi-agent sync via labels/board Status or PR `Closes`/`Refs` when Issues write is denied |
| Board Status / label coherence (Gate 5) | `python3 workspace/sdlc/check-board-status-label-coherence.py` (`--scope pr\|wip\|all`); Process Checks + preflight; contract in [`docs/github/README.md`](docs/github/README.md); fleet ops in [`docs/300-development/304-ai-sdlc-cloud/`](docs/300-development/304-ai-sdlc-cloud/) (#1550) |
| Module map (Foreman) | `workspace/modules.yaml`; `python3 workspace/modules.py list\|affected\|verify`; [`MODULE-OWNERSHIP.md`](docs/300-development/MODULE-OWNERSHIP.md) |
| Specification | OpenSpec under **`docs/openspec/`** (run CLI from `docs/`); schema `docs/openspec/schemas/notaire-sdlc`; `openspec new change`; section map in `docs/300-development/templates/specification-template.md` |
| Constitution as agent context | `docs/openspec/config.yaml` (`context`, `rules`, `operations`) — injected by the CLI for every agent |
| Plan completeness (Gates 1–5) | `bash workspace/sdlc/validate-sdlc-plan.sh` (`--list` maps each check to its Constitution section) |
| Spec structure | `openspec validate <change> --strict` |
| Traceability (P4) | `traceability.md` per change; `openspec archive` folds deltas into `docs/openspec/specs/` |
| Lifecycle skill composition | `.claude/skills/README.md`; generic skills under `.claude/skills/`; project skills for implementation details |
| Skill references and evaluation | `<skill>/references/` for progressive disclosure; `<skill>/evals/evals.json` for repeatable scenarios |
| Exploration → Issue traceability (P4, §4) | Explore → Issue → Propose sequence: `.claude/skills/openspec-triage/SKILL.md` turns an exploration report into real, estimated, Use-Case-linked Issues; `workspace/sdlc/validate-sdlc-plan.sh` resolves the Issue live via `gh` so an invented number cannot pass Gate 1; see `docs/openspec/NOTAIRE-ADAPTATIONS.md` |
| Branch + commits | Git; Conventional Commits; branch `<type>/<issue-number>_<description>`; `aisdlc commits` with `.aisdlc/aisdlc.toml` `[commits]` (`sdlc-process.yml`, preflight) |
| TDD evidence (Gate 2) | `aisdlc tdd` with `.aisdlc/aisdlc.toml` `[tdd]` — a PR that changes production code must change tests first; the `sdlc-exception` label waives it (`sdlc-process.yml`, preflight) |
| Agent rule files | `workspace/sdlc/check-agent-rules.sh` — broken paths and stale module names (`sdlc-process.yml`) |
| Stack-agnostic framework (#1958) | `framework/ai-sdlc/` (`aisdlc` kit) with Notaire's profile `.aisdlc/aisdlc.toml`: stages map onto the scripts in this table; report `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md` |
| Baselines only shrink (#1958) | `aisdlc ratchet --base <base>` — ArchUnit and ESLint baselines may not gain an entry versus `main` (`preflight.sh`, Process Checks); the owning tests still fail stale entries |
| Skills catalog lint (#1958) | `aisdlc skills` — every skill has a `SKILL.md` with a description, names are unique, generic skills carry no Notaire-only pattern (`preflight.sh`, Process Checks, Main Health) |
| Owner-only paths (Foreman merge rule) | `aisdlc protected --base origin/main` — `[protected]` in `.aisdlc/aisdlc.toml` lists the policy, gate, harness and merge-path files; the `merge` stage fails when a PR touches one, so the Owner merges it |
| Review budget and write set (advisory) | `aisdlc size` — ≤400 changed lines excluding OpenSpec ceremony and generated files (split into chained PRs, or say why not); `aisdlc scope` — changed paths stay inside the proposal's `### Write set` (Notaire audit S2); both in the `pre-pr` stage |
| Evidence integrity | `aisdlc evidence verify` — the ledger and cost log are hash-chained; the verifier prints the head digest to anchor in the PR |
| Local-AI harness | `local-ai/sdlc/foreman.sh`; harness self-tests in `local-ai/sdlc/tests/` |
| Unit + Integration tests | `mvn test -pl backend-api`; `mvn verify -pl backend-api` |
| Coverage | JaCoCo ratchet floor (`mvn jacoco:check`); CI job `coverage` |
| Lint / format | Spotless (CI "Code Lint"), Checkstyle, ESLint |
| Frontend | `frontend-ci.yml` (TypeScript, ESLint, Vitest, Next.js build) |
| E2E | `playwright-e2e.yml` (Playwright suite in matiaspakua/notaire-testing, pinned reusable workflow, plus the Bruno API suite) |
| Local preflight | `bash workspace/sdlc/preflight.sh` is the PR gate the pre-push hook runs (unit-level suites of the touched groups); `--full` adds the server-backed suites; `--all` runs every suite and gates the release (#2413, #2493) |
| Product version coherence (#1591) | `python3 workspace/sdlc/check-product-version-coherence.py` (`--tag`, `--packaged`); mirrored in `preflight.sh`, `sdlc-process.yml`, `ci.yml`, and `cd.yml` `release-identity` |
| Release pipeline gate | `bash workspace/sdlc/run_pipeline.sh` — composes `validate-sdlc-plan.sh` + `python3 security/run_gates.py --profile local` + `preflight.sh --full` + markdown-lint (ratchet vs `origin/main`); writes `reports/pipeline/<timestamp>/index.html` dashboard |
| CI/CD | Product workflows (`ci.yml`, `pr-validation.yml`, `sdlc-process.yml`, `frontend-ci.yml`, `playwright-e2e.yml`, `cd.yml`, …) run on tags `v*` / `notaire-v*` and `workflow_dispatch`, not on pull requests (#2001). `cd.yml` publishes images only then. Release Please stays on push to `main`. |
| **Merge gate** | `bash workspace/sdlc/preflight.sh` on the branch. `bash workspace/sdlc/check-heavy-ci.sh <pr>` exits 0 when GitHub did not start the heavy suite ([CI-MERGE-GATE.md](docs/300-development/304-ai-sdlc-cloud/CI-MERGE-GATE.md)) |
| Release-only triggers | Tag + `workflow_dispatch` for product CI; path-filter jobs still force a full suite when the event is not `pull_request`. Invariants in `workspace/tests/test_ci_workflow_invariants.py` (#2001, formerly path-scoped #1257) |
| Security | Local case catalog `security/cases/catalog.yml` via `python3 security/run_gates.py` (Semgrep, secret scan, Trivy, DAST baseline). CI adds CodeQL and OWASP ZAP and runs the same catalog. `security/` module for rulesets-as-code |
| Deploy | `cd.yml` → build, scan, sign (cosign) and publish backend and frontend images to GHCR on `v*` / `notaire-v*` or `workflow_dispatch` only; attach product, database, and image SBOMs on those tags; no automated smoke test; no publish on merge to `main` |
| Public documentation site | `deploy-github-page.yml` → https://matiaspakua.github.io/notaire/ on push to `main`. Top level: **AI Factory** `/ai-sdlc/` (the AI SDLC, in five acts), landing `/`, **Product** `/product/` (four pages with their own sidebar), **Technical docs** `/docs/` (with architecture internals: hexagonal, Flyway, API contract and Bruno, technology stack, facts read from the repo at build time by `github-page/lib/tech-facts.ts`, #1976), **Releases** `/docs/releases/`; one shell, search and page registry in `github-page/lib/site.ts`. `pages-ci.yml` runs on a version tag (typecheck, ESLint, Vitest, export, link check, Playwright + axe at 375/1280 px), mirrored in `preflight.sh` (#1970, #2001) |
| Agent rules | `AGENTS.md`, `.claude/rules/*`, `.claude/skills/*`, `.claude/agents/*`; Cursor Cloud fleet: `docs/300-development/304-ai-sdlc-cloud/` |

---

*Last reviewed: 2026-11-05 (release-only GitHub Actions #2001; Pages site shell, IA and pages-ci #1970; stack-agnostic framework, baseline ratchet and skills lint #1958; archive in the PR #1623, Main Health #1622; Foreman merge rule #1624; release version coherence gate, runtime identity,
fail-closed release assets, KISS/Boy Scout principles #1591; shared full-lifecycle
roadmap #1569; product release #1571; testing inventory #1511; path-scoped CI #1257). This Constitution supersedes the process summary in
`.claude/rules/ai-agent-workflow.md` where they conflict; that document remains
the operational implementation.*
