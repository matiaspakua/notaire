# Pull-request gate passes on clean main and gives the same verdict closed in (Boot 4.2.1)

Issue: #2611 (factory intent NOTA-1)

Sibling records (same intent, delivered first): `infrastructure:.aisdlc/changes/gate-closed-in-tmpdir.md`,
`notaire-security:.aisdlc/changes/gate-closed-in-prepared-data.md`. OpenSpec Gate 1 change:
`docs/openspec/changes/fix-2611-gate-closed-in-boot-4-2-1/`.

## Why

The local pull-request gate (`aisdlc gate pre-push` → `workspace/sdlc/preflight.sh` → kit
`framework/ai-sdlc/gates/preflight_run.sh`) fails on a clean `main` today, and it gives a
different verdict when Factory Control runs it closed in (macOS, no network, writes only in
the checkout and the given `TMPDIR`). Two causes, both seen in the Plan stage:

- **SEC-SCA-01 fails with network.** `pom.xml` pins `tomcat.version` 11.0.26 by hand, and
  11.0.26 carries CVE-2026-118028. The other two hand-made overrides (`jackson-2-bom.version`
  2.21.7, `jackson-bom.version` 3.1.7) are also older than the fixed releases. Boot 4.2.1
  manages the fixed versions, so the overrides can go.
- **Closed in, the gate cannot run.** On this macOS (Darwin 27) `mktemp`, `mktemp -t x` and
  `mktemp -d` without a template ignore `TMPDIR` and create in the per-user
  `/var/folders/…/T`, which containment refuses (`mkstemp failed … Operation not permitted`).
  Only `mktemp "${TMPDIR:-/tmp}/name.XXXXXX"` works. Measured closed in, in `notaire`:
  `run_self_tests.py … backend-api/tools/tests` → `self-tests: 385 files, 4 failed`:
  `workspace/tests/test_fleet_token.py` (kit `gates/fleet_token.sh:25`),
  `workspace/tests/test_validate_sdlc_plan.py` SeedOpenspecChangeTest (kit
  `plugins/openspec/seed_change.sh:110`), `security/tests/test_security_cases.py`
  RealSemgrepTest (Semgrep writes `~/.semgrep`, checks its version over the network, needs
  certs), `infra/tests/test_prometheus_actuator_credentials.py` (3 tests,
  `scripts/ensure-actuator-credentials.sh:19`). The kit runner's own `run()`, `run_retry()`
  and `run_warn()` (`preflight_run.sh:130,148,170`) use bare `mktemp`, so every gate step
  fails closed in. SEC-SCA-01 downloads the Trivy DB each run (network, `~/Library/Caches`).
  From a git worktree the pass record (`<git-common-dir>/preflight-pass/`,
  `preflight-group-cache.json`) lies outside the checkout and cannot be written.

## What changes

- `pom.xml`: parent `spring-boot-starter-parent` 4.2.0 → 4.2.1; the three overrides and
  their comment are deleted. Nothing else in the dependency tree is pinned or bumped.
- Floors raised (never lowered): `PatchedDependencyFloorTest` and
  `docs/openspec/specs/patched-dependencies/spec.md` → Tomcat 11.0.29, Jackson 2.21.9,
  Jackson 3.1.9.
- Backend tests run closed in: surefire runs headless (`-Djava.awt.headless=true`) and loads
  Mockito as a `-javaagent` (resolved by `maven-dependency-plugin:properties`) appended to
  JaCoCo's `@{argLine}`, so Mockito never self-attaches to the JVM.
- Every temp file a gate script makes goes in `TMPDIR` (or the system's own temp dir when
  `TMPDIR` is unset): explicit `"${TMPDIR:-/tmp}/<name>.XXXXXX"` templates in Notaire,
  infrastructure (incl. the actuator credential helper) and notaire-security scripts; the
  kit-owned bare `mktemp` calls go through the Notaire-owned adapter `workspace/sdlc/bin/mktemp`
  (see `## Decision`), with its own self-test.
- A new self-test fails when a gate script makes a temp file that ignores `TMPDIR`
  (static: bare `mktemp`/`mktemp -t`/`mktemp -d` without a `TMPDIR` template, `tempfile`
  without `dir=`, hard-coded `/tmp/…`; dynamic: run the touched helpers with `TMPDIR` set to a
  fresh dir and assert nothing new appears in `/tmp` or the user temp dir).
