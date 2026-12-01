# Assess the four-repository split, add the broken-path checker, publish the report

Issue: #NT-2 (factory intent NT-2; no GitHub issue exists for it, see Open questions)

## Why

After #2512 (infrastructure) and #2514 (notaire-security, notaire-testing), the Notaire system lives in
four repositories: `notaire` (product and fleet), `infrastructure` (git submodule `infra/`),
`notaire-security` (git submodule `security/`) and `notaire-testing` (pinned through reusable workflows; the
`testing/` folder in notaire is a stub). Nobody has checked the split as a whole. Paths that moved still
appear in notaire, and the checks behave differently depending on whether the submodules are initialised.
Measured at the base commits:

- `.github/workflows/sdlc-process.yml:131` and `:197` set `working-directory: testing/e2e`, but notaire
  no longer has `testing/e2e` and no step checks out notaire-testing at that path.
- `.aisdlc/project.yml:34` still classifies `^testing/e2e/tests/` as test files.
- With the submodules uninitialised (`git submodule status` shows `-` for `infra`, `security`,
  `framework/ai-sdlc` and `framework/repolens`), `python3 workspace/modules.py verify infra` (and also
  `security`, `ai-sdlc-framework`, `repolens`) exits 1 with `bash: infra/verify.sh: No such file or
  directory`. `bash workspace/verify.sh` stops at its first guard: `test_modules_manifest.py` fails with
  `infra: MODULE.md missing`.
- Satellite `bash verify.sh` runs standalone all exit 0, but skip tests: infrastructure skipped=41 (2.74 s),
  notaire-security skipped=56 (0.64 s), notaire-testing skipped=4 (0.21 s).

No tool finds these references, so each one was found by hand. `docs/tests/test_docs_links.py` only
checks Markdown links under `docs/` and the root documents. It ignores workflows, manifests, compose files
and agent rules, and it cannot see into an uninitialised submodule.

## What changes

1. **Broken-path checker** (new): `notaire/workspace/sdlc/check-broken-paths.py`.
   - Invocation: `python3 workspace/sdlc/check-broken-paths.py [--repo NAME=PATH ...] [--json]`. Run it from
     notaire. By default it scans notaire. Each `--repo` adds a satellite worktree: it scans that worktree
     and uses it to resolve the submodule pin.
   - Extracts references from the files the acceptance names:
     - relative Markdown links;
     - `bash <path>` / `python3 <path>` / `sh <path>` calls in shell, Markdown, YAML and agent-rule files;
     - `working-directory:` and `uses: ./…` in `.github/` workflows and actions;
     - `path:`, `verify:` and `extra_paths:` in `workspace/modules.yaml`;
     - `path =` in `.gitmodules`;
     - path values in `repolens.toml`, `.aisdlc/project.yml` and `docs/openspec/config.yaml`;
     - `context:`, `dockerfile:`, `env_file:` and `./` volume sources in compose files;
     - path references in `AGENTS.md`, `.claude/`, `.codex/`, `.junie/` and `.cursor/`.
   - Resolution:
     - Paths are checked against the repository's tracked files: one `git ls-files` set and its
       directories, with no per-link `stat`.
     - A path under a submodule (`infra/`, `security/`, `framework/*`) resolves against the pinned tree.
       The tree is the working copy when the submodule is initialised. Otherwise it is
       `git ls-tree -r --name-only <pin>` in the satellite named by `--repo`, where `<pin>` comes from
       `git ls-tree HEAD <path>`.
     - When the checker has no way to read the pinned tree, the reference is reported as `unresolved`,
       never as valid.
   - Ignored: URLs, `#anchors`, `mailto:`, glob patterns (`*`, `{`), `${VAR}`/`{placeholder}` templates,
     `docs/000-archive/**` and `**/archive/**`. Fenced code blocks in Markdown are skipped, as in
     `test_docs_links.py`.
   - Output: one sorted line per finding, `<repo>/<file>:<line>: <kind> -> <target> (missing|unresolved)`,
     then a one-line summary. `--json` prints the same records. Exit 0 when there is nothing to report,
     exit 1 when there are findings, exit 2 on usage error.
   - It is **not** wired as a blocking gate in this change: the baseline has findings, and fixing them
     belongs to the child intents (see ADR-S3).
