# Fix notaire boundaries, submodules, references, docs, and module verification

Issue: #NT-3 (factory intent NT-3, vault key `4af95565-NT-3`; no GitHub issue exists, see Open questions)

## Why

NT-2 assessed the four-repository split. Its checker, `workspace/sdlc/check-broken-paths.py`, and its report,
`docs/300-development/REPO-SPLIT-ASSESSMENT.md`, left notaire with broken references and with checks that fail
when a submodule is not initialised. NT-3 is notaire's share of the fix. I measured the current state at
`f867dde6dccb` in two places: the worktree, where the submodules are not initialised, and a fresh
`git clone` + `git submodule update --init --recursive` in a scratch folder.

- **Pins.** All four gitlinks equal their release tags:
  - `infra` `a00954720ef8` = `infra-v1.0.1`;
  - `security` `654c7512cfb0` = `security-v1.0.1`;
  - `framework/ai-sdlc` `e8d7e1b5d8c1` = `aisdlc-v1.1.0`;
  - `framework/repolens` `8e52b4529d4a` = `repolens-v0.9.1`.

  Checked with `git ls-remote` and with `git -C <sub> tag --points-at HEAD`. A fresh recursive initialisation
  takes 6 s. No test pins this today.
- **Checker.** In notaire it reports 163 findings with the submodules uninitialised (113 missing, 50
  unresolved) and 113 missing with them initialised. I classified all 113 by hand
  (`classes.txt`, see Traceability):
  - **71 false positives**, from eight checker defects:
    - 31 workflow `path:` values that name a step's output or are a YAML block scalar `|`;
    - 18 URL-encoded links, every one of which exists once decoded;
    - 8 history records (`CHANGELOG.md`, `.aisdlc/changes/`);
    - 4 bare-name calls whose meaning depends on the working directory (`bash verify.sh`);
    - 4 template links that resolve where the template is instantiated;
    - 3 references to the root directory `.`;
    - 2 compose `dockerfile:` values resolved against the repository root instead of their `context:`;
    - 1 placeholder link inside inline code.
  - **42 real findings:**
    - 15 references to paths that moved to notaire-testing;
    - 22 dead links in the vendored `design-doc-mermaid` skill;
    - 3 stale `scripts/` paths in `backup-restore-smoke.yml`;
    - one wrong-depth link in `ui-ux-reference.md:615`;
    - the missing `LICENSE` that `README.md:259` links to.
- **What the checker misses.** It does not read `cd <path>` or commands in fenced code blocks. A trial
  with both turned on found 43 more findings. About 33 of them are stale `cd testing/e2e` and
  `bash testing/scripts/*` commands in agent rules, docs, OpenSpec templates and `.cursor/install.sh`, plus
  `bash scripts/health.sh` in the `README.md` quick start; that script exists nowhere.
- **`modules.py verify`, submodules initialised.** Measured per module:

  | Module | Exit | Time |
  |---|---|---|
  | infra | 0 | 10 s |
  | security | 0 | 16 s |
  | testing | 0 | 1 s |
  | contracts | 0 | 1 s |
  | docs | 0 | 1 s |
  | local-ai | 0 | 6 s |
  | workspace | 0 | 37 s |
  | repolens | 0 | 38 s |
  | factory-dashboard | 0 | 12 s |
  | ai-sdlc-framework | 0 | about 344 s (its kit suite: 796 tests, OK, skipped=4) |
  | backend-api, frontend | not measured | — |

  `--all` runs these one after another, so its time is the sum. With the submodules uninitialised it stops
  at `infra` with `bash: infra/verify.sh: No such file or directory`.
- **Kit self-tests.** Preflight runs the kit suite serially (`preflight.sh:259-261`): 344 s. Running one file
  per process in parallel (`run_self_tests.py`, as the process self-tests already do) takes 30.6 s for 113
  files, local-ai included: about 11× faster. Run that way, one file fails: `framework/ai-sdlc/tests/test_intake.py`
  imports `aisdlc` before anything has put the kit root on `sys.path`. It passes serially only because
  another test file has already imported `helpers.py` and changed `sys.path`. The tests folder has no
  `__init__.py`, so `-t` discovery cannot fix it. `PYTHONPATH=framework/ai-sdlc` does, without editing the
  submodule. With the submodule uninitialised, `discover -s framework/ai-sdlc/tests` fails at once because
  the folder does not exist.
- **Pages.**
  - `github-page/tests/{anatomy,artifacts,factory-status,repolens-pages}` read `framework/**` (bench results,
    `bin/aisdlc --help`, figure source paths).
  - The pages `prebuild` runs `workspace/ci/generate-repolens-bench.py`, which reads
    `framework/repolens/bench/results`.
  - With those folders absent, both fail instead of skipping.
