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
| Issue | #2626 | open |
| Use Case | CU76 — Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/archive/2027-01-01-docs-2626-one-architecture-model/` | passed |
| Branch | `factory/NOTA-16` | created |
| Tasks | `tasks.md` | implemented |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

<!-- Every `#### Scenario:` in the delta spec is an Acceptance Criterion and must
     appear here with the test that proves it. Requirement coverage is not code
     coverage: a green suite with an unmapped scenario means the criterion is
     unverified. -->

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| The model validates | `model.test.mjs::the model is valid and keeps the 30 earlier view ids` | passing |
| There is one model | `test_architecture_model.py::test_there_is_one_likec4_project` | passing |
| Findings carry their Issue | `test_architecture_model.py` | passing |
| A request passes the controls in order | `model.test.mjs::a request passes token, quota, module permission, controller` | passing |
| A hand edit of a generated diagram fails | `test_architecture_model.py` | passing |
| A sequence view becomes a sequence diagram | `mermaid.test.mjs` | passing |
| A view links into the interactive model | `github-page/tests/architecture-model.test.tsx` | passing |
| An old address opens the same view | `github-page/e2e/architecture.spec.ts::old addresses open the same view` | passing |
| An altered old address stays on the site | `github-page/tests/architecture-model.test.tsx::the redirect never leaves the site` | passing |
| Two worktrees generate the same data | `generate.test.mjs::two folders give the same bytes` | passing |
| A package the model does not trace fails the check | `drift-check.test.mjs` | passing |
| A trace to nothing fails the check | `drift-check.test.mjs::a trace to nothing names the element and the path` | passing |
| A module that is not in the checkout is not checked | `drift-check.test.mjs::an absent module is not checked` | passing |
| A stale count or pin fails by name | `facts.test.mjs::a stale count or pin fails by name` | passing |
| The five views match their files | `environments.test.mjs::the five views match their files` | passing |
| A service that differs fails by name | `environments.test.mjs::added, changed and removed services fail by name` | passing |
| A closed Issue fails and no network is not checked | `findings.test.mjs::closed fails, no network is not checked` | passing |
| A security item gives number and state only | `test_architecture_model.py::test_open_security_items_give_number_and_state_only` and `::test_published_merge_text_gives_the_desired_rule_and_the_issue_only` | passing |
| A product-only change still checks the model | `test_preflight_affected.py::test_the_architecture_check_runs_on_every_branch` | passing |
| gitmodules points at the kit product | `test_aisdlc_adoption.py` | passing |
| pin matches the owner-approved 2.0.0 commit | `test_aisdlc_adoption.py::test_framework_is_submodule_pinned_to_owner_approved_main` | passing |
| profile invocation path unchanged | `test_aisdlc_adoption.py` | passing |

## Permanent documentation updated

<!-- Mirror of proposal.md — Documentation Impact, confirmed at Gate 3.
     Reference the documents; do not restate their content. -->

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md` | yes | pending |
| `docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md` | yes | pending |
| `docs/200-architecture/201-SAD/sad.md` | yes | pending |
| `docs/200-architecture/206-security/README.md` | yes | pending |
| `docs/200-architecture/207-monitoring/README.md` | yes | pending |
| `docs/200-architecture/208-devsecops/README.md` | yes | pending |
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `docs/300-development/303-testing/TEST-PLAN.md` | yes | pending |
| `architecture/likec4/README.md` | yes | pending |
| `AGENTS.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | #2626, this folder |
| 2 | Failing tests written, test cases designed | yes | `b03d2bb4a` (Red) |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
