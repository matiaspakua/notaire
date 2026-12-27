# The security check of a release passes when the version is sound and fails when it is not

Issue: #2631 (factory intent NOTA-19). Use case: CU78.
OpenSpec Gate 1 change, to be seeded by the build: `fix-2631-release-security-check`.
Sibling record, merged first: `.aisdlc/changes/release-security-check.md` in `matiaspakua/notaire-security`. It holds the
design of the gate and of the preparation, with the pinned checksums. This record holds what changes in Notaire.

## Why

The `Security Scan` job of `ci.yml` runs the security gate on every version tag, but nothing in that job installs Trivy
or its data. SEC-IAC-01 and SEC-SBOM-01 fail for that reason, so the job says nothing about the version.
No test notices, because none compares the jobs that run the gate with those that prepare it. `ci.yml` is the same on
main `9348dcd1c` and on this base, `7a9088adb`.

**The first honest run will fail.** The gate, run here with Trivy 0.75.0, found 12 HIGH configuration problems, all in
the `infra` submodule, `infra/deploy/kustomize/base/{backend,frontend,postgres,reverse-proxy}-deployment.yaml`: KSV-0014
(the container can write to its own file system) four times and KSV-0118 (no security context) eight times. None is
in Notaire or notaire-security. Today they are counted and passed. The intent asks to correct a real problem, never to
hide it. They are corrected in `matiaspakua/infrastructure`, in a change of its own, **before Notaire's `security`
pointer moves**; this change is built without waiting for it (see Decision and Delivery).

## What changes

- **`ci.yml`, job `security`:** a new step, "Install the pinned scanners and the vulnerability data", before the gate,
  with the same two commands `sdlc-process.yml` uses: `bash security/tools/ensure_local_tools.sh`, then the same with
  `--db`. The job's own `pip install 'semgrep==1.180.0'` goes: the preparation installs Semgrep, and the version is then
  named in one place. Triggers, conditions and the other steps stay.
- **Guard**, in `workspace/tests/test_trivy_blocking.py`: reads every job of every workflow. A job that runs the gate
  (`run_gates.py`, or the scripts that call it: `preflight.sh`, `run_pipeline.sh`, `preflight_run.sh`,
  `pipeline_run.sh`) must run both preparation commands in an earlier step of the same job. That step may not
  have an `if`, `continue-on-error` or `|| true`. The message names workflow and job. Comments do not count as a run.
- **Permanent specification** `security-report-service`: the release job prepares its scanners first; SEC-IAC-01 blocks
  on HIGH and CRITICAL; the summary shows scanner version and data date. It also still says that CodeQL runs on pull
  requests, which stopped with #2001: corrected.
