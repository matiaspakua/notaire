# Testing — Notaire

Process knowledge for verification and validation. The **Master Test Plan** is
[`TEST-PLAN.md`](TEST-PLAN.md). Suite volumes are **discovered on disk**;
preflight validates naming and prints counts. The committed
[`INVENTORY.md`](INVENTORY.md) is a stub — do **not** commit a regenerated
count table on feature PRs (#2117). Generate a local / docs-build report when
you need the full table:

```bash
python3 workspace/sdlc/generate-testing-inventory.py   # → INVENTORY.generated.md (gitignored)
python3 workspace/sdlc/validate-testing-inventory.py
```

Black-box runners and how-to guides: [`testing/README.md`](../../../testing/README.md).
The QA suites live in the separate `notaire-testing` repository; set
`NOTAIRE_TESTING_ROOT` to that checkout for local E2E and database V&V runs.

```text
Unit → Integration → API (Bruno) → Frontend (Vitest) → E2E UI (Playwright, TS-nnnn)
```

## Documents

| Document | Contents |
|----------|----------|
| [`TEST-PLAN.md`](TEST-PLAN.md) | **Master Test Plan** — levels, IDs, floors, exit criteria |
| [`PROCESS-ARCHITECTURE.md`](PROCESS-ARCHITECTURE.md) | Process boxes, owners, CI triggers |
| [`INVENTORY.md`](INVENTORY.md) | Inventory stub + how to generate the on-demand report |
| [`CU-API-MATRIX.csv`](CU-API-MATRIX.csv) | CU → controller → Bruno drift guard |
| [`E2E-TEST-MAPPING.md`](E2E-TEST-MAPPING.md) | CU ↔ TS narrative mapping |
| [`TESTING-PATTERNS.md`](TESTING-PATTERNS.md) | Fixture patterns by level |
| [`FRONTEND-TESTING-GUIDE.md`](FRONTEND-TESTING-GUIDE.md) | Vitest + Playwright conventions |
| [`A11Y-AXE.md`](A11Y-AXE.md) | Playwright axe WCAG 2.1 AA (#1251) |
| [`test-coverage/TEST-COVERAGE-STRATEGY.md`](test-coverage/TEST-COVERAGE-STRATEGY.md) | Coverage strategy |
| [`ADR-006`](../../200-architecture/202-ADR/ADR-006-testing-strategy.md) | Architecture decision |

## Quick start

```bash
mvn test -pl backend-api
cd frontend && npm test
bash "$NOTAIRE_TESTING_ROOT/scripts/run.sh" database
bash workspace/stack/start.sh   # then:
bash "$NOTAIRE_TESTING_ROOT/scripts/run.sh" e2e
bash workspace/sdlc/preflight.sh          # pull-request gate
bash workspace/sdlc/preflight.sh --all    # release gate: every suite, server-backed included
```

## Coverage floors

Enforced floors only (see MTP §4):

| Tool | Floor |
|------|-------|
| JaCoCo | 85% line / 70% branch |
| Vitest | raise-only 87/79/85/88 (statements/branches/functions/lines) |
| Owner target | **>90%** across the pyramid (#2046); floors ratchet raise-only |

## CI/CD

[`CI-PREFLIGHT.md`](../CI-PREFLIGHT.md). Swing E2E retired (ADR-012).

## Navigation

- [← Development](../)
- [Master Test Plan](TEST-PLAN.md)
- [Architecture](../../200-architecture/)
