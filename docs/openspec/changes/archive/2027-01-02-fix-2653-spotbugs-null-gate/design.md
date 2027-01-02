> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

On this base SpotBugs reports 657 findings and 0 `NP_NULL_ON_SOME_PATH`. The
filter file is named only in documents: no pom and no script passes it to
SpotBugs. Applied as it is, it would hide about 80 findings and every nested
class. The spare room under the maximum of 1183 is 526 findings, so a new null
path would pass the total. The kit still runs SpotBugs as a warning and records
a pass when it ends well.

## Goals / Non-Goals

**Goals:**

- One command fails on any unsuppressed null path, in the pull request gate and
  in the Code Quality job.
- Every remaining filter entry names one class and a reason.
- A missing, old or incomplete report never looks like "no findings".

**Non-Goals:**

- Changing Java, the API, screens or the schema.
- Changing the kit submodule.
- Lowering the recorded maximum of 1183.

## Decisions

Chosen: one command for both gates, an empty filter that the build really
reads, and a strict form for every entry.

Not chosen:

- Keep the four broad entries and wire the file: it would hide about 80
  findings that count today, and every null path in a nested class.
- Delete the filter: the next proven false alarm would have no place.
- Make the kit's own SpotBugs step block: the kit is a submodule with its own
  adopters.
- Use `spotbugs:check` with a second filter: a second analysis, and it does not
  prove that the report is complete or that an entry has a reason.

## Riesgos / Trade-offs

- Someone silences a real null path to get a green gate → an entry needs an
  exact class, an exact pattern and a written reason, so it is one visible line
  in review. The check cannot judge whether the reason is true.
- A tool that did not run looks like "no findings" → the old report is deleted,
  and an incomplete one fails.
- The pre-push hook trusts a recorded pass → the check runs before the kit, so
  a failure records nothing.
- The kit still runs SpotBugs a second time as a warning (about 15 s). Removing
  that is a change of the kit.

## Testing Strategy

New tests go in the existing file `workspace/tests/test_quality_ratchet_ci.py`.
They use small report and filter texts in a temporary folder and a stand-in for
Maven.

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Every filter entry names a class and a reason | unit | `test_quality_ratchet_ci.py::test_573_every_filter_entry_names_a_class_and_a_reason` |
| The build reads the filter and does not narrow the analysis | unit | `test_quality_ratchet_ci.py::test_573_the_build_reads_the_filter_and_does_not_narrow_the_analysis` |
| An incomplete or old report never passes | unit | `test_quality_ratchet_ci.py::test_an_incomplete_or_old_report_never_passes` |
| Preflight stops on a null path before the kit records a pass | unit | `test_quality_ratchet_ci.py::test_preflight_stops_on_a_null_path_before_the_kit_records_a_pass` |
| A null path fails below the maximum and names its place | unit | `test_quality_ratchet_ci.py::test_573_a_null_path_fails_below_the_maximum_and_names_its_place` |
| A copy of a testimony with no movements still answers | integration | `CopyControllerTest::shouldCreateCopyWhenTestimonyHasNoMovements` |
| A property update with no cadastral designation still answers | integration | `PropertyRequestValidationIntegrationTest::updateRequiresCadastralDesignation` |

- New unit tests: the five methods above, in the existing file
- New integration tests: none
- Coverage impact: no Java change; the JaCoCo floor stays

## Regression Strategy

- Existing tests affected: `test_gates_reset_stack.py` copies the shim into a
  throwaway tree and needs a stand-in for the enforcer. Assertions stay.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: none; no Java file changes

## Playwright Strategy

n/a - no UI surface. Screens do not change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: none
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): `python3 workspace/ci/enforce-quality-ratchet.py --tool spotbugs`

## Rollback Strategy

- Revert safe: yes. No stored data changes.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: a new null path fails the gates

## Migration Plan

No staged rollout. Undo by reverting the pull request.

## Open Questions

- Issues 503, 573 and 880 could not be read here (no GitHub login). That the
  two tests of scenario 2 cover those failures is taken from the intent's words
  and the tests' names.
- The repository has no `docs/INVARIANTS.md`.
