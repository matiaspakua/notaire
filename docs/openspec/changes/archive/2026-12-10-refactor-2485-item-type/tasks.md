> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue exists, labeled, and linked to a Use Case
- [x] 1.2 Use Case documentation exists and is accurate
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec — `skip_specs: true`; the tests name the criteria
- [x] 1.4 Impact Analysis and affected modules confirmed in `proposal.md`
- [x] 1.5 ADR recorded — n/a, ADR-030 already covers this
- [x] 1.6 Move the Issue to IN PROGRESS — labeled `status:in-progress`

## 2. Crear branch

- [x] 2.1 Worktree from `origin/main` `6ffdc5470`
- [x] 2.2 `cursor/refactor-2485-item-type-de2d`
- [x] 2.3 Record the branch name in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Enumerate test cases
- [x] 3.2 `ItemPortDoesNotSpeakDtoTest`
- [x] 3.3 Integration tests — n/a
- [x] 3.4 Observed failure: port still imported `dto.TypeItem`; domain file missing
- [x] 3.5 No delta spec

## 4. Implementación

- [x] 4.1 Move the enum to `domain.item`
- [x] 4.2 Update imports and delete `dto.TypeItem`
- [x] 4.3 Remove the six R8 lines and regenerate the facts block

## 5. Actualizar tests existentes

- [x] 5.1 `DtoOwnershipTest` loads the domain class
- [x] 5.2 Assertions were not weakened; the class under test moved
- [x] 5.3 No obsolete test removed

## 6. Ejecutar regresión

- [x] 6.1 `mvn -pl backend-api test -Dtest=ItemPortDoesNotSpeakDtoTest,DtoOwnershipTest,LegacyPackageArchitectureTest` passed
- [ ] 6.2 JaCoCo — full preflight
- [ ] 6.3 `mvn verify` — full preflight
- [ ] 6.4 Bruno — full preflight when the stack group runs
- [x] 6.5 No `@Disabled` added

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 n/a — no UI surface
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI surface; the JSON values do not change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 SAD and TEST-PLAN facts blocks regenerated
- [x] 8.2 OpenAPI — no schema name change; the enum values are unchanged
- [x] 8.3 CHANGELOG — n/a, not user visible
- [x] 8.4 n/a
- [x] 8.5 The facts block is the only copy of the counts
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full`

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 `Closes #2485` is not used: this slice does not finish the issue
- [ ] 9.3 No secrets
- [ ] 9.4 Record the SHA

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change
- [ ] 10.2 Push
- [ ] 10.3 Open the PR
- [ ] 10.4 Wait for green checks
- [ ] 10.5 Gate 4
- [ ] 10.6 Record the PR number

## 11. Deploy

- [ ] 11.1 Merge via the pull request
- [ ] 11.2 CD after merge
- [ ] 11.3 Record the merge commit

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke
- [ ] 12.2 Rollback path remains a revert
- [ ] 12.3 Do not close #2485; other contexts remain
- [ ] 12.4 Record evidence

## Definition of Done

- [x] Issue linked to a Use Case
- [x] Specification written (Gate 1)
- [x] Tests written first and observed failing
- [ ] Full suite green
- [ ] Coverage held
- [x] Playwright — n/a, no UI
- [x] Permanent docs updated
- [ ] Commits
- [ ] PR green
- [ ] Merged
- [ ] Traceability complete