2. **Checker test** (new): `notaire/workspace/tests/test_check_broken_paths.py`. It builds a small fixture
   repository in a temp dir, holding one missing link and one valid link, plus the cases below. It is
   added to `notaire/workspace/verify.sh` as the **first** guard, so it runs even when the submodules are
   uninitialised and the manifest guard fails.
3. **Assessment report** (new): `notaire/docs/300-development/REPO-SPLIT-ASSESSMENT.md`. It is linked from
   `docs/300-development/README.md` and `docs/README.md`, and has these sections:
   - Scope and base commits: the four SHAs.
   - Boundaries.
   - Submodules and pins: `.gitmodules`, gitlink SHAs against the satellite `main`, notaire-testing's
     workflow pin.
   - Paths and references: every finding as `file:line` with its child intent.
   - Documentation.
   - Tests: the exact commands and their outputs. In notaire: `python3 workspace/modules.py verify --all`,
     `mvn -q test`, markdownlint, with uninitialised and initialised submodules where possible. In each
     satellite: `bash verify.sh`. Also the skip table, standalone against as-a-submodule.
   - Agent readiness.
   - ADRs.
   - Findings → child intent map.
   - Follow-ups.
   - The checker's path, invocation and baseline output.
4. **Report structure test** (new): `notaire/docs/tests/test_repo_split_assessment.py`, registered in
   `notaire/docs/verify.sh`. It guards the report's mechanical promises: sections, commands, finding
   mapping, ADR → child intent, and skip table.

No code is moved. Every boundary decision is an ADR inside the report, numbered `ADR-S1…`. These are
report-local numbers: they stay out of `docs/200-architecture/202-ADR/`, whose index test would require a
file per number. The candidates seen so far:

- **ADR-S1:** the `notaire/testing/` stub against `notaire-testing`. Should notaire-testing become a
  submodule at `testing/`, like infra and security, or stay pinned through workflows? That choice decides
  whether `testing/e2e` references are fixed or removed.
- **ADR-S2:** `notaire/deprecated/` (`frontend-swing`, `notaire-shared`, `scripts`, `src.old`): keep,
  archive or delete, and who owns it.
- **ADR-S3:** when the checker becomes a blocking gate (a zero-baseline ratchet in workspace verify and
  CI), and whether it then replaces `docs/tests/test_docs_links.py`.
- **ADR-S4:** the shared seams. One is the `NOTAIRE_APP_ROOT` / `NOTAIRE_TESTING_ROOT` adopter detection
  in notaire-testing. Another is `ops/system.yaml`, which infrastructure reads. The third is how
  satellites skip tests that need the parent product.

Each ADR names the child intent that carries it out (NT-3 to NT-7), or says why it is deferred.

## Acceptance scenarios

1. WHEN the checker scans a repository where a Markdown file links to a path that does not exist THEN it
   prints `<file>:<line>` with the missing target and exits 1.
2. WHEN the checker scans a repository where every link resolves THEN it prints no finding and exits 0.
3. WHEN a workflow `working-directory:`, a `bash <path>` call or a `modules.yaml` `verify:` names a missing
   path THEN the checker reports it with its kind (`workdir`, `call` or `manifest`) and `file:line`.
4. WHEN a reference points into an uninitialised submodule and `--repo` names the satellite holding the
   pinned commit THEN the checker resolves it against `git ls-tree` of that pin: a path present at the pin
   is accepted, and a path absent at the pin is reported `missing`.
5. WHEN a reference points into an uninitialised submodule and no pinned tree is readable THEN the
   checker reports it `unresolved`, and an `unresolved` reference is never counted as valid.
6. WHEN a reference is a URL, an anchor, a glob or a `${VAR}`/`{placeholder}` template, or sits inside a
   fenced code block or an archive folder THEN the checker ignores it.
7. WHEN the checker runs twice on the same tree THEN both outputs are byte-identical, sorted by repository,
   file and line.
8. WHEN `bash workspace/verify.sh` runs in notaire THEN it runs `test_check_broken_paths.py` before any guard
   that needs initialised submodules.
9. WHEN the report is read THEN it names the checker's exact path and invocation and includes its baseline
   output, it covers the six topics for all four repositories, and it records the six baseline commands with
   their exact output, the uninitialised-submodule run included.
10. WHEN a finding is listed in the report THEN it carries `file:line` and maps to exactly one of `notaire`,
    `infrastructure`, `notaire-security`, `notaire-testing` or `cross-repo-refs`, or it is a follow-up with a
    reason.
