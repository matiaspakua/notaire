# The pull-request gate runs an infrastructure test only when the change can affect it

Issue: #2655 (factory intent NOTA-25). Use case: CU76.
OpenSpec Gate 1 change, to be seeded by the build: `chore-2655-infra-tests-when-affected`.

## Why

Every pull-request gate runs all 32 infrastructure test files, also when the change cannot affect them. One of them,
`test_resilience_copies.py`, works through many interrupted copies in real time and reads nothing outside `infra/`. Whoever
delivers a one-page change waits for it.

Found on this base (`ed3a8b399`):

- `infra` is pinned at `440aa68`. In a factory workspace it is a plain folder, and git in Notaire shows nothing inside it. Its
  content gives the git tree `cfe67df8…` in 0.12 s with no network, the same tree as the real commit. So "infra is at the
  pinned content" can be proved offline, as a submodule and as a plain folder.
- The kit runs `run_self_tests.py` in every mode, and **deletes its output when it passes**. The names of left-out tests
  must reach the summary another way.
- `preflight_affected.py` sees commits only, and a renamed file by its new name only. It cannot be the source of the change
  set, and its tests must pass unchanged, so it stays as it is.
- Measured once, all 410 self-test files in parallel on a busy computer (15 processors, load 46): `test_resilience_copies.py`
  was stopped at a limit of 500 s without finishing. Every other file had ended about 80 s after the start. So the longest
  file decides the step, and leaving that one out can shorten the gate. The whole-gate times measured on
  2027-01-02 are below; they do not show a run of less than half.
- 15 of the 32 files read Notaire files outside `infra/`, some through `_restrictions.py` or the folder above `infra`.
- Measured on a scratch copy of the finished work with one frontend page changed: the self-test step took 263.5 s
  with every infrastructure test (load 3.8) and 39.3 s with the selection (load 2.5). 31 infrastructure tests were
  left out; `test_infra_standalone.py` still ran.
- Measured on 2027-01-02 on two clean copies, the change being one frontend page and its test, with no recorded
  pass. Whole gate, before then after: 643 s and 345 s; 514 s and 295 s; 409 s and 259 s. The third pair is the
  cleanest: in the first two the copies could not ask GitHub, which added about 100 s of waiting to both sides.
  The gate takes 37 to 46 per cent less time, which is not less than half. Of 32 infrastructure tests, 1 runs and
  31 are left out; what remains of the self-test step is the other 380 files. Load was 4.7 to 6.5 at the start of
  the last four runs, so the computer was quiet and not fully idle.

## What changes

**1. Declarations: `workspace/sdlc/infra_test_inputs.json`.** One entry per infrastructure test: the Notaire files or folders
(ending in `/`) it reads outside `infra/`. `[]` means it reads only `infra/`. `"tracked-list"` means it reads Notaire's list
of tracked files. A test with no entry, or with `"tracked-list"`, always runs.

Starting content, found by reading the tests. The guard (4) and build step 4 confirm it:

| Test | Reads outside `infra/` |
|------|------------------------|
| `test_infra_standalone.py` | `tracked-list` |
| `test_dev_stack_isolation.py` | `docker-compose.yml`, `workspace/stack/start.sh`, `.env.example`, `docs/200-architecture/209-deployment/README.md` |
| `test_local_tools_no_login.py`, `test_prod_auth_config.py` | `docker-compose.prod.yml` |
| `test_production_recovery.py` (folder above infra) | `docker-compose.prod.yml` |
| `test_prod_compose.py` | `docker-compose.prod.yml`, the 209-deployment README, `.release-please-manifest.json` |
| `test_staging_kustomize.py` (the first through `_restrictions.py`) | `docker-compose.prod.yml`, the 209-deployment README, `docs/300-development/DEPLOYMENT-PLAN.md`, `.release-please-manifest.json` |
| `test_obs_dashboard_wiring.py` | `backend-api/src/main/resources/application.properties` |
| `test_otel_metrics_pipeline.py` | `backend-api/pom.xml`, `application.properties` (same path), `docker-compose.yml`, `frontend/package.json` |
| `test_tempo_traces.py` | `backend-api/pom.xml`, `application.properties` (same path), `docker-compose.yml` |
| `test_performance_test_assets.py` | `.github/workflows/performance-test.yml` |
| `test_postgres_grafana_panels_1746.py` | `backend-api/src/main/resources/db/migration/` |
| `test_prometheus_actuator_credentials.py` | `.env.example` |
| `test_sonar_analysis.py` | `backend-api/pom.xml`, `frontend/sonar-project.properties` |
| `test_sonar_legacy_inventory.py` | `docs/300-development/SONAR-LEGACY-VULN-INVENTORY.md` |
| the other 17, `test_resilience_copies.py` among them | `[]` |

