> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2549, CU-74
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 No ADR
- [x] 1.6 Label status:in-progress

## 2. Crear branch

- [x] 2.1 From main, then fast-forward to `8a05d93ad`
- [x] 2.2 `cursor/fix-2549-api-rss-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Flags and no G1
- [x] 3.2 test_backend_image_jvm.py
- [x] 3.3 n/a
- [x] 3.4 MaxRAMPercentage=70.0 was still present
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 Dockerfile JAVA_OPTS

## 5. Actualizar tests existentes

- [x] 5.1 None
- [x] 5.2 None weakened
- [x] 5.3 None removed

## 6. Ejecutar regresión

- [x] 6.1 Unit test OK
- [x] 6.2 Floors unchanged
- [x] 6.3 In preflight
- [x] 6.4 Bruno inside preflight --full
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a
- [x] 7.2 Stack group runs the suite
- [x] 7.3 n/a
- [x] 7.4 n/a — no UI change

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CHANGELOG. CU74 is not rewritten
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 None
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Refs #2549 (300 MB was not reached)
- [ ] 9.3 No secrets
- [ ] 9.4 SHA later

## 10. Pull Request y validación CI

- [ ] 10.1 Archive
- [ ] 10.2 Push after preflight
- [ ] 10.3 PR
- [ ] 10.4 Merge only after submit-maven is success
- [ ] 10.5 No force-push
- [ ] 10.6 PR number

## 11. Deploy

- [ ] 11.1 Merge via PR
- [ ] 11.2 Next backend image
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [x] 12.1 k6 smoke exit 0 on these flags
- [ ] 12.2 Revert restores G1
- [ ] 12.3 Issue stays open: RSS is still above 300 MB
- [ ] 12.4 After merge

## Definition of Done

- [ ] Test seen failing
- [ ] Preflight --full exit 0
- [ ] Merged only with green required checks
