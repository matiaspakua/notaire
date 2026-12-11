## Chain

#2460 → `plugins/openspec/` → Notaire shims → existing workspace tests

## Requirement coverage

| Requirement | Proof | State |
|-------------|-------|-------|
| Checks live in the kit | `tests/test_openspec_plugin.py` | passing |
| Notaire scripts are shims | `workspace/sdlc/check-*.py` | passing |
| Seed and scaffold still work | `test_validate_sdlc_plan.py`, `test_scaffold_openspec_change.py` | passing |

## Permanent documentation updated

| Doc | Updated |
|-----|---------|
| `CHANGELOG.md` | yes |
| Pin tables | yes |

## Gate log

| Gate | Result |
|------|--------|
| Kit verify | 95/95, ruff passed, EXIT 0 |
| Adopter tests | delta, closes, hygiene, location, scaffold, seed OK |

## Exceptions

`validate-sdlc-plan.sh` stays in Notaire. It encodes this repository's Constitution headings.
