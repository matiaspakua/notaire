# Make infrastructure standalone, documented, verified, and agent-ready

Issue: #NT-4

## Why

Prior NT-4 branch work provides the infrastructure standalone behavior, but the latest pre-push attempt showed
that `notaire-security` and `notaire-testing` declare only a plan gate. Their `aisdlc gate pre-push` command
therefore exits 2 with “no gates declared”. This correction keeps infrastructure implementation and CI untouched.
The brief supplies factory intent `NT-4`, but no GitHub issue number or Use Case; neither is invented here.

## What changes

- Add a `pre-push` `aisdlc change check` gate to the existing AI-SDLC profile in each of `notaire-security`
  and `notaire-testing`, preserving each plan gate.
- Preserve the existing infrastructure standalone implementation and `.github/workflows/ci.yml` unchanged;
  verify the infrastructure acceptance behavior directly.
- Update the share records and keep the plan and test evidence aligned across the repositories.

## Acceptance scenarios

1. WHEN `aisdlc gate pre-push` runs in notaire-security THEN it runs `aisdlc change check` and exits 0.
2. WHEN `aisdlc gate pre-push` runs in notaire-testing THEN it runs `aisdlc change check` and exits 0.
3. WHEN the broken-path checker and infrastructure standalone/submodule verifiers run THEN infrastructure has
   zero missing paths and both verifier modes exit 0.
4. WHEN infrastructure's README, MODULE, AGENTS and docs are linted THEN they describe the four-repository
   topology and documented seams, and markdownlint exits 0.
5. WHEN the corrective change is compared with its starting state THEN no infrastructure implementation file
   or `infrastructure/.github/workflows/ci.yml` has changed.

## Test plan

| Scenario | Test | Level |
|---|---|---|
| 1 | `aisdlc gate pre-push` (base failure: no gates declared; then change-record check passes) | command |
| 2 | `aisdlc gate pre-push` (base failure: no gates declared; then change-record check passes) | command |
| 3 | Assessment checker with sibling repositories; `bash verify.sh` standalone and under `notaire/infra` | integration |
| 4 | `npx --yes markdownlint-cli2 "**/*.md"` and existing topology/AGENTS checks | command / regression |
| 5 | Diff against correction-start commit, excluding only `.aisdlc` metadata | review |

## Traceability

| Item | Reference |
|---|---|
| Intent | NT-4 (Factory); no GitHub issue number or Use Case supplied |
| Full plan | `notaire/.aisdlc/changes/infrastructure-standalone.md` |
| Base commits | notaire `f867dde6dccb`; infrastructure `a00954720ef8`; security `654c7512cfb0`; testing `9ee236dbc851` |
| Commits / PR / release | Filled by Factory at delivery |

## Open questions

- [not blocking] An Owner may provide a real GitHub issue number and Use Case if a full Notaire OpenSpec
  proposal is required; do not infer them from the Factory intent ID.
