# Design

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

Development and production Compose share container names. `start.sh` erased volumes on every start. The runbooks used that script and unpublished ports. See proposal.md.

## Goals / Non-Goals

**Goals:** Keep data on every start. Make erase an explicit reset that production refuses. Make recovery documents work on production compose.

**Non-Goals:** Backup, Kubernetes storage, renaming production, application or schema changes.

## Decisions

- Ownership is read from Docker: a development label written only when `start.sh` creates the volume, a production marker volume, and the containers (ADR-042).
- `--reset` is the only erase. Unknown options stop before Docker.
- Gates call `empty_stack.sh`, which runs `start.sh --reset`.
- Production compose gains an empty marker volume and a reverse-proxy health check on `127.0.0.1`.

## Riesgos / Trade-offs

- An older unlabelled development volume cannot be told from an office's → the reset refuses until a person erases it once.
- The kit smoke test still removes containers by name → the gate helper stops first when the reset is refused.
- Docker was not reachable in this environment → CI fails closed rather than skipping the real-Docker tests.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Every start except reset keeps the data | unit | `workspace/tests/test_stack_installation.py` |
| A saved record survives stop and start | integration | `workspace/tests/test_stack_data_lifecycle.py` |
| Production refuses start and reset | unit | `workspace/tests/test_stack_installation.py` |
| A wrong password keeps the data | integration | `workspace/tests/test_stack_data_lifecycle.py` |
| Reset removes only this installation | integration | `workspace/tests/test_stack_data_lifecycle.py` |
| Unknown option changes nothing | unit | `workspace/tests/test_stack_installation.py` |
| Operating documents never delete a volume | unit | `docs/tests/test_operating_documents.py` |
| Gates ask for the reset | unit | `workspace/tests/test_gates_reset_stack.py` |

- New unit tests: the files above
- New integration tests: `test_stack_data_lifecycle.py` on a real Docker
- Coverage impact: none on JaCoCo; no Java change

## Regression Strategy

- Existing tests affected: `test_start_sh_health_wait.py` and `infra/tests/test_dev_stack_isolation.py` must still pass; `test_incident_runbook.py` now expects the production commands
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: production compose names and the #2550 health wait

## Playwright Strategy

n/a — no UI surface. This change is start scripts, compose and operating documents.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: merge Notaire first so the start script is safe; then infrastructure; then the pin
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy: start a development stack twice and confirm a saved row is still there

## Rollback Strategy

- Revert safe: yes for the scripts; a volume created with the development label stays labelled
- Database rollback: none; no schema change
- Data written under the new behavior after revert: kept if the old start script is not run
- Blast radius if rollback is delayed: operators of the old start script can still erase data

## Migration Plan

1. Ship the start script that keeps data.
2. Update the runbooks.
3. On each developer machine, erase an old unlabelled development volume once if the reset refuses.

## Open Questions

Docker was not reachable here. The real-Docker tests are the first proof of scenarios 2, 4, 5, 11 and 12.