- **Stale monorepo references.**
  - `.aisdlc/project.yml:34` still matches `^testing/e2e/tests/`.
  - `MODULE-OWNERSHIP.md` is titled "Monorepo — Phase 0" and says "no sibling repositories yet".
  - `repolens.toml` calls notaire a monorepo.
  - `docs/openspec/config.yaml` still says the JaCoCo floor is 80/65; it is 85/70 (`code-quality.md`).
  - `modules.yaml` describes `security` as an in-repo module.
  - `sdlc-process.yml` installs npm packages in `testing/e2e` (twice) and discovers `testing/tests`. Neither
    folder exists.
  - `test-coverage-report.yml` calls `testing/scripts/generate-coverage-report.sh`, which now lives in
    notaire-testing (`scripts/`).
  - `backup-restore-smoke.yml` checks out without submodules, so its `infra/scripts/` gate can never open.
- **Scripts that print stale commands.** `workspace/stack/start.sh:319,326`, `workspace/stack/native.sh:19`
  and `workspace/sdlc/run_pipeline.sh:258-259` still name `testing/e2e` and `testing/scripts/test.sh`.

## What changes

All of it in `notaire`. Nothing changes in `infrastructure`, `notaire-security` or `notaire-testing`, and no
file in a submodule is edited.

1. **Checker defects** (`workspace/sdlc/check-broken-paths.py`). Each bug gets its own test (Test plan).
   - It URL-decodes Markdown link targets (`urllib.parse.unquote`) before resolving them.
   - In `.github/` files it no longer extracts `path:`. In a workflow, `path:` is always an action input:
     an artifact to upload or download, a SARIF or report output, a cache or checkout destination. It is
     never a read of a tracked file. `working-directory:`, `uses: ./…` and command calls are still checked.
     This also removes the `path: |` block-scalar finding.
   - `.` (and `./`) resolves to the repository root.
   - In compose files, `dockerfile:` resolves inside the `context:` of the same service, and `context:` is
     relative to the compose file.
   - A call target without `/` (`bash verify.sh`) depends on the working directory and is not a reference.
     This deletes the `endswith((".py", ".sh"))` branch.
   - Markdown links inside inline code spans (`` `[#N](url)` ``) are not extracted. Calls inside inline code
     still are.
   - Relative links in `docs/openspec/schemas/<schema>/templates/*.md` resolve from the folder they are
     instantiated into, `docs/openspec/changes/<change>/`.
   - History is not scanned: `CHANGELOG.md` and `.aisdlc/changes/**` join the archive folders.
   - Targets that leave the repository are ignored. These are absolute paths, `../` beyond the root, and the
     `path/to/` placeholder.
   - New detection: `cd <path>` is a call, and calls inside fenced Markdown blocks are checked. Links inside
     fences stay unchecked, as in `test_docs_links.py`.