- Semgrep case closed in: `SSL_CERT_FILE` set from the vendored venv's certifi,
  `SEMGREP_SETTINGS_FILE`, `SEMGREP_LOG_FILE`, `SEMGREP_VERSION_CACHE_PATH` in `TMPDIR`,
  `SEMGREP_ENABLE_VERSION_CHECK=0`; the planted fixture finding must still be found.
- SCA case uses only prepared data: Trivy cache in `security/.tools/trivy-cache`,
  `--skip-db-update --skip-java-db-update --offline-scan` on every run (with and without
  network, so both give the same verdict by construction); the report gives the DB's
  `UpdatedAt` date. A missing scanner, DB or Java DB fails the case and names it and the
  preparation command.
- One preparation command, `bash workspace/sdlc/prepare-gate.sh` (new), fetches Semgrep,
  Trivy, the Trivy DB and Java DB (by calling `security/tools/ensure_local_tools.sh --db`, so
  the scanner setup is not copied), the Maven plugins and dependencies
  (`dependency:go-offline` + surefire/jacoco providers), and the npm packages the gate needs.
  The closed-in run passes Maven `-o`; a missing plugin/artifact fails naming it and the
  command.
- The gate passes when it cannot write its pass record (git worktree closed in) and says
  `pass not recorded: <path> is not writable` (from `workspace/sdlc/preflight_group_cache.py
  record`, which returns 0 on a refused write).
- A check that needs GitHub (`gh`) is listed under `skipped` as `not checked (GitHub not
  reachable)`, never under `passed`.
- Docs: `CI-PREFLIGHT.md` gains "Preparation command" and "Running closed in"; CHANGELOG
  `### Security` entry for CVE-2026-118028 (no exploit detail — disclosure stays private). The
  fleet pins in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` are **not** changed here: they move
  with the pointers in the follow-up commit (delivery notes), so they equal the submodule SHAs
  at every commit.
- Copies, not recorded by git (Owner answer, revision 2): the build copies each file it changes in
  infrastructure and notaire-security into `notaire/infra/` and `notaire/security/`, so Notaire's
  gate and its closed-in scenarios run the new scripts in this line. The pointers stay at
  `4122adb40c1b` / `f586a6dacb92` in this intent.

Not changing: API, OpenAPI contract, DB/Flyway, screens, business behaviour, Factory Control
containment, coverage floors (0.85 / 0.70), any suppression or allowlist.

## Acceptance scenarios

1. WHEN `aisdlc gate pre-push` runs on a clean checkout of `main` with network and no recorded pass THEN it exits 0 and its report lists SEC-SCA-01 and every other local security case (SEC-SEC-01, SEC-SAST-01, SEC-IAC-01, SEC-SBOM-01, authn) as run.
2. WHEN the backend's dependency tree is resolved THEN it has `tomcat-embed-core` ≥ 11.0.29 on the 11.0 line, Jackson 2 ≥ 2.21.9 and Jackson 3 ≥ 3.1.9, AND `pom.xml` sets none of `tomcat.version`, `jackson-2-bom.version`, `jackson-bom.version`.
3. WHEN the change's diff is inspected THEN it adds no suppression (`.trivyignore`, `nosemgrep`, `.gitleaksignore`), no allowlist entry, no `@Disabled`/`skip`/`excludedGroups` addition and no lower JaCoCo `<minimum>`.
4. WHEN the full backend suite runs after the version change THEN it passes, the coverage floor holds, AND the published OpenAPI contract is byte-identical to the base commit's.
5. WHEN the gate runs on macOS closed in as Factory Control runs it, after the preparation command, on the same commit with every unit-level group selected THEN it exits 0 AND `run_self_tests.py` reports 0 failed files.
6. WHEN that closed-in run happens THEN no file is written outside the checkout and the given `TMPDIR`, no network call is needed, AND a refused write or connection leaves the verdict unchanged.
7. WHEN the backend suite runs closed in THEN the PDF tests and the Mockito tests run and pass AND none is skipped.
8. WHEN the gate runs closed in from a git worktree THEN it passes although it cannot write its pass record, AND it prints that the pass was not recorded.
9. WHEN a code finding, a secret, a failing test or Tomcat 11.0.26 is planted THEN the gate fails at the same check with network and closed in.
10. WHEN a Maven plugin, a scanner or the vulnerability data is missing THEN the closed-in gate fails AND names the missing item and the preparation command.
11. WHEN the gate runs closed in THEN a check that needs GitHub is listed as not checked AND is never counted as passed.
12. WHEN two closed-in runs go at once, each with its own checkout and `TMPDIR` THEN both give the verdict each gives alone.
13. WHEN a developer runs the gate with no `TMPDIR` set on macOS or Linux THEN it still passes.
14. WHEN `CI-PREFLIGHT.md` is read THEN it explains the preparation command and the closed-in run, AND the pins documented in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` match the submodule SHAs.