**2. Pinned record: `workspace/sdlc/infra_pin.json`** holds `{"commit", "tree"}`. One command writes it:
`python3 workspace/sdlc/infra_selection.py --write-pin`.

- The tree comes from a temporary git folder and index over `infra/`, so only infrastructure's own `.gitignore` decides what
  is ignored. The user's global git settings are switched off, and so are inherited `GIT_*` variables (the pre-push hook can
  set `GIT_DIR`).
- The commit comes from Notaire's pointer. In a submodule the command refuses when `HEAD` or the files differ from it.
- A test fails when the record's commit is not the pointer.

**3. Selection: `workspace/sdlc/infra_selection.py`**, used by `run_self_tests.py`.

- *Change set:* `git diff --no-renames` from the merge base with `origin/main` to `HEAD`, plus staged, unstaged, and untracked
  files that git does not ignore. Renames and deletions count by both names.
- *All infrastructure tests run, with a reason,* when: the mode asks for it; there is no comparison base or git fails; `infra`
  is in the change set; its tree is not the recorded one, or is empty or unreadable; the record is missing or names another
  commit; neither compose file is above `infra` (`_layout.py` then looks elsewhere); or the change holds a selection file.
- *Selection files:* `preflight.sh`, `run_self_tests.py`, `infra_selection.py`, `infra_reads_guard.py`, and the two JSON files.
- *Otherwise* a test runs when it always runs, or when a changed path is, or is inside, one it declares.

**4. Guard: `workspace/sdlc/infra_reads_guard.py`.** In a gate run, each infrastructure test starts through it. It records what
the test and the modules it loads open, list or look for (Python audit events, and `os.stat` for existence checks), and the
arguments and folder of the commands they start. It keeps only Notaire files outside `infra/` that git tracks or does not
ignore. A read that the entry lacks fails that test and names the test and the file. Listing Notaire's root, or git reading
Notaire's file list, needs `tracked-list`. The two existence checks in `_layout.py` are exempt, because rule 3 covers them.

Leaving a test out does not weaken this: a new read can appear only when infrastructure, a declared file or the selection
changes, and then that test runs.

**5. Modes: `workspace/sdlc/preflight.sh`** passes two environment variables, the mode and a private report file made with
`mktemp "${TMPDIR:-/tmp}/…"` and removed at exit.

| Command | Infrastructure tests |
|---------|----------------------|
| `preflight.sh`, `--full` | the affected ones |
| `--all` (also together with `--full`), `--fast`, `--fix` | all, as today |
| `--list` | runs nothing, as today |
| `run_self_tests.py` by hand, no variable | every file it is given, as today |

`run_self_tests.py` removes both variables from its children, so a self-test that starts the runner sees today's behaviour. The
choice is made inside the runner because the kit fetches `origin/main` just before it.

**6. Summary: `rewrite_preflight_github_summary.py`** prints, before the result line, a block of its own:
`not affected by the change: N infrastructure tests`, then one name per line. When all ran it prints
`infrastructure tests: all run (<reason>)`. Nothing in the block counts under `passed:` or `skipped:`. The kit is unchanged.

