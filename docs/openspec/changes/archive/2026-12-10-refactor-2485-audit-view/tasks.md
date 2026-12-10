> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC Workflow, §6 Quality Gates. Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 GitHub Issue #2485 linked to CU-76
- [x] 1.2 Use Case documentation exists
- [x] 1.3 Acceptance criteria are the tests; `skip_specs: true`
- [x] 1.4 Impact analysis in `proposal.md`
- [x] 1.5 ADR-030 already covers this
- [x] 1.6 Issue already `status:in-progress` from the item slice

## 2. Crear branch

- [x] 2.1 Worktree from `origin/main` `d8246cd70`
- [x] 2.2 `cursor/refactor-2485-audit-de2d`
- [x] 2.3 Branch recorded here

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Cases listed in design.md
- [x] 3.2 `AuditPortDoesNotSpeakDtoTest`
- [x] 3.3 Integration tests n/a
- [x] 3.4 Failed first: three application files still imported dto; the view file was missing
- [x] 3.5 No delta spec

## 4. Implementación

- [x] 4.1 `AuditRecordView`
- [x] 4.2 Ports and use case return the view
- [x] 4.3 Web and persistence adapters convert at the edge; three R8 lines removed

## 5. Actualizar tests existentes

- [x] 5.1 `AuditRecordControllerTest` stubs the view
- [x] 5.2 JSON assertions were not weakened
- [x] 5.3 No obsolete test removed

## 6. Ejecutar regresión

- [x] 6.1 The three test classes plus `HexagonArchitectureTest` passed
- [ ] 6.2 JaCoCo in preflight
- [ ] 6.3 `mvn verify` in preflight
- [ ] 6.4 Bruno in preflight
- [x] 6.5 No `@Disabled` added

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 n/a — no UI surface
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI surface

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Facts blocks regenerated
- [x] 8.2 OpenAPI schema name stays `DtoAuditRecord`; the controller still serializes that type
- [x] 8.3 CHANGELOG n/a
- [x] 8.4 n/a
- [x] 8.5 Counts live only in the facts block
- [ ] 8.6 `bash workspace/sdlc/preflight.sh --full`

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Does not close #2485
- [ ] 9.3 No secrets
- [ ] 9.4 Record the SHA

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push
- [ ] 10.3 Open the PR
- [ ] 10.4 Green checks
- [ ] 10.5 Gate 4
- [ ] 10.6 Record the PR

## 11. Deploy

- [ ] 11.1 Merge via the pull request
- [ ] 11.2 CD after merge
- [ ] 11.3 Record the merge commit

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke
- [ ] 12.2 Revert remains safe
- [ ] 12.3 Do not close #2485
- [ ] 12.4 Record evidence

## Definition of Done

- [x] Issue linked to a Use Case
- [x] Specification written
- [x] Tests written first and observed failing
- [ ] Full suite green
- [ ] Coverage held
- [x] Playwright n/a
- [x] Permanent docs updated
- [ ] Commits
- [ ] PR green
- [ ] Merged
- [ ] Traceability complete