## Test plan

Each test is written first and fails on the base commit (or names the base behaviour it pins).
Long checks (backend suite, gate run, e2e) run in the factory's gates, not by agents.

| Scenario | Test that proves it |
|---|---|
| Scenario 1 | Gate run in the factory's pre-push gate (with network); `security/tests/test_security_cases.py::RealTrivyTest::test_sca_passes_on_the_repo_with_prepared_db` (new) |
| Scenario 2 | `backend-api/.../security/PatchedDependencyFloorTest` (floors 11.0→29, 2.21→9, 3.1→9); `workspace/tests/test_pom_has_no_boot_managed_overrides.py` (new: parent is 4.2.1, the three properties absent) |
| Scenario 3 | `workspace/tests/test_no_new_suppressions.py` (new: diff vs merge-base adds no ignore file/entry, no `@Disabled`, no lower `<minimum>`) |
| Scenario 4 | Backend suite + JaCoCo check in the gate; existing OpenAPI contract diff step of the gate (`OPENAPI_BASE` compare) shows no change |
| Scenario 5 | Closed-in gate run (factory); `workspace/tests/test_gate_scripts_honour_tmpdir.py` (new, rule 3: `test_bare_mktemp_ignores_tmpdir_on_macos`); `workspace/tests/test_mktemp_adapter.py` (new: every form the gate uses — no argument, `-d`, `-t prefix`, an explicit template — lands under `TMPDIR`; an explicit template passes unchanged) |
| Scenario 6 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_helpers_write_only_in_tmpdir` (dynamic run of touched helpers); `security/tests/test_semgrep_closed_in.py` (new: env points settings/log/cache into `TMPDIR`, version check off) |
| Scenario 7 | `backend-api/.../unit/ReportServicePaymentReceiptTest` and the `*ReportIntegrationTest` PDF tests, Mockito-based unit tests, under surefire argLine; `workspace/tests/test_surefire_closed_in_args.py` (new: headless + mockito `-javaagent` + `@{argLine}` present) |
| Scenario 8 | `workspace/tests/test_preflight_group_cache.py::test_record_on_unwritable_common_dir_says_pass_not_recorded` (new, rule 3) |
| Scenario 9 | `security/tests/test_security_cases.py`: `test_planted_semgrep_finding_fails_sast_offline`, `test_planted_secret_fails`, `test_tomcat_11_0_26_fails_sca_with_prepared_db` (new; planted inputs are built in a `TMPDIR` tree by the test, so no vulnerable `pom.xml` or secret is committed); planted failing test → backend step fails (gate) |
| Scenario 10 | `security/tests/test_security_cases.py::test_missing_trivy_db_names_it_and_prep_command`, `::test_missing_scanner_names_prep_command` (new); `workspace/tests/test_preflight_offline_maven.py::test_missing_plugin_names_prep_command` (new) |
| Scenario 11 | `workspace/tests/test_preflight_github_checks.py::test_github_check_is_skipped_not_passed_without_gh` (new: PATH without `gh`, summary lists it under `skipped`) |
| Scenario 12 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_two_runs_with_own_tmpdir_do_not_share_files` (new: two helper runs in parallel, disjoint temp files, same results) |
| Scenario 13 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_helpers_work_with_tmpdir_unset` (new: env without `TMPDIR`) |
| Scenario 14 | `docs/tests/test_fleet_pins_match_submodules.py` (new: SHAs in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` equal `git ls-tree HEAD infra security framework/ai-sdlc`; compares SHAs only and needs no tag to exist); `docs/tests/test_ci_preflight_documents_closed_in.py` (new: sections exist, name the command) |