**7. Pages.** `CI-PREFLIGHT.md`: the self-tests paragraph (its 357 files and 15 s are out of date: 410 files here), the
`infra/` and `workspace/sdlc/` rows, measured times, and how to renew the record when the pointer moves. The permanent
specification `preflight-change-aware`: both requirements that say every self-test always runs. `CHANGELOG.md`: an entry
under Changed, `Refs #2655`.

Unchanged: the infrastructure repository, the kit, `preflight_affected.py`, `preflight_group_cache.py`, every other self-test,
the process checks, the security gates, and the release and infrastructure CI.

### Build order

1. Gate 1: seed `chore-2655-infra-tests-when-affected` with `workspace/sdlc/seed-openspec-change.sh` (issue 2655, CU76), fill
   it from this record, and validate it with `workspace/sdlc/validate-sdlc-plan.sh`.
2. Red: the tests below. They use temporary git repositories and stand-in tests, so each file takes seconds.
3. Green: selection and record, guard, runner, shim, summary.
   - `test_gates_reset_stack.py` and `test_quality_ratchet_ci.py` copy the shim into a tree without the new scripts, so the
     shim must not call one of them.
   - Starting a test through the guard must keep `sys.path` and the working folder as `python3 -m unittest discover` has them.
   - New `tempfile` calls take `dir=` from `TMPDIR` (`test_gate_scripts_honour_tmpdir.py`).
4. Once, recorded in the execution log: run the 32 infrastructure tests through the guard (limit 10 minutes), then correct the
   declarations from what it names. Then run the tests declared `[]`, except the resilience copies, in a scratch copy that
   holds only `infra/`, the two compose files and the two JSON files. This shows reads made by commands the tests start,
   which the guard cannot see. A test that fails or skips more there than in the full tree has a missing declaration.
5. Once, recorded in the execution log: the measurement under "Scenario 1" below.
6. Pages, specification, changelog. Then archive the OpenSpec change, without a commit.

### Engineering rules

Complexity M, so all four apply.

1. **Hot path:** the self-test step of every pull-request gate. The gain is work not done. Comparing `infra` must stay under one
   second. The repository has no `scripts/perf.d`, so the times go in the execution log and `CI-PREFLIGHT.md`.
2. **Less code:** nothing becomes dead, because every test can still be selected. The new block and `add_architecture` need the
   same "insert before the result" step, so they share one helper instead of a second copy.
3. **Bugs to pin:** a file renamed away from a declared path; an uncommitted change; a file in a plain `infra` folder that git
   does not show; a `GIT_DIR` inherited from the hook.
4. **Invariants**, each proved over every case of a small table:
   - tests run + tests left out = tests found, and no name is in both;
   - any doubt (no base, no record, git error, unknown test) gives "all run" or "this test runs", never "left out";
   - a left-out test is never counted as passed;
   - every key of the declarations is an existing test, and every declared path exists.

## Acceptance scenarios

1. WHEN infra is a plain folder at the pinned content, the change touches neither infra nor a file an infrastructure test reads,
   and the gate runs before and after on the same idle computer with no recorded pass THEN the new run takes less than half
   the time, and the delivery states both times. Proof: `reviewer`, because a time on one idle computer is not a repeatable
   test. The reviewer reads the recorded times.
2. WHEN only a page of the frontend changes and infra is at its pin, as a submodule or a plain folder, THEN only the
   infrastructure tests that read the tracked list or have no declared inputs run, and every self-test outside infra, every
   process check and every security gate runs as before. Proof: `fails-then-passes`.
3. WHEN only `docker-compose.prod.yml` changes, committed or not, THEN every infrastructure test that reads it runs, also through
   a helper or the folder above infra, and `test_resilience_copies.py` does not. Proof: `fails-then-passes`.
