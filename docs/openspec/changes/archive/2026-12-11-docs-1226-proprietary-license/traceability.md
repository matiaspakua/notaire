## Chain

#1226 → ADR-034 → `docs/tests/test_license_decision.py` → this change

## Requirement coverage

| Requirement | Proof | State |
|-------------|-------|-------|
| README does not link a missing LICENSE | `docs/tests/test_license_decision.py` | passing after the badge removal |
| Proprietary statement remains | same test, plus the license section | passing |

## Permanent documentation updated

| Doc | Updated |
|-----|---------|
| `docs/200-architecture/202-ADR/ADR-034-proprietary-license.md` | yes |
| `docs/200-architecture/202-ADR/README.md` | yes |
| `CHANGELOG.md` | yes |

## Gate log

| Gate | Result |
|------|--------|
| Red test | `License-MIT` unexpectedly found, EXIT 1 |
| Green test | after the badge removal |

## Exceptions

None.
