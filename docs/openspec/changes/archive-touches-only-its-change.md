# Archiving a finished change touches only that change and the specifications it updates

Issue: NOTA-21 (GitHub issue #2633). Use case: CU-76, Quality Assurance and Testing Infrastructure.
OpenSpec Gate 1 change: `docs/openspec/changes/fix-2633-archive-touches-only-its-change/`.

## Why

`workspace/sdlc/finish_openspec_change.py` (#2503, PR #2572) archives a finished change, corrects its
Markdown and commits. It calls `markdownlint-cli2 --fix` without `--no-globs`, so the linter adds the
`"globs": ["**/*.md"]` of `.markdownlint-cli2.jsonc` to the files it was given. On 2026-12-26 it modified
1,011 files and stopped with the archive half done.

Reproduced for this plan in a scratch repository with the real linter (0.25.0), the real OpenSpec CLI
(1.8.0) and the repository's own configuration. The command exits 0, but:

- it lints 18 files and leaves an unrelated document and an agent skill modified;
- its commit contains a document of another active change and another specification, because
  `git add` takes the whole `docs/openspec/changes` and `docs/openspec/specs` folders and `git commit`
  takes everything already staged.

Reading the script showed four more faults on the same path:

- `_changed_specs` reads `git diff HEAD`: it misses a specification the archive creates (untracked) and
  includes any specification that merely has pending edits.
- File names reach the linter as glob patterns: `x*.md` also corrects `xother.md`.
- The linter writes through a symbolic link: a link in the change corrected a file outside it.
- `_archives` matches a suffix, so the change `foo` finds the archive `2026-12-10-bar-foo`.

## What changes

One script changes, with its tests, one requirement, one line of the workflow rule and the changelog.

- **Checks before anything moves.** The linter exists; no symbolic link is in the change or on the path of a
  specification it updates; in an active change, those specifications have no pending edits of their own.
  Each failure names its cause and leaves the repository as it was.
- **Files.** The specifications come from the change's own deltas: `<change>/specs/<path>/spec.md` updates
  `docs/openspec/specs/<path>/spec.md`. This covers modified, created and nested specifications.
  A specification the archive deletes is committed and not linted.
- **Correction.** The linter runs as the pipeline's markdown-lint phase does
  (`framework/ai-sdlc/gates/pipeline_run.sh`): `--no-globs` and only the given files, each as a literal
  path (`:` prefix).
- **Commit.** Only the move to the archive and those specifications, by exact path. Other edits, staged or
  not, stay as they were.
- **Output.** The files corrected (compared by content before and after the linter) and the files committed
  (read back from the commit).
- **Rerun.** An archived change that is not committed is finished with one commit and is not archived
  again. An archived change with nothing pending says so and exits 0.

Unchanged: the command's name and options, validation before archiving, the commit text with the issue
number, and the stop on a link to the change's old place.

Out of scope: links broken by moving one folder deeper (NOTA-18), the Markdown rules and the linter
configuration, findings elsewhere or in submodules, the OpenSpec tool, the AI SDLC kit, and #1192.

### Build order

1. Seed the OpenSpec change with `bash workspace/sdlc/seed-openspec-change.sh` (issue 2633, CU-76, branch
   `factory/NOTA-21`), fill it from this record, and pass
   `bash workspace/sdlc/validate-sdlc-plan.sh fix-2633-archive-touches-only-its-change`. Its delta modifies
   the requirement "Archived main specs get a documented autofix" of `openspec-scaffold-markdownlint`.
2. Write the tests below and run the two test files against the current script. Keep the failing output:
   it is the first half of Scenario 11.
3. Change the script, then the rule line and the changelog (`### Fixed`, `Refs #2633`, never `Closes`).
4. Archive `fix-2633-archive-touches-only-its-change` last: on this work's pull request, once the review has
   passed and its tasks are ticked, and before the merge (CONSTITUTION, "Archive in the PR", #1623). The
   corrected command does it. It makes a commit, so whoever may commit on that branch runs it, not the
   build: until then the change stays active, and the merge gate "OpenSpec archived in the PR" checks it.

### How the script changes

- `locate` matches exactly `<YYYY-MM-DD>-<change>`.
- `finish` keeps its signature (`root, change, issue, test, run`), so tests can still replace the runner.
- New helpers, each small: the specifications of a change folder, the symbolic links found, the pending
  files under given literal paths, and the commit.
- Pending files come from `git status --porcelain -z --untracked-files=all --no-renames` limited to
  `:(top,literal)` paths: the old folder, the archive folder and the change's specifications. Asking git
  is required: a path git does not know makes `git add` and `git commit` fail, which would break a rerun.
- `git add -A -- <files>` gets only the pending paths it can match: on disk or in the index. A path gone
  from both (its removal is already staged: `D` in the index column, a space in the other) is left out,
  because one such path stops `git add` with exit 128; with no path left, `git add` is not called.
- The pending paths are then read again, and `git commit -m <message> --only -- <files>` receives every one
  of them, staged removals included. The second reading drops a path that was staged as new and then
  renamed by hand, which the commit would refuse.
- The committed list comes from `git diff-tree --no-commit-id --name-only --no-renames -r -z HEAD`.
- The missing-linter message names the path and `cd frontend && npm ci`. A missing `openspec` gives a
  message too, not a traceback; validation runs first, so nothing has moved.
- Goes away: `_changed_specs`, the two folder-wide `git add` paths and the `git diff --cached` step.
- The three existing tests get a real git repository as fixture and keep their assertions.

### Engineering rules

- **Hot path:** none. One run takes about 1 s, and it lints fewer files than before.
- **Less code:** `_changed_specs` and the folder-wide staging are deleted. The change still adds lines, because
  the checks and the lists do not exist today.
- **Bugs to pin, one test each:** the config globs, the unrelated files in the commit, the missed new
  specification, the pattern names, the symbolic link and the suffix match.
- **Invariants** (`docs/INVARIANTS.md` does not exist here, so none is reserved):
  1. Files changed by a run are a subset of the change and its specifications.
  2. The printed committed list equals the files of the commit.
  3. The index and the content of every other file are the same before and after.
  4. A run that fails leaves `HEAD` where it was.
  5. A skipped test is never reported as passed.

  Invariants 1, 3 and 4 are one shared assertion over a snapshot of the whole fixture (content hash, index
  entries, `HEAD`), used by every real-tool scenario, so each scenario proves them.

## Acceptance scenarios

1. WHEN a change is archived in a repository that has Markdown findings in unrelated documents, agent skills and submodules THEN every file outside the change and its specifications is identical to before.
2. WHEN a change that modifies one specification and creates another is archived THEN its documents and both specifications have no findings left.
3. WHEN a change that updates no specification is archived THEN only that change's documents are corrected and committed.
4. WHEN a document of the change has a name with characters the linter reads as a pattern THEN that document is corrected AND no other file changes.
5. WHEN there are pending edits, some staged, in another active change, another specification and a source file THEN they remain as they were AND the commit does not contain them.
6. WHEN an archive succeeds THEN the command lists the files corrected and the files committed AND the list matches the commit.
7. WHEN the change has a finding that cannot be corrected automatically THEN the command fails, names the file and the finding, commits nothing and changes no other file.
8. WHEN that finding is corrected by hand and the same command runs again THEN it finishes with one commit AND does not archive twice.
9. WHEN the linter is not installed THEN the command fails, says what is missing and commits nothing.
10. WHEN a document elsewhere links to the change's old place THEN the command stops, names the document, does not change it and commits nothing.
11. WHEN the new test runs with the real linter and the repository's configuration against the command as it is today THEN it fails, AND against the corrected command it passes.
12. WHEN the tests run on a machine without the linter THEN the tests that need it are reported as skipped with the reason, never as passed.
13. WHEN a sample finished change is archived in a full copy of Notaire's main THEN only the change and its specifications differ AND the commit is made.
14. WHEN the change contains a symbolic link that points outside it THEN the command stops, names the link AND the target file is unchanged.

## Test plan

Two files under `workspace/tests/`:

- **Real:** `test_finish_openspec_change_real_tools.py` (new). A temporary git repository with this
  repository's own `.markdownlint-cli2.jsonc` and OpenSpec schema, the real linter and the real `openspec`.
  `setUp` calls `skipTest` with the reason when either tool is missing. Fixtures set their own git identity
  and ignore the developer's git configuration.
- **Stand-in:** `test_finish_openspec_change.py` (exists). A real git repository; only `openspec` and the
  linter are replaced. It needs neither tool, so it also protects the change where they are absent.

Each test is written first and must fail on the current script, except those marked "pins", which hold
today and must keep holding.

| Scenario | Test that proves it |
|---|---|
| Scenario 1 | Real `test_2633_archive_does_not_rewrite_unrelated_markdown`: findings in `docs/`, `.claude/skills/` and a nested git repository at `framework/ai-sdlc` standing for a submodule; whole-tree snapshot compared |
| Scenario 2 | Real `test_modified_and_created_specs_have_no_findings_left`: linter without `--fix` on the archive and both specifications exits 0, both are in the commit; one specification is nested (`specs/<area>/<name>`) |
| Scenario 3 | Real `test_change_without_specs_commits_only_its_documents` |
| Scenario 4 | Real `test_pattern_characters_in_a_name_are_literal`: `x*.md` beside `xother.md`, `n[o]te (1) {a,b}.md` and `!neg.md`, with matching decoys outside the change |
| Scenario 5 | Real `test_pending_edits_stay_out_of_the_commit`: staged, unstaged and staged-then-edited files; index entries and content compared. Stand-in `test_commit_holds_only_the_change_and_its_specs` |
| Scenario 6 | Real `test_printed_lists_match_the_commit`: the printed committed list equals `git show --name-only --no-renames`; the corrected list equals the files whose content the linter changed |
| Scenario 7 | Real `test_uncorrectable_finding_fails_and_commits_nothing`: a code fence without a language (MD040); output has the file and the rule |
| Scenario 8 | Real `test_rerun_after_manual_correction_makes_one_commit`: continues from Scenario 7; `HEAD` moves by one, one archive folder. A third run commits nothing and exits 0 |
| Scenario 8 | Real `test_rerun_after_the_correction_was_staged_makes_one_commit`: after the failure, the finding is corrected, `git add -A` is run, then the command again. Exit 0, one new commit that holds the removal of the old folder and the archive, one archive folder |
| Scenario 8 | Real `test_rerun_after_a_refused_commit_makes_one_commit`: a failing `pre-commit` hook refuses the first commit after staging (exit not 0, `HEAD` unchanged); the hook is removed and the command run again. Exit 0, one new commit that holds the removal of the old folder and the archive, one archive folder |
| Scenario 9 | Stand-in `test_missing_linter_stops_before_the_archive`: no call made, message has the path and the install command, the change is still active |
| Scenario 10 | Real `test_link_to_the_old_place_stops_and_leaves_the_document`; pins: stand-in `test_a_link_to_the_active_folder_fails_after_archive_and_does_not_commit` (exists) |
| Scenario 11 | The failing run of the real file against the current script, kept in the build's report, and the passing run after. Stand-in `test_linter_gets_no_globs_and_literal_paths_only` checks the arguments without the linter |
| Scenario 12 | Stand-in `test_real_tool_tests_are_skipped_with_a_reason_without_the_linter`: loads the real file's suite with the linter path pointing nowhere and checks that every test is skipped, each with a reason, and none passes |
| Scenario 13 | Real `test_full_copy_of_the_repository`: `git clone --shared` of this repository (3.7 s measured), a sample change that modifies one specification and creates another; `git status` clean apart from the linter's folder, commit limited to the change and its specifications |
| Scenario 14 | Real `test_symbolic_link_in_the_change_stops_and_is_named`: target bytes unchanged, change still active, no commit |

Not tied to one scenario, all stand-in: `test_change_name_does_not_match_a_longer_archive_name` (suffix bug)
and `test_pending_edits_in_a_spec_the_change_updates_stop_before_the_archive`.

The real file takes about 1 to 2 s per test, about 20 s in all, so it runs with the other tooling tests.

## Traceability

Issue #2633 → CU-76 → the 14 scenarios above → the tests of the same row → the commit and pull request the
factory makes → its end-to-end check. Threats T1 to T4 below map to scenarios 14, 4, 5 and 9.
Specification: `docs/openspec/specs/openspec-scaffold-markdownlint/spec.md`. Origin: #2503, PR #2572.
Rollback: revert the pull request. There is no data to migrate.

## Decision

No ADR: the change corrects one tool within its existing design. Choices the build should not reopen:

| Choice | Alternative | Reason |
|---|---|---|
| Specifications from the change's deltas | Compare git before and after the archive | The deltas give the same answer on a rerun, when the archive has already happened |
| `git commit --only` with exact paths | A temporary index, or refusing when something is staged | One git option does it, and it was tested with staged and staged-then-edited files |
| Refuse every symbolic link in the change | Refuse only those that point outside | Simpler, no path resolution to get wrong; no link exists under `docs/openspec` today |
| Refuse pending edits in a specification the change updates | Commit them with the archive | After the merge they cannot be told apart from the archive's own edits |
| Stop with the archive in place when linting or a link fails | Undo the archive | It is today's behaviour, and the rerun finishes it |

## Threats

| Id | Threat | Control | Proof |
|---|---|---|---|
| T1 | A symbolic link in a change makes the linter write outside the repository | Refused by name before anything moves | Scenario 14 |
| T2 | A crafted file name widens what is corrected or committed | Literal paths for the linter (`:`) and git (`:(top,literal)`), no shell | Scenario 4 |
| T3 | Another person's pending work is published in the archive commit | Commit limited to exact paths; list printed | Scenarios 5 and 6 |
| T4 | A check that did not run looks like one that passed | The command fails without the linter; tests report a skip with its reason | Scenarios 9 and 12 |

Remaining risks:

- If `openspec archive` itself fails after writing a specification, the rerun stops and names that
  specification; a person restores it first.
- A rerun lists only what it corrected itself, not what the failed run had already corrected.

## Write set

- `workspace/sdlc/finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change_real_tools.py`
- `docs/openspec/specs/openspec-scaffold-markdownlint/spec.md`
- `docs/openspec/changes/archive-touches-only-its-change.md`
- `docs/openspec/changes/fix-2633-archive-touches-only-its-change/**`
- `docs/openspec/changes/archive/*-fix-2633-archive-touches-only-its-change/**`
- `.claude/rules/ai-agent-workflow.md`
- `CHANGELOG.md`

## Open questions

- [not blocking] May the build edit `.claude/rules/ai-agent-workflow.md`? The intent asks for it, but the
  factory reserves `.claude/` (hooks and settings) to a person. If the edit is refused, the build reports it
  and a person applies it in the row "18 Archive in the PR": replace "runs `markdownlint-cli2 --fix` on the
  archived notes and synced specs, commits with `Closes #<n>`" with "corrects and commits only the archived
  change and the specs it updates (`markdownlint-cli2 --fix --no-globs`, `Closes #<n>`; #2633)".
- [not blocking] `.github/workflows/sdlc-process.yml` installs neither the linter nor `openspec`, so the real
  tests are skipped there and run in the local preflight and the factory's gates. Should the workflow install
  them? The file is owner-protected and outside this intent.
- [not blocking] The stop on old links looks for the change's name anywhere in a link, so a short name can
  match another change's link. This is today's behaviour and is kept. Should it get its own issue?
