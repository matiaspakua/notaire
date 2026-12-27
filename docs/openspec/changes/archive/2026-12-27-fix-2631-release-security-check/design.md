> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

On this base the security job of `ci.yml` runs `python3 security/run_gates.py --profile ci --no-install` and never runs `ensure_local_tools.sh`. The process jobs already prepare the scanners with that script. The sibling security repository holds the gate and the pinned checksums.

## Goals / Non-Goals

**Goals:**
- The release security job prepares Trivy, Semgrep and the vulnerability data before the gate.
- A guard fails when any workflow job runs the gate without that preparation.
- Pages and the specification describe the blocking scans.

**Non-Goals:**
- Moving the security pointer.
- Correcting the infrastructure HIGH findings.
- Changing workflow triggers.

## Decisions

- Reuse `ensure_local_tools.sh` rather than a second install path, so versions stay in one place.
- Guard every workflow, not only `ci.yml`, so the next job cannot repeat the mistake.
- Leave the pointer to a person after the security repository is merged.

## Riesgos / Trade-offs

- [The first honest run finds 12 HIGH problems in infra] → those are corrected in a change of their own before the pointer moves; the check is not loosened.
- [A new job runs the gate unprepared] → the guard names the job.
- [A person reads report-only and ignores a red job] → the pages now say what blocks.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Release job prepares scanners before the gate | unit | `workspace/tests/test_trivy_blocking.py` |
| Guard names a job without preparation | unit | `workspace/tests/test_trivy_blocking.py` |
| Summary names scanner version and data date | unit | security `tests/test_security_gate_surface.py` |
| Manual run of ci.yml publishes no image | unit | `workspace/tests/test_trivy_blocking.py` |

- New unit tests: methods in the existing `workspace/tests/test_trivy_blocking.py`
- New integration tests: none in Notaire; the gate tests live in notaire-security

## Regression Strategy

Keep the existing Trivy filesystem and image assertions. Scenario 12 checks that triggers, severities and `continue-on-error` stay as they are.

## Playwright Strategy

n/a — no UI surface.

## Deployment Strategy

notaire-security merges first. A person then moves the security pointer and its documented pins together. The Owner starts `ci.yml` by hand on the branch. `cd.yml` is never started by hand for this proof.

## Rollback Strategy

Revert the merge in Notaire. The release check then fails again, which is the safe side.