- **Pages.** `CI-PREFLIGHT.md` calls the source scan and the image scan "report-only" (line 46); both block (#712,
  #566). The DevSecOps page says the same of the image scan (line 70) and does not name the gate or its preparation.
- **`CHANGELOG.md`:** an entry under Security, `Refs #2631`.

Unchanged: the application, its screens, API, database, Flyway migrations, the architecture model, `cd.yml`,
`sdlc-process.yml`, and when any workflow runs.

### Build order

1. **Gate 1.** Seed `fix-2631-release-security-check` with `workspace/sdlc/seed-openspec-change.sh` (issue 2631, CU78,
   branch `factory/NOTA-19`) and fill it from the two records. Validate it with `openspec validate … --strict` (in
   `docs/`) and `workspace/sdlc/validate-sdlc-plan.sh`. No other change before this passes.
2. **Red.** The guard and the other new tests below, in the existing file. The guard must name `ci.yml`, job `security`.
3. **notaire-security.** The whole build of the other record. **Do not copy its files into `notaire/security/`:**
   Notaire's own checks keep running the version its pointer names, which is what this commit contains. That old gate
   passing on SEC-IAC-01 proves nothing about the 12 problems, and nobody may report it as proof.
   The new gate meets Notaire's tree in a temporary copy, as the other record says.
4. **Green.** Workflow, specification, pages, changelog. **Leave the `security` pointer, its documents and
   `test_security_pin.py` alone:** the final SHA does not exist yet.
5. **Counts.** Before each stage that changes files ends, run `python3 workspace/sdlc/generate-repo-facts.py` and
   `python3 -m unittest docs.tests.test_repo_facts`. No test file is added, so no count should move.
6. **Last step of Green: archive without a commit.** In `docs/`, run
   `openspec archive fix-2631-release-security-check --yes`. The factory commits.

### Delivery, by a person

1. **The infrastructure correction.** A change of its own in `matiaspakua/infrastructure` corrects the 12 problems, is
   tried on a cluster, merged and tagged, and reaches Notaire's main with its pointer and documented pins
   (`AGENTS.md:92`, `README.md:208` and `:210`, `MULTI-TEAM-CONTRACT.md:8`, `docs-content.ts:11` and `:97`). What was found
   and a starting point are below. **Until then steps 3 to 5 wait**, and the release check stays red, the safe side.
2. Merge the notaire-security pull request, with a **merge commit**, and create its tag (`security-v1.0.6` is assumed).
   It comes before Notaire's, and need not wait for step 1: Notaire uses the version its pointer names.
3. On Notaire's branch, up to date with main, one commit moves everything together: the pointer
   (`git update-index --cacheinfo "160000,<sha>,security"`); SHA and tag in `AGENTS.md:93`; the tag in `README.md:212`,
   `docs/300-development/MULTI-TEAM-CONTRACT.md:9` and `github-page/lib/docs-content.ts:17` and `:109`; `PIN`, `TAG` and the
   refused old tag in `workspace/tests/test_security_pin.py`. Push it.
4. **The Owner's proof**, only after step 3, because the job uses the version the pointer names:

   ```bash
   gh workflow run ci.yml --repo matiaspakua/notaire --ref factory/NOTA-19
   gh run watch --repo matiaspakua/notaire
   ```

   Never start `cd.yml` by hand: it publishes images. What the Owner must see:
   - the preparation step comes before "Enforce security case catalog", and `Security Scan` ends passed;
   - in the run's summary, every check with its verdict: SEC-IAC-01 `PASS` with `HIGH=0 CRITICAL=0`, and SEC-SBOM-01 `PASS`
     with a component count above zero (819 on this base, on a developer's machine);
   - Trivy 0.75.0, Semgrep 1.180.0 and the date of the data in the same summary;
   - no new image version in the repository's packages.
5. Merge Notaire's pull request only after that run passed.

### The 12 problems, for the infrastructure change

Each of the four files has KSV-0014 once and KSV-0118 twice (pod and container). In a scratch copy these lines brought
Trivy to 0 HIGH and 0 CRITICAL. **They were never started on a cluster.**

```yaml
# each pod: spec.template.spec
securityContext:
  runAsNonRoot: true
  runAsUser: 1000   # backend 1000, frontend 1001, postgres 999, reverse-proxy 101
  runAsGroup: 1000  # the same number
  fsGroup: 1000     # the same number
  seccompProfile: {type: RuntimeDefault}
# each container
securityContext:
  allowPrivilegeEscalation: false
  readOnlyRootFilesystem: true
  capabilities: {drop: [ALL]}
```

To settle there: 999 and 101 are assumed for the official images; every container needs a writable `emptyDir` for `/tmp`,
postgres one for `/var/run/postgresql`, the frontend perhaps one for its cache; and nginx listens on port 80 without
being root, which depends on the cluster.

### Engineering rules

- **Hot path (rule 1):** none.
- **Less code (rule 2):** the second Semgrep version and its install line in `ci.yml` go. The guard extends an existing
  test file instead of adding one.
- **Bugs to pin (rule 3):** a job that runs the gate without preparing it (#2631). The gate's own bugs are pinned in
  the other record.
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so none is reserved. In every workflow, no job runs
  the gate before it prepared the scanners; the guard checks every job there is.

## Acceptance scenarios

The numbers are those of the intent.

1. WHEN `ci.yml` is started by hand on the branch, up to date with main THEN SEC-IAC-01 and SEC-SBOM-01 run Trivy and pass, the Security Scan job ends passed AND no image is published.
2. WHEN the security gate starts, on a version tag or a manual run THEN Trivy and its data were already prepared in that same run.
3. WHEN a workflow job runs the gate without preparing the scanners first THEN the guard test fails and names the job, as it does on main `9348dcd1c`.
4. WHEN a HIGH configuration problem is planted, in the release profile THEN SEC-IAC-01 fails AND the job fails.
5. WHEN Trivy or its vulnerability data is missing, in the release profile THEN each check that needs it fails and names what is missing and the preparation command AND none passes or is skipped.
6. WHEN Trivy ends with an error or writes no component list THEN SEC-SBOM-01 fails.
7. WHEN there is a dependency with a fixed HIGH vulnerability, a planted secret or a planted code finding THEN the release security job still fails.
8. WHEN the first download fails and the second works THEN the job goes on AND its output shows both attempts.
9. WHEN every attempt fails THEN the job fails, names the item and shows the cause given by the download AND no secret is in the output.
10. WHEN a downloaded scanner has another checksum or version than the pinned one THEN it is never run AND the job fails.
11. WHEN a run is finished THEN the summary lists every check with its verdict, the scanner version and the date of the data.
12. WHEN the change is compared with main THEN no check, severity or trigger is removed or loosened AND no suppression, exception or `continue-on-error` is added.

## Test plan

In Notaire the tests are in `workspace/tests/test_trivy_blocking.py`, new unless marked "exists". "Security" is the
notaire-security repository, whose record describes each test.

| Scenario | Test that proves it |
|---|---|
| Scenario 1 | `test_manual_run_of_ci_publishes_no_image` (manual start exists; no job logs in to a registry or pushes; holds before and after), then the Owner's run above |
| Scenario 2 | `test_every_job_that_runs_the_gate_prepares_it_first`, over the real workflows. Red first: names `ci.yml`, job `security` |
| Scenario 3 | `test_guard_names_a_job_without_preparation`: small workflows with the preparation absent, later, in another job, without `--db`, only in a comment, conditional, or allowed to fail; and one correct |
| Scenario 4 | Security: `test_high_misconfiguration_fails_the_release_gate`, `test_planted_high_misconfiguration_fails_iac`, `test_damaged_checks_bundle_hides_nothing` |
| Scenario 5 | Security: `test_release_gate_fails_every_check_without_its_scanner_or_data` |
| Scenario 6 | Security: `test_trivy_check_passes_only_on_a_report_of_this_run` |
| Scenario 7 | Here, exist: the tests of the Trivy source step (severity, exit code, unfixed). Security, exist: `test_planted_secret_fails`, `test_planted_semgrep_finding_fails_sast_offline`, `test_tomcat_11_0_26_fails_sca_with_prepared_db` |
| Scenario 8 | Security: `test_second_attempt_works_and_both_are_shown` |
| Scenario 9 | Security: `test_every_attempt_fails_names_item_and_cause_without_secret` |
| Scenario 10 | Security: `test_wrong_checksum_is_never_run`, `test_other_version_is_never_run`, `test_trivy_on_the_path_is_never_run` |
| Scenario 11 | Security: `test_summary_shows_every_check_scanner_version_and_data_date`. The Owner sees it in the run |
| Scenario 12 | `test_release_checks_are_not_loosened`: the triggers of `ci.yml`, the steps of job `security` that must fail the job, no `continue-on-error`, no `.trivyignore`. Security: `test_no_check_is_removed_or_less_blocking`. The review reads the difference of `.github/workflows` with main |

## Traceability

- Issue #2631 → CU78 → SR-13 → scenarios 1 to 12 → the tests above → commits and pull requests made by the factory, one
  in each repository → a person's commit that moves the pointer → the Owner's run of `ci.yml`.
- Specification: `docs/openspec/specs/security-report-service/spec.md`.
- No LikeC4 change: no service, module or interface moves.
- Rollback: revert the merge in Notaire. The release check then fails again, which is the safe side.

## Decision

Chosen: the release job uses the preparation command the process jobs already use, and a guard reads every workflow.
Not chosen: installing the scanners inside `run_gates.py --profile ci`, because the gate should judge prepared data and
download nothing; a guard for `ci.yml` alone, because the next job would repeat the mistake; a check at run time only,
because it is noticed on the day of the release.

The 12 problems are corrected in a change of their own in the infrastructure repository. Not chosen: adding that
repository to this intent, because its scope and delivery name only notaire and notaire-security, and those files start
staging and production, so they need a cluster trial this line cannot do; holding the build until then, because the
build does not need it; an exception, a lower level or a narrower scan, because the intent forbids them. No ADR: it applies the existing preparation to one more job.

## Threats

- A new job runs the gate unprepared, or a preparation that may fail is taken for one. The guard refuses both and names the job.
- The preparation brings a changed scanner into the release job. The checksums of the other record stop it before it runs. The job gets no new permission or secret.
- Someone moves the pointer without the documents. `test_security_pin.py` and `test_fleet_pins_match_submodules.py` fail.
- The pointer moves before the infrastructure is corrected, or somebody loosens the check to get past it. The new gate then fails on the 12 problems, and `test_no_check_is_removed_or_less_blocking` refuses the second.
- A person reads "report-only" and ignores a red job. The pages now say what blocks.

## Write set

- `.github/workflows/ci.yml`
- `workspace/tests/test_trivy_blocking.py`
- `docs/openspec/specs/security-report-service/spec.md`
- `docs/openspec/changes/release-security-check.md`
- `docs/openspec/changes/fix-2631-release-security-check/**`
- `docs/openspec/changes/archive/*-fix-2631-release-security-check/**`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/200-architecture/208-devsecops/README.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `CHANGELOG.md`
- `security`
- `security/**`
- `AGENTS.md`
- `README.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`
- `workspace/tests/test_security_pin.py`

## Open questions

- [not blocking] `aquasecurity/trivy-action`, the job's dependency scan, brings its own Trivy, with neither our version nor our checksum. Pinning outside actions and SEC-SCA-01 in a release are out of scope; default: it stays as it is.
- [not blocking] Who opens the infrastructure change, and when? This line cannot open it. The build does not need it; steps 3 to 5 of the delivery do.
- [not blocking] Scenario 1 is complete only after the infrastructure correction, a person's pointer commit and the Owner's run. Until then the line proves the order of the steps and the gate's behaviour, not the run on GitHub.
- [not blocking] The assessment of 2026-12-06 records SEC-IAC-01 with HIGH=0. The cause of the difference with today's 12 was not established; default: that dated record stays as written.