11. WHEN an ADR is listed in the report THEN it names a child intent `NT-3`…`NT-7` or says `Deferred:` with a
    reason, and no file is moved by this change.
12. WHEN the skip table is read THEN each satellite has a standalone count and an as-submodule count, and
    any test that can only run in one mode is named.
13. WHEN markdownlint (`.markdownlint-cli2.jsonc`) and `docs/tests/test_docs_links.py` run on the report THEN
    both pass.

## Test plan

Every test is written first and fails before the checker or report exists (Gate 2).

| Scenario | Test (level) | File |
|---|---|---|
| 1 | `test_reports_missing_markdown_link_with_file_and_line` (unit, temp-dir fixture) | `workspace/tests/test_check_broken_paths.py` |
| 2 | `test_accepts_valid_link` (unit, temp-dir fixture) | same |
| 3 | `test_reports_missing_workdir_call_and_manifest_path` | same |
| 4 | `test_resolves_path_against_pinned_submodule_tree` (temp git repos: parent with gitlink + satellite) | same |
| 5 | `test_unresolved_submodule_reference_is_never_valid` | same |
| 6 | `test_ignores_urls_anchors_globs_placeholders_fences_archives` | same |
| 7 | `test_output_is_sorted_and_deterministic` | same |
| 1–7 (invariant I1) | `test_every_reference_classified_exactly_once` (property: generated mixes of valid/missing/ignored links; found = valid + missing + unresolved + ignored) | same |
| 8 | `test_workspace_verify_runs_checker_test_first` | same |
| 9 | `test_report_names_checker_path_invocation_and_baseline` | `docs/tests/test_repo_split_assessment.py` |
| 9 | `test_report_covers_six_topics_for_four_repositories` | same |
| 9 | `test_report_records_the_six_baseline_commands` | same |
| 10 | `test_every_finding_has_file_line_and_one_child_intent` | same |
| 11 | `test_every_adr_names_a_child_intent_or_deferral` | same |
| 12 | `test_skip_table_has_both_modes_per_satellite` | same |
| 13 | `npx markdownlint-cli2 docs/300-development/REPO-SPLIT-ASSESSMENT.md` and `python3 docs/tests/test_docs_links.py` (command gates) | existing |

Gate commands the build must keep green:

- `python3 workspace/tests/test_check_broken_paths.py`
- `python3 docs/tests/test_repo_split_assessment.py`
- `bash docs/verify.sh`
- `aisdlc gate plan`
- `bash infrastructure/verify.sh`, `bash notaire-security/verify.sh` and `bash notaire-testing/verify.sh`,
  which this change leaves unchanged.

## Write set

- `notaire/workspace/sdlc/check-broken-paths.py` (new)
- `notaire/workspace/tests/test_check_broken_paths.py` (new)
- `notaire/workspace/verify.sh` (adds the checker test as the first guard)
- `notaire/docs/300-development/REPO-SPLIT-ASSESSMENT.md` (new)
- `notaire/docs/tests/test_repo_split_assessment.py` (new)
- `notaire/docs/verify.sh` (registers the report test)
- `notaire/docs/300-development/README.md` and `notaire/docs/README.md` (index rows)
- `notaire/workspace/MODULE.md` (names the checker in the workspace contract)
- `notaire/.aisdlc/changes/repo-split-assessment.md` (this record)
- In infrastructure, notaire-security and notaire-testing only `.aisdlc/aisdlc.toml` (a minimal profile
  with the plan gate) and `.aisdlc/changes/repo-split-assessment.md` (that repository's share of this
  plan). They were added at the plan stage because the factory runs `aisdlc gate plan` in each
  repository, and its setup could not scaffold a profile there (`aisdlc init` ran without `--name`).
  Nothing else in the satellites changes: they are read and measured only. Any fix there belongs to a
  child intent.

## Engineering rules at stake (for the build and the review)

- **Slow path (rule 1).** Today the only reference check is `docs/tests/test_docs_links.py`:
  `rglob("*.md")` plus one `resolve().exists()` per link, over `docs/` only. The checker indexes each
  repository once (`git ls-files` into a set, plus the directory set derived from it) and resolves each
  reference by set lookup. It reads each pinned submodule tree once (`git ls-tree -r`). Target: all four
  repositories in under 2 s. Before and after, measure with `time python3 docs/tests/test_docs_links.py`
  and `time python3 workspace/sdlc/check-broken-paths.py --repo …`, over the same `docs/` scope and then
  the full scope.
