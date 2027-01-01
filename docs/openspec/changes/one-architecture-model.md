# Notaire has one architecture model, in English, and it shows what the code does

Issue: NOTA-16 (GitHub issue #2626). Use case: CU76, architecture quality.
OpenSpec Gate 1 change, to be seeded by the build: `docs-2626-one-architecture-model`.

## Why

Notaire has two LikeC4 models of the same system: `architecture/likec4` (Spanish, 24 views) and
`docs/200-architecture/210-architecture-model` (English, 15 views). Each has its own site, specification and checks, and
both say things the code does not do. All 13 errors of the analysis (N1 to N13) were read again in today's code
(702c9aaa2): 12 were confirmed there. `notaire-testing` is not in the workspace, so N6 rests on the Owner's statement and
issue #811. A reader cannot tell which model is right, and the checks let a wrong one pass.

## What changes

- **One model**, `architecture/likec4`, in English except names the code stores in Spanish. It takes over the Mermaid
  generator, its tests, and the views `observability`, `delivery`, `securityPipeline`, `findings`, `apiRequest` and
  `loginMfa`. All 30 view ids stay. One is added, `prodKubernetes`, so there are 31.
- **The second model goes**, with its site, its build script and its npm project.
- **The model tells the truth**: N1 to N13, and the further errors listed below.
- **Numbers, pins and images are generated** from the repository, never typed. A stale value fails the check by name.
- **Five environments**, one view each, compared with their compose files or overlay.
- **Checks that fail**: a trace to nothing, an environment that differs, a closed finding. What cannot be checked is
  listed as not checked. The model is checked on every branch, whatever it touches.
- **One public site** at `/architecture/`, one documentation page in English and Spanish, and `/architecture-model/`
  as a page that leads to the same view.
- **One specification** and amended ADR-033 and ADR-027.
- **The kit pin** moves in two steps, both on the kit's `maint/1.1`. The first is on the branch: `a6437e3e629644a1ed3a3b879b4c146de45b514a`
  (approved by the Owner on 2026-12-28), whose preflight accepts one model. The second is a commit on top of it that lets the kit's own
  tests pass on a Mac inside the gate. **It does not exist yet, and the Owner has not approved it**; see "For a person before the build".

Unchanged: product behaviour, API, database. The kit changes in its own repository, as the paired change the intent foresees.

Out of scope, as the intent says: call arrows in the module views, contracts between repositories, the HTTPS runbook in
`notaire-security`, the debts of #2486, #2489 and #2490, the diagrams ADR-027 keeps in Mermaid, and new GitHub checks
for pull requests (#2001).

This change is larger than the 400-line guide. The model, its copies, the site and the kit pin depend on each other: with
only half of it, the kit's preflight or the published links fail. The build order keeps each step reviewable.

### What is wrong today, and what the model must say

| Error | Code today | Where to correct |
|---|---|---|
| N1 | `ManagementController` (407-412) calls the inbound port `manageManagements.archive`. Only `ManagementOpsAdapter` and `ManagementFinancialSummaryService` use `ManagementArchiveDebtService` | `backend.c4:349`, `views.c4:276,279` |
| N2 | `adapter/out/report/ReportService` implements `GenerateReportsUseCase` | `backend.c4`, view `pdfReport` |
| N3 | `SecurityAndCorsConfig`: token, quota, module permission, controller | `backend.c4:343` |
| N4 | The pinned kit has no factory-dashboard. Its UI is `framework/ai-sdlc/ui`, served by `aisdlc serve` | `factory.c4:8,59-75,136,139` |
| N5 | The pins are those of `workspace/modules.yaml` | `factory.c4:3-4,100`, generated |
| N6 | e2e-swing is retired (#811), not pending | `landscape.c4:218-221` |
| N7 | Both framework submodules are present and modelled | `README.md:21` |
| N8 | 40 `@Entity`, 26 of them in `business`; 26 files in `repository` | generated; `sad.md:383,995,997` |
| N9 | 4 files in the ports `document` and `workflow` import web DTOs. #2485 is closed | generated, linked to #2350; `sad.md:1112` |
| N10 | 21 domain contexts, with audit and item | generated; `sad.md:371` |
| N11 | 25 persistence, 24 web and 24 use-case contexts | generated; `sad.md:369-370` |
| N12 | The suites are in `notaire-testing`, 108 specs in the fleet facts file | moved `delivery` elements |
| N13 | The number of backend test classes is the one `repo_facts.py` counts | moved `delivery` elements |

Further errors found while planning, corrected in the same step:

- Trust zones are steps of the request (`security.c4:56-63`). They become areas of the view.
- `pdfReport` and `archiveOnHold` skip the BFF, the quota or the module permission (`views.c4:271-292`).
- `loginMfa` goes from the BFF to the MFA gate. `UserController` (227-262) calls the lockout and the MFA gate.
- The R8 baseline is 460 lines; the second model says 652. Generated.
- Missing: Promtail to Loki, the blackbox probes, Prometheus reading the collector, TLS ending in front of the proxy, and
  production on Kubernetes. The collector carries metrics and traces, not only traces.

**The debt left after #2485** is linked to the open issue #2350. Its definition of done says "No class outside `adapter/`
imports transport DTO types", which is exactly these 4 files.

### How it works

1. **Facts.** `workspace/sdlc/model_facts.py` reads the repository and prints one JSON: the counts of `repo_facts.py`,
   extended with persistence contexts, web contexts, entities (all and in `business`), repository files and application
   files that import web DTOs; the pins of `modules.yaml`; and, per environment, each service with its image.
   `generate.mjs` writes them to `architecture/likec4/src/facts.c4` as `extend … { metadata { … } }`. This was tried on
   LikeC4 1.60.0 in a scratch copy: an extension adds metadata to an element and to a deployment node, and the model stays
   valid. The Mermaid copies print that metadata in the label.
2. **Environments.** Each service is one deployment node with `metadata { service '<name>' }`, written by hand. The
   check compares the nodes the view shows with the files:

   | Environment | View | Files |
   |---|---|---|
   | Local compose | `dev` | `docker-compose.yml`, `infra/observability/docker-compose.yml` |
   | Cloud compose | `cloud` | the two above, each with its `docker-compose.cloud.yml` |
   | Production compose | `prod` | `docker-compose.prod.yml` |
   | Kubernetes staging | `staging` | `infra/deploy/kustomize/overlays/staging` |
   | Kubernetes production | `prodKubernetes` | `infra/deploy/kustomize/overlays/prod` |
3. **A release does not make the model stale.** An image on a line marked `x-release-please-version` is shown as the
   image name and "product version". The check requires its tag to equal the product version of `pom.xml`, and otherwise
   names the environment and the service. Every other image is compared in full.
4. **Absent modules.** A path under a module of `modules.yaml` whose folder is missing or empty is *not checked*. Any
   other path that does not exist is a failure. Without `infra`, environment facts are not checked, and the generator
   keeps the committed values instead of deleting them.
5. **One command.** `drift-check.mjs` loads the model once and then checks validity, copies, traces, views, facts,
   environments and findings. The kit already runs it on every branch ("architecture drift"), before any choice of
   groups, so no owner-only script and no group map changes. It runs `npm ci` when LikeC4 is not installed.
   If it cannot load the model, it fails.
6. **Not checked stays visible.** The kit hides the output of a check that passes. `drift-check.mjs` also writes its
   not-checked lines to a file, and `rewrite_preflight_github_summary.py` lists them under "skipped", as it
   already does for the GitHub checks it could not verify.
7. **Findings.** For each `#finding` the check reads `api.github.com/repos/matiaspakua/notaire/issues/<n>` without a
   token, in parallel, with a 3-second limit. Closed: failure. No answer or rate limit: not checked. A finding that is also
   `#security` publishes only "Issue #n, open".
8. **Old addresses.** `/architecture-model/` is a page of the site. A pure function reads only the hash, accepts
   `#/view/<id>/` when `<id>` is one of the known views, and returns a path built from constants. Anything else gives
   `/architecture/#/view/index/`. The page also shows a plain link, for a browser without JavaScript.

### Build order

1. **Gate 1.** Seed `docs-2626-one-architecture-model` with `workspace/sdlc/seed-openspec-change.sh` (issue 2626, CU76) and
   fill it from this record. Its delta rewrites `architecture-model` and removes `architecture-as-code`.
2. **Red.** One failing test per error N1 to N13 and per further error, each named after it, then the tests of the test
   plan. A test that passes before the correction means the error is gone or the test is wrong: write it in the execution log.
3. **Move the generator.** `generate.mjs`, `mermaid.mjs`, `mermaid.test.mjs` to `architecture/likec4/scripts`, with the
   root two levels up instead of three. Scripts `generate` and `generate:check`. Keep `mergedRelationOrder` and the finding ids
   built from `source -> target: title`: LikeC4's own relationship ids depend on the checkout path. Draw view groups as
   Mermaid subgraphs.
4. **One model in English.** Translate, then move in the elements and views that only the second model has, under the
   names already used here (`infrastructure.*`, `application.slices.*`, `outbound.*`). Correct the errors above.
5. **Facts, environments, traces, findings**, in that order, each from red to green.
6. **Remove the second model and move the pin, together.** Check out the approved commit in `framework/ai-sdlc` (it is
   already present locally), change every place that names `f02c38b`, and delete the folder, `build-architecture-model.mjs`
   and the workflow steps. `test_preflight_affected.py` asserts the old kit text and changes here.
7. **Site.** Data, page, strings in both languages, the redirect page, e2e tests.
8. **Documents.** Point every document to the model, replace typed numbers in the SAD with the generated block, amend
   ADR-033 (source, address, generated facts, what fails) and ADR-027, CHANGELOG under `[Unreleased]` without `closes #`.
9. **Regenerate**: `python3 workspace/sdlc/generate-repo-facts.py`, then `npm run generate` in `architecture/likec4`, then
   `python3 -m unittest docs.tests.test_repo_facts`.
10. **Last step of Green: archive without a commit.** In `docs/`, `openspec archive docs-2626-one-architecture-model --yes`.

### What is left to build

Steps 1 to 10 are on the branch, with the pin at `a6437e3` (last commits `07a11a514` and `f6a519299`). Do not seed, translate or archive
again. What remains is the second step of the pin. Below, *the new commit* is the one a person has staged in `framework/ai-sdlc`.

1. **Red: check the new commit by its content, before writing anything.** In `notaire`:

   ```bash
   git -C framework/ai-sdlc rev-parse HEAD && git ls-files -s framework/ai-sdlc
   git -C framework/ai-sdlc merge-base --is-ancestor a6437e3e629644a1ed3a3b879b4c146de45b514a HEAD && echo descends
   git -C framework/ai-sdlc diff --name-only a6437e3e629644a1ed3a3b879b4c146de45b514a HEAD
   git -C framework/ai-sdlc ls-tree HEAD gates/preflight_run.sh tests/test_ci_fail_closed.py verify.sh
   ```

   The two ids are equal and are not `a6437e3`, the second command prints `descends`, the third lists the three files of the table and at
   most `CHANGELOG.md` besides, and the fourth gives these contents:

   | Kit file | Content id (blob) |
   |---|---|
   | `gates/preflight_run.sh` | `6253f5e9b59cdd7703ba44b8751c1be3546a51b2` |
   | `tests/test_ci_fail_closed.py` | `875f2d6136341fe04e2a1fbd55c8653f4a1ce94d` |
   | `verify.sh` | `b8a6c0f6a6b04a3eb506ad84b439dd6367fc57a5` |

   If anything differs, stop and ask a person one question that gives the difference. Do not move the pin, edit the kit or accept other content.
2. **Red: two tests in `workspace/tests/test_aisdlc_adoption.py`.**
   - The present test of the submodule: `expected` becomes the full id of the new commit, and its comment says what the commit adds.
     It fails only until this line changes, so it is a correction and not a new failing test. Write that in the execution log.
   - New: `test_no_current_file_names_the_former_kit_pin`. It reads the staged id with `git ls-files -s`. Each of `AGENTS.md`, `README.md`,
     `CHANGELOG.md`, `ai_sdlc_framework.md`, `MULTI-TEAM-CONTRACT.md`, the specification `ai-sdlc-kit-adoption`, `docs-content.ts` and
     `modules.yaml` names its first 7 characters. No tracked file names `a6437e3`, except this test and `docs/openspec/changes/`, which is
     history. It fails until Green.
3. **Green: name the new commit.** By hand: `AGENTS.md:94`, `README.md:101,205,219`, `CHANGELOG.md:19`,
   `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md:7`, `docs/300-development/MULTI-TEAM-CONTRACT.md:11`,
   `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md:15,29`, `github-page/lib/docs-content.ts:29,115` and `workspace/modules.yaml:38`. In the
   archived change `2027-01-01-docs-2626-one-architecture-model`, which is not merged yet: the two ids of its `ai-sdlc-kit-adoption` delta,
   and one sentence on the second step in `proposal.md`, `design.md:29` and `tasks.md`.
4. **Green: regenerate, never type.** `python3 workspace/sdlc/generate-repo-facts.py`, then `npm run generate` in `architecture/likec4`. This
   updates `facts.c4`, the Mermaid copies, the block in `sad.md` and `github-page/lib/architecture-model.json`.
5. **Green: run** `python3 -m unittest docs.tests.test_repo_facts docs.tests.test_architecture_model workspace.tests.test_aisdlc_adoption
   workspace.tests.test_model_facts`, `npm run check` in `architecture/likec4`, and `tests/architecture-model.test.tsx` with Vitest in `github-page`.
   `docs.tests.test_fleet_pins_match_submodules` compares the documents with the **committed** pin, so it can fail until the factory commits.
   The kit's own tests are the gate's to run.

### Engineering rules

- **Hot path (rule 1).** The local gate. Measured today: drift check 0.1 s, `likec4 validate` 2.8 s, copies check 0.8 s.
  A single load of the model, which already reports its errors, took 0.34 s in the scratch copy. So the new check does not start
  `likec4 validate`: it should add about 1 s to a branch that today checks nothing of this, plus at most 3 s of network. Measure
  before and after with `time node architecture/likec4/scripts/drift-check.mjs`. Widening the `pages` group was rejected: it
  would run the whole site build on every backend branch. The site build loses one LikeC4 build.
- **Less code (rule 2).** These go: the second model and its npm project, `build-architecture-model.mjs`, `build:model`, the
  duplicate workflow steps, `architecture-as-code`, the factory-dashboard elements, the typed numbers in the SAD.
- **Bugs to pin (rule 3).** N1 to N13 and the further errors, one test each. The faults of the kit are pinned by the kit's own tests, which
  fail without the patch.
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so none is reserved. Tests prove them:
  1. Traces found + not checked + failed = traces in the model.
  2. What is not checked is never counted as passed.
  3. Every old view id leads to a view that exists.
  4. The redirect never leaves `/notaire/architecture/`, for any address.
  5. The same commit gives the same bytes in any folder.
  6. For each environment, services in the view = services in the files.

## Acceptance scenarios

1. WHEN the LikeC4 projects of the repository are counted THEN there is exactly one, in `architecture/likec4`, and no
   document or script points at the removed folder. Change records, archived changes and past changelog entries are history and may name it.
2. WHEN the one model is validated THEN it has no error and each of the 30 earlier view ids exists.
3. WHEN the text of the model and its README is checked THEN it is in English, except names the code stores in Spanish.
4. WHEN ADR-033 and the specifications are read THEN they name one model as the source and one specification describes it.
5. WHEN the model and the architecture document are checked against N1 to N13 THEN none of the wrong statements remains and
   each agrees with the code.
6. WHEN the security and request views are read THEN a request passes token, quota, module permission and controller in that
   order, and no trust zone is a step.
7. WHEN the observability and production views are read THEN they show Promtail to Loki, the probes, Prometheus reading the
   collector, and TLS ending in front of the proxy.
8. WHEN a count of the code or a module pin changes and the check runs before the model is regenerated THEN it fails and
   names the outdated value.
9. WHEN the view of each of the 5 environments is compared with its compose files or overlay THEN services and images are the same.
10. WHEN a service or image is added, changed or removed in one environment THEN the check fails and names the environment
    and the service.
11. WHEN the documents and the site's data are regenerated in two checkouts of the same commit THEN both give the same
    result and 0 copies are out of date.
12. WHEN an old address such as `/architecture-model/#/view/containers/` is opened THEN the same view of the one model
    appears; an unknown view leads to the start view.
13. WHEN the documentation page is opened in English and in Spanish, on a phone and on a desktop THEN every view is shown and
    opens in the interactive model.
14. WHEN a trace points to a path that does not exist THEN the check fails and names the element and the path.
15. WHEN a private module is not in the checkout THEN its traces are listed as not checked and never counted as passed.
16. WHEN a new module or package is not traced by the model THEN the check fails and names it, as today.
17. WHEN the issue of a finding is closed and the check runs with network THEN it fails and names both; without network it
    is listed as not checked.
18. WHEN a change touches only product code, an environment or a document and the local gate runs THEN the model is
    validated and its copies and traces are checked.
19. WHEN the published model and documents are read THEN an open security item gives only its issue number and state.
20. WHEN an old address altered to name another site is opened THEN the reader stays on the Notaire site.

## Test plan

Node tests are in `architecture/likec4/scripts/`. `drift-check.test.mjs`, which the kit always runs, imports the other new
test files, so none is left out of the gate. All fail before and pass after, unless marked.

- Scenario 1: `docs/tests/test_architecture_model.py::test_there_is_one_likec4_project` and `::test_nothing_points_at_the_removed_model`.
  The second does not read `framework/ai-sdlc`, which is another repository's code; the test of scenario 18 on the pages build proves
  that the kit does not use the removed folder here
- Scenario 2: `architecture/likec4/scripts/model.test.mjs::the model is valid and keeps the 30 earlier view ids`
- Scenario 3: `docs/tests/test_architecture_model.py::test_the_model_and_its_readme_are_in_english`; the allowed Spanish
  names are a list in the test, each with the file that stores it
- Scenario 4: `docs/tests/test_architecture_model.py::test_one_adr_source_and_one_specification`
- Scenario 5: `architecture/likec4/scripts/model.test.mjs::N1 …` to `N13 …` and one per further error;
  `docs/tests/test_repo_facts.py::test_the_sad_has_no_typed_count` (N8 to N11 in the SAD)
- Scenario 6: `architecture/likec4/scripts/model.test.mjs::a request passes token, quota, module permission, controller`, for
  `security` and each dynamic view with an authenticated request; `::no trust zone is a step`
- Scenario 7: `architecture/likec4/scripts/model.test.mjs::observability and production show the real wiring`
- Scenario 8: `architecture/likec4/scripts/facts.test.mjs::a stale count or pin fails by name`, for every fact;
  `workspace/tests/test_model_facts.py` for how each one is counted;
  `workspace/tests/test_aisdlc_adoption.py::test_no_current_file_names_the_former_kit_pin` for the kit pin in the documents
- Scenario 9: `architecture/likec4/scripts/environments.test.mjs::the five views match their files`
- Scenario 10: `architecture/likec4/scripts/environments.test.mjs::added, changed and removed services fail by name`, every
  combination of 5 environments and 3 changes; `::an application image behind the product version fails`
- Scenario 11: `architecture/likec4/scripts/generate.test.mjs::two folders give the same bytes`
- Scenario 12: `github-page/e2e/architecture.spec.ts::old addresses open the same view`, every old id and an unknown one;
  `github-page/tests/architecture-model.test.tsx` for the function
- Scenario 13: `github-page/e2e/architecture.spec.ts::every view is shown and opens`, English and Spanish, in the projects
  `mobile` and `desktop`, with no sideways scroll and no axe violation;
  `github-page/tests/architecture-model.test.tsx::the Spanish summary of the code page says how to change the model`
- Scenario 14: `architecture/likec4/scripts/drift-check.test.mjs::a trace to nothing names the element and the path`
- Scenario 15: `architecture/likec4/scripts/drift-check.test.mjs::an absent module is not checked`, which also checks that the three
  totals add up; `workspace/tests/test_preflight_github_checks.py::test_architecture_not_checked_is_listed_as_skipped`
- Scenario 16: `architecture/likec4/scripts/drift-check.test.mjs`, the present tests `[keeps-passing]`
- Scenario 17: `architecture/likec4/scripts/findings.test.mjs::closed fails, no network is not checked`, with a fake `fetch`: open,
  closed, 403, 404, time-out
- Scenario 18: `workspace/tests/test_preflight_affected.py::test_the_architecture_check_runs_on_every_branch` (the kit calls
  `drift-check.mjs` outside every group) and `architecture/likec4/scripts/drift-check.test.mjs::one run checks validity, copies and traces`;
  `workspace/tests/test_preflight_affected.py::test_the_pages_build_checks_and_builds_the_architecture_model`, which runs the kit's own
  choice of model in this repository
- Scenario 19: `docs/tests/test_architecture_model.py::test_open_security_items_give_number_and_state_only`, over the model,
  the site's data, both languages and the documents that embed views
- Scenario 20: `github-page/tests/architecture-model.test.tsx::the redirect never leaves the site`, over generated hostile
  addresses; `github-page/e2e/architecture.spec.ts::an altered old address stays on Notaire`

`npm run build`, `npm run build:demo` and `npm run build:architecture` come before the e2e tests. The Playwright suite is not in the
plain local gate (only with `--full` or `--all`), so the build runs `npx playwright test e2e/architecture.spec.ts` and reports it.

## Traceability

| Item | Reference |
|---|---|
| Intent and issue | NOTA-16, #2626 |
| Earlier issues | #2483 and #2531 (the two models), #2485 (closed), #2350 (the debt left), #811 |
| Findings shown | #2486, #2489, #2490, #2350, all open on 2027-01-01 |
| Use case | CU76 |
| Decisions | ADR-033 and ADR-027, amended |
| Specification | `architecture-model`; `architecture-as-code` is merged into it |
| Security requirements | T1 to T5 below, with scenarios 12, 15, 17, 19 and 20 |
| Release evidence | The preflight summary, and the Pages run after the merge |

Undo: reverting this change, which includes the kit pin, brings back both models and both sites. No data is involved.

## Decision

**Chosen:** keep `architecture/likec4` and move the second model's generator and views into it. Generated values enter as
LikeC4 metadata in one generated file, and one command that already runs on every branch checks everything.

**Not chosen:**

- *Keep the second model instead.* It has the better text, but 15 views against 24, and no traces to the code. The kit
  commit the Owner approved expects `architecture/likec4`.
- *Keep both and compare them.* Every correction would still be made twice.
- *Type the numbers and test them.* Each new test class would need a hand edit in several files.
- *Generate whole environments from compose.* Names, groups and relations would be lost. Only images are generated, and
  services are compared.
- *Put the release number of the images in the model.* Every release would make the copies stale.
- *Widen the `pages` group.* Minutes on every branch instead of about a second.
- *A static redirect for each old view.* The view is in the hash, which a server never sees.

### Settled after Green stopped (2027-01-01)

Green asked three questions. The policy did not answer them and sent them to the plan. It noted that the second and the third are for
a person, so **whoever approves this plan approves these two changes**: two corrected tests, and one more file in the write set.

1. **The kit pin: yes, to `a6437e3e629644a1ed3a3b879b4c146de45b514a`, in this change.** The Owner approved that exact commit and this
   move on 2026-12-28, so no new approval is needed. What is missing is the act: the sandbox does not let an agent write
   the submodule's git folder. A person ran the command, and this step is done.
2. **The two Red tests: correct them.** They contradict the commit the Owner approved, and not the reverse.
   - The approved `gates/preflight_run.sh` names the old folder on purpose, for projects that still have two models. Criterion 1 is
     about Notaire's documents and scripts. The kit is another repository, and only that path is skipped. No Notaire file
     names the folder today, except the two tests and the history that scenario 1 allows.
   - The approved kit runs `generate:check` in `architecture_model_generated`, written above the section the test reads. The corrected
     test runs that function instead of searching for its text, so it asks for more than before. Tried on the approved text in this
     repository: it chooses `architecture/likec4` with `generate:check`, and adds no step for a second site.
   - *Not chosen:* asking for another kit commit only to satisfy the text of a test. It needs a new approval and gives the same behaviour.
3. **`github-page/lib/i18n.ts`: yes, one line, added to the write set.** The Spanish summary of `/docs/architecture/code/` says the page
   shows the model with its flows. The page now explains how to change the model. The intent covers this documentation in both
   languages, and leaving the line would publish a wrong statement.

Two deviations of Green are accepted: `/docs/architecture/code/` stays as a short page, because its address is public; some
relations have no kind, so their lines lose a style but not their meaning.

**Two texts stay as they are** *(replaced: Green corrected both later, as the Owner asked that the text about merging say only what is true today)*. The approval of the first plan asked to reduce `docs/200-architecture/208-devsecops/README.md:357` and
`github-page/app/ai-sdlc/quality-gates/page.tsx:59`, or to record why not. They tell the reader how to merge after #2001, and say that
GitHub may *refuse* a merge; they do not say that a protection is missing. Neither shows the model. The same step is in
`CI-MERGE-GATE.md`, `SECURITY-GATES.md` and `RELEASE.md`, and the intent leaves the branch rules (#2490) out.

### Settled after Green stopped on the kit's own tests (2027-01-01)

The question: may the kit get the small fix in `kit-self-tests.patch`, and which commit is then the pin?

**The fix: yes, as a commit on the kit's `maint/1.1`, made by a person.** The intent foresees it: "Paired change in the AI SDLC kit … then
Notaire moves its pin". The earlier note that no change to the kit is left was true of the preflight and the single model; this fault
showed only when the gate ran the kit's tests, which it does only when the pin moves.

**The commit id: this plan cannot give it, and does not approve one.** The commit does not exist, and only the Owner approves a pin. The plan
fixes its content instead: a descendant of `a6437e3` with the three file contents listed in "What is left to build", and nothing else but
the kit's changelog.

What was checked while planning, on a clean clone of the kit in an agent's sandbox (Python 3.14, bash 3.2):

| Kit | Result |
|---|---|
| `a6437e3` | 839 tests, 7 failures |
| `a6437e3` with the patch | 839 tests, none fails, 12 skipped; `tests/parallel.py`: 102 of 102 modules, 37 s |
| The patch without its `verify.sh` part | 1 failure, `TEST_ENV[@]: unbound variable` |

The gate itself reported 6 failures, so its setting is not identical to this one: only its next run proves the fix there. The faults are in
the kit, not in this change: plain `mktemp` ignores `TMPDIR` on macOS, one test calls the system's old `python3`, and bash 3.2 rejects an
empty list. The kit's `main` already corrects the last two, and the first in `verify.sh`. So this is in effect a backport.

**State (2027-01-01): blocked on the Owner.** The staged kit is still `a6437e3`, and the local kit repository holds none of the three file
contents. What is left to build cannot start: Red's first step stops while that is so. The policy has no commit to give (APR-296 to
APR-299), and its review of the plan refused to approve it in this state.

The fix also goes against the Owner's comment of 2026-12-28, that no change to the kit is left in this intent. That was written before the
gate had run the kit's tests. This plan proposes the fix, and only the Owner can set that comment aside. The Owner chooses one:

1. **Accept the fix:** do the two steps of "For a person before the build". The plan then holds as it stands. It is done right when the checks of
   step 1 in "What is left to build" pass.
2. **Refuse the fix:** decide how the kit's own failing tests are resolved. The plan then changes to match, and needs a new approval.

**Not chosen:**

- *Write the id of a commit that does not exist, or let Red accept `a6437e3`.* The first is invented. With the second the gate fails as before.
- *Run the gate without containment.* It weakens every check to pass one, and the old `python3` would still fail.
- *Skip the kit's tests, or retry.* A skipped check would count as passed.
- *Correct it from Notaire.* `preflight.sh` already puts its own `mktemp` first, but the kit's tests set their own `PATH`.
- *Pin the kit's `main`.* It is the 3.x line, without the `gates/` folder that Notaire's gate calls.
- *Go back to `f02c38b`.* Its preflight opens the folder of the removed model.

## For a person before the build

**Two acts, both the Owner's: publish the kit fix, and approve its commit as the pin.** Staging the commit in step 2 is the approval. Until
then the local gate of this branch stays red. It replaces the earlier instruction to leave the kit at `a6437e3`.

1. In a separate clone of the kit, with access to `draclab/ai_sdlc`. Set `PATCH` to the full path of `kit-self-tests.patch`, in the artifacts
   of this intent (sha256 `71a555def5747009106c580b63e003c913607434cea2ed74be90fd707b60ffa5`):

   ```bash
   git clone --branch maint/1.1 https://github.com/draclab/ai_sdlc kit-nota16 && cd kit-nota16
   git switch -c fix/self-tests-on-macos && git apply "$PATCH"
   python3 tests/parallel.py
   git commit -am "fix(gates): temporary files honour TMPDIR and the self-tests run on macOS"
   ```

   The tests take under a minute and end with `102/102 modules passed`. Push the branch and merge it into `maint/1.1`, with nothing else in
   the merge except, if wanted, an entry in `CHANGELOG.md`.
2. In `notaire`, in the worktree of NOTA-16, with the full id of the commit that is now the tip of `maint/1.1`:

   ```bash
   git -C framework/ai-sdlc fetch origin maint/1.1 && git -C framework/ai-sdlc checkout <full commit id> && git add framework/ai-sdlc
   ```

   Do not commit: the factory does. Red then checks that the commit holds this fix and nothing else.

## Threats

| Threat | What could happen | What stops it |
|---|---|---|
| T1 Open redirect | An altered old address sends the reader to another site, or runs a script | Only a known id is used, and the path is built from constants. Query and remaining hash are ignored. Scenarios 12 and 20 |
| T2 Publishing a weakness | The site describes an open security item, as it does today for #2490 | `#security` findings publish number and state only, in both languages. Scenario 19 |
| T3 A false "passed" | An absent private module or no network hides an error | Three outcomes, and "not checked" in the summary. Scenarios 15 and 17 |
| T4 The network check | A link in the model makes the check call another host, or leaks a credential | The address is a constant and only the digits come from the model. No token is read or sent |
| T5 A changed kit commit | The pin brings in unreviewed code, in the very scripts that decide whether a change passes | The Owner publishes and stages the commit. Red compares the content of its three files and the list of changed files with this plan, and stops on any difference. The patch changes no check: where temporary files go, which Python a test stub uses, and how an empty list is written. No agent writes the pin or the kit |

## Write set

- `architecture/likec4/**`
- `docs/200-architecture/210-architecture-model/**`
- `docs/200-architecture/README.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md`
- `docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/204-diagrams/README.md`
- `docs/200-architecture/204-diagrams/Diagrama de Clases/README.md`
- `docs/200-architecture/206-security/README.md`
- `docs/200-architecture/207-monitoring/README.md`
- `docs/200-architecture/208-devsecops/README.md`
- `docs/200-architecture/209-deployment/README.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/300-development/306-ai-sdlc-framework/ai_sdlc_framework.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `docs/README.md`
- `docs/openspec/changes/one-architecture-model.md`
- `docs/openspec/changes/docs-2626-one-architecture-model/**`
- `docs/openspec/changes/archive/*-docs-2626-one-architecture-model/**`
- `docs/openspec/specs/architecture-model/spec.md`
- `docs/openspec/specs/architecture-as-code/spec.md`
- `docs/openspec/specs/ai-sdlc-kit-adoption/spec.md`
- `docs/tests/test_architecture_model.py`
- `docs/tests/test_repo_facts.py`
- `workspace/sdlc/repo_facts.py`
- `workspace/sdlc/model_facts.py`
- `workspace/sdlc/generate-repo-facts.py`
- `workspace/sdlc/rewrite_preflight_github_summary.py`
- `workspace/tests/test_model_facts.py`
- `workspace/tests/test_preflight_affected.py`
- `workspace/tests/test_preflight_github_checks.py`
- `workspace/tests/test_aisdlc_adoption.py`
- `workspace/modules.yaml`
- `framework/ai-sdlc`
- `AGENTS.md`
- `README.md`
- `CHANGELOG.md`
- `.github/workflows/deploy-github-page.yml`
- `.github/workflows/pages-ci.yml`
- `github-page/README.md`
- `github-page/package.json`
- `github-page/scripts/build-architecture-model.mjs`
- `github-page/scripts/build-architecture-site.mjs`
- `github-page/app/architecture-model/page.tsx`
- `github-page/app/docs/architecture/**`
- `github-page/app/ai-sdlc/quality-gates/page.tsx`
- `github-page/components/docs/ModelView.tsx`
- `github-page/components/docs/ModelRedirect.tsx`
- `github-page/lib/architecture-model.ts`
- `github-page/lib/architecture-model.json`
- `github-page/lib/docs-content.ts`
- `github-page/lib/site.ts`
- `github-page/lib/i18n.ts`
- `github-page/lib/i18n/**`
- `github-page/tests/architecture-model.test.tsx`
- `github-page/e2e/architecture.spec.ts`

`AGENTS.md` and `framework/ai-sdlc` are owner-only paths. The Owner asked for both edits on 2026-12-28, only for the pin.
The second step of the pin needs the Owner's act above. The two texts about merging were added to this list after Green corrected them.

## Open questions

- [blocking] For the Owner in person: do you accept the kit fix, and is its commit merged into `maint/1.1` and staged in `framework/ai-sdlc`
  (full id)? Or do you refuse it, and how are the kit's own failing tests then to be resolved?
- [not blocking] The threat register (`THREAT-MODEL-SYSTEM.md`) describes its open rows LD-4, LD-5 and LD-9 in full, without an issue.
  Taken as outside this intent: the model stops repeating their state and only links the register. Should they be
  reduced to an issue number and state too?
- [not blocking] `infra/docs/ENVIRONMENTS.md` still calls #2544 pending, and it is closed. The file belongs to the infrastructure
  repository, so it is not changed here.
- [not blocking] An unknown view typed directly under `/architecture/` is handled by LikeC4's own page, not by Notaire.
  Scenario 12 is read as covering `/architecture-model/`, the address that disappears.
- [not blocking] Other texts still describe how a merge is allowed, and were not corrected: `SECURITY-GATES.md:22-24`, `RELEASE.md:76-77`,
  `github-page/lib/ai-sdlc-content.ts:80,267,342`, `github-page/app/docs/engineering/page.tsx:96` with their Spanish pairs, and
  `CI-MERGE-GATE.md:33-36`, which only the Owner may change. They do not show the model. Taken as work for #2490: should they
  be corrected there?
