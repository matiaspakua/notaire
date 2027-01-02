# Notaire's build stops a new possible null failure, and only proven false alarms stay silenced

Issue: #2653 (factory intent NOTA-24). Closes #573. Use case: CU76.
OpenSpec Gate 1 change, to be seeded by the build: `fix-2653-spotbugs-null-gate`.

## Why

Someone at a notary office gets a server error when the code meets a missing value it did not expect. SpotBugs can find
that pattern (`NP_NULL_ON_SOME_PATH`, "null path" below), but no gate stops on it: the limit counts all findings
together, and the pull request gate runs SpotBugs as a warning.

**Measured first, on this base (`beb3fe87f`, Java 26, SpotBugs 4.10.5, effort Max, threshold Low). Two things differ from
the intent:**

| Run | Findings | Null paths | Classes analysed |
|-----|----------|------------|------------------|
| As the build runs it today | 657 (limit 1183) | **0** | 1170 of 1170, 0 errors, 0 missing |
| Two null paths planted in a scratch class, one of them in a nested class | 659 | 2, both found | 1172 |
| The same, with today's filter file applied | 578 | 0, both hidden | 1172 |

1. **The filter was never applied.** `backend-api/spotbugs-exclude.xml` is named only in documents. No pom and no script
   passes it to SpotBugs, so it silences nothing today. Applied as it is, it would hide null paths and about 80 other
   findings, among them every one in a nested class (`~.*\$.*`).
2. **There is no null path to fix or to justify today.** The planted ones prove that the detector works, so the zero is
   real. The list of findings to judge is empty. The spare room is 526 findings, not 3, so a new null path would pass.

## What changes

- **`backend-api/spotbugs-exclude.xml`:** all five entries go. No silenced case is left, because none is proven. A comment
  shows the form of an entry: one exact class, its method when it has one, one exact pattern, and the reason as a
  comment inside the `<Match>`.
- **`backend-api/pom.xml`:** the SpotBugs plugin reads that file (`excludeFilterFile`), so a justified entry works. The
  other patterns keep counting in the total: with an empty filter the run still gives 657.
- **`workspace/ci/enforce-quality-ratchet.py --tool spotbugs`**, which the Code Quality job of `ci.yml` already runs. In
  this order, each one a failure:
  1. *Filter, before Maven starts.* Every `<Match>` has exactly one `<Class>` and one `<Bug pattern>`, both exact names
     (no `~`, no comma list, no `code` or `category`), at most one `<Method>`, and a comment that is not empty. Any other
     element is refused (`Or`, `And`, `Not`, `Package`, …). The rule holds for every entry, because a broad entry for
     "everything" also hides null paths. `SuppressFBWarnings` anywhere in `backend-api/src/main` is refused too: it
     hides a finding with no entry. The pom must name this filter and must not narrow the analysis (`omitVisitors`,
     `visitors`, `onlyAnalyze`, `includeFilterFile`, `excludeBugsFile`, effort below Max, threshold above Low).
  2. *Complete report.* The old report is deleted before the run. The new one must exist, parse, hold 0 errors and 0
     missing classes, and cover at least as many classes as there are `.class` files in `target/classes`, more than zero.
  3. *Null paths.* Any `NP_NULL_ON_SOME_PATH` fails, whatever the total. One line for each: class, method, line (the
     `SOURCE_LINE_DEREF` one, else the first). Then how to fix it (guard the value; 400, 404 or an empty value) or how
     to justify an entry.
  4. *The total and its maximum*, as today. The maximum stays 1183.
- **`workspace/sdlc/preflight.sh`:** runs that same command **before** the stack step and the kit runner, and exits 1 when it
  fails. Not for `--fast`, `--list` or `--help`, which are not the pull request gate. It has to come first: the kit
  records "this commit passed" when it ends well, and the pre-push hook trusts that record.
- **Pages:** `CI-PREFLIGHT.md` (the `ci.yml` row, and "three report-only checks"), the DevSecOps page (job 7), and the SpotBugs
  row of `NOTAIRE-ADAPTATIONS.md`, which says the same wrong thing. `code-quality.md` is for a person, below.
- **Permanent specification** `wave9-critical-platform`, requirement "CI scanners fail the build": a null path fails apart
  from the total, in both gates.
