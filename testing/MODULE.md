# testing

**Purpose:** Pin for the QA satellite. Playwright E2E, database V&V and the coverage tools live in [matiaspakua/notaire-testing](https://github.com/matiaspakua/notaire-testing). This folder is a stub (`README.md`, this contract, `verify.sh`). Notaire does not vendor the suites.

**Verify:** `bash testing/verify.sh` (workflow pin). This stub is in the notaire repository; for local suites, clone the separate satellite and set `NOTAIRE_TESTING_ROOT` to its checkout.

## Contract (what other modules may rely on)

- Reusable workflows pinned by commit SHA in `.github/workflows/playwright-e2e.yml` and `.github/workflows/database-vv.yml`
- `NOTAIRE_TESTING_ROOT` points at a notaire-testing checkout when a developer runs Playwright locally
- Bruno API tests stay in this repository (`backend-api/api-test`)

## Must not

- Vendor `e2e/`, `database/`, `integration/`, `scripts/` or `tools/` from the satellite

Manifest entry: [`workspace/modules.yaml`](../workspace/modules.yaml). Rationale: ADR-026.
