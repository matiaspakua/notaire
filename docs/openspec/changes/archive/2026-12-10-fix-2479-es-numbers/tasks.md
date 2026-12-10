> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). Groups 1-12 are mandatory.

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2479, CU-76
- [x] 1.2 Use case exists
- [x] 1.3 skip_specs
- [x] 1.4 Impact in proposal.md
- [x] 1.5 No ADR
- [x] 1.6 Label with the PR

## 2. Crear branch

- [x] 2.1 From main `d3299a5b1`
- [x] 2.2 `cursor/fix-2479-es-numbers-de2d`
- [x] 2.3 Recorded

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Both locales
- [x] 3.2 format-number.test.ts
- [x] 3.3 n/a
- [x] 3.4 Intl produces the asserted forms
- [x] 3.5 Mapped

## 4. Implementación

- [x] 4.1 formatNumber, Num, Fill, and the count call sites

## 5. Actualizar tests existentes

- [x] 5.1 i18n tests still pass
- [x] 5.2 None weakened
- [x] 5.3 Stale pairs that embedded a count were removed

## 6. Ejecutar regresión

- [x] 6.1 format-number, i18n, outcomes: 13 tests
- [x] 6.2 Floor unchanged
- [x] 6.3 In preflight
- [x] 6.4 Not selected
- [x] 6.5 None disabled

## 7. Ejecutar Playwright

- [x] 7.1 n/a product
- [x] 7.2 Pages group
- [x] 7.3 n/a
- [x] 7.4 n/a — GitHub Pages, not the product app

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CHANGELOG
- [x] 8.2 OpenAPI unchanged
- [x] 8.3 CHANGELOG
- [x] 8.4 None
- [x] 8.5 None
- [ ] 8.6 preflight --full before push

## 9. Commits atómicos

- [ ] 9.1 Commit
- [ ] 9.2 Closes #2479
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
- [ ] 11.2 Next Pages build
- [ ] 11.3 Record when merged

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Spanish coverage smoke in preflight
- [ ] 12.2 Revert is safe
- [ ] 12.3 Close via Closes
- [ ] 12.4 After merge

## Definition of Done

- [ ] Formatter test passing
- [ ] Preflight --full exit 0
- [ ] Merged only with green required checks