- **`CHANGELOG.md`:** an entry under Changed, `Refs #2653`.

Unchanged: Java code, API, screens, database, `ci.yml` (it already runs the command and blocks), the kit submodule, and the
recorded maximums.

### Build order

1. Gate 1: seed `fix-2653-spotbugs-null-gate` with `workspace/sdlc/seed-openspec-change.sh` (issue 2653, CU76), fill it from
   this record, validate with `openspec validate … --strict` (in `docs/`) and `workspace/sdlc/validate-sdlc-plan.sh`.
2. Red: the tests below, in the existing test file, so no count of test files moves. Each fails for its own reason.
3. Green: script, filter, pom, then the shim. `test_gates_reset_stack.py` copies the shim into a throwaway tree: it needs
   a stand-in for the enforcer there. Look for other tests that run the shim the same way.
4. Once, recorded in the execution log (about 15 s a run): compile, run the command on the real tree, expect zero null
   paths. If the count is not zero, judge and fix each finding in its class with the smallest guard and a test named
   after it, and say that the write set grew. Then plant a null path in `target/classes` only, as this plan did, see
   the command fail and name it, and remove it. Repeat with a valid entry for it, and see it pass.
5. Pages, specification, changelog. Then `openspec archive fix-2653-spotbugs-null-gate --yes` in `docs/`, without a commit.

### Engineering rules

Complexity S, so rules 2 and 3 apply.
- **Less code:** five filter entries that never worked go. The kit still runs SpotBugs a second time as a warning
  (about 15 s); removing that is a change of the kit.
- **Bugs to pin:** the filter that nothing read; the null path that fits in the spare room.

## Acceptance scenarios

1. WHEN the check reads the delivered filter THEN it passes, and an entry without a class, without a reason, or broad enough
   to hide a null path elsewhere fails the build and is named.
2. WHEN a request that once ended in a server error for a missing value is repeated (a copy of a testimony with no
   movements, a property update with no cadastral designation) THEN it gets its defined answer and no server error.
   SpotBugs finds no other real null path on this base, so no new guard is due.
3. WHEN the pull request gate runs THEN it passes only with a fresh, complete SpotBugs report that holds zero unsuppressed
   null paths, and a failed check stops it before the kit can record a pass.
4. WHEN a new null path enters the backend and the total is below the maximum THEN the pull request gate and the release
   check fail and name its class, method and line.
5. WHEN requests that did not fail before are repeated THEN the existing backend, API contract and end-to-end tests pass
   with no expected result changed.

## Test plan

New tests go in `workspace/tests/test_quality_ratchet_ci.py`. They use small report and filter texts in a temporary folder and a
stand-in for Maven, so they take under a second and need no network.

- Scenario 1: `workspace/tests/test_quality_ratchet_ci.py::test_573_every_filter_entry_names_a_class_and_a_reason`
  (fails-then-passes). Covers the delivered file and each refused form: no class, no reason, an empty reason, a pattern
  of names, a comma list, no pattern, `code="NP"`, `Or`.
- Scenario 1: `workspace/tests/test_quality_ratchet_ci.py::test_573_the_build_reads_the_filter_and_does_not_narrow_the_analysis`
  (fails-then-passes). Covers the pom and `SuppressFBWarnings`.
- Scenario 2: `backend-api/src/test/java/com/licensis/notaire/integration/CopyControllerTest.java::shouldCreateCopyWhenTestimonyHasNoMovements`
  and `backend-api/src/test/java/com/licensis/notaire/integration/PropertyRequestValidationIntegrationTest.java::updateRequiresCadastralDesignation`
  `[keeps-passing]`: nothing fails on this base that could fail first.
- Scenario 3: `workspace/tests/test_quality_ratchet_ci.py::test_an_incomplete_or_old_report_never_passes` (fails-then-passes).
  Covers a missing, cut, old, or empty report, one with errors or missing classes, and one with fewer classes than compiled.
- Scenario 3: `workspace/tests/test_quality_ratchet_ci.py::test_preflight_stops_on_a_null_path_before_the_kit_records_a_pass`
  (fails-then-passes). Runs the shim in a throwaway tree with a failing stand-in: exit 1 and the kit never called; with a
  passing one, the kit is called; `--fast` does not run it.