- **Code that can go (rule 2).** Nothing is deleted in this change. `test_docs_links.py` lives in the
  `docs` module, which may not import `workspace` (ADR-026), so its link resolver cannot be shared yet.
  ADR-S3 records retiring it once the checker is the zero-baseline gate. Report lines added and removed.
- **Bugs to pin (rule 3).** Each bug below is recorded in the report with the case that shows it and
  mapped to a child intent. None is fixed here, because the intent only assesses.
  - B1: `sdlc-process.yml:131,197` `working-directory: testing/e2e`, which does not exist in notaire.
  - B2: `.aisdlc/project.yml:34`, a stale `^testing/e2e/tests/` pattern.
  - B3: `workspace/verify.sh` and `modules.py verify` fail (exit 1, file not found) with uninitialised
    submodules.
  - Every further checker finding.
  The checker itself gets a test for each defect class it detects: scenarios 1, 3, 4 and 5.
- **Invariants (rule 4).**
  - I1: every extracted reference is classified exactly once, so found = valid + missing + unresolved +
    ignored. A property test over generated fixtures proves it.
  - I2: an `unresolved` reference is never `valid` (scenario 5).
  - I3: the output is deterministic and sorted (scenario 7).
  - I4: the checker never reports its own test fixture, because the fixture lives in a temp dir and is
    never committed.
  - I5: each finding row maps to exactly one child intent or a follow-up (scenario 10).
  - I6: for each satellite, the as-submodule skip count is no greater than the standalone count. A test
    skipped as a submodule and run standalone is a one-mode test and must be named (scenario 12).
    notaire-security's 2 as-submodule skips are the first cases to explain.

## Traceability

| Item | Reference |
|---|---|
| Intent | NT-2 (factory), vault key `4af95565-NT-2` |
| Prior work | #1197, ADR-024 (topology), ADR-026 (module manifest), #2512 (infra extract), #2514 (security/testing extract), #2516 (post-extract coherence), `docs/300-development/REPO-SPLIT-PLAN.md` |
| Scenarios → tests | Test plan table above |
| Base commits | notaire `f83f04b79dfe`, infrastructure `a00954720ef8`, notaire-security `654c7512cfb0`, notaire-testing `9ee236dbc851`. The notaire gitlinks `infra` → `a00954720ef8` and `security` → `654c7512cfb0` equal the satellite bases. |
| Commits / PR / release | Filled by the factory at deliver. |

## Open questions

- [not blocking] NT-2 has no GitHub issue. `aisdlc change check` requires `#(\d+)`, and notaire's
  `validate-sdlc-plan.sh` resolves OpenSpec issues live. This record therefore lives in
  `.aisdlc/changes/` (the factory's layout), not as an OpenSpec change under `docs/openspec/changes/`.
  Should an Owner open a GitHub issue so the change can carry a real `#n`?
- [not blocking] Which of NT-3…NT-7 carries which child intent? The intent lists five children: notaire,
  infrastructure, notaire-security, notaire-testing, cross-repo-refs. It also names NT-3 to NT-7 but does
  not say which is which. Default: the listed order (NT-3 notaire, NT-4 infrastructure, NT-5
  notaire-security, NT-6 notaire-testing, NT-7 cross-repo-refs). The report must mark this mapping as
  assumed until it is confirmed.
- [not blocking] How should the as-submodule skip counts (infrastructure 0, notaire-security 2,
  notaire-testing 0) be re-measured? Each satellite's `verify.sh` must run from inside an initialised
  notaire checkout, so the submodules have to be initialised, which needs network access to the four
  pinned repositories. notaire-testing is not a submodule today. If initialisation is not possible, the
  report records the intent's baseline numbers as "seen by the intent author, not re-measured" and gives
  the command to reproduce them.
- [not blocking] Should the satellite profiles grow into full profiles, with pre-push gates around
  `bash verify.sh`, or should the factory's setup scaffold them? Default: keep them minimal. The setup
  failure (`aisdlc init` without `--name`) belongs to the factory, not to this intent. If the plan gate
  is also run from the workspace root, which is not a repository and has no profile, it fails there too.
  Only the factory can fix that.
- [not blocking] `mvn -q test` in notaire may need Docker (Testcontainers) or network access. If it cannot
  run in the build's environment, the report records the exact command, exit code and error, and does
  not mark it as passed. Skipped is never passed.
