# The four Kubernetes services run without root, on a read-only file system and with no extra privileges

Issue: #2641 (factory intent NOTA-22). Use case: CU77 – Operations Monitoring and Incident Management.
OpenSpec Gate 1 change, to be seeded by the build: `feat-2641-services-run-without-root`.
The full plan is the infrastructure record, `.aisdlc/changes/services-run-without-root.md` in
`matiaspakua/infrastructure`. This record holds only what changes in Notaire.

## Why

The Kubernetes manifests that Notaire uses through `infra` start its four services with the user and privileges of their
images. Trivy 0.75.0 reports 12 HIGH findings on them. The infrastructure repository corrects the manifests. Notaire has to
use that version, and its specification, deployment guide, architecture model and threat model have to say what now holds.
An operator who updates without a copy loses the database, because it is on temporary storage, so the changelog must warn.

## What changes

- The specification `staging-deploy-manifests` gains requirements for the five restrictions, the declared writable places,
  the lasting volume and its undo, and the cluster check.
- ADR-039 records the decision, with its options and consequences.
- The deployment guide names user and writable places of each service, and points to the operation page of `infra` for
  the update, the copy and the undo. It does not repeat the steps.
- Both architecture models describe the four pods as they now run, and the diagrams are generated again.
- The threat model gains SR-19, takeover of a service's container.
- `infra` points to the new version, and the changelog tells operators to copy the database before updating.

Unchanged: the backend, the frontend, their images, the API, the schema and its migrations, the production compose. Out of
scope: the list in the infrastructure record.

### Build order

1. **Gate 1.** Seed the change with `workspace/sdlc/seed-openspec-change.sh`, fill in proposal, design, delta and tasks, then
   run `openspec validate feat-2641-services-run-without-root --strict` in `docs/` and
   `workspace/sdlc/validate-sdlc-plan.sh`. Add #2641 to the use case CU77.
2. **Red.** The infrastructure tests, and `docs/tests/test_deployment_restrictions.py` here.
3. **Infrastructure.** Build it there, then copy its changed files into `notaire/infra/`, so that this checkout is tested
   with them.
4. **Green.** Specification, ADR-039 and its index, guide, both models, threat model in its three files, changelog.
   Run `npm run generate` in `docs/200-architecture/210-architecture-model`; never edit a generated block by hand. Leave
   the pointer and the version places alone: they need the merged SHA.
5. **Counts.** `python3 workspace/sdlc/generate-repo-facts.py`, then `python3 -m unittest docs.tests.test_repo_facts`.
6. **Last step.** In `docs/`, `openspec archive feat-2641-services-run-without-root --yes`. No commit.

### Delivery, by a person

1. Merge the infrastructure pull request first, with a **merge commit**. Squash or rebase would lose the SHA.
2. The Owner creates the new tag, `infra-v1.2.0` unless they choose another name.
3. On Notaire's branch, one commit moves everything together: the pointer
   (`git update-index --cacheinfo "160000,<sha>,infra"`), the SHA and tag in `AGENTS.md`, and the tag in the other five
   places. `docs/tests/test_fleet_pins_match_submodules.py` says if one was forgotten.
4. Scan the new pin: `trivy config --severity HIGH,CRITICAL --exit-code 1 infra/deploy`, with Trivy 0.75.0. It must
   report nothing.
5. Merge Notaire's pull request only after that commit.

### Engineering rules

- **Hot path (rule 1):** none.
- **Less code (rule 2):** nothing can go. The guide points to the operation page instead of holding a second copy of it.
- **Bugs to pin (rule 3):** none of its own. They are pinned in the infrastructure record.
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so none is reserved. The users and writable places in the
  guide are those of the manifests in `infra`; the test compares every service.

## Acceptance scenarios

1. WHEN the staging or the production overlay is rendered THEN every container of the four services declares a user that is not root, a read-only file system, no privilege escalation, no capabilities and the default system call filter.
2. WHEN Trivy 0.75.0, with no suppression, scans the Kubernetes manifests in infrastructure, and in notaire at its new pin, THEN it reports no HIGH or CRITICAL finding, and KSV-0014 and KSV-0118 go from 12 to 0.
3. WHEN each of the four services running on a cluster is inspected THEN its process is not root and a write outside its declared places is refused.
4. WHEN the release is applied to an empty cluster with a throwaway Secret THEN all four services are ready within 10 minutes and none restarts in the next 10.
5. WHEN a user goes through the reverse proxy of the hardened services THEN the page opens, sign-in works, a record is saved and read back, and a report is produced.
6. WHEN the production compose installation starts with the shared proxy configuration THEN page and API answer on port 80 and, of the operations endpoints, only the health one is reachable.
7. WHEN the hardened database starts on a lasting volume written before this change, and its pod is then recreated, THEN the row count of every table and the migration history are unchanged.
8. WHEN the change is undone on a lasting volume as the operation page says THEN the services start and every record is still there.
9. WHEN an operator with a database on temporary storage follows the update steps THEN the page says the update erases it and asks for a verified copy before anything is applied.
10. WHEN a restriction is removed or loosened for one service, in the base or in an overlay, THEN the repository's verification fails and names the service and the restriction.
11. WHEN a service does not start or is refused a write it needs THEN the cluster check ends in FAIL and names the service and the reason; WHEN there is no cluster THEN it reports not run, never PASS.
12. WHEN the operation page's list of users and writable places is compared with the manifests THEN they match, and the page gives the command that shows the restrictions are active.

