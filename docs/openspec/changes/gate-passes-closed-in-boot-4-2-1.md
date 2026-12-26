# Pull-request gate passes on clean main and gives the same verdict closed in (Boot 4.2.1)

Issue: NOTA-1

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
  kit-owned bare `mktemp` calls are handled by the route in `## Decision`.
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
- One preparation command, `bash security/tools/ensure_local_tools.sh` (extended), fetches
  Semgrep, Trivy, the Trivy DB and Java DB, the Maven plugins and dependencies
  (`dependency:go-offline` + surefire/jacoco providers), and the npm packages the gate needs.
  The closed-in run passes Maven `-o`; a missing plugin/artifact fails naming it and the
  command.
- The gate passes when it cannot write its pass record (git worktree closed in) and says
  `pass not recorded: <path> is not writable` (from `workspace/sdlc/preflight_group_cache.py
  record`, which returns 0 on a refused write).
- A check that needs GitHub (`gh`) is listed under `skipped` as `not checked (GitHub not
  reachable)`, never under `passed`.
- Docs: `CI-PREFLIGHT.md` gains "Preparation command" and "Running closed in"; the fleet
  pins in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` match the new submodule SHAs; CHANGELOG
  `### Security` entry for CVE-2026-118028 (no exploit detail — disclosure stays private).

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
| Scenario 5 | Closed-in gate run (factory); `workspace/tests/test_gate_scripts_honour_tmpdir.py` (new, rule 3: `test_bare_mktemp_ignores_tmpdir_on_macos`) |
| Scenario 6 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_helpers_write_only_in_tmpdir` (dynamic run of touched helpers); `security/tests/test_semgrep_closed_in.py` (new: env points settings/log/cache into `TMPDIR`, version check off) |
| Scenario 7 | `backend-api/.../unit/ReportServicePaymentReceiptTest` and the `*ReportIntegrationTest` PDF tests, Mockito-based unit tests, under surefire argLine; `workspace/tests/test_surefire_closed_in_args.py` (new: headless + mockito `-javaagent` + `@{argLine}` present) |
| Scenario 8 | `workspace/tests/test_preflight_group_cache.py::test_record_on_unwritable_common_dir_says_pass_not_recorded` (new, rule 3) |
| Scenario 9 | `security/tests/test_security_cases.py`: `test_planted_semgrep_finding_fails_sast_offline`, `test_planted_secret_fails`, `test_tomcat_11_0_26_fails_sca_with_prepared_db` (new, planted `pom.xml` fixture under `security/fixtures/`); planted failing test → backend step fails (gate) |
| Scenario 10 | `security/tests/test_security_cases.py::test_missing_trivy_db_names_it_and_prep_command`, `::test_missing_scanner_names_prep_command` (new); `workspace/tests/test_preflight_offline_maven.py::test_missing_plugin_names_prep_command` (new) |
| Scenario 11 | `workspace/tests/test_preflight_github_checks.py::test_github_check_is_skipped_not_passed_without_gh` (new: PATH without `gh`, summary lists it under `skipped`) |
| Scenario 12 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_two_runs_with_own_tmpdir_do_not_share_files` (new: two helper runs in parallel, disjoint temp files, same results) |
| Scenario 13 | `workspace/tests/test_gate_scripts_honour_tmpdir.py::test_helpers_work_with_tmpdir_unset` (new: env without `TMPDIR`) |
| Scenario 14 | `docs/tests/test_fleet_pins_match_submodules.py` (new: SHAs in `AGENTS.md` and `MULTI-TEAM-CONTRACT.md` equal `git ls-tree HEAD infra security framework/ai-sdlc`); `docs/tests/test_ci_preflight_documents_closed_in.py` (new: sections exist, name the command) |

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
(notaire `workspace/tests`, kit-owned code — see Decision).

Invariants (rule 4), each proved by a test over every case:
- I-a: a skipped / not-checked check is never in `passed` — `test_preflight_github_checks.py` checks every `skip` reason the runner prints.
- I-b: same inputs ⇒ same verdict with and without network — SCA and SAST always read prepared data only; the planted-case tests run each case with network env and with `HTTPS_PROXY=http://127.0.0.1:9` (refused) and compare verdicts.
- I-c: every temp file a gate script makes lies under `TMPDIR` (or the system temp dir when unset) — static lint over every `*.sh`/`*.py` in the gate's script set (finite list, all checked).
- I-d: a floor never goes down — `PatchedDependencyFloorTest` compares against floors in the spec.