Bugs pinned (rule 3), each test named after the bug:
`test_actuator_helper_mktemp_ignores_tmpdir` (infrastructure `tests/`),
`test_mfa_key_helper_mktemp_ignores_tmpdir` (infrastructure),
`test_validate_manifests_uses_gnu_only_mktemp_suffix` (infrastructure),
`test_resilience_check_hard_codes_tmp_paths` (infrastructure),
`test_real_semgrep_fails_closed_in` (notaire-security),
`test_sca_downloads_db_each_run` (notaire-security),
`test_record_on_unwritable_common_dir_says_pass_not_recorded` (notaire),
`test_spotless_fallback_mktemp_ignores_tmpdir` (notaire `backend-api/tools/tests`),
`test_fleet_token_mktemp_ignores_tmpdir` and `test_seed_change_mktemp_ignores_tmpdir`
(notaire `workspace/tests`, kit-owned code reached through the adapter — see Decision).

Invariants (rule 4), each proved by a test over every case:
- I-a: a skipped / not-checked check is never in `passed` — `test_preflight_github_checks.py` checks every `skip` reason the runner prints.
- I-b: same inputs ⇒ same verdict with and without network — SCA and SAST always read prepared data only; the planted-case tests run each case with network env and with `HTTPS_PROXY=http://127.0.0.1:9` (refused) and compare verdicts.
- I-c: every temp file a gate script makes lies under `TMPDIR` (or the system temp dir when unset) — static lint over every `*.sh`/`*.py` in the gate's script set (finite list, all checked).
- I-d: a floor never goes down — `PatchedDependencyFloorTest` compares against floors in the spec.
- I-e: the adapter never changes a call that already names a template — `test_mktemp_adapter.py` runs every form the gate uses and compares each explicit-template call with the system `mktemp`.

Engineering rules for the build: hot path — none named (the gate runtime is not made slower:
SCA gets faster without the per-run DB download). Code that can go: the three overrides and
their comment block in `pom.xml`. Report lines added/removed.

## Traceability

