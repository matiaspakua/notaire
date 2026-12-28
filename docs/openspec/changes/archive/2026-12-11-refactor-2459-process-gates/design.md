> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates, §7 Testing Rules, §11 Release Rules.

## Context

#2459 asks for the generic process gates to live in the kit, configured by the profile, with Notaire paths reduced to shims.

## Goals / Non-Goals

**Goals:**

- The kit scripts contain no adopter name.
- Existing Notaire tests of these scripts still pass through the shims.

**Non-Goals:**

- Moving milestone and label policy (#2461). That policy stays in `claim_policy.py`.
- Replacing `preflight.sh` (#2462).

## Decisions

The kit reads repository, board ids, claim prefix and the policy module from the environment. The shim sets them. Heavy-CI check names live in `workspace/sdlc/heavy-ci-checks.tsv` because they are this repository's workflow names.

## Riesgos / Trade-offs

- [A shim and the kit diverge] → the shim is an exec. The tests run the shim.

## Testing Strategy

| Scenario | Test level | Test class / file |
|----------|------------|-------------------|
| Claim race and lanes | unit | `workspace/tests/test_claim_issue.py` |
| Stack lock, fleet token, WIP label, changelog, heavy CI, publish | unit | the existing workspace tests |

## Regression Strategy

`bash framework/ai-sdlc/verify.sh` on the kit commit. `bash workspace/sdlc/preflight.sh --full` on this branch.

## Playwright Strategy

No product screen changes. No new Playwright spec.

## Deployment Strategy

Submodule pin. No service deploy.

## Rollback Strategy

Revert the pin and the shims together. The previous scripts return.