Engineering rules for the build: hot path — none named (the gate runtime is not made slower:
SCA gets faster without the per-run DB download). Code that can go: the three overrides and
their comment block in `pom.xml`. Report lines added/removed.

## Traceability

NOTA-1 → scenarios 1–14 above → tests in the table → commits per repo in delivery order
(infrastructure, notaire-security, then notaire with the pointer bumps and the Boot change) →
the PR on `matiaspakua/notaire` → release evidence: gate report (vuln-data date, checks not
run), CHANGELOG `### Security`. Spec: `docs/openspec/specs/patched-dependencies/spec.md`.
Related archive: `docs/openspec/changes/archive/2026-10-09-fix-1327-patch-tomcat-jackson-cves/`.

## Decision

Chosen: the gate reads only prepared data (Trivy DB, Semgrep, Maven repository, npm packages
fetched by one preparation command) on every run, so the verdict is the same with and
without network by construction, and every gate temp file is made with an explicit
`TMPDIR` template. For the bare `mktemp` inside the kit (`framework/ai-sdlc` 6e79d71:
`gates/preflight_run.sh`, `gates/fleet_token.sh`, `plugins/openspec/seed_change.sh`), which
is not a repository of this intent and whose `main` (kit 3.0.0) no longer has
`preflight_run.sh`, the recommended route is a Notaire-owned adapter: `workspace/sdlc/preflight.sh`
(and the `fleet-token.sh` / `seed-openspec-change.sh` shims) put `workspace/sdlc/bin/mktemp`
first on `PATH`; it adds `"${TMPDIR:-/tmp}/tmp.XXXXXXXX"` only when no template is given and
otherwise execs `/usr/bin/mktemp` unchanged; an upstream kit fix is filed as a follow-up.
Not chosen: (a) detect "closed in" and switch to offline mode — two code paths give two
verdicts, the opposite of the intent; (b) bump the kit to 3.0.0 — breaking, removes the
runner, out of scope; (c) vendor `preflight_run.sh` into Notaire — 659 lines of second copy
(rule 2); (d) set `TMPDIR` differently or relax containment — out of scope. The kit route
needs a person's confirmation (see `questions.json`).

## Threats

- Prepared vulnerability data can be stale and let a new CVE through: the report prints the
  DB's `UpdatedAt`; CI (with network) still refreshes the DB; scheduled refresh is its own
  intent. A missing DB fails the case — never a pass.
- A `mktemp` adapter on `PATH` could be used to redirect temp files: it only adds a template
  under `TMPDIR`, never removes `-d`/`-u` semantics, and is tested; `PATH` is set only inside
  the gate process.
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
- `workspace/sdlc/preflight.sh`
- `workspace/sdlc/fleet-token.sh`
- `workspace/sdlc/seed-openspec-change.sh`
- `workspace/sdlc/bin/mktemp`
- `workspace/sdlc/preflight_group_cache.py`
- `workspace/tests/**`
- `docs/tests/**`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `AGENTS.md`
- `CHANGELOG.md`
- `.gitignore`
- `infra`
- `security`
- `infrastructure:scripts/ensure-actuator-credentials.sh`
- `infrastructure:scripts/ensure-mfa-encryption-key.sh`
- `infrastructure:scripts/validate-manifests.sh`
- `infrastructure:scripts/resilience-check.sh`
- `infrastructure:tests/**`
- `infrastructure:verify.sh`
- `infrastructure:CHANGELOG.md`
- `notaire-security:run_gates.py`
- `notaire-security:tools/ensure_local_tools.sh`
- `notaire-security:tests/**`
- `notaire-security:fixtures/**`
- `notaire-security:verify.sh`
- `notaire-security:.gitignore`
- `notaire-security:CHANGELOG.md`

## Open questions

- [blocking] Kit-owned bare `mktemp` (route above) — asked in `questions.json`.
- [blocking] Delivery order: Notaire's `infra`/`security` pointers need the merged SHAs (and tags) of the sibling changes; asked in `questions.json`.
- [not blocking] Floors for the Jackson 2.22 and 3.2 lines (now 2.22.3 / 3.2.3): default keep them, since the fixed releases on those lines are not known here.
- [not blocking] What Boot 4.2.1 manages could not be checked offline; scenario 2's test is the proof. If 4.2.1 manages Tomcat < 11.0.29, the build stops and reports — no override is added back.
- [not blocking] Maven closed in reads `~/.m2` (outside the checkout); default: read-only use with `-o` is allowed; if containment refuses reads, the preparation command fills `.cache/m2` (gitignored) and the gate passes `-Dmaven.repo.local`.
