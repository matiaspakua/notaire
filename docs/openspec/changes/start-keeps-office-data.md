# Starting or recovering Notaire keeps the office's data; erasing it is a separate, explicit act

Issue: #2612 (factory intent NOTA-2). Use case: CU77 – Operations Monitoring and Incident Management; also CU76, the
development stack and its gates. OpenSpec Gate 1 change, to be seeded by the build: `fix-2612-start-keeps-office-data`.
Second record, for the runbooks: `.aisdlc/changes/recovery-keeps-office-data.md` in `matiaspakua/infrastructure`.

## Why

`workspace/stack/start.sh:202` runs `down --volumes` on every start and hides its errors. Development and production compose
use the same container names and, when production lives in a folder named `notaire`, the same project and volume
(`notaire_postgres_data`). So the development start script, run on an office's machine, erases the office's database. The runbooks, the deployment guide and the installation manual
send people to that script or to `down -v`. (#2612)

## What changes

- `start.sh` keeps the data. `--reset` is the only option of a stack script that erases it. The output says whether the
  data was kept, created or erased, and names the volume. This holds through `start-all.sh` and `.cursor/start.sh` too.
- Before it changes anything, `start.sh` finds out whose data is there. It refuses production, and names the production
  command. It refuses data it cannot identify. `stop.sh` refuses production too.
- A password that cannot open the kept data gives a clear failure that says so.
- The two gates that need an empty database ask for `--reset` themselves.
- The deployment guide, the deployment plan, the setup guide, the Docker startup guide and the process guide no longer
  erase data as a step to stop, recover or roll back. The installation manual sends an office to the production section: its
  link is `../../../200-architecture/209-deployment/README.md#production-deployment-docker-composeprodyml`, with the anchor, because the first start
  command of the whole page is the development one. The manual's list no longer names `workspace/stack/start.sh`.
- **Kubernetes.** The section "Staging deployment" of `docs/200-architecture/209-deployment/README.md` opens with a warning, before its link to the
  steps: a restart of the database's pod loses the database (#2489), so this installation must not hold an office's data. In
  `docs/300-development/DEPLOYMENT-PLAN.md`, line 21, a link to that section replaces the full deploy command, which also applied the placeholder
  Secret. The infrastructure record puts the same warning in `deploy/kustomize/README.md`, `docs/OPERATION.md` and `docs/ENVIRONMENTS.md`.
- `docker-compose.prod.yml` gains one empty marker volume. Project, container and data volume names do not change.

Unchanged: the application, API, screens, schema and migrations; the health wait of #2550; production's documented command.
Out of scope: backup (#256), Kubernetes storage (#2489), renaming production, a scripted way to erase production.

### Who owns the data: the rule

One new library, `workspace/stack/installation.sh`, answers this for project `P`, the one the script works on
(`notaire` unless the shell says otherwise). `Q` is any other project that Compose would take in this checkout, where production may
live: see below. The first row that matches wins.

| # | Evidence | Start | Reset | Stop |
|---|---|---|---|---|
| a | A Docker query fails | refuse | refuse | refuse |
| b | **Production.** The volume `P_production_marker` exists; or `COMPOSE_FILE` names the production file; or a container, running or stopped, says production and is of project `P`, mounts `P_postgres_data`, or holds one of the configured container names | refuse | refuse | refuse |
| b2 | **Production of this checkout under another project name.** For a project `Q`: the volume `Q_production_marker` exists; or a container that says production is of project `Q` or mounts `Q_postgres_data`; or `Q_postgres_data` exists without the development label | refuse | refuse | allow |
| c | `P_postgres_data` does not exist | create | nothing to erase, create | allow |
| d | **Development.** `P_postgres_data` carries the label `notaire.installation=development` | keep | erase | allow |
| e | **Probably development.** No label, but a development container, as defined below, mounts the volume, or `P_development_marker` exists | keep | refuse | allow |
| f | **Unknown.** No label and none of the evidence of row e. Any other container that mounts the volume, a backup container for example, is not evidence | refuse | refuse | allow |

"Says production" means the label `environment=production`, or a Compose config-file label that names
`docker-compose.prod.yml`. "A development container" needs both: the Compose project label is `P`, **and** the Compose config-file label
lists a file named `docker-compose.yml`. A container without one of the two says nothing about the volume. Every query is `docker ps -a`, `docker inspect` or `docker volume`; an error is row a, never "none".

- **The projects `Q`.** `docker-compose.prod.yml` has no `name:`, so Compose takes production's project from `COMPOSE_PROJECT_NAME` in
  `.env`, or else from the folder: `notaire-0.12.0` gives `notaire-0120`. `start.sh` works on `notaire`, so without row b2 it would
  see nothing there and build a development stack beside the office's. The library checks both names, when they differ from
  `P`. It reads `.env` as text and never runs it. It makes the folder name as Compose does (lower case, only `a-z0-9_-`, no
  leading `_` or `-`), from the path as typed and with links resolved. The refusal names the volume it found.
- **Intentional parallel stacks keep working.** A stack is one when the shell sets `COMPOSE_PROJECT_NAME` to something other than `notaire`
  (`notaire_alt`), or when the checkout is a linked git worktree. For these, and only these, the **last** condition of row b2 does not
  count: an unlabelled `Q_postgres_data` there is normally an older development volume. The marker and the production
  containers still refuse. A parallel stack has its own volumes, so neither start nor reset can reach those of `Q`.
- **Who writes the label.** In row c, `start.sh` creates the volume itself, with the development label and Compose's own
  `project` and `volume` labels, before `compose up`. A label cannot be added later, so it says who created the data.
- **Older development installations** have no label: they are row e while their containers exist. In row e `start.sh` and
  `stop.sh` create `P_development_marker`, so the next start still works after `stop.sh`. The marker never allows a reset.
- **Production** gets `P_production_marker` from its compose file, mounted read-only and empty in the `postgres` service. It
  survives `down`, and wins over the label when an office began with the development script and then moved to production.
- **Production of today, reduced to its data volume**, has no label and no marker: row f, or row b2 in a folder with another name.
  Nothing touches it.
- **Never add `labels:` to `postgres_data` in a compose file.** Read in the source of Compose v5.8.1: when the volume's
  definition no longer matches its stored hash, Compose asks "Recreate (data will be lost)?", and `-y` accepts. A volume
  without a stored hash, as `start.sh` creates it, is left alone. `pgadmin_data` alone is not evidence: an office
  that once ran the old script has it too.

### `start.sh`, in order

1. Read all options. An unknown one exits non-zero here, before Docker and before any file is written.
2. Identify. This moves **before** `ensure-*.sh`, because those write `.env`. A refusal prints the reason, that nothing was
   changed, and `docker compose -f docker-compose.prod.yml --env-file .env up -d --build`.
3. `.env`, Docker checks and build, as today.
4. With `--reset`: identify again (the build takes minutes), then `down` **without** `--volumes` and without hiding its error,
   then `docker volume rm`, without force, of `P_postgres_data` and `P_pgadmin_data` only. Print each name. If one
   fails, exit non-zero. Without `--reset`: no `down` at all; `up` recreates what changed.
5. Create the volume if it is missing. Say kept, created or erased, with its name. Then `up`, as today.
6. Wait for Postgres with `pg_isready`. Then try the password once, over the container's network address:
   `exec -T postgres sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h "$(hostname -i)" …'`. Today's check uses the local socket,
   which the image trusts, so it cannot see a wrong password. The failure says: the configured credentials cannot open
   the data in volume X; the data was kept; put back the credentials it was created with. It never mentions the reset.
7. Backend wait as today. Its failure also says that the data was kept.

`stop.sh` takes the same default project name (today it uses the folder name, so in a worktree it stops another
project), refuses any argument, and refuses production. `native.sh` never erased data; it now says kept or created. `.cursor/start.sh`
uses the library with its own project name (its folder), so that an existing cloud volume stays in use.

### The gates that need an empty database

`run_pipeline.sh` and `preflight.sh` are shims to `framework/ai-sdlc`, which calls `start.sh` without options. That repository is
not part of this intent. Both shims call one new helper, `workspace/sdlc/empty_stack.sh`, before the kit:

- `run_pipeline.sh`: unless `--fast`, `--fix` or help, or Docker is down (the kit reports that phase as skipped).
- `preflight.sh`: only with `--full` or `--all`, when `preflight_affected.py` selects `stack` or `all`, and :8080 or :3000 does not answer.
  A stack that already answers is not reset, as today. It uses `--no-admin` and the rate limit the kit exports.
- The helper takes `stack_lock.sh`, borrows `.env` from the main checkout if there is none (as the kit does), runs `start.sh --reset`, and
  releases the lock. If the reset is refused, the shim stops non-zero before the kit runs.

The kit then starts the stack again, which now keeps the fresh database.

The kit's smoke test runs a bare `docker compose up -d`, so it leaves the data volume of the project `Q` behind, without a label. In a
clone whose folder is not named `notaire`, row b2 would then refuse the next gate. So on every run of `preflight.sh` that selects this
test, the helper first creates that volume with the development label, if it does not exist. It never touches one that exists.

### Everything that removes volumes or relies on an empty database

| Place | Today | After |
|---|---|---|
| `workspace/stack/start.sh` | erases on every start | only `--reset` |
| `workspace/stack/start-all.sh` | passes options on, stops on failure | same; header comment names `--reset` |
| `workspace/stack/stop.sh` | keeps data, wrong project in a worktree, no production check | corrected |
| `workspace/stack/native.sh`, `.cursor/start.sh` | keep data, do not say so | say so; the second also refuses production |
| `workspace/sdlc/run_pipeline.sh`, `preflight.sh` | rely on the erasing start | ask for the reset |
| kit `gates/preflight_run.sh` smoke test | `down` without volumes, removes the four containers by name | not changed here; see open questions |
| `infra/tests/resilience_docker.py` | removes its own throwaway volume | same, on the allow-list of the script test |

### Build order

1. **Gate 1.** Seed the change with `workspace/sdlc/seed-openspec-change.sh` (issue 2612, CU77) and fill it from both records. Its
   delta adds the capability `installation-data-safety` and changes `compose-project-name-worktree` (`stop.sh`). Validate with
   `openspec validate fix-2612-start-keeps-office-data --strict` in `docs/` and `workspace/sdlc/validate-sdlc-plan.sh`.
2. **Red.** The tests of the test plan. Each one fails for the reason its scenario names. They are on the branch; Red makes the corrections named
   after the test plan. Before Red runs, a person adds `python3 tests/test_incident_runbook.py` to `verify.sh` in infrastructure, after line 31;
   it is still missing, no agent may write that file, and without it Red's gate fails again. The infrastructure record has the exact place.
3. **Green, scripts first:** `installation.sh`, `start.sh`, `stop.sh`, the other scripts, `docker-compose.prod.yml`, the gate helper.
4. **Green, documents:** the guides, the manual, ADR-042 with its index, SR-21 in the three threat model files, both
   deployment models (`npm run generate` in `docs/200-architecture/210-architecture-model`), CU76, CU77, the changelog.
5. **Infrastructure**, by its own record. Copy its changed files into `notaire/infra/` to test them against the production compose file.
   Notaire's own tests must also pass with the version of `infra` that is pinned today, because Notaire merges first.
6. **Counts.** `python3 workspace/sdlc/generate-repo-facts.py`, then `python3 -m unittest docs.tests.test_repo_facts`, at the end of every stage
   that changes files.
7. **Last step.** `openspec archive fix-2612-start-keeps-office-data --yes` in `docs/`. No commit.

### Delivery, by a person

1. Merge Notaire's pull request first: the start script must be safe before the runbooks change.
2. Merge the infrastructure pull request with a **merge commit**; the Owner creates its `infra-v*` tag.
3. One more Notaire commit pins it: the pointer (`git update-index --cacheinfo "160000,<sha>,infra"`), the SHA and tag in `AGENTS.md`, and the
   tag in `README.md`, `docs/300-development/MULTI-TEAM-CONTRACT.md` and `github-page/lib/docs-content.ts`. `docs/tests/test_fleet_pins_match_submodules.py` finds a forgotten one.
4. The release note repeats the changelog's warning: **on an office's installation, never run `start.sh` of an older version.**
5. On each developer or gate machine whose development volume predates this change, erase it once by hand, as the setup guide
   says. Until then the reset, and so the two gates, refuse on that machine.

### Engineering rules

- **Hot path (rule 1):** none. The start does a few short Docker queries more, and one `down` less.
- **Less code (rule 2):** the `down --volumes` step and the socket check go, and so do the second and third copies of the rollback steps: the
  deployment plan and the Docker guide point to the deployment guide. The change adds more than it removes; the checks are new.
- **Bugs to pin (rule 3):** the start erases data; its password check cannot fail; `stop.sh` aims at another project in a worktree;
  the rollback erases production. Each gets a test named after it.
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so no number is reserved. They are stated here and in ADR-042:
  1. No stack script removes a volume without `--reset`.
  2. A reset removes only volumes of its own project, and only when the data volume carries the development label and
     nothing says production.
  3. A refusal changes nothing: no container, no volume, no `.env`.
  4. A Docker error is never read as "no installation".
  The cases are finite: the test runs every combination of evidence with start, reset and stop.

## Acceptance scenarios

1. WHEN data exists and the stack starts with any option except `--reset`, or through `start-all.sh` THEN no volume is removed AND the output says the data was kept.
2. WHEN a record is saved in a development installation and the stack is stopped and started again THEN the record is still there.
3. WHEN the development start script runs on a production installation THEN it changes nothing, exits non-zero AND names the production command.
4. WHEN the configured credentials cannot open the existing data and the stack starts THEN it fails with a message that says so, keeps the data AND does not suggest a reset.
5. WHEN the reset runs on a development installation THEN only that installation's volumes are removed, the output names them AND the stack starts empty.
6. WHEN the start script gets an unknown or mistyped option THEN it exits non-zero AND starts, stops and removes nothing.
7. WHEN the reset runs on a production installation that is running, stopped or reduced to its data volume THEN it refuses, exits non-zero AND stops or removes nothing.
8. WHEN the reset runs and the data's installation cannot be identified, or Docker does not answer the check THEN it refuses, says why AND removes nothing.
9. WHEN the document test runs over the current operating documents of notaire and infrastructure THEN no step to start, stop, recover, roll back or free disk space deletes a volume.
10. WHEN an operator reads in the Kubernetes documents how to deploy THEN they say before the command that a pod restart loses the database.
11. WHEN Postgres is stopped in a production compose installation and the operator follows the runbook THEN Postgres is back with the same data AND health is confirmed through the proxy port.
12. WHEN the backend is unhealthy in a production compose installation and the operator follows the runbook THEN every step can be run without an unpublished port or the development start script.
13. WHEN a production operator follows the recovery checklist and the BackendDown, TargetDown and HostDiskLow alerts THEN no step needs an unpublished port, the start script or a volume removal.
14. WHEN an office follows the installation manual to the start command THEN that command is the production one.
15. WHEN a gate that needs an empty database runs THEN it asks for the reset explicitly AND passes as before.
16. WHEN any other script that removes volumes runs THEN it reaches only the throwaway project it created.

## Test plan

The script tests use a fake `docker` on `PATH` that keeps containers and volumes in a file and records every call. The two tests
with a real Docker use a throwaway project, free ports and their own container names; the pinned Nginx image stands in for the
backend and the frontend. Without Docker they are skipped by name on a developer's machine and **fail** in CI, so a skip is never a pass.

| Scenario | Test |
|---|---|
| Scenario 1 | `workspace/tests/test_stack_installation.py`: every option, and `start-all.sh`; no removal, output says kept and names the volume. Real Docker: `workspace/tests/test_stack_data_lifecycle.py` |
| Scenario 2 | `workspace/tests/test_stack_data_lifecycle.py`: write a row, `stop.sh`, `start.sh`, read the row |
| Scenario 3 | `workspace/tests/test_stack_installation.py`: production running, stopped, volume only, in the folder `notaire` **and in another folder** (list below); a foreign container that mounts the volume; no changing call, `.env` byte for byte the same |
| Scenario 4 | `workspace/tests/test_stack_data_lifecycle.py`: start again with another password; message, data still there, the word reset absent |
| Scenario 5 | `workspace/tests/test_stack_data_lifecycle.py`: the row is gone, a neighbour project's volume is not, both names printed |
| Scenario 6 | `workspace/tests/test_stack_installation.py`: `--rest`, `--reset-all`, `--reset` with an unknown option; no Docker call |
| Scenario 7 | `workspace/tests/test_stack_installation.py`: the full evidence table, production rows, a development label with a production marker included; production **in another folder** (list below); a foreign container that mounts the volume |
| Scenario 8 | `workspace/tests/test_stack_installation.py`: rows a, e and f; each Docker query fails in turn, also between the build and the erasing; a foreign container on an unlabelled volume is row f |
| Scenario 9 | `docs/tests/test_operating_documents.py` here; `tests/test_incident_runbook.py` in infrastructure |
| Scenario 10 | `docs/tests/test_operating_documents.py`: every current page of this repository that shows `kubectl apply` or `kustomize build` of an overlay, found by the command, warns before the first of either; `DEPLOYMENT-PLAN.md` links to the section of `209-deployment/README.md` that warns. `tests/test_incident_runbook.py` in infrastructure: the same rule, which finds `deploy/kustomize/README.md`, `docs/OPERATION.md` and `docs/ENVIRONMENTS.md` today |
| Scenario 11 | `tests/test_production_recovery.py` in infrastructure: runs the runbook's own commands on a throwaway production project; every command must exit 0, and the waits are the runbook's own (`up -d --wait` with a limit, then a health check that repeats with a limit) |
| Scenario 12 | `tests/test_production_recovery.py` in infrastructure: with the backend stopped, the runbook's first step, the health curl, **must fail** with exit 22; **every later step must exit 0**; the waits are the runbook's own. `tests/test_incident_runbook.py` there: no unpublished port, no start script |
| Scenario 13 | `tests/test_incident_runbook.py` in infrastructure |
| Scenario 14 | `docs/tests/test_operating_documents.py`: the manual's link to the deployment guide **has an anchor**; the test finds the heading of that anchor and reads **only that section**, up to the next heading of the same or a higher level; the first start command there is the production one |
| Scenario 15 | `workspace/tests/test_gates_reset_stack.py`: both shims with a stub kit; reset once and before the kit, not with `--fast`, `--fix` or a stack that answers; a refusal stops the shim |
| Scenario 16 | `workspace/tests/test_volume_removal_is_scoped.py`: scans every tracked script; the allow-list holds `start.sh` and throwaway tests that name their own project |

Scenarios 3 and 7 both run these cases, each with start and with reset. Each must refuse, exit non-zero, name the production
command, and make no changing call:

| Case | Installation | Row |
|---|---|---|
| Another folder, running | checkout `notaire-0.12.0`, production containers up in `notaire-0120`, with and without the marker | b |
| Another folder, stopped | the same containers, exited, with and without the marker | b |
| Another folder, volumes only, with the marker | `notaire-0120_postgres_data` and `notaire-0120_production_marker`, no container | b2 |
| Another folder, volumes only, without the marker | `notaire-0120_postgres_data` alone, no label | b2 |
| Project named in `.env` | `COMPOSE_PROJECT_NAME=office` in `.env`; the four cases above for `office` | b, b2 |
| Foreign container | `notaire_postgres_data` without label, mounted by a backup container: with no Compose labels; with project `notaire` but another config file; with `docker-compose.yml` but another project | f |

The same test proves the other side, for scenarios 1 and 5: with an unlabelled volume of the folder's project, `COMPOSE_PROJECT_NAME=notaire_alt` and
a linked git worktree still start, and reset only their own volumes; with a production marker there, both refuse.
`test_stack_data_lifecycle.py` asks the real Compose for the project name of several folder names and compares it with the library's.
`test_gates_reset_stack.py` runs the full preflight twice in a clone with another folder name; the second run is not refused.

The document test reads every tracked Markdown file except the archives, change records, plan fragments and the changelog. One
heading of one file may delete a volume: "Erase a development installation" in the setup guide. The test fails if that heading
appears anywhere else.

### Corrections for Red

The tests are on the branch. Red corrects these points in them and keeps the rest:

1. **Scenario 14**, `test_installation_manual_reaches_the_production_start_command` in `docs/tests/test_operating_documents.py`: its pattern rejects a link with
   an anchor, and it takes the first start command of the whole page, which in the deployment guide is `bash workspace/stack/start.sh`. It
   must take the manual's first link to a `README.md`, require an anchor, turn the guide's headings into anchors as GitHub does (lower case,
   punctuation removed, spaces to hyphens), and read only the section that matches. No anchor, or no such heading, is a failure; it
   never falls back to the whole page. It also checks that the manual itself does not name `workspace/stack/start.sh`.
2. **Scenario 12**, `tests/test_production_recovery.py` in infrastructure: the first health check is expected to fail; every later step must succeed.
3. **Scenarios 11 and 12**, the same file: the wait is in the runbook's steps, with a limit, and the test follows it.

The infrastructure record has the steps and the detail of points 2 and 3.

For scenario 10 the same pages are searched for `kubectl apply`, or for `kustomize build` with a path under `overlays/` as its
argument. There is no list of pages, so a new page with such a command is checked from its first day. Once the deployment plan links instead, no page here
matches. So that the test still proves something, it first runs its search and its rule on small sample pages: with the
warning before, after and missing, for each of the two commands. `.claude/` is left out: `skills/devops/SKILL.md` has a generic
`kubectl apply -f k8s/` for agents, it is not a page for operators, and no agent may change it.

`test_start_sh_health_wait.py` (#2550) and `infra/tests/test_dev_stack_isolation.py` must still pass unchanged.

## Traceability

- Issue #2612 → CU77 and CU76 → change `fix-2612-start-keeps-office-data` → specification `installation-data-safety` → scenarios 1 to 16 →
  the tests above → the two pull requests → changelog and release note.
- Decision: ADR-042. Threat: SR-21, proved by `workspace/tests/test_stack_installation.py`.
- Related, not changed: #1044 (production compose), #288 (runbook), #2550 (health wait), #256, #2489.

## Decision

Ownership is read from Docker itself: a label that only `start.sh` can put on the data volume when it creates it, a marker
volume from the production compose file, and the containers. Whatever is not clearly development is not erased.

| Not chosen | Why |
|---|---|
| `name: notaire` in `docker-compose.prod.yml` | renames the production of every office in another folder, which would then start empty |
| A confirmation prompt | gates cannot answer it, and people answer yes |
| Another project or volume name for development or production | the scope forbids renaming production, and a renamed development would lose sight of its data |
| `labels:` on the volume in the compose files | makes Compose offer to recreate volumes that hold data |
| A file in the checkout, or `ENVIRONMENT` in `.env` | a second checkout or a copied `.env` does not say whose the volume is |
| Treat an unlabelled volume as development | every production volume of today is unlabelled |
| An option to adopt or force | it would be a second way to erase |
| Change the kit, or pass a hidden variable through it | another repository; and the reset would no longer be asked for in plain sight |

## Threats

| Threat | What stops it | Proof |
|---|---|---|
| Someone with a shell on the office's server erases its records with the start script or the reset (SR-21) | production evidence wins over everything; doubt refuses | scenarios 3, 7 and 8 |
| Production is started while a reset is building | identification again just before the erasing; `docker volume rm` without force fails on a volume in use | scenario 8 |
| A failed Docker query looks like "no production here" | an error is row a, never an empty answer | scenario 8 |
| The password check exposes the password | it is read inside the container, never a host argument or in the output | scenario 4 checks the output |
| A gate machine that also holds an office's data | the gate asks for the reset, which refuses, and stops before the kit removes containers by name | scenario 15 |

What remains: whoever controls Docker on the machine can always delete a volume by hand. If the office began with the new
development script, moved to production, and someone then deleted the marker volume and the containers by hand, the data looks like development.
Two cases of row b2 also remain. In both, a second, empty stack may start, but the office's volume is not touched. First, a production of today,
down and without its marker, beside a deliberate `COMPOSE_PROJECT_NAME` or in a linked worktree; the marker closes this at production's next `up`.
Second, a production that is down and lives in another checkout than the script's: nothing here gives its name.

## Write set

- `workspace/stack/installation.sh`
- `workspace/stack/start.sh`
- `workspace/stack/start-all.sh`
- `workspace/stack/stop.sh`
- `workspace/stack/native.sh`
- `workspace/sdlc/empty_stack.sh`
- `workspace/sdlc/run_pipeline.sh`
- `workspace/sdlc/preflight.sh`
- `.cursor/start.sh`
- `docker-compose.prod.yml`
- `workspace/tests/test_stack_installation.py`
- `workspace/tests/test_stack_data_lifecycle.py`
- `workspace/tests/test_gates_reset_stack.py`
- `workspace/tests/test_volume_removal_is_scoped.py`
- `workspace/tests/_fake_docker.py`
- `workspace/tests/test_cloud_start_actuator.py`
- `docs/tests/test_operating_documents.py`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/208-devsecops/DOCKER-STARTUP-GUIDE.md`
- `docs/300-development/301-setup/README.md`
- `docs/300-development/DEPLOYMENT-PLAN.md`
- `docs/300-development/CI-PREFLIGHT.md`
- `docs/100-business/105-manuals/A_Manual de Instalación/Manual de Instalacion.md`
- `docs/openspec/NOTAIRE-ADAPTATIONS.md`
- `docs/openspec/specs/installation-data-safety/spec.md`
- `docs/openspec/specs/compose-project-name-worktree/spec.md`
- `docs/openspec/changes/start-keeps-office-data.md`
- `docs/openspec/changes/fix-2612-start-keeps-office-data/**`
- `docs/openspec/changes/archive/*-fix-2612-start-keeps-office-data/**`
- `docs/100-business/102-use-cases/CU76*.md`
- `docs/100-business/102-use-cases/CU77*.md`
- `docs/200-architecture/202-ADR/ADR-042-installation-data-ownership.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/206-security/threat-model/system.stride.yml`
- `docs/200-architecture/206-security/threat-model/notaire-system.threat-dragon.json`
- `docs/200-architecture/210-architecture-model/src/deployment.c4`
- `docs/200-architecture/210-architecture-model/generated/**`
- `architecture/likec4/src/deployment.c4`
- `github-page/lib/architecture-model.json`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `CHANGELOG.md`
- `README.md`
- `infra`
- `infra/**`
- `AGENTS.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`

## Open questions

- [not blocking] A development volume created before this change cannot be told from an office's, so the reset refuses it. This plan
  assumes that a person erases it once on each developer and gate machine, rather than letting the script guess. The
  same holds for an ordinary clone in a folder with another name where someone once ran a bare `docker compose up`: row b2 refuses there.
- [not blocking] The full preflight of `framework/ai-sdlc` removes the four containers by name, production ones included. The gate helper stops
  first when the stack is down. The correction belongs to that repository and needs an issue there.
- [not blocking] The Plan stage could not reach Docker. The behaviour of Compose was read in its source, and the trust of the Postgres
  image on the local socket comes from the script and from general knowledge. Scenarios 1, 2, 4 and 5 prove both on a real Docker.
- [not blocking] The tests with a real Docker need it in the build's environment. Where it is missing, CI is the first place that proves them.
- [not blocking] The next production `up` after the update recreates the Postgres container once, because its definition gains the
  marker. The data volume is the same. The changelog says so.
- [not blocking] `.claude/skills/devops/SKILL.md`, line 188, shows a generic `kubectl apply -f k8s/` without a warning. No agent may change that
  folder, so the test of scenario 10 leaves it out by name. A person may want to add the warning there.
- [not blocking] ADR-042 and SR-21 are the next free numbers at this base. If another change takes one first, use the next.
