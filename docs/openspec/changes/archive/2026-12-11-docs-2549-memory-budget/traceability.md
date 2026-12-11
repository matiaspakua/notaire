## Chain

#2549 → ADR-035 → CU74 and requirement #70 → `docs/tests/test_memory_budget.py`

## Requirement coverage

| Requirement | Proof | State |
|-------------|-------|-------|
| The use case names which process the 300 MB line applies to | `docs/tests/test_memory_budget.py` | passing after the text change |
| The recorded sample stays 674.1 MiB | same test | passing |

## Permanent documentation updated

| Doc | Updated |
|-----|---------|
| `docs/200-architecture/202-ADR/ADR-035-api-memory-budget.md` | yes |
| CU74, SRS, `requerimientos.csv` | yes |
| `CHANGELOG.md` | yes |

## Gate log

| Gate | Result |
|------|--------|
| Red test | `por debajo de 300 MB por proceso` found, EXIT 1 |
| Green test | after the use-case edit |

## Exceptions

None. No new measurement.
