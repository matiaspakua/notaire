# The backup check leaves no copy of the office's data behind, however it ends

Issue: #2632 (factory intent NOTA-20). Use case: CU75 – Database Management and Migrations.
OpenSpec Gate 1 change, to be seeded by the build: `fix-2632-backup-check-leaves-no-copy`.
The full plan is the infrastructure record, `.aisdlc/changes/backup-check-leaves-no-copy.md` in
`matiaspakua/infrastructure`. This record holds only what changes in Notaire.

## Why

`infra/scripts/resilience-check.sh` can leave a full copy of the office's database behind when it fails or is
interrupted. The script belongs to the infrastructure repository. Notaire gets the correction only when its `infra`
pointer and the documents that name the version move together.

Today six places in four files name `infra-v1.1.1`: `AGENTS.md:92` (with the SHA), `README.md:208` and `:210`,
`docs/300-development/MULTI-TEAM-CONTRACT.md:8`, and `github-page/lib/docs-content.ts:11` and `:97`.
`test_fleet_pins_match_submodules.py` checks the first and the contract. Nobody checks `README.md` or the public page.

## What changes

- The `infra` pointer moves to the merged infrastructure commit, tag `infra-v1.1.2`.
- The six places above name that version.
- A check fails when one of those documents names another infrastructure version than `AGENTS.md`.
- The permanent specification `system-infrastructure-contract` gains one requirement: the backup check leaves no copy
  of the office's data, however it ends.
- `CHANGELOG.md` gets an entry under Security, `Refs #2632`.

Unchanged: the application, its screens, API, database schema, Flyway migrations, architecture model and e2e suite.
`CHANGELOG.md` entries, plan fragments and archived changes that name older versions are history and stay.

### Build order

1. **Gate 1.** Seed `fix-2632-backup-check-leaves-no-copy` with `workspace/sdlc/seed-openspec-change.sh` (issue 2632,
   CU75, branch `factory/NOTA-20`) and fill it from the two records. Its delta adds the requirement to
   `system-infrastructure-contract`. Validate it with `openspec validate … --strict` (in `docs/`) and
   `workspace/sdlc/validate-sdlc-plan.sh`. No other change before this passes.
2. **Red.** The version check, as new methods in the existing `docs/tests/test_fleet_pins_match_submodules.py`.
3. **Infrastructure.** The whole build of the other record. Then copy its changed files into `notaire/infra/`, so
   that the full system runs the new script. Git does not record them there.
4. **Green.** The check, and the changelog entry. **Leave the pointer and the six places alone:** the final SHA does
   not exist yet, and a document that names a version not in use would be false.
5. **Counts.** Before each stage that changes files ends, run `python3 workspace/sdlc/generate-repo-facts.py` and
   `python3 -m unittest docs.tests.test_repo_facts`. No test file is added here, so no count should move.
6. **Last step of Green: archive without a commit.** In `docs/`, run
   `openspec archive fix-2632-backup-check-leaves-no-copy --yes`. The pre-push gate fails while the change is active;
   the factory commits.

### Delivery, by a person

1. Merge the infrastructure pull request first, with a **merge commit**. Squash or rebase would lose the SHA.
2. The Owner creates the tag `infra-v1.1.2`.
3. On Notaire's branch, one commit moves everything together: the pointer
   (`git update-index --cacheinfo "160000,<sha>,infra"`), the SHA and tag in `AGENTS.md`, and the tag in the other
   five places. The version check says if one was forgotten.
4. Merge Notaire's pull request only after that commit.

### Engineering rules

- **Hot path (rule 1):** none.
- **Less code (rule 2):** nothing can go. The check extends an existing test file instead of adding one.
- **Bugs to pin (rule 3):** a document that names an old infrastructure version without anyone noticing (scenario 15).
  The bugs of the script are pinned in the infrastructure record.
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so none is reserved. The version that `AGENTS.md`
  names is the one every current document names; the test checks each place in the list.

## Acceptance scenarios

The numbers are those of the intent. Scenarios 1 to 14 are about the script and are proved in the infrastructure
repository; the full text is in its record.

