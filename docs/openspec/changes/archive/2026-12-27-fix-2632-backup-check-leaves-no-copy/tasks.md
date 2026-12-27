> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §5 Official SDLC
> Workflow, §6 Quality Gates. Groups 1-12 are **mandatory**.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2632 exists and is linked to CU75
- [x] 1.2 Use Case documentation exists
- [x] 1.3 Acceptance Criteria defined as scenarios in the delta spec
- [x] 1.4 Impact Analysis confirmed in `proposal.md`
- [x] 1.5 No ADR: the change is not architectural
- [x] 1.6 Issue already in progress for the factory intent

## 2. Crear branch

- [x] 2.1 Base is `main` as chosen by the factory
- [x] 2.2 Branch `factory/NOTA-20`
- [x] 2.3 Branch recorded in `traceability.md`

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Test cases enumerated in the change records
- [x] 3.2 Version-check methods written in `docs/tests/test_fleet_pins_match_submodules.py`
- [x] 3.3 Infrastructure tests written in `infra/tests/test_resilience_copies.py`
- [x] 3.4 Red observed the new tests failing
- [x] 3.5 Every `#### Scenario:` maps to a test

## 4. Implementación

- [x] 4.1 Correct `infra/scripts/resilience-check.sh` so no copy remains
- [x] 4.2 Write the version comparison in `docs/tests/test_fleet_pins_match_submodules.py`
- [x] 4.3 Update the operation guide and CI
- [x] 4.4 Leave the pointer and the six version places for a person's later commit

## 5. Actualizar tests existentes

- [x] 5.1 Existing tmpdir and platform-cycle tests stay unchanged
- [x] 5.2 No assertion was weakened
- [x] 5.3 No test was removed

## 6. Ejecutar regresión

- [x] 6.1 Application unit tests are unchanged; the factory gate runs them
- [x] 6.2 JaCoCo floor unchanged
- [x] 6.3 `mvn verify` unchanged
- [x] 6.4 Bruno suite unchanged
- [x] 6.5 No skipped test was added

## 7. Ejecutar Playwright

- [x] 7.1 n/a — no UI surface
- [x] 7.2 n/a — no UI surface
- [x] 7.3 n/a — no UI surface
- [x] 7.4 n/a — no UI surface

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Changelog and the specification delta written; version documents wait for the pointer
- [x] 8.2 No OpenAPI change
- [x] 8.3 `CHANGELOG.md` Security entry, Refs #2632
- [x] 8.4 Nothing to archive into `docs/000-archive/`
- [x] 8.5 Permanent docs stay the source of truth
- [x] 8.6 The factory pre-push gate runs the repository verification

## 9. Commits atómicos

- [ ] 9.1 Commits by the factory, referencing #2632
- [ ] 9.2 Factory commits
- [ ] 9.3 No secrets
- [ ] 9.4 SHAs recorded after the factory commits

## 10. Pull Request y validación CI

- [ ] 10.1 Archive this change: `cd docs && openspec archive fix-2632-backup-check-leaves-no-copy --yes`
- [ ] 10.2 Factory opens the pull request

## 11. Deploy

- [ ] 11.1 Merge infrastructure first, then Notaire

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Owner runs the check on the full system

## Definition of Done

- [x] Issue linked to a Use Case, with Acceptance Criteria
- [x] Specification written (Gate 1)
- [x] Tests designed and written first, observed failing (Gate 2)
- [ ] Full suite green
- [ ] Coverage at or above the JaCoCo ratchet floor
- [x] Playwright E2E n/a
- [ ] Permanent documentation updated
- [ ] Commits atomic and conventional
- [ ] PR created, CI green
- [ ] Merged, smoke test passed
- [ ] `traceability.md` complete
