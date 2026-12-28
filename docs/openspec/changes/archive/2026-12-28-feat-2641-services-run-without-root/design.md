# Design

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

The Kubernetes manifests live in the infrastructure repository. Notaire consumes them through `infra`. The images of the backend and frontend already run as users 1000 and 1001. Postgres and nginx expect to start as root. `nginx.conf` is shared with production compose.

## Goals / Non-Goals

**Goals:** Describe the five restrictions, keep port 80 and the shared proxy file, open a volume written before the change, and prove the restrictions with tests.

**Non-Goals:** Persistent storage, compose hardening, admission control, automatic deploy, API or schema changes.

## Decisions

- Restrictions live in the shared base; both overlays inherit them.
- Port 80 stays, with the pod sysctl `net.ipv4.ip_unprivileged_port_start=80`.
- The database folder is chosen from what the volume holds.
- ADR-040 records the decision because ADR-039 is taken.
- The guide points to the operation page and does not copy the update steps.

## Riesgos / Trade-offs

- A cluster that forbids the sysctl refuses the proxy pod → the operation page says so.
- The database is still on temporary storage → the changelog and the page ask for a verified copy.
- Writable places were read in sources; the first cluster run may add a place → manifests, tests and the page change together.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Every container declares the five restrictions | unit | `infra/tests/_restrictions.py` |
| Trivy reports no HIGH or CRITICAL | CI | infrastructure `manifest-scan` |
| A running service is not root and a write outside is refused | cluster | `infra/scripts/cluster_check.py` |
| Empty cluster becomes ready and stays quiet | cluster | `infra/scripts/cluster_check.py` |
| A user goes through the proxy | cluster | `infra/scripts/cluster_check.py` |
| Production compose still answers on port 80 | unit | `infra/tests/test_ingress_actuator.py`, `infra/tests/test_prod_compose.py` |
| A volume written before the change keeps every row | unit / cluster | `test_database_folder_is_chosen_by_what_the_volume_holds`; cluster check R2 |
| Undo keeps every record | unit / cluster | page undo tests; cluster check R2 and R3 |
| The page asks for a verified copy | unit | `test_page_asks_for_a_verified_copy_before_applying`; `test_changelog_asks_for_a_copy_before_updating` |
| A missing restriction fails verification | unit | `test_a_missing_restriction_names_service_and_restriction` |
| The cluster check names FAIL or NOT RUN | unit | `infra/tests/_cluster_check_cases.py` |
| The page and the guide match the manifests | unit | `test_page_matches_the_manifests`; `test_guide_matches_the_manifests` |

- New unit tests: `docs/tests/test_deployment_restrictions.py`; infrastructure restriction and cluster-check cases
- New integration tests: none in Notaire
- Coverage impact: none on JaCoCo; no Java change

## Regression Strategy

- Existing tests affected: `infra/tests/test_staging_kustomize.py` (missing kustomize is now a fail); `test_ingress_actuator.py` and `test_prod_compose.py` must still pass
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: production compose and the shared `nginx.conf`

## Playwright Strategy

n/a — no UI surface. This change is manifests, a cluster check and documents.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: merge infrastructure first with a merge commit; the Owner tags; Notaire then moves the `infra` pointer
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy: the cluster check, then page, sign-in, a saved record and a report through the proxy

## Rollback Strategy

- Revert safe: yes, after scaling the services to 0 as the operation page says
- Database rollback: none; no schema change. A volume first written by the hardened version needs `PGDATA=/var/lib/postgresql/data/pgdata`
- Data written under the new behavior after revert: kept if the undo steps are followed
- Blast radius if rollback is delayed: services keep the restrictions

## Migration Plan

1. Copy the database and verify the copy.
2. Apply the new infrastructure version.
3. Confirm the restrictions with the command on the operation page.

## Open Questions

The first real cluster run has not been observed in this stage.