NOTA-1 → scenarios 1–14 above → tests in the table → commits per repo in delivery order
(infrastructure, notaire-security, then notaire with the Boot change; the pointer bumps follow
in a person's follow-up commit) →
the PR on `matiaspakua/notaire` → release evidence: gate report (vuln-data date, checks not
run), CHANGELOG `### Security`. Spec: `docs/openspec/specs/patched-dependencies/spec.md`.
Related archive: `docs/openspec/changes/archive/2026-10-09-fix-1327-patch-tomcat-jackson-cves/`.

Delivery notes (Owner answers, revisions 1 and 2; revision 2 replaces the in-build pointer move):
- The infrastructure and notaire-security pull requests are merged **first**, and each with a
  **merge commit** — never squashed or rebased — so the branch commits Notaire's `infra` and
  `security` pointers will name stay reachable on their `main`. No tag is created.
- In this intent the build does **not** move the two pointers and does **not** edit the pins in
  `AGENTS.md` / `MULTI-TEAM-CONTRACT.md`. It copies the files it changed in the two sibling
  repositories into `notaire/infra/` and `notaire/security/` (git does not record the copies),
  so the gate and the closed-in scenarios run the new scripts in this line.
- Follow-up commit on the notaire branch `factory/NOTA-1`, made by a person once the two
  sibling branches are pushed; pointers and documented pins move together. The build's delivery
  notes give the exact commands with the real SHAs; their shape:
  ```sh
  INFRA=$(git -C infrastructure rev-parse factory/NOTA-1)
  SEC=$(git -C notaire-security rev-parse factory/NOTA-1)
  cd notaire
  git update-index --cacheinfo "160000,$INFRA,infra"
  git update-index --cacheinfo "160000,$SEC,security"
  # AGENTS.md and docs/300-development/MULTI-TEAM-CONTRACT.md: infra-v1.1.0 (4122adb40c1b…) →
  # infra-v1.1.1 ($INFRA), security-v1.0.4 (f586a6dacb92…) → security-v1.0.5 ($SEC);
  # the tags are named as the ones the Owner creates after merging.
  python3 workspace/sdlc/run_self_tests.py docs/tests
  git add AGENTS.md docs/300-development/MULTI-TEAM-CONTRACT.md
  git commit -m "chore(#2611): pin infra and security to the closed-in gate commits"
  ```
- `test_fleet_pins_match_submodules.py` compares SHAs only and must not need the tags to exist;
  it holds before the follow-up (old pins, old pointers) and after it (new pins, new pointers).
- The notaire pull request is merged only after the follow-up commit is on its branch.
- Follow-up (not in this intent): file the upstream kit fix in `draclab/ai_sdlc` so
  `gates/preflight_run.sh`, `gates/fleet_token.sh` and `plugins/openspec/seed_change.sh`
  use a `"${TMPDIR:-/tmp}/…XXXXXX"` template; once a kit with the fix is pinned, the adapter
  `workspace/sdlc/bin/mktemp` and its self-test are deleted.

## Decision

Chosen: the gate reads only prepared data (Trivy DB, Semgrep, Maven repository, npm packages
fetched by one preparation command) on every run, so the verdict is the same with and
without network by construction, and every gate temp file is made with an explicit
`TMPDIR` template. For the bare `mktemp` inside the kit (`framework/ai-sdlc` 6e79d71:
`gates/preflight_run.sh`, `gates/fleet_token.sh`, `plugins/openspec/seed_change.sh`), which
is not a repository of this intent and whose `main` (kit 3.0.0) no longer has
`preflight_run.sh`, the route is a Notaire-owned adapter (chosen by the Owner, revision 1).
The kit is not changed, vendored or bumped.
- `workspace/sdlc/bin/mktemp` is put first on `PATH` only inside the gate's own shims:
  `workspace/sdlc/preflight.sh`, `workspace/sdlc/fleet-token.sh` and
  `workspace/sdlc/seed-openspec-change.sh`. Nothing else sees it.
- With no template: `mktemp` → `"${TMPDIR:-/tmp}/tmp.XXXXXXXX"`; `mktemp -d` → the same
  template with `-d` kept; `mktemp -t prefix` → `"${TMPDIR:-/tmp}/prefix.XXXXXXXX"`.
- Every other call (an explicit template, `-u`, `-q`, …) is passed unchanged to
  `/usr/bin/mktemp`, or the system's own `mktemp` on Linux (the first `mktemp` on `PATH`
  after the adapter's own directory).
- Self-test `workspace/tests/test_mktemp_adapter.py` covers every form the gate uses: no
  argument, `-d`, `-t`, an explicit template; and `TMPDIR` unset.
- The upstream kit fix is a follow-up (Traceability, delivery notes).
Not chosen: (a) detect "closed in" and switch to offline mode — two code paths give two
verdicts, the opposite of the intent; (b) bump the kit to 3.0.0 — breaking, removes the
runner, out of scope; (c) vendor `preflight_run.sh` into Notaire — 659 lines of second copy
(rule 2); (d) set `TMPDIR` differently or relax containment — out of scope.

Delivery: infrastructure and notaire-security change first; the build copies their changed
files into `notaire/infra/` and `notaire/security/` (not recorded by git); a person moves the
pointers and the documented pins together in one follow-up commit (delivery notes under
Traceability). Not chosen: the factory writing the gitlinks into notaire's index at commit time
(the Owner chose the follow-up, revision 2), and any exemption of the gate "No git repository
inside the project" (the operator removed the two link files instead).

## Threats

- Prepared vulnerability data can be stale and let a new CVE through: the report prints the
  DB's `UpdatedAt`; CI (with network) still refreshes the DB; scheduled refresh is its own
  intent. A missing DB fails the case — never a pass.
- A `mktemp` adapter on `PATH` could be used to redirect temp files: it only adds a template
  under `TMPDIR`, never removes `-d`/`-u` semantics, passes explicit templates unchanged
  (I-e), and is tested; `PATH` is set only inside the gate's shims.
- A pointer to an unmerged branch commit could become unreachable if that PR is squashed or
  rebased: the delivery notes require merge commits, and the sibling PRs merge first.
- The copies in `notaire/infra/` and `notaire/security/` are not recorded, so a gate verdict in
  this line is about scripts the committed tree does not yet pin: the follow-up commit pins the
  exact sibling commits the copies came from, and the notaire PR merges only after it (CI then
  runs the pinned scripts). The copies are byte-for-byte the sibling files, never edited in place.
- Skipping a GitHub-needing check could hide a failed check: it is listed as not checked,
  never as passed (I-a); CI still runs it on the pull request.
- Maven `-o` could hide a dependency change: the preparation command resolves from the same
  `pom.xml`, and a missing artifact fails naming it.
- Writing the pass record is best effort: a not-recorded pass only makes the pre-push hook
  run the gate again; it never records a pass that did not happen.

## Write set

- `pom.xml`
- `backend-api/pom.xml`
- `backend-api/src/test/java/com/licensis/notaire/security/PatchedDependencyFloorTest.java`
- `backend-api/tools/spotless-fallback.sh`
- `backend-api/tools/tests/**`
- `docs/openspec/specs/patched-dependencies/spec.md`
- `docs/openspec/changes/gate-passes-closed-in-boot-4-2-1.md`
- `docs/openspec/changes/fix-2611-gate-closed-in-boot-4-2-1/**`
- `workspace/sdlc/preflight.sh`
- `workspace/sdlc/prepare-gate.sh`
- `workspace/sdlc/fleet-token.sh`
- `workspace/sdlc/seed-openspec-change.sh`
- `workspace/sdlc/bin/mktemp`
- `workspace/sdlc/bin/mvn`
- `workspace/sdlc/apply_milestone_policy.py`
- `workspace/sdlc/test_milestone_policy.py`
- `workspace/sdlc/preflight_group_cache.py`
- `workspace/tests/**`
- `docs/tests/**`
- `docs/300-development/CI-PREFLIGHT.md`
- `CHANGELOG.md`
- `.gitignore`
- `infra/scripts/ensure-actuator-credentials.sh` (copy of the sibling file, not recorded)
- `infra/scripts/ensure-mfa-encryption-key.sh` (copy, not recorded)
- `infra/scripts/validate-manifests.sh` (copy, not recorded)
- `infra/scripts/resilience-check.sh` (copy, not recorded)
- `infra/tests/**` (copies, not recorded)
- `infra/verify.sh` (copy, not recorded)
- `security/run_gates.py` (copy, not recorded)
- `security/tools/ensure_local_tools.sh` (copy, not recorded)
- `security/tests/**` (copies, not recorded)
- `security/verify.sh` (copy, not recorded)
- `security/.gitignore` (copy, not recorded)
- `infrastructure:scripts/ensure-actuator-credentials.sh`
- `infrastructure:scripts/ensure-mfa-encryption-key.sh`
- `infrastructure:scripts/validate-manifests.sh`
- `infrastructure:scripts/resilience-check.sh`
- `infrastructure:tests/**`
- `infrastructure:verify.sh`
- `infrastructure:CHANGELOG.md`
- `infrastructure:.aisdlc/changes/gate-closed-in-tmpdir.md`
- `notaire-security:run_gates.py`
- `notaire-security:tools/ensure_local_tools.sh`
- `notaire-security:tests/**`
- `notaire-security:verify.sh`
- `notaire-security:.gitignore`
- `notaire-security:CHANGELOG.md`
- `notaire-security:README.md`
- `notaire-security:.aisdlc/changes/gate-closed-in-prepared-data.md`

## Open questions

Answered (revision 1, by the Owner): the kit-owned bare `mktemp` goes through the
Notaire-owned adapter (`## Decision`); the delivery order is infrastructure and
notaire-security first, pinned by commit SHA, merge commits only, no tags created
(Traceability, delivery notes).

Answered (revision 2, by the Owner): the operator removed the two link files
`notaire/infra/.git` and `notaire/security/.git` (both folders are plain folders at their pinned
content; no exemption is planned). The pointer move is a person's follow-up commit; the build
copies the changed sibling files into `notaire/infra/` and `notaire/security/` and leaves the
pointers and the pins in `AGENTS.md` / `MULTI-TEAM-CONTRACT.md` as they are (delivery notes).
- [not blocking] Who files the upstream kit fix for the bare `mktemp` calls in `draclab/ai_sdlc` (default: the Owner, after this intent merges); this intent does not touch the kit.
- [not blocking] Floors for the Jackson 2.22 and 3.2 lines (now 2.22.3 / 3.2.3): default keep them, since the fixed releases on those lines are not known here.
- [not blocking] What Boot 4.2.1 manages could not be checked offline; scenario 2's test is the proof. If 4.2.1 manages Tomcat < 11.0.29, the build stops and reports — no override is added back.
- [not blocking] Maven closed in reads `~/.m2` (outside the checkout); default: read-only use with `-o` is allowed; if containment refuses reads, the preparation command fills `.cache/m2` (gitignored) and the gate passes `-Dmaven.repo.local`.
