> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2544, CU-77
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 ADR n/a
- [x] 1.6 Label with the PR

## 2. Crear branch

- [x] 2.1 From main
- [x] 2.2 `cursor/fix-2544-cloud-otel-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Localhost URLs and bridge DNS stays
- [x] 3.2 test_cloud_otel_host.py
- [x] 3.3 n/a
- [x] 3.4 Cloud assertion failed
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 Set the three variables on the cloud file
- [x] 4.2 Deployment README

## 5. Actualizar tests existentes

- [x] 5.1 None contradicted
- [x] 5.2 None weakened
- [x] 5.3 None removed

## 6. Ejecutar regresión

- [x] 6.1 Unit test green
- [x] 6.2 JaCoCo n/a
- [x] 6.3 n/a
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Stack group runs the suite
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 Deployment README
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 Bridge file remains the DNS source
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Closes #2544
- [ ] 9.3 No secrets
- [ ] 9.4 SHA later

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 PR
- [ ] 10.4 Merge when checks are green, no admin override
- [ ] 10.5 No force-push
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 Next cloud boot
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 compose config shows 127.0.0.1
- [ ] 12.2 Revert is safe
- [ ] 12.3 Closes #2544
- [ ] 12.4 After merge

## Definition of Done

- [ ] Test seen failing
- [ ] Preflight --full exit 0
- [ ] Merged without bypassing protection
