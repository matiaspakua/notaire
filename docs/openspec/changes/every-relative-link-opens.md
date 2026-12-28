# Every relative link in Notaire's documentation opens a file that exists, and every pull request keeps it so

Issue: NOTA-18 (GitHub issue #2628). Use case: CU-76, Quality Assurance and Testing Infrastructure.
OpenSpec Gate 1 change: `docs/openspec/changes/fix-2628-every-relative-link-opens/`.

## Why

The link check (`docs/tests/test_docs_links.py`, #921, PR #1227) skips the archives and the templates
(PR #1300), and reads nothing under `.claude`. Links there broke without anyone noticing.

Measured for this plan at `e8ba95c86`, against the paths git tracks:

| Measure | Count |
|---|---|
| Tracked Markdown documents, without 29 symbolic links | 4,995 |
| Relative links in them | 4,261 |
| Broken links | 2,757 in 2,718 documents |
| … in `docs/openspec/changes/archive` | 2,711 |
| … in `docs/000-archive` | 23 |
| … in `.claude/skills` | 23 |
| Links to `CONSTITUTION.md` among them | 2,708: 2,166 one folder short, 540 two short, 2 without any folder |
| Links into submodules, counted apart | 35, all correct when the submodules are checked out |

Two causes keep producing them:

- `openspec archive` moves a change one folder deeper and corrects no link. It still happens: the two newest
  archives (#2632, #2616) each have a broken link to their own record.
- `seed-openspec-change.sh` copies templates whose Constitution link is right for the template's folder and one
  folder too long for an active change. A new change starts with four broken links.

The check has gaps too: it accepts a target that differs only in case (on macOS), is untracked or lies outside
the repository; it ignores undecodable bytes; and it gives no line number.

## What changes

- **One link module**, `workspace/sdlc/markdown_links.py` (standard library only). It finds the links of a
  document, resolves them against git's list of tracked paths, and repairs them. The check, the finishing
  command and the seeding command all use it.
- **The check** reads every tracked Markdown document, with no folder left out. It prints the documents and links
  read, the broken ones, the exempt ones and those not verified. A failure names document, line, target and
  repair command.
- **The repair** changes link targets only, can show its changes first, and changes nothing on a second run.
- **The finishing command** corrects the links that leave the folder when it archives a change.
- **The seeding command** corrects the links of the files it copies from the templates.
- **The documents**: 2,729 links are repaired by the build, four become plain text and one gets an exemption.
  A person repairs the 23 in `.claude/skills` first (see "For a person before the build").
- **Documentation**: the docs-quality specification, `NOTAIRE-ADAPTATIONS.md`, the 2026-11 audit page and
  `workspace/MODULE.md`.

Unchanged: the gate files. `preflight.sh` already runs every `docs/tests/test_*.py` in every mode, whatever the
pull request changes (`framework/ai-sdlc/gates/preflight_run.sh:347`), so the check stays where it is.

Out of scope: external addresses, section anchors, the text of archived changes, `CONSTITUTION.md`, the templates
(owner-protected, and right for their own folder), and the documents of other repositories.

### How links are read

- Inline links and images (with a title, `<…>`, spaces, balanced parentheses), reference definitions, and HTML
  `href` and `src`. Percent-encoding is decoded. The query and the anchor are ignored when resolving and kept
  when repairing.
- Skipped: any address with a scheme or starting with `//`, same-page links, fenced blocks, inline code and HTML
  comments. An indented block is read as text, because list items are indented too; examples belong in a fence.
- A target resolves when it is a tracked file, or a folder that holds one, with exactly the same letters. The
  file system is not asked, so macOS and Linux agree. Names are compared in one Unicode form.
- A target in a submodule is checked against that submodule's own tracked files when it is checked out, and is
  otherwise listed as not verified. The 29 symbolic links are counted and not read twice.
- A tracked document that is missing on disk or is not UTF-8 fails the check, and so does an empty list.

### How a target is chosen

Only a broken link is considered. The first rule that finds something decides. With exactly one candidate the
link is rewritten; with several, or none, it is left and listed with document, line and candidates.

1. **Origin.** For a document in `docs/openspec/changes/archive/<date>-<change>/`, resolve the target from the
   folder where it was written, `docs/openspec/changes/<change>/`.
2. **Ancestors.** Drop the leading `../` and try the rest from the document's folder and from each folder above
   it, up to the root.
3. **Ending.** Tracked paths that end with the rest of the target.
4. **Same name.** Tracked paths with the same file name, also when only the case differs. Never applied, only
   listed as candidates.

A prototype of these rules ran over all 2,757 links: 2,168 by origin, 579 by ancestors, 6 by ending, 4 with no
match, none with several. All 2,708 Constitution links reach the root `CONSTITUTION.md`.

The tool never decides that a target is gone. A person or the build says so for one link:

```text
python3 workspace/sdlc/markdown_links.py repair [--dry-run] [PATH ...]
python3 workspace/sdlc/markdown_links.py plain-text DOCUMENT:LINE TARGET
```

`repair` covers tracked and new, not ignored, documents, so it also works on a change that was just archived and
is not committed. Before it writes, it compares the old and new text with the targets removed, and stops if
anything else differs.

### Links that become plain text

All four are in `docs/000-archive/300-development/303-testing/INDEX.md`. The pull request repeats this list.

| Line | Old target | Why it is gone |
|---|---|---|
| 12 | `../../../300-development/303-testing/TEST_STRATEGY.md` | The text promises the "current version", which no longer exists. The rules would find the archived copy, which the same sentence calls superseded |
| 13 | `../../../300-development/303-testing/api-test/API_TESTING_GUIDE.md` | Deleted in #812 |
| 16 | `../../../../testing/run-all-tests.sh` | Deleted in #1196 |
| 17 | `../../../../testing/generate-coverage-report.sh` | Deleted in #1196 |

One exemption: `docs/openspec/changes/archive/2026-11-06-docs-2033-multipr-changelog-no-auto-close/design.md`,
line 18, target `url`. The sentence explains how such a link is written, and archived text is not rewritten.
Issue #2628.

### Build order

1. Seed the OpenSpec change with `bash workspace/sdlc/seed-openspec-change.sh` (issue 2628, CU-76, branch
   `factory/NOTA-18`), fill it from this record, and pass
   `bash workspace/sdlc/validate-sdlc-plan.sh fix-2628-every-relative-link-opens`. Correct by hand the four links
   it seeds: the fix does not exist yet. Its delta adds the links requirement to `docs-quality`.
2. Write the failing tests and keep their output. The first is the check over the whole repository: it must fail
   and list the broken links, which confirms the audit's finding.
3. Write the module, then the check, then the two commands.
4. Repair the documents. First `plain-text` for the four links above, then `repair --dry-run`, then `repair`,
   then `repair` again, which must change nothing. Keep the summary of each run in the change's `tasks.md`.
   This step touches only `docs/000-archive/**` and `docs/openspec/changes/archive/**`; steps 1 to 3 touch
   neither. So the repair can be its own commit, separated by path.
5. Update the documents and the changelog (`### Fixed`, `Refs #2628`, never `Closes`).
6. Run `python3 workspace/sdlc/generate-repo-facts.py`, then `python3 -m unittest docs.tests.test_repo_facts`.
   Every stage that adds or removes a test file does this before it ends.
7. Archive last. Inside the factory this is `openspec archive <change> --yes` in `docs/`, which corrects no link,
   so then run `repair` on the new archive folder.

### How the commands change

`finish_openspec_change.py`:

- Before anything moves, a broken link in the active change stops the command and is named.
- While the change is still active, it works out where each link that leaves the folder leads. After the move it
  rewrites those links from the new folder. Links between the change's own files stay as they are.
- On a rerun, when the change is already archived, it applies the repair rules to that folder instead.
- This happens before the linter and after the snapshot of the files, so the files appear under "Corrected".
- Its own `LINK` pattern and `_markdown` walk go; `dangling_links` uses the module. New files of the archive
  count as existing paths, because they are untracked until the command adds them.

`seed-openspec-change.sh` calls the kit script instead of `exec`, returns its exit code when it fails, and then
rewrites the links that resolve from the templates' folder and not from the change's folder. A file that already
had right links is not changed. If the module is missing the shim fails; it does not skip the step.

### Exemptions

An exemption is one entry in `docs/tests/test_docs_links.py`: document, target, reason and issue number. The check
fails and names the entry when the document is a folder, a pattern or untracked; when reason or issue is missing;
when it matches more than one link; or when the link now opens or is gone.

### Engineering rules

- **Hot path.** None named. The check runs in every pre-push gate, so it must stay cheap: today it takes about
  0.5 s, and the prototype read all 4,995 documents in 0.6 s. It needs one list from git and one pass over the
  documents, with no file-system call per link. Report the time before and after; above 2 s is a finding.
- **Less code.** Remove `SKIPPED_DIRS`, `ROOT_DOCS`, `LINK`, `FENCE`, `EXEMPT_REASONS`, `active_documents` and
  `broken_links` from the check, and `LINK` and `_markdown` from the finishing command.
- **Bugs to pin**, each with a test that fails first: archives skipped; a template's link one folder too long
  after seeding; archiving breaks links that leave the folder; a target accepted by case, untracked or outside
  the repository; undecodable bytes ignored; a file name with a space cut short; inline code read as a link.
- **Invariants**, each with a test (`docs/INVARIANTS.md` does not exist here, so none is reserved):
  I1. Documents read plus symbolic links equal the Markdown paths git lists.
  I2. Links read equal those that open plus broken plus exempt plus not verified.
  I3. A repair changes no byte outside a link target.
  I4. A repair run twice equals a repair run once.
  I5. A link that opens is never changed.
  I3 to I5 are checked over generated documents and folder depths.

## Acceptance scenarios

1. WHEN the check runs on the repository after this change THEN it reads every tracked Markdown document,
   archives included, and reports 0 broken relative links.
2. WHEN archived documents whose Constitution link is one or two folders short are repaired THEN each link opens
   the root `CONSTITUTION.md`, and links that were already right are unchanged.
3. WHEN a link's target no longer exists anywhere and the link is turned into plain text THEN its words remain,
   and the pull request lists the document and the old target.
4. WHEN the repair is compared with the version before THEN only link targets differ, apart from the listed links
   turned into plain text.
5. WHEN the repair runs again THEN it changes no file.
6. WHEN a missing target has no match or several possible matches THEN the repair leaves the link and lists the
   document, the line and the candidates.
7. WHEN a pull request adds a broken link, in an archived change too, THEN the gate fails and names the document,
   the line, the target and the repair command.
8. WHEN a pull request only moves or deletes a file that a document links to THEN the gate fails and names that
   document.
9. WHEN a link differs from the file only in case, leaves the repository or points to an untracked file THEN the
   check fails, on macOS and Linux alike.
10. WHEN a document has web addresses, same-page links and link examples inside code THEN none is reported, and
    file names with spaces and accents are resolved.
11. WHEN the check finds no document or cannot read one THEN it fails and says so.
12. WHEN an exemption covers a folder, has no reason or issue, or is no longer needed THEN the check fails and
    names it.
13. WHEN a change has just been created from the templates THEN all its links open.
14. WHEN the finishing command archives an active change with links to the Constitution, to permanent documents
    and between its own files THEN every one opens from the archive.
15. WHEN a change was archived without the finishing command THEN the gate fails on its broken links, and the
    repair command it names corrects them.
16. WHEN there is no network and the submodules are not checked out THEN the verdict on the repository's own files
    is the same, and links into a missing submodule are listed as not verified.
17. WHEN the branch carries the repair of about 2,700 documents THEN the pull-request gate passes without an
    exception label, and no archived change is treated as reopened.

## Test plan

Unless a row says otherwise, tests are in `workspace/tests/test_markdown_links.py` and use a small git repository
in a temporary folder. "Real" means the repository itself.

| Scenario | Proof |
|---|---|
| Scenario 1 | Real, `docs/tests/test_docs_links.py`: `test_every_tracked_document_is_read_and_no_link_is_broken`; also I1 and I2 |
| Scenario 2 | `test_constitution_links_one_or_two_folders_short_open_the_root_file`; `test_a_link_that_opens_is_never_changed` (I5) |
| Scenario 3 | `test_plain_text_keeps_the_words_and_prints_document_and_old_target`; `test_plain_text_refuses_a_link_that_opens`. The list above goes into the pull request; review checks it |
| Scenario 4 | `test_repair_changes_only_link_targets`, generated documents (I3); `test_dry_run_shows_the_changes_and_writes_nothing`. The build also compares the repaired documents with `HEAD`, targets removed, and records the result |
| Scenario 5 | `test_a_second_repair_changes_no_file`, generated documents (I4) |
| Scenario 6 | `test_no_match_is_left_and_listed`; `test_several_matches_are_left_and_listed_with_candidates`; `test_a_same_name_match_is_only_a_candidate` |
| Scenario 7 | `docs/tests/test_docs_links.py`: `test_a_failure_names_document_line_target_and_repair_command`, for an active and an archived document; `test_the_gate_runs_this_check_in_every_mode` reads the unconditional line of the kit's runner |
| Scenario 8 | `test_moving_or_deleting_a_linked_file_breaks_the_link`, both cases committed without touching the document |
| Scenario 9 | `test_case_difference_outside_and_untracked_targets_are_broken`, one subtest each |
| Scenario 10 | `test_addresses_anchors_and_code_are_not_links`; `test_spaces_accents_titles_and_parentheses_resolve`; `test_html_and_reference_links_are_read` |
| Scenario 11 | `test_no_document_fails`; `test_an_unreadable_document_fails_by_name`, for bytes that are not UTF-8 and for a file missing on disk |
| Scenario 12 | `docs/tests/test_docs_links.py`: `test_an_exemption_covers_one_needed_link_with_reason_and_issue`, one subtest per fault |
| Scenario 13 | `workspace/tests/test_validate_sdlc_plan.py`: `test_a_seeded_change_has_no_broken_link`; `test_seeding_again_changes_no_link`; `test_a_failed_seed_keeps_its_exit_code` |
| Scenario 14 | `workspace/tests/test_finish_openspec_change.py`: `test_archived_links_open_from_the_archive`; `test_a_rerun_corrects_an_archived_change`; `test_a_broken_link_stops_before_archiving`. The first also runs with the real tools in `test_finish_openspec_change_real_tools.py` |
| Scenario 15 | `test_the_named_repair_command_corrects_a_change_archived_by_hand`: runs the command printed by the failure, on an uncommitted and a committed archive |
| Scenario 16 | `test_links_into_a_missing_submodule_are_not_verified`; `test_the_verdict_is_the_same_with_and_without_submodules` |
| Scenario 17 | `workspace/tests/test_openspec_archive_hygiene.py`: `test_a_repair_of_many_archived_changes_reopens_none`, 2,700 paths, runs the hygiene check and `check-sdlc-exception.sh` without a label. The factory's own gate on the branch is the final proof |

Behaviour that must hold: the existing tests of the finishing command (only the change and its specifications
change), of the seeding shim and of the hygiene check stay green. `test_validate_sdlc_plan.py` copies the shim
into a throwaway tree; that fixture becomes a git repository that also holds the module.

## Traceability

Issue #2628 → CU-76 → the 17 scenarios above → the tests of the same row → the commits and pull request the
factory makes → its end-to-end check. Threats T1 to T4 map to the proofs in their table.
Specification: `docs/openspec/specs/docs-quality/spec.md`. Origin: #921 (PR #1227), PR #1300, #2503.
Rollback: revert the repair or the tools. If only the repair is reverted, the check fails until it is run again.
There is no data to migrate.

## Decision

No ADR: this extends an existing check and two existing commands. Choices the build should not reopen:

| Choice | Alternative | Reason |
|---|---|---|
| Resolve against git's tracked paths | Ask the file system | Same answer on macOS and Linux; untracked files and wrong case do not pass |
| Work out each target by rule, and require one candidate | Add a fixed `../` | The archives are zero, one or two folders short; a fixed number breaks good links |
| One module for check, repair, finishing and seeding | A pattern in each script | There are already three copies of the link pattern, and they disagree |
| Correct the seeded copy | Change the templates or the kit | The templates are owner-protected and are checked documents themselves; their link is right where they are |
| Turning a link into plain text is a separate, named step | The repair does it when nothing matches | Scenario 6 asks the repair to leave such a link; a person must see that a target is gone |
| Keep the check in `docs/tests` | A new gate line | The gate already runs it on every pull request, and the gate files are owner-protected |

## Threats

| Id | Threat | Control | Proof |
|---|---|---|---|
| T1 | A document or folder that is a symbolic link makes the repair write outside the repository | Symbolic links are never written through; each path must stay inside the repository | `test_repair_never_writes_through_a_symbolic_link` |
| T2 | A wrong guess points a reader to another document | One candidate or no change; a name alone is never enough; `--dry-run` shows each change | Scenario 6 |
| T3 | The check passes without having checked | No document, an unreadable one and a git error fail; what is not verified is listed | Scenarios 11 and 16 |
| T4 | A file name is taken as an option or a command | Lists from git are NUL-separated, no shell, `--` before paths | `test_unusual_file_names_are_literal` |

Remaining risks:

- About 2,700 files change, so a branch that edits an archived document may conflict. Running `repair` after the
  merge settles it.
- `run_pipeline.sh` (release and high-risk only) lints every changed Markdown file, so if it runs on this branch
  it reports old faults in archived documents. The pull-request gate does not run it.
- A document that links to an active change breaks when that change is archived. The finishing command already
  stops on it, and the gate now fails on it.

## For a person before the build

File: `.claude/skills/**`, three files. No agent may write them, and scenario 1 cannot hold without these edits.
All new targets are tracked files. Only the target in parentheses changes.

`.claude/skills/design-doc-mermaid/examples/java-webapp/README.md`:

- line 1211: `../../guides/diagrams/activity-diagrams.md` → `../../references/guides/diagrams/activity-diagrams.md`
- line 1212: `../../guides/diagrams/deployment-diagrams.md` →
  `../../references/guides/diagrams/deployment-diagrams.md`
- line 1213: `../../guides/unicode-symbols/guide.md` → `../../references/guides/unicode-symbols/guide.md`

`.claude/skills/design-doc-mermaid/references/guides/code-to-diagram/README.md`, lines 39 to 44, 220, 287, 356,
415, 472, 543, 673 and 860 to 865 (19 links): `../../examples/` → `../../../examples/`. From `notaire/`, on macOS:

```bash
sed -i '' 's#](\.\./\.\./examples/#](../../../examples/#g' \
  .claude/skills/design-doc-mermaid/references/guides/code-to-diagram/README.md
```

`.claude/skills/frontend-design/references/ui-ux-reference.md`:

- line 615: `../../docs/200-architecture/203-design/FRONTEND-DESIGN-SYSTEM.md` →
  `../../../../docs/200-architecture/203-design/FRONTEND-DESIGN-SYSTEM.md`

## Write set

- `workspace/sdlc/markdown_links.py`
- `workspace/sdlc/finish_openspec_change.py`
- `workspace/sdlc/seed-openspec-change.sh`
- `workspace/tests/test_markdown_links.py`
- `workspace/tests/test_finish_openspec_change.py`
- `workspace/tests/test_finish_openspec_change_real_tools.py`
- `workspace/tests/test_validate_sdlc_plan.py`
- `workspace/tests/test_openspec_archive_hygiene.py`
- `workspace/MODULE.md`
- `docs/tests/test_docs_links.py`
- `docs/openspec/specs/docs-quality/spec.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/300-development/DOCUMENTATION-AUDIT-2026-11.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/every-relative-link-opens.md`
- `docs/openspec/changes/fix-2628-every-relative-link-opens/**`
- `docs/openspec/changes/archive/**`
- `docs/000-archive/**`
- `CHANGELOG.md`

## Open questions

- [not blocking] The intent asks for the repair in its own commit, but the factory commits each stage and the
  build is one stage. Can the factory split that commit by path? The repair touches only the two archive trees.
  If it cannot, the pull request says so and gives the command that lists the repair apart.
- [not blocking] `skills-lock.json` records a hash for vendored skills. Does an update of `design-doc-mermaid`
  bring the broken links back? If so the check fails and names them; the lasting fix belongs to its authors.
- [not blocking] Should row 18 of `.claude/rules/ai-agent-workflow.md` tell the build to run the repair after
  `openspec archive`? Only a person can edit it, and only after the command exists. Until then the check's failure
  message says what to run.
- [not blocking] `workspace/sdlc/check-broken-paths.py` has its own link pattern. It reports more than links, so
  this change leaves it alone. Should it use the module later?