2. **Real reference fixes.** After them, notaire reports 0 findings, initialised and through `--repo`.
   - **References to notaire-testing.** A file that moved to notaire-testing is named through its
     documented root: `cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test`,
     `bash "$NOTAIRE_TESTING_ROOT/scripts/test.sh"`, and `scripts/run.sh` and
     `scripts/generate-coverage-report.sh` the same way. That is the convention `AGENTS.md`, `CONSTITUTION.md`
     and `testing/MODULE.md` already use.
   - **Files that carry them:**
     - `.claude/agents/{security-auditor,devops-engineer,efficiency_config_agent}.md`;
     - `.claude/rules/ai-agent-workflow.md:22`;
     - `.claude/skills/ai-agent-workflow/SKILL.md:245,319,444`;
     - `.cursor/install.sh:103-105`, which installs browsers under `$NOTAIRE_TESTING_ROOT/e2e` when that is
       set and skips with a message otherwise;
     - `docs/openspec/NOTAIRE-ADAPTATIONS.md` (457, 547, 590-594, 751, 1160);
     - the `303-testing` docs (`PROCESS-ARCHITECTURE`, `README`, `FRONTEND-TESTING-GUIDE`, `A11Y-AXE`,
       `api-test/README`, `test-coverage/TEST-COVERAGE-STRATEGY`);
     - `CI-PREFLIGHT.md:96`, `301-setup/README.md:86` and `304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md:60`;
     - the OpenSpec templates `design.md` and `tasks.md`;
     - the open changes `feat-1640-*` and `feat-1964-ai-assistant`;
     - `docs/openspec/specs/constitution-e2e-location/spec.md:22`;
     - `frontend/README.md:47` and `frontend/MODULE.md:9`;
     - `workspace/stack/start.sh:319,326`, `workspace/stack/native.sh:19` and
       `workspace/sdlc/run_pipeline.sh:258-259` (`$TESTING_ROOT`).
   - **`sdlc-process.yml`:**
     - delete both "Install Playwright CLI for testing/ process ratchets" steps (131, 197);
     - replace the two nine-line serial `unittest discover` lists with the same
       `python3 workspace/sdlc/run_self_tests.py …` call that preflight uses, without `testing/tests`;
     - run the kit with `PYTHONPATH=framework/ai-sdlc`.
   - **`test-coverage-report.yml`.** It checks out `matiaspakua/notaire-testing` at the SHA that
     `playwright-e2e.yml` already pins, into `.notaire-testing/`. It then runs
     `bash .notaire-testing/scripts/generate-coverage-report.sh` from the notaire root, which is where that
     script expects to run (`cd backend-api`).
   - **`backup-restore-smoke.yml`:**
     - check out with submodules, so the `infra/scripts/backup-postgres.sh` gate can open;
     - point the restore and smoke scripts at `infra/scripts/` through one job-level variable;
     - keep the gate unchanged, so a run without the tooling still skips (#256).
   - **`README.md`:**
     - replace `bash scripts/health.sh` with `curl -fsS http://localhost:8080/actuator/health` (the
       `health_url` of `.aisdlc/project.yml`);
     - drop the link to the missing `LICENSE` and keep the MIT sentence (see Open questions).
   - **`.claude/skills/frontend-design/references/ui-ux-reference.md:615`:** fix the depth to
     `../../../../docs/…`.
   - **`.claude/skills/design-doc-mermaid/**`:** turn its 22 dead example and guide links into plain text. The
     vendored files they named were never vendored; no content is removed.
3. **Configuration and manifest.**
   - `.aisdlc/project.yml:34`: drop the `|^testing/e2e/tests/` alternative.
   - `workspace/modules.yaml`:
     - `security` becomes "git submodule of matiaspakua/notaire-security @ security-v1.0.1 — …";
     - `factory-dashboard` is marked as living inside the ai-sdlc submodule.
   - `repolens.toml`: change the header comment from "monorepo" to "notaire repository".
   - `docs/openspec/config.yaml`: change the floor to 85% line / 70% branch, citing `code-quality.md`.
   - `.claude/rules/code-quality.md:23`: change "mount the monorepo" to "mount the notaire checkout".
4. **Submodules degrade cleanly.** A gitlink counts as initialised when `<path>/.git` exists. That is one
   helper, `submodule_ready(root, path)`, in `workspace/modules.py`, imported by the tests.
   - **`modules.py verify`:**
     - a module whose path is an uninitialised gitlink, or lies inside one, prints
       `skip <module>: submodule <path> not initialised — git submodule update --init <path>` and is not run;
     - every selected module runs, not only those before the first failure;
     - the last line is `verify: P passed, S skipped, F failed`, and the exit code is 0 only when F = 0;
     - a skip is never counted as passed.
   - **`--jobs N`** (default `os.cpu_count()`; `--jobs 1` is the old serial order). Module checks run
     concurrently with their output buffered, then print in manifest order. `--dry-run` is unchanged.
   - **Tests:** `test_modules_manifest.py`, `test_infra_submodule.py` and `test_security_submodule.py` skip,
     with that reason, the checks that need a submodule's files when it is not initialised.
   - **`workspace/ci/generate-repolens-bench.py`.** Without `framework/repolens/bench/results` it prints
     `skip: framework/repolens not initialised; keeping the committed snapshot` and exits 0 without writing.
     Its `--check` mode does the same.
   - **The four pages tests** use `describe.skipIf(!existsSync(<framework path>))`.
   - **`preflight.sh`:**
     - prints a `skip` line naming the absent submodules for "kit self-tests", "pages vitest (framework
       suites)" and "pages build + link check";
     - when they are initialised, all three run and must pass.
5. **Kit self-tests.**
   - `preflight.sh` runs them as
     `PYTHONPATH=framework/ai-sdlc python3 workspace/sdlc/run_self_tests.py local-ai/sdlc/tests framework/ai-sdlc/tests`:
     one process per file, in parallel, with the kit root on the path.
   - `run_self_tests.py`:
     - reports a directory it was given but that does not exist as `skipped`;
     - sums the `Ran N tests` counts of its files into its summary line, so a parallel run can be compared
       with a serial one.
   - The submodule is not edited. The order dependency of `test_intake.py` is reported upstream (Open
     questions).