4. WHEN the infra pointer moved, or a file inside infra was changed, added or removed against the pinned content, even if git
   does not show it, THEN all infrastructure tests run. Proof: `fails-then-passes`.
5. WHEN there is no comparison base, the content of infra cannot be compared, or the change touches the selection itself THEN all
   infrastructure tests run and the output says why. Proof: `fails-then-passes`.
6. WHEN `preflight.sh --all` runs, on any change and after an earlier pull-request pass of the same commit, THEN all
   infrastructure tests run. Proof: `fails-then-passes`.
7. WHEN a passing run left infrastructure tests out THEN the summary names each one as not affected by the change, counts them
   apart, and lists none as passed. Proof: `fails-then-passes`.
8. WHEN an infrastructure test reads a Notaire file that its declaration lacks, itself, through a module it loads, or from the
   folder above infra, THEN a guard fails and names the test and the file. Proof: `fails-then-passes`.

## Test plan

Two new files, `workspace/tests/test_infra_selection.py` and `workspace/tests/test_infra_reads_guard.py`, and additions to two
existing ones.

- Scenario 1: `[reviewer]`, a time on one idle computer is not a repeatable test. The build runs the self-test step once in each
  mode, one after the other, on the same scratch copy with a one-page change on top of the finished work and `origin/main` set
  to it. It notes the load before each run, with a limit of 10 minutes a run. It is the only step that differs. The whole-gate
  pair is the open question below.
- Scenario 2: `workspace/tests/test_infra_selection.py::test_a_frontend_page_runs_only_the_tests_that_always_run`
  (fails-then-passes). Uses the delivered declarations, with infra as a submodule and as a plain folder.
- Scenario 2: `workspace/tests/test_run_self_tests.py::test_only_infrastructure_tests_are_ever_left_out` (fails-then-passes).
  Also: by hand every given file runs, and a child does not inherit the mode.
- Scenario 3: `workspace/tests/test_infra_selection.py::test_the_production_compose_file_runs_every_test_that_reads_it`
  (fails-then-passes). Cases: committed, staged, unstaged, deleted, renamed away, and untracked inside a declared folder.
- Scenario 4: `workspace/tests/test_infra_selection.py::test_any_difference_from_the_pinned_infrastructure_runs_all`
  (fails-then-passes). Cases: pointer moved, file changed, added, removed, hidden by Notaire's ignore rules, and an inherited
  `GIT_DIR`. A file that infrastructure itself ignores changes nothing.
- Scenario 4: `workspace/tests/test_infra_selection.py::test_the_pinned_record_names_the_infrastructure_pointer`
  (fails-then-passes). Reads the real repository.
- Scenario 5: `workspace/tests/test_infra_selection.py::test_every_doubt_runs_all_and_says_why` (fails-then-passes). One case
  for each reason in part 3.
- Scenario 6: `workspace/tests/test_preflight_github_checks.py::test_the_shim_passes_the_mode_of_each_command`
  (fails-then-passes). Runs the shim with a stand-in kit for each row of the mode table.
- Scenario 6: `workspace/tests/test_preflight_release_gate.py` and `workspace/tests/test_preflight_group_cache.py`
  `[keeps-passing]`. An earlier pass does not satisfy `--all`.
- Scenario 7: `workspace/tests/test_preflight_github_checks.py::test_left_out_infrastructure_tests_are_named_and_counted_apart`
  (fails-then-passes). With and without a `skipped:` block from the kit, and with the "all run" line.
- Scenario 8: `workspace/tests/test_infra_reads_guard.py::test_an_undeclared_read_fails_and_names_the_test_and_the_file`
  (fails-then-passes). Cases: direct, through a loaded module, from the folder above infra, an existence check, a listed
  folder, a command argument, and git's file list. A declared read passes.
- Declarations: `workspace/tests/test_infra_selection.py::test_every_declaration_names_a_real_test_and_real_files`
  (fails-then-passes).
