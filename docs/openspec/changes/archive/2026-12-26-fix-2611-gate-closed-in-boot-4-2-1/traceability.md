# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2611 | merged |
| Use Case | CU78 – Seguridad, Privacidad y Cumplimiento; CU76 – quality / methodology | exists |
| Specification | `docs/openspec/changes/fix-2611-gate-closed-in-boot-4-2-1/` | Gate 1 passed |
| Branch | `factory/NOTA-1` | created by the factory |
| Tasks | `tasks.md` | done |
| Commits | 13 commits of `factory/NOTA-1`, squashed at the merge | done |
| Pull Request | #2629, after matiaspakua/infrastructure#12 and matiaspakua/notaire-security#10 | merged |
| CI run | local pull-request gate on `88d9c1cd4`; `sdlc-process.yml` self-tests on Linux (run 52010945267, on a temporary branch) | passed, except two kit tests named in #2629 |
| Merge commit | `9722b9e0c5c96501bcfdb9cc570f8c8eaa02db94` | merged |
| Release / tag | `infra-v1.1.1`, `security-v1.0.5`; no product release yet | tags created |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Patched Tomcat | `backend-api/src/test/java/com/licensis/notaire/security/PatchedDependencyFloorTest.java` | passed |
| Patched Jackson | `backend-api/src/test/java/com/licensis/notaire/security/PatchedDependencyFloorTest.java` | passed |
| No hand-made override of a Boot-managed version | `workspace/tests/test_pom_has_no_boot_managed_overrides.py` | passed |
| Closed-in run of a clean main passes | closed-in gate run (factory); `workspace/tests/test_gate_scripts_honour_tmpdir.py` | passed |
| A planted defect fails at the same check | `security/tests/test_security_cases.py` planted-case tests | passed |
| Missing prepared data fails and says what to run | `security/tests/test_security_cases.py::test_missing_trivy_db_names_it_and_prep_command`; `workspace/tests/test_preflight_offline_maven.py` | passed |
| A GitHub check is never passed closed in | `workspace/tests/test_preflight_github_checks.py` | passed |
| Pass record that cannot be written | `workspace/tests/test_preflight_group_cache.py::test_record_on_unwritable_common_dir_says_pass_not_recorded` | passed |
| Two closed-in runs at once | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_two_runs_with_own_tmpdir_do_not_share_files` | passed |
| No TMPDIR set | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_helpers_work_with_tmpdir_unset` | passed |
| A script that ignores TMPDIR | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_every_gate_script_temp_file_honours_tmpdir` | passed |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/300-development/CI-PREFLIGHT.md` | done | — |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | done (follow-up pointer commit) | — |
| `AGENTS.md` | done (follow-up pointer commit) | — |
| `README.md` | done (follow-up pointer commit) | — |
| `CHANGELOG.md` | done | — |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | passed | `bash workspace/sdlc/validate-sdlc-plan.sh fix-2611-gate-closed-in-boot-4-2-1` |
| 2 | Failing tests written, test cases designed | passed | the new tests failed on the base commit before the change (factory stage Red) |
| 3 | Suite green, coverage held, docs updated | passed | pre-push gate passed; full system in Docker, no new end-to-end failure (factory intent NOTA-1) |
| 4 | CI green, review approved, no conflicts | passed | #2629, merged by the Owner on 2026-12-26 |
| 5 | Deployed, smoke test passed, Issue closed | pending | — |

## Exceptions

None.