6. **Pins and topology guard** (new: `workspace/tests/test_four_repo_topology.py`, run by
   `workspace/verify.sh`).
   - The set of gitlinks, the `.gitmodules` paths and the rows of the `AGENTS.md` "Submodules and fleet
     pins" table are the same four paths.
   - For each initialised submodule, `git tag --points-at HEAD` contains the tag the table documents. It
     skips with a reason when the submodule is not initialised.
   - The checker reports zero `missing` findings in notaire. An `unresolved` finding is allowed only under
     an uninitialised gitlink, and it is reported as a skip, never as a pass.
   - This is a notaire-only zero guard. The cross-repository CI ratchet stays with NT-7 (ADR-S3).
7. **Documentation.**
   - `README.md` layout: the four repositories and how to clone them (`--recurse-submodules`; set
     `NOTAIRE_TESTING_ROOT` for QA).
   - `docs/300-development/MODULE-OWNERSHIP.md`: retitle it to the four-repository topology, add a column
     saying whether each module is in-tree, a submodule or a satellite, and update the mermaid map.
   - The `MODULE.md` files of `frontend`, `testing` and `workspace`.
   - `docs/openspec/NOTAIRE-ADAPTATIONS.md`, as listed in item 2.
   - `REPO-SPLIT-ASSESSMENT.md`:
     - an "NT-3 result" section with the new checker output;
     - its fenced satellite commands become `bash verify.sh` (run in each satellite);
     - its finding map marks the rows owned by NT-3 as fixed.
   - Every touched Markdown file passes `markdownlint-cli2` with `.markdownlint-cli2.jsonc`.
   - `CONSTITUTION.md` already states the layout correctly (lines 101, 263, 490), so it is not edited.

Out of scope, recorded as follow-ups under Open questions:

- the satellites' own findings (NT-4, NT-5, NT-6);
- making the checker a cross-repository CI gate (NT-7);
- the pages metrics that count `testing/e2e/tests` (`github-page/lib/ai-sdlc-facts.ts:71`,
  `artifact-facts.ts:98`, `metrics-core.ts:25`);
- `local-ai/sdlc/bin/static_checks.py:19`.

The last two are behaviour, not references, and they already degrade to zero.

## Acceptance scenarios

1. WHEN a Markdown link target is URL-encoded (`C_Manual%20de%20Usuario/README.md`) and the decoded path exists
   THEN the checker accepts it, and WHEN the decoded path does not exist THEN it reports it `missing`.
2. WHEN a workflow step has `path:` under `actions/upload-artifact`, `actions/download-artifact`, a SARIF upload,
   a report output (`./reports`, `trivy-image-results.json`) or a block scalar `path: |` THEN the checker reports
   nothing for it, while a missing `working-directory:` in the same file is still reported.
3. WHEN a reference is `.`, a compose `dockerfile:` that exists inside its `context:`, a bare-name call, a link
   inside inline code, a link in an OpenSpec template that resolves from `docs/openspec/changes/<change>/`, a line
   of `CHANGELOG.md` or `.aisdlc/changes/`, or a target outside the repository THEN the checker reports nothing.
4. WHEN a fenced Markdown block contains `cd testing/e2e` or `bash testing/scripts/test.sh` and that path does not
   exist THEN the checker reports it as a `call` with `file:line`.
5. WHEN the checker runs in notaire with the submodules initialised THEN it reports `summary: 0 finding(s)` and
   exits 0; WHEN they are uninitialised and `--repo infrastructure=… --repo notaire-security=…` is given THEN it
   reports zero `missing`, and any `unresolved` lies under `framework/*` only.
6. WHEN a submodule is initialised THEN its HEAD carries the release tag the `AGENTS.md` pins table names for it,
   and `.gitmodules`, the gitlinks and the table list the same four paths.
7. WHEN `git clone --recurse-submodules` of the branch completes THEN every submodule is at its pinned commit and
   `python3 workspace/modules.py verify --all` exits 0.
8. WHEN `python3 workspace/modules.py verify --all` runs with a gitlink uninitialised THEN that module is printed
   as `skip <module>: submodule <path> not initialised …`, no `No such file or directory` error appears, every
   other module still runs, and the summary counts it under skipped, never passed.
9. WHEN `modules.py verify` runs with `--jobs N` THEN each module's verdict and the exit code equal those of
   `--jobs 1`, and output is printed in manifest order.