- Unchanged and `[keeps-passing]`: `workspace/tests/test_preflight_affected.py`, `workspace/tests/test_preflight_hook_cache.py`,
  `docs/tests/test_ci_preflight_documents_closed_in.py`, `workspace/tests/test_gates_reset_stack.py`,
  `workspace/tests/test_quality_ratchet_ci.py`.

## Traceability

#2655 and CU76 → scenarios 1 to 8 → the tests above → one pull request with `Closes #2655` → the release gate, which still runs
every test. Undo: revert that pull request; no stored data changes.

## Decision

**Chosen:** declared inputs for each test, checked while the test runs, with "run it" as the answer to every doubt.

- *Skip all infrastructure tests when `infra/` did not change:* refused. 15 tests read Notaire files, so a change of the
  production compose file would pass unchecked.
- *Find the inputs by reading the source:* refused. Helpers, joined paths and the folder above infra hide them.
- *Run first and remember what each test read:* refused. It needs a stored history for each computer, and a first run everywhere.
- *Add infrastructure to the kit's groups and cache:* refused. The kit and its groups must stay as they are.
- *Ask git whether `infra` changed:* refused. In a plain folder git shows nothing.

No ADR: this applies ADR-012 (checks block every change) and the change-aware gate that exists. It adds no component or
contract.

## Threats

- *A wrong declaration hides a broken test.* The guard fails it in any run that includes it, unknown tests always run, and the
  release gate runs all.
- *Someone edits the declarations or the record to skip tests.* Both are selection files, so that change runs everything, with
  the guard on.
- *A recorded tree that is not the commit's.* Infra at the real pin then never matches, so all tests run. An edited infra
  recorded on purpose is one visible line in review; the writing command refuses it in a submodule.
- *Limit of the guard:* it sees the arguments and folder of a started command, not the files that command opens by itself.
  Build step 4 checks those once. A later command of that kind needs a reviewer's eye.

## Write set

- `workspace/sdlc/preflight.sh`
- `workspace/sdlc/run_self_tests.py`
- `workspace/sdlc/rewrite_preflight_github_summary.py`
- `workspace/sdlc/infra_selection.py`
- `workspace/sdlc/infra_reads_guard.py`
- `workspace/sdlc/infra_test_inputs.json`
- `workspace/sdlc/infra_pin.json`
- `workspace/tests/test_infra_selection.py`
- `workspace/tests/test_infra_reads_guard.py`
- `workspace/tests/test_run_self_tests.py`
- `workspace/tests/test_preflight_github_checks.py`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/openspec/specs/preflight-change-aware/spec.md`
- `docs/openspec/changes/infra-tests-run-only-when-affected.md`
- `docs/openspec/changes/chore-2655-infra-tests-when-affected/**`
- `docs/openspec/changes/archive/*-chore-2655-infra-tests-when-affected/**`
- `CHANGELOG.md`

## Open questions

- [not blocking] The owner measured the whole gate on 2027-01-02. Before, then after: 643 s and 345 s;
  514 s and 295 s; 409 s and 259 s. The third pair is the cleanest. The gate takes 37 to 46 per cent less
  time, which is not less than half, so the sentence of criterion 1 is not met. Load was 4.7 to 6.5, quiet
  and not fully idle.
- [not blocking] `--fast` and `--fix` keep running every infrastructure test, because the intent says they keep their present
  meaning.
- [not blocking] In that busy run `test_add_issue_wip_label.py` and `test_staging_kustomize.py` failed once. Each also passed on
  its own, so they look sensitive to load. `test_resilience_copies.py`, run alone on the same busy computer, showed one failure
  before it was stopped at 258 s. No retry is added; if one fails in a gate, it is its own bug.

## For a later intent

- `preflight_affected.py` ignores uncommitted work, and counts a renamed file by its new name only: a file moved from
  `backend-api/` to `docs/` does not select the backend group.
- Make `test_resilience_copies.py` itself faster (out of scope here).