## Test plan

"Infra" means a test of the infrastructure repository, described in its record. Notaire's CI runs those of `infra/tests`
too, once the files are in `infra/`.

| Scenario | Test that proves it |
|---|---|
| Scenario 1 | Infra `test_every_container_declares_the_restrictions` |
| Scenario 2 | Infra: CI's manifest scan. Here: the same command on `infra/deploy` at the new pin, delivery step 4 |
| Scenario 3 | Infra: cluster check, run R1, `inspect` |
| Scenario 4 | Infra: cluster check, run R1, `ready` and `quiet` |
| Scenario 5 | Infra: cluster check, run R1, `user path`, with the images built from this repository |
| Scenario 6 | Infra `tests/test_ingress_actuator.py` and `tests/test_prod_compose.py` (the second runs only in this checkout); the factory's e2e check on the full system |
| Scenario 7 | Infra: cluster check, run R2; `test_database_folder_is_chosen_by_what_the_volume_holds` |
| Scenario 8 | Infra: cluster check, runs R2 and R3, `undo` |
| Scenario 9 | Infra `test_page_asks_for_a_verified_copy_before_applying`. Here: `docs/tests/test_deployment_restrictions.py`, `test_changelog_asks_for_a_copy_before_updating`, which fails today |
| Scenario 10 | Infra `test_a_missing_restriction_names_service_and_restriction` |
| Scenario 11 | Infra: the tests of the cluster check with fake tools |
| Scenario 12 | Infra `test_page_matches_the_manifests`. Here: `docs/tests/test_deployment_restrictions.py`, `test_guide_matches_the_manifests`, which fails today |

The documents are also held by tests that exist: `docs/tests/test_adr_index_complete.py`,
`docs/tests/test_architecture_model.py`, `docs/tests/test_changelog_structure.py`, `security/tests/test_threat_register.py`,
`security/tests/test_threat_dragon_model.py`.

## Traceability

- #2641 / NOTA-22 → CU77 → `feat-2641-services-run-without-root` → scenarios 1 to 12 → the tests above → commit on
  `factory/NOTA-22` → pull request, merged after the infrastructure one and its tag.
- Decision → ADR-039. Threat → SR-19 → the infrastructure tests of scenarios 1, 3 and 10.
- Release evidence: the infrastructure's dated report of the cluster check; the output of delivery step 4; the factory's
  e2e check.
- Rollback: point `infra` back to `infra-v1.1.2` and follow the undo steps of its operation page. No schema change.

## Decision

Notaire takes the restrictions by moving its `infra` pointer, and describes them in its specification and ADR-039. Not
chosen: patches kept in Notaire on top of `infra`, because two repositories would then decide how the services run; a copy of
the update and undo steps in the deployment guide, because the two copies would differ one day; changing the images of the
backend and the frontend, because both already run as their own user. The options for port 80, the database folder and the
images are in the infrastructure record, and ADR-039 carries them.

## Threats

| Threat | What stops it | Proof |
|---|---|---|
| Whoever takes over a service's container acts as root, leaves a changed program or gains privileges (SR-19) | the five restrictions, in the version `infra` points to | scenarios 1, 3 and 10 |
| `infra` is moved to a SHA that is not the tagged one | SHA and tag move in one commit, and the version test compares them | `docs/tests/test_fleet_pins_match_submodules.py` |
| An operator updates without a copy and loses the office's records | the warning in the changelog and on the operation page | scenario 9 |
| The guide claims a protection that the manifests do not have | the guide is compared with the manifests | scenario 12 |

The change gives nobody a right they did not have. What remains: the production compose is not restricted, and the
database of the Kubernetes installation is on temporary storage (NOTA-15).

## Write set

- `infra`
- `infra/**`
- `AGENTS.md`
- `README.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`
- `github-page/lib/architecture-model.json`
- `docs/openspec/specs/staging-deploy-manifests/spec.md`
- `docs/openspec/changes/services-run-without-root.md`
- `docs/openspec/changes/feat-2641-services-run-without-root/**`
- `docs/openspec/changes/archive/*-feat-2641-services-run-without-root/**`
- `docs/100-business/102-use-cases/CU77*.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/202-ADR/ADR-039-services-without-root.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/206-security/threat-model/system.stride.yml`
- `docs/200-architecture/206-security/threat-model/notaire-system.threat-dragon.json`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/210-architecture-model/src/deployment.c4`
- `docs/200-architecture/210-architecture-model/generated/**`
- `architecture/likec4/src/deployment.c4`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/tests/test_deployment_restrictions.py`
- `CHANGELOG.md`

## Open questions

- [not blocking] Scenario 2 is complete for Notaire only after the person's commit of the new pin. Until then the line proves it on the infrastructure tree.
- [not blocking] The tag is assumed to be `infra-v1.2.0`. If the Owner chooses another name, only the documents and the changelog entry change.
- [not blocking] Scenarios 3, 4, 5, 7 and 8 need a machine with Docker. The Plan stage could not reach it, so nothing about the running containers has been observed yet.
- [not blocking] `gh` is not logged in on the machine of this stage. The plan gate passes, but it did not check issue #2641 live; the seeded change must pass that check where `gh` works.