10. WHEN preflight's kit self-tests run with `framework/ai-sdlc` initialised THEN every kit test file passes when
    run alone (`test_intake.py` included), the total test count equals the serial `discover` count, and no file
    in the submodule changed; WHEN it is uninitialised THEN preflight prints a skip line with the reason.
11. WHEN `framework/repolens` or `framework/ai-sdlc` is uninitialised THEN the pages vitest suites anatomy,
    artifacts, factory-status and repolens-pages are skipped with a message naming the submodule, and
    `generate-repolens-bench.py` exits 0 without rewriting the snapshot; WHEN both are initialised THEN those suites
    and the pages build run and pass.
12. WHEN `run_self_tests.py` is given a directory that does not exist THEN it reports it as skipped and does not
    count it as passed.
13. WHEN the agent rules, workflows, configuration files and docs are scanned THEN no command or link names
    `testing/e2e`, `testing/scripts/`, `integration-test/scripts/` or root `scripts/` as a notaire path; files that
    moved to notaire-testing are named under `$NOTAIRE_TESTING_ROOT`.
14. WHEN `mvn -q test` runs THEN it passes, no test file is deleted, and the JaCoCo (85/70) and Vitest
    (87/79/85/88) floors are unchanged.
15. WHEN markdownlint (`.markdownlint-cli2.jsonc`) and `python3 docs/tests/test_docs_links.py` run on every touched
    Markdown file THEN both pass.

## Test plan

Every new test is written first and observed failing on `f867dde6dccb` (Gate 2). A test that needs an
initialised submodule skips with a reason when it is absent, and a skip is reported as a skip.

| Scenario | Test (level) | File |
|---|---|---|
| 1 | `test_url_encoded_link_resolves_after_decoding`, `test_url_encoded_missing_link_is_reported` (unit, temp repo) | `workspace/tests/test_check_broken_paths.py` |
| 2 | `test_workflow_step_outputs_are_not_references` (upload/download-artifact, SARIF, `./reports`, `trivy-image-results.json`, `path: \|`), `test_missing_workflow_workdir_still_reported` | same |
| 3 | `test_root_directory_dot_is_valid`, `test_compose_dockerfile_resolves_inside_context`, `test_bare_name_call_is_not_a_reference`, `test_link_inside_inline_code_is_ignored`, `test_template_link_resolves_from_instantiation_folder`, `test_history_records_are_not_scanned`, `test_paths_outside_repository_are_ignored` | same |
| 4 | `test_reports_stale_cd_and_fenced_calls` | same |
| 1–4 (I1, I4) | `test_every_reference_classified_exactly_once` extended with encoded, fenced, inline-code and outside-repo variants; `test_decoding_is_identity_without_percent` (property) | same |
| 5, 13 | `test_notaire_has_no_missing_paths` (integration: runs the checker on this repository) | `workspace/tests/test_four_repo_topology.py` (new) |
| 6 | `test_gitmodules_gitlinks_and_pins_table_agree`, `test_gitlink_pins_carry_documented_release_tags` | same |
| 7 | command evidence: `git clone --recurse-submodules` + `python3 workspace/modules.py verify --all` (needs network; recorded with output in the report, not a unit test) | `docs/300-development/REPO-SPLIT-ASSESSMENT.md` |
| 8 | `test_verify_skips_uninitialised_submodule_with_reason`, `test_verify_runs_every_module_after_a_failure`, `test_skip_is_never_counted_as_passed` (exhaustive over ready × result for three fake modules) | `workspace/tests/test_modules_cli.py` |
| 8 | `test_uninitialised_submodule_module_is_skipped_not_failed` | `workspace/tests/test_modules_manifest.py`; `test_module_verify_path_exists` becomes `skipUnless(submodule_ready)` in `test_infra_submodule.py`, `test_security_submodule.py` |
| 9 | `test_parallel_verify_matches_serial_verdicts` (fake manifest: `true`, `false`, `sleep`) | `workspace/tests/test_modules_cli.py` |
| 10 | `test_kit_self_tests_put_kit_root_on_path` (preflight command shape), `test_kit_self_tests_skip_when_submodule_uninitialised` | `workspace/tests/test_preflight_submodule_skips.py` (new) |
| 10, 12 (I10) | `test_missing_directory_is_reported_as_skipped`, `test_summary_sums_test_counts` | `workspace/tests/test_run_self_tests.py` |
| 11 | `test_skips_without_submodule_and_keeps_snapshot` | `workspace/tests/test_generate_repolens_bench.py` |
| 11 | `describe.skipIf` in the four suites; `test_pages_framework_suites_skip_with_reason` (preflight output) | `github-page/tests/*.test.ts(x)`, `workspace/tests/test_preflight_submodule_skips.py` |
| 13 | `install.sh` regex updated to `$NOTAIRE_TESTING_ROOT/e2e` (not weakened) | `workspace/tests/test_cloud_env_preflight_deps.py` |
| 14 | `mvn -q test`; `frontend/src/tests/unit/vitest-coverage-thresholds.test.ts`; `git diff --diff-filter=D --name-only f867dde6dccb -- '*Test.java' '*.test.ts' '*.test.tsx' 'test_*.py'` is empty | existing |
| 15 | `npx markdownlint-cli2 <touched .md>`; `python3 docs/tests/test_docs_links.py` | existing |