- Scenario 4: `workspace/tests/test_quality_ratchet_ci.py::test_573_a_null_path_fails_below_the_maximum_and_names_its_place`
  (fails-then-passes). One case in a class, one in a nested class. It also checks the help in the message, that another
  null pattern only counts in the total, and that the Code Quality job runs this command without `|| true` or
  `continue-on-error`.
- Scenario 5: the existing suites `[keeps-passing]`, run by the factory's gates (`test`, and `e2e` on the full system in
  Docker). No Java file changes.

## Traceability

#2653, #573 and CU76 → scenarios 1 to 5 → the tests above → one pull request with `Closes #573` → Code Quality job on the next
version tag. Undo: revert that pull request; no stored data changes.

## Decision

**Chosen:** one command for both gates, an empty filter that the build really reads, and a strict form for every entry.
- *Keep the four broad entries and wire the file:* refused. It would hide about 80 findings that count today, and every null
  path in a nested class.
- *Delete the filter:* refused. The next proven false alarm would have no place, and the intent asks for a checked one.
- *Make the kit's own SpotBugs step block:* refused here. The kit is a submodule with its own repository and adopters.
- *Use `spotbugs:check` with a second filter for this pattern:* refused. It means a second analysis, and it does not prove that
  the report is complete or that an entry has a reason.

No ADR: this applies ADR-012 (checks block every change) and the limit of #566, and adds no component or contract.

## Threats

- *Someone silences a real null path to get a green gate.* An entry needs an exact class, an exact pattern and a written
  reason, so it is one visible line in review. The check cannot judge whether the reason is true: a reviewer does.
- *A tool that did not run looks like "no findings".* The old report is deleted, and an incomplete one fails.
- *The pre-push hook trusts a recorded pass.* The check runs before the kit, so a failure records nothing.

## For a person before the build

`.claude/rules/code-quality.md` is closed to agents, and the intent asks to correct it. Nothing in the build or its tests
waits for it. Replace everything from the line `### Configuration` under `## SpotBugs - Bug Detection` to the line before
`## Trivy - Security Scanning` with:

````markdown
### Configuration

The plugin is configured in `backend-api/pom.xml` and reads `backend-api/spotbugs-exclude.xml`. Each entry there names one
exact class, its method when it has one, one exact pattern, and the reason as a comment inside the `<Match>`.

### What blocks

`python3 workspace/ci/enforce-quality-ratchet.py --tool spotbugs` runs in `preflight.sh` and in the Code Quality job of
`ci.yml` (version tags, #2001). It fails on:

- a filter entry without a class or a reason, or an incomplete report
- any unsuppressed `NP_NULL_ON_SOME_PATH`, whatever the total (#573)
- more findings than `spotbugs_max_bug_instances` in `workspace/ci/quality-ratchet-baseline.json` (#566)

The message names the class, method and line. Fix the path, or add an entry with its reason.
The report is `backend-api/target/spotbugsXml.xml`. Plain `mvn` builds skip SpotBugs (`skipSpotBugs`).

````

## Write set

- `workspace/ci/enforce-quality-ratchet.py`
- `workspace/sdlc/preflight.sh`
- `workspace/tests/test_quality_ratchet_ci.py`
- `workspace/tests/test_gates_reset_stack.py`
- `backend-api/spotbugs-exclude.xml`
- `backend-api/pom.xml`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/200-architecture/208-devsecops/README.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/openspec/specs/wave9-critical-platform/spec.md`
- `docs/openspec/changes/spotbugs-stops-new-null-paths.md`
- `docs/openspec/changes/fix-2653-spotbugs-null-gate/**`
- `docs/openspec/changes/archive/*-fix-2653-spotbugs-null-gate/**`
- `CHANGELOG.md`
- `.claude/rules/code-quality.md` (a person only)

## Open questions

- [not blocking] Issues 503, 573 and 880 could not be read here (no GitHub login). That the two tests of scenario 2 cover the
  failures of 503 and 880 is taken from the intent's words and the tests' names.
- [not blocking] The repository has no `docs/INVARIANTS.md`; what must hold is stated here and in the specification.

## For a later intent

- Let an adopter of the kit replace its SpotBugs step, so the gate analyses once.
- Lower the SpotBugs maximum from 1183 to the measured 657 (out of scope here).
