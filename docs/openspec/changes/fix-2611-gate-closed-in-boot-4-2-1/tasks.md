# Tasks

## 1. Gate 1 — Prerequisites

- [x] 1.1 Issue #2611 exists with acceptance criteria
- [x] 1.2 Specification written in this change

## 2. Crear branch

- [x] 2.1 `factory/NOTA-1` from `main` at `0ec78d2e04ac` (factory)

## 3. Gate 2 — Escribir tests (TDD, failing first)

- [x] 3.1 Tests of the change record's Test plan written and observed failing at base

## 4. Implementación

- [x] 4.1 infrastructure: gate helpers honour `TMPDIR`
- [x] 4.2 notaire-security: Semgrep and Trivy closed in, preparation of the vulnerability data
- [x] 4.3 notaire: Boot 4.2.1, overrides removed, floors raised, surefire argLine
- [x] 4.4 notaire: `bin/mktemp` adapter, shims, `prepare-gate.sh`, pass record, GitHub checks not checked
- [x] 4.5 notaire: copy the changed satellite files into `infra/` and `security/` (not recorded); the pointers move in a person's follow-up commit

## 5. Actualizar tests existentes

- [x] 5.1 Existing tests adapted without weakening assertions

## 6. Ejecutar regresión

- [x] 6.1 Backend suite, coverage floor, self-tests and OpenAPI diff green in the factory's gates

## 7. Ejecutar Playwright

- [x] 7.1 Full suite in the factory's e2e check (no UI change)

## 8. Gate 3 — Actualizar documentación permanente

- [x] 8.1 CI-PREFLIGHT.md, CHANGELOG Security entry (MULTI-TEAM-CONTRACT.md and AGENTS.md pins move in the follow-up commit)

## 9. Commits atómicos

- [ ] 9.1 Commits by the factory, referencing #2611

## 10. Pull Request y validación CI

- [ ] 10.1 infrastructure and notaire-security pull requests merged first, with merge commits
- [ ] 10.2 notaire pull request and CI green

## 11. Deploy

- [ ] 11.1 Deploy

## 12. Gate 5 — Smoke test y cierre

- [ ] 12.1 Smoke test and close issue

## Definition of Done

- [ ] All gates passed