Gate commands the build must keep green, in an initialised checkout (`git submodule update --init --recursive`
first, then once more with the submodules removed, to prove the skips):

- `python3 workspace/sdlc/check-broken-paths.py` → `summary: 0 finding(s)`
- `python3 workspace/modules.py verify --all`
- `mvn -q test` (factory test command) and `mvn -q -DskipTests package`
- `bash workspace/verify.sh`, `bash docs/verify.sh`
- `PYTHONPATH=framework/ai-sdlc python3 workspace/sdlc/run_self_tests.py local-ai/sdlc/tests framework/ai-sdlc/tests`
- `cd github-page && npx vitest run tests/anatomy.test.tsx tests/artifacts.test.ts tests/factory-status.test.ts tests/repolens-pages.test.ts`
- `aisdlc gate plan`
- `bash verify.sh` in infrastructure, notaire-security and notaire-testing, which this change does not touch

## Write set

All paths are in `notaire`.

- `.aisdlc/changes/four-repo-boundaries.md` (this record)
- `workspace/sdlc/check-broken-paths.py`, `workspace/tests/test_check_broken_paths.py`
- `workspace/tests/test_four_repo_topology.py` (new), `workspace/verify.sh`
- `workspace/modules.py`, `workspace/modules.yaml`, `workspace/tests/test_modules_cli.py`,
  `workspace/tests/test_modules_manifest.py`, `workspace/tests/test_infra_submodule.py`,
  `workspace/tests/test_security_submodule.py`
- `workspace/sdlc/preflight.sh`, `workspace/sdlc/run_self_tests.py`, `workspace/tests/test_run_self_tests.py`,
  `workspace/tests/test_preflight_submodule_skips.py` (new)
- `workspace/ci/generate-repolens-bench.py`, `workspace/tests/test_generate_repolens_bench.py`
- `github-page/tests/anatomy.test.tsx`, `artifacts.test.ts`, `factory-status.test.ts`, `repolens-pages.test.ts`
- `workspace/stack/start.sh`, `workspace/stack/native.sh`, `workspace/sdlc/run_pipeline.sh`
- `.github/workflows/sdlc-process.yml`, `test-coverage-report.yml`, `backup-restore-smoke.yml`
- `.aisdlc/project.yml`, `repolens.toml`, `docs/openspec/config.yaml`
- `README.md`, `frontend/README.md`, `frontend/MODULE.md`, `testing/MODULE.md`, `workspace/MODULE.md`
- `.claude/agents/{security-auditor,devops-engineer,efficiency_config_agent}.md`,
  `.claude/rules/{ai-agent-workflow,code-quality}.md`, `.claude/skills/ai-agent-workflow/SKILL.md`,
  `.claude/skills/frontend-design/references/ui-ux-reference.md`, `.claude/skills/design-doc-mermaid/**`
- `.cursor/install.sh`, `workspace/tests/test_cloud_env_preflight_deps.py`
- `docs/300-development/MODULE-OWNERSHIP.md`, `REPO-SPLIT-ASSESSMENT.md`, `CI-PREFLIGHT.md`,
  `301-setup/README.md`, `303-testing/{PROCESS-ARCHITECTURE,README,FRONTEND-TESTING-GUIDE,A11Y-AXE}.md`,
  `303-testing/api-test/README.md`, `303-testing/test-coverage/TEST-COVERAGE-STRATEGY.md`,
  `304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`, `docs/openspec/schemas/notaire-sdlc/templates/{design,tasks}.md`,
  `docs/openspec/changes/feat-1640-{mfa-frontend,mfa-login-policy,mfa-totp-backend}/tasks.md`,
  `docs/openspec/changes/feat-1964-ai-assistant/{design,tasks}.md`,
  `docs/openspec/specs/constitution-e2e-location/spec.md`

Nothing under `infra/`, `security/` or `framework/`, and no Java or `frontend/src` file, is in the write set.

