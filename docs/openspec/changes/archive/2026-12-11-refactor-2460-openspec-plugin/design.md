> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

#2460 moves OpenSpec checks into the kit. Notaire's Constitution validator stays here.

## Goals / Non-Goals

**Goals:**

- The six scripts are shims. The kit files name no adopter.

**Non-Goals:**

- Moving `validate-sdlc-plan.sh`.

## Decisions

Schema name `notaire-sdlc`, module rows, and the plan-validator hint stay in the shims. Copied fixture trees pass `AISDLC_KIT_ROOT` or `AISDLC_OPENSPEC_SEED` so the shim still finds the kit.

## Riesgos / Trade-offs

- [A copied shim cannot see the kit] → tests set `AISDLC_KIT_ROOT`.

## Testing Strategy

| Scenario | Test level | Test class / file |
|----------|------------|-------------------|
| Delta, hygiene, seed, scaffold, closes guard | unit | existing workspace tests |

## Regression Strategy

`bash framework/ai-sdlc/verify.sh` and `bash workspace/sdlc/preflight.sh --full`.

## Playwright Strategy

No product screen changes. No new Playwright spec.

## Deployment Strategy

Submodule pin. No service deploy.

## Rollback Strategy

Revert the pin and the shims together.
