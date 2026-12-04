# Test Coverage Strategy & Automation

Comprehensive test coverage measurement and automated reporting across all layers.

## Current Coverage Status

| Layer | Type | Enforced floor | Aspirational |
|-------|------|----------------|--------------|
| Backend (Java) | JaCoCo Lines | **85%** (`pom.xml`) | >90% target |
| Backend (Java) | JaCoCo Branches | **70%** (`pom.xml`) | >90% target |
| Frontend (React) | Vitest | raise-only **87/79/85/88** (stmt/branch/fn/line) | >90% target (#2046) |
| E2E (UI) | Playwright | TS-nnnn naming + critical CU coverage | — |
| API | Bruno (YAML suite) | CU-API matrix drift guard | 100% endpoints |

Live suite volumes: [`../INVENTORY.md`](../INVENTORY.md). API status:
[`backend-api/api-test/COVERAGE.md`](../../../../backend-api/api-test/COVERAGE.md).

## Automation

**GitHub Actions** (`.github/workflows/test-coverage-report.yml`):

- Runs on every push to `main`
- Runs on every PR
- Runs daily at 02:00 UTC
- Publishes reports to GitHub Pages

**Coverage Script** (`notaire-testing/scripts/generate-coverage-report.sh`):

```bash
bash "$NOTAIRE_TESTING_ROOT/scripts/generate-coverage-report.sh"
```

## Backend Testing (Spring Boot + JaCoCo)

### Running Tests

```bash
mvn test -pl backend-api
mvn jacoco:report -pl backend-api
open backend-api/target/site/jacoco/index.html
```

### Coverage Enforcement

- Ratchet floor: **85% line / 70% branch** (enforced via `mvn verify`; raised as coverage improves, never lowered without ADR)
- Owner target: **>90%** across the pyramid (#2046); floors lag and ratchet
- Excluded: legacy `jpa` and `service.Administrador*` packages

## Frontend Testing (React + Vitest)

### Running Tests

```bash
cd frontend
npm run test:coverage
npm test -- Button.test.tsx
open coverage/index.html
```

### Thresholds (raise-only, #976)

Enforced floor in `frontend/vitest.config.ts`: **87%** statements / **79%**
branches / **85%** functions / **88%** lines. Raise as
coverage improves; never lower without ADR/exception. Policy and root-cause
note for the historical <6% branch failure: `.claude/rules/code-quality.md`
and [`FRONTEND-TESTING-GUIDE.md`](../FRONTEND-TESTING-GUIDE.md). Guard test:
`frontend/src/tests/unit/vitest-coverage-thresholds.test.ts`.

## E2E Testing (Playwright)

### Running Tests

```bash
cd "$NOTAIRE_TESTING_ROOT/e2e"
npm test
npm run test:headed   # watch mode
```

### Coverage

- Playwright specs under `$NOTAIRE_TESTING_ROOT/e2e/tests/`, mostly one per Caso de Uso (`TS-nnnn-*.spec.ts`)
- Full stack must be running (`bash workspace/stack/start.sh`)

## API Testing (Bruno)

### Running Tests

```bash
cd backend-api/api-test
bru run . -r --env Development
```

### Coverage

See [`backend-api/api-test/COVERAGE.md`](../../../../backend-api/api-test/COVERAGE.md)
for the current request count and per-resource breakdown — re-run `bru run`
against a live backend for up-to-date pass/fail totals rather than quoting a
historical snapshot here.

## Reports

### GitHub Pages Dashboard

- **URL**: `https://matiaspakua.github.io/notaire/coverage/`
- **Updated**: Every commit + nightly
- **Shows**: Real-time metrics, trends, links to detailed reports

### PR Comments

Automatically adds coverage summary to PRs showing:

- Coverage deltas
- Links to full reports
- Trend indicators

## Tools Used

- **Backend**: JUnit 5, Mockito, JaCoCo, AssertJ, Spring Boot Test
- **Frontend**: Jest/Vitest, React Testing Library, c8
- **E2E**: Playwright
- **API**: Bruno CLI

---

See also: [CONSTITUTION.md](../../../../CONSTITUTION.md) — Mandatory test requirements