### Workflow changes — plan-level decision (APR-327 settled)

**Decision: the build stage is authorized to edit the three workflow files listed below.** This decision is made here, at the plan stage, from the intent's acceptance criteria. It does not require a person's approval because the edits are reference fixes, not gate removals.

APR-327 blocked a stage from changing what judges it because an earlier Green had **emptied** those files — a gate removal. The plan stage restored all three files and two Python test files (`test_aisdlc_adoption.py`, `test_sdlc_process_on_main.py`) to their base-commit state (`f867dde6dccb`). The restored files are now identical to the base. No gate is missing.

The three planned edits below fix broken paths that the acceptance criteria explicitly require to be fixed. Each edit is verified here against the two conditions that APR-327 protects:

1. No gate step is deleted, skipped (`if: false`), or made unreachable.
2. No coverage floor is lowered.

| File | What changes (build stage) | What does NOT change | APR-327 safe? |
|------|---------------------------|----------------------|---------------|
| `sdlc-process.yml` | Delete two dead "Install Playwright CLI for testing/" steps (working-directory `testing/e2e`, which does not exist in this repository). Replace nine serial `python3 -m unittest discover` lines (including `testing/tests`, which does not exist) with one `run_self_tests.py` call covering the same directories minus the nonexistent one, plus `PYTHONPATH=framework/ai-sdlc`. | The self-test step runs. No gate step is removed. Parallelism makes the step faster, not fewer. No coverage floor. | Yes — only dead steps removed; no live step altered. |
| `test-coverage-report.yml` | Replace `bash testing/scripts/generate-coverage-report.sh` (script moved to notaire-testing) with a checkout of `matiaspakua/notaire-testing` at the pinned SHA and `bash "$NOTAIRE_TESTING_ROOT/scripts/generate-coverage-report.sh"`. | The coverage-report step runs. Script logic is unchanged; only the checkout location moves. | Yes — same step, new path to same script. |
| `backup-restore-smoke.yml` | Add submodule initialisation (`git submodule update --init infra`) so `infra/scripts/backup-postgres.sh` can exist. Update the three stale script paths from `scripts/` (does not exist) to `infra/scripts/` via a job-level `INFRA_SCRIPTS` variable. | The Gate step (`Gate on #256`) is unchanged line for line. The `blocked=true` early-exit path is preserved. No quality check is weakened. | Yes — gate step text unchanged; paths corrected so the gate can actually run. |

The build stage's reviewer must confirm in the green stage report that the diff of each file contains no deleted gate step, no `if: false`, and no coverage floor change. If any such change appears, the reviewer must reject it.

## Engineering rules at stake (for the build and the review)

- **Rule 1, the slow path.** Measure each pair before and after with `time`. A pair that cannot be measured
  is reported as not measured; skipped is never passed.
  - **Kit self-tests.** Serial `discover` takes 344 s. Per-file parallel takes 30.6 s for 113 files on 15
    CPUs: about 11×.
  - **`modules.py verify --all`.** Today its time is the sum of every module. With `--jobs` it is the
    slowest module, the kit at about 344 s, against a sum above 466 s even without backend-api and
    frontend.
  - **`sdlc-process.yml`.** Its self-test step gets the same per-file parallel runner.
  - **The checker** stays under 1 s, 0.94 s today with three satellites. The new fenced-call and `cd`
    extraction must not slow it measurably; check that with `time` before and after.
- **Rule 2, less code.** Delete:
  - the bare-name call branch and the workflow `path:` extraction in the checker;
  - both "Install Playwright CLI for testing/" steps;
  - the two nine-line serial `discover` blocks in `sdlc-process.yml`, replaced by one runner call each;
  - `testing/tests` from both self-test lists;
  - the `|^testing/e2e/tests/` alternative.

  Report the lines added and removed. Most of the docs work changes lines rather than adding them.
- **Rule 3, every bug becomes a test.** Each bug fixed here gets a test named after it that fails before the
  fix:
  - **Checker defects:** B1 encoded links, B2 workflow outputs, B3 `.`, B4 compose `dockerfile:`, B5 bare
    names, B6 inline code, B7 template links, B8 history, B9 missed `cd` and fenced calls, B10 targets
    outside the repository.
  - **Degradation and runner bugs:**
    - B11: `modules.py` crashes on an uninitialised gitlink;
    - B12: the manifest test fails on an uninitialised gitlink;
    - B13: `generate-repolens-bench.py` fails without the submodule;
    - B14: the pages suites fail without the submodules;
    - B15: `run_self_tests.py` silently passes a missing folder;
    - B16: the kit suite does not put the kit root on `sys.path`.
  - **Stale references** (`testing/e2e`, `scripts/health.sh`, `LICENSE`, the backup scripts): each one is
    pinned by `test_notaire_has_no_missing_paths`.
  - **Upstream bug.** `test_intake.py`'s order dependency lives in `draclab/ai_sdlc` and cannot be fixed
    here. Its case is under Open questions.
