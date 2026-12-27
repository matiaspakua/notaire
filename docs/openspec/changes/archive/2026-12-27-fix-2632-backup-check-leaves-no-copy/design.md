> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

See the change record [`../../backup-check-leaves-no-copy.md`](../../backup-check-leaves-no-copy.md). The backup check lives in the infrastructure repository. Notaire consumes it through the `infra` submodule.

## Goals / Non-Goals

**Goals:**

- Leave no copy of the office database after any ending of the check.
- Fail when a current document names another infrastructure version than `AGENTS.md`.

**Non-Goals:**

- Moving the `infra` pointer in this stage.
- Daily encrypted backups (NOTA-12).
- Changing the application, its API or its schema.

## Decisions

- The dump is piped into the restore, so there is no dump file to forget.
- One named container is the lock, so a second check stops without touching the first.
- The version check extends the existing fleet-pin test instead of adding a file.
- The pointer and the six version places move together later, in a person's commit.

## Riesgos / Trade-offs

- After a forced kill the test database stays until the next check or a manual removal → the operation guide says so.
- An older check that knows no lock can still run beside the new one → the guide says to use one version per machine.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| A finished check leaves no copy | integration | `infra/tests/test_resilience_copies.py` |
| The documents name one infrastructure version | unit | `docs/tests/test_fleet_pins_match_submodules.py` |

Tests were written first and observed failing (factory stage Red).

- New unit tests: the two methods in `docs/tests/test_fleet_pins_match_submodules.py`
- New integration tests: `infra/tests/test_resilience_copies.py` and `infra/tests/resilience_docker.py`
- Coverage impact: none in `backend-api`

## Regression Strategy

- Existing tests affected: `infra/tests/test_gate_tmpdir.py` and `infra/tests/test_platform_cycle.py` stay as they are.
- Full suite command: the factory gates run `mvn -q test` and `bash verify.sh`.
- HTTP/Bruno API suite: n/a — no API change.
- Legacy paths at risk: none.

## Playwright Strategy

n/a — no UI surface.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: merge infrastructure first, with a merge commit, then move Notaire's pointer
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): `bash infra/scripts/resilience-check.sh` says PASS and leaves no copy

## Rollback Strategy

- Revert safe: yes — return the pointer and the six places to `infra-v1.1.1`
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: the old check can leave a copy again

## Migration Plan

1. Merge the infrastructure pull request with a merge commit.
2. The Owner tags `infra-v1.1.2`.
3. A person moves the pointer and the six places together.

## Open Questions

- Scenario 15 is complete only after that person's commit and the run on the full system.