1. WHEN the check succeeds THEN no dump file and no test database remains.
2. WHEN the restore fails THEN the result is FAIL AND neither copy remains.
3. WHEN the disk is full, the test database cannot be created or a query fails THEN the result is FAIL AND neither copy remains.
4. WHEN the check is interrupted at any step THEN it never says PASS, its work stops AND no copy remains or appears later.
5. WHEN the lasting storage is inspected during a check THEN it holds no dump file.
6. WHEN a check was killed by force and the next one starts THEN it removes what remained AND runs normally.
7. WHEN `infra-v1.1.1` left a dump file and the new check runs THEN that file is gone.
8. WHEN a second check starts during a check THEN the second stops with a clear message AND the first finishes.
9. WHEN the check ends in any way THEN the application's database holds the same records as before.
10. WHEN the test database's name is the application's database THEN the check refuses before it changes anything.
11. WHEN a copy cannot be removed THEN the result is FAIL AND the message names what remains and how to remove it.
12. WHEN the check succeeds THEN its result lines and exit code are the same as today's.
13. WHEN an operator reads the operation guide THEN it covers what is copied and how to find and remove a leftover.
14. WHEN the verification runs without Docker THEN the tests that need it are reported as not run, never as passed.
15. WHEN the check runs from Notaire's checkout on the full system after delivery THEN it says PASS, leaves no copy AND the documents name the version in use.

## Test plan

| Scenario | Test that proves it |
|---|---|
| Scenarios 1 to 14 | In the infrastructure repository: `tests/test_resilience_copies.py` without Docker, `tests/resilience_docker.py` with Docker. Scenario by scenario below |
| Scenario 1 | `test_success_leaves_no_copy` |
| Scenario 2 | `test_failed_restore_leaves_the_dump` |
| Scenario 3 | `test_failed_step_leaves_no_copy_and_says_fail` |
| Scenario 4 | `test_interrupted_at_any_step_leaves_no_copy` |
| Scenario 5 | `test_no_dump_file_in_lasting_storage` |
| Scenario 6 | `test_check_after_a_forced_kill` |
| Scenario 7 | `test_dump_left_by_infra_v1_1_1_is_removed` |
| Scenario 8 | `test_second_check_stops_and_first_finishes` |
| Scenario 9 | `test_application_database_is_never_touched` |
| Scenario 10 | `test_refuses_the_application_database_as_test_database` |
| Scenario 11 | `test_copy_that_cannot_be_removed_is_a_fail` |
| Scenario 12 | `test_result_lines_are_the_same` |
| Scenario 13 | `test_operation_guide_covers_leftovers` |
| Scenario 14 | `test_docker_tests_report_not_run` |
| Scenario 15, documents | `docs/tests/test_fleet_pins_match_submodules.py`: `test_every_document_names_the_infra_version_of_agents` over `README.md`, `MULTI-TEAM-CONTRACT.md` and `docs-content.ts`; `test_a_forgotten_document_is_named` gives the same function one wrong text per document. Red first: the function does not exist. The existing test compares the SHA in `AGENTS.md` with the pointer |
| Scenario 15, full system | The owner, with Notaire's stack up: `bash infra/scripts/resilience-check.sh` says PASS; the guide's command to find a leftover finds nothing. The factory's e2e check proves that the application still works |

**The command with all Docker tests**, run by the owner on the commit of Green, in the infrastructure checkout:

```bash
REQUIRE_DOCKER=1 python3 tests/resilience_docker.py
```

It says how many ran, passed, were skipped and failed. A skip is never a pass. The factory's gates run the suites.

## Traceability

- Issue #2632 → CU75 → scenarios 1 to 15 → the tests above → commits and pull requests made by the factory, one in
  each repository → a person's commit that moves the pointer → the Owner's run on the full system.
- Specification: a new requirement in `docs/openspec/specs/system-infrastructure-contract/spec.md`.
- Decision and threats: in the infrastructure record. No ADR, no LikeC4 change: no service, module or interface moves.
- Rollback: point `infra` and the six places back to `infra-v1.1.1`. No data or schema changes.

## Write set

- `infra`
- `infra/**`
- `AGENTS.md`
- `README.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`
- `docs/tests/test_fleet_pins_match_submodules.py`
- `docs/openspec/specs/system-infrastructure-contract/spec.md`
- `docs/openspec/changes/backup-check-leaves-no-copy.md`
- `docs/openspec/changes/fix-2632-backup-check-leaves-no-copy/**`
- `docs/openspec/changes/archive/*-fix-2632-backup-check-leaves-no-copy/**`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `CHANGELOG.md`

## Open questions

- [not blocking] Scenario 15 is complete only after the person's commit and the run on the full system. Until then the line can prove the check of the documents, not the version itself.
- [not blocking] The tag is assumed to be `infra-v1.1.2`. If the Owner chooses another name, only the documents and the changelog entry change.