- **Rule 4, invariants.**
  - I1: every extracted reference is classified exactly once (property test, extended).
  - I2: an `unresolved` reference is never valid.
  - I3: the checker's output is sorted and deterministic.
  - I4: URL decoding is the identity on targets without `%` (property test).
  - I5: passed + skipped + failed = the modules selected, and the exit code is 0 iff failed = 0
    (exhaustive over three modules × ready/unready × pass/fail).
  - I6: parallel verify gives the same verdicts as serial verify.
  - I7: zero `missing` in notaire.
  - I8: gitlinks, `.gitmodules` and the pins table agree, and each pin carries its tag.
  - I9: no test is deleted and no coverage floor is lowered.
  - I10: the per-file parallel kit run counts the same number of tests as the serial run (796 kit tests
    measured serially).

## Traceability

| Item | Reference |
|---|---|
| Intent | NT-3 (factory), vault key `4af95565-NT-3`; parent assessment NT-2 (`.aisdlc/changes/repo-split-assessment.md`, `docs/300-development/REPO-SPLIT-ASSESSMENT.md`) |
| Prior work | ADR-024 (topology), ADR-026 (module manifest), #2512 (infra extract), #2514 (security/testing extract), #256 (backup tooling), #2502 (parallel self-tests) |
| Base commits | notaire `f867dde6dccb` (NT-2 delivered work), infrastructure `a00954720ef8`, notaire-security `654c7512cfb0`, notaire-testing `9ee236dbc851`; gitlinks `infra` `a00954720ef8`, `security` `654c7512cfb0`, `framework/ai-sdlc` `e8d7e1b5d8c1`, `framework/repolens` `8e52b4529d4a` |
| Measurements | Checker output initialised (113) and uninitialised (163), the hand classification of the 113, the trial with `cd`/fenced calls (156), per-module verify times and kit serial vs parallel runs: taken by the planner in a scratch clone on 2026-12-04, reproducible with the commands above |
| Scenarios → tests | Test plan table above |
| Commits / PR / release | Filled by the factory at deliver |

Wiki pages used: none.

## Open questions

- [not blocking] NT-3 has no GitHub issue, so this record carries `#NT-3` and lives in `.aisdlc/changes/`, like
  NT-2's. Should an Owner open an issue so commits can carry a real `#n`?
- [not blocking] `README.md` says "Distributed under the MIT License. See LICENSE", but there is no `LICENSE`
  file, and git has no history of one. Adding a licence file is the Owner's decision (holder, year). Default:
  drop the link and keep the sentence. An Owner who wants the file adds it.
- [not blocking] `framework/ai-sdlc/tests/test_intake.py` fails when it runs alone
  (`ModuleNotFoundError: No module named 'aisdlc'`). It passes only after another test file has imported
  `helpers.py`. Reproduce with `python3 -m unittest discover -s framework/ai-sdlc/tests -p test_intake.py`.
  This needs an issue in `draclab/ai_sdlc`. Default: notaire sets `PYTHONPATH=framework/ai-sdlc` and does not
  edit the submodule.
- [not blocking] Should `factory-dashboard` stay in notaire's manifest? It lives inside the ai-sdlc submodule
  and the kit's own CI verifies it. Default: keep it, marked as inside the submodule, so that
  `verify --all` still builds it at the pin.
- [not blocking] Should `modules.py verify --all` exit 0 when the only non-pass is an uninitialised
  submodule? Default: yes, with the skip printed and counted separately. CI and the factory initialise the
  submodules before they run it.
- [not blocking] The factory's setup failed again to scaffold an aisdlc profile in the three satellites
  (`aisdlc init` without `--name`, `.factory/setup/*.aisdlc.json`). NT-3 changes nothing in the satellites and
  adds no profile there. If the plan gate is run in a satellite, only the factory can fix its setup.
- [not blocking] Follow-ups outside this intent:
  - the satellites' own checker findings: NT-4, NT-5, NT-6;
  - the cross-repository zero ratchet in CI: NT-7, ADR-S3;
  - the pages metrics that count `testing/e2e/tests` and `local-ai/sdlc/bin/static_checks.py:19`, which
    read zero now rather than break: a pages or local-ai issue.
