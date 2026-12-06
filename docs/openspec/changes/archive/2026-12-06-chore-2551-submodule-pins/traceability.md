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
| Issue | #2551 | open |
| Use Case | CU-77 | exists |
| Specification | `docs/openspec/changes/chore-2551-submodule-pins/` | written |
| Branch | `cursor/pin-submodules-2551-de2d` | created |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| gitmodules points at the kit product | `workspace.tests.test_aisdlc_adoption.WiringTest.test_framework_is_submodule_pinned_to_owner_approved_main` | passing |
| pin matches the owner-approved 1.2.0 main commit | same test, SHA and `__version__` | passing |
| profile invocation path unchanged | `WiringTest.test_profile_declares_signal_stage` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `AGENTS.md` | yes | pending |
| `README.md` | yes | pending |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | yes | pending |
| `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md` | yes | pending |
| `workspace/modules.yaml` | yes | pending |
| `github-page/lib/docs-content.ts` | yes | pending |
| `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | Issue #2551, CU-77, delta spec | passed |
| Gate 2 | adoption test failed on `e8d7e1b5` then passed on `47d0f074` | passed |
| Gate 3 | permanent pin docs updated; preflight `--full` exit 0 | pending |
| Gate 4 | PR open; owner merges protected paths | pending |
| Gate 5 | submodule status on main after merge | pending |

## Exceptions

Label update for #2551 was SKIPPED: the GitHub App token returned `addLabelsToLabelable` 403. No Constitution §12 exception. The worker does not merge this PR because `framework/ai-sdlc`, `infra`, `security` and `AGENTS.md` are owner-only paths.
