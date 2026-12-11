## Chain

#2459 → kit `gates/` → Notaire shims → existing workspace tests

## Requirement coverage

| Requirement | Proof | State |
|-------------|-------|-------|
| Gates live in the kit and name no adopter | `framework/ai-sdlc/tests/test_process_gates.py` | passing on the kit commit |
| Notaire scripts are shims | `workspace/sdlc/*.sh` exec the kit | passing |
| Claim behavior unchanged | `workspace/tests/test_claim_issue.py` | passing, 8 tests |

## Permanent documentation updated

| Doc | Updated |
|-----|---------|
| `CHANGELOG.md` | yes |
| Kit `CHANGELOG.md` | yes |

## Gate log

| Gate | Result |
|------|--------|
| Kit test red | missing `gates/` and `claim_protocol` |
| Kit test green | 3 tests OK |
| Adopter tests | claim, stack lock, fleet token, WIP label, changelog, heavy CI, publish, taxonomy OK |

## Exceptions

Milestone and label policy stays in `workspace/sdlc/claim_policy.py` until #2461. `preflight.sh` stays until #2462.
