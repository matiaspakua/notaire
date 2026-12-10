> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

Pages already reads stack facts from the repository (`github-page/lib/tech-facts.ts`). The SAD and `TEST-PLAN.md` still typed a subset of those facts. Playwright suites are not in this tree; `testing-fleet-facts.json` holds the count for the pinned testing fleet.

## Goals / Non-Goals

**Goals:**

- One table, generated, in both documents.
- A drift test in `docs/verify.sh`.

**Non-Goals:**

- Committing the full testing inventory.
- Changing how Pages computes its own facts.

## Decisions

The block lists ten facts: backend `*Test.java` files, Vitest files, Playwright specs, Bruno requests (excluding `folder.yml`, `opencollection.yml` and `environments/`), the highest Flyway `V{n}` under `backend-api/src/main/resources/db/migration`, directory counts for domain, use-case and frontend contexts, and non-comment lines of the two ArchUnit baselines.

Playwright uses `testing/e2e/tests/**/*.spec.ts` when that tree has specs. Otherwise it reads `e2eSpecCount` from `testing-fleet-facts.json` and names the pin in the source column. A missing file is an error, not a guessed number.

The same rendered text is required in both documents, so they cannot diverge. The generator refuses to invent a block where the markers are absent.

## Riesgos / Trade-offs

- [A pull request that adds a test file must regenerate the block] → `docs/verify.sh` fails with the regenerate command. The block is small, unlike the inventory report that #2117 stopped committing.
- [The fleet file can lag the testing pin] → the source column names the pin. Refreshing that file stays the job of the pin change.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Counts are read from a fixture tree | unit | `docs/tests/test_repo_facts.py` `CollectTest` |
| Playwright uses the fleet file when no specs are vendored | unit | same, `test_playwright_count_uses_the_fleet_file_when_suites_are_not_vendored` |
| Both documents match the tree and the SAD no longer types the November sizes | drift | same, `DriftTest` |

- New unit tests (`src/test/java/.../unit/`): none. The tests are Python.
- New integration tests (`src/test/java/.../integration/`): none.
- Coverage impact (JaCoCo raise-only floor; Owner >90% target #2046): no Java change.

The fixture test was run before `repo_facts.py` existed and failed with `FileNotFoundError`.

## Regression Strategy

- Existing tests affected: none. `docs/verify.sh` gains one test.
- Full suite command: `python3 docs/tests/test_repo_facts.py`, then `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno API suite: n/a - no API change.
- Legacy paths at risk (e.g. `jpa` package, `frontend-swing`): none.

## Playwright Strategy

n/a - no UI surface. The change edits Markdown and a Python counter.

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: none
- Golden path covered: n/a
- Edge / error paths covered: n/a
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop): n/a
- Command: n/a

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: docs only; no image change
- Configuration or `.env` keys to add (add to `.env.example`, never commit secrets): none
- Feature flag: no
- Smoke test after deploy (Gate 5): `python3 docs/tests/test_repo_facts.py`

## Rollback Strategy

- Revert safe: yes. The documents and the script revert together. No data is written.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: the SAD keeps generated numbers until the revert lands

## Migration Plan

Run `python3 workspace/sdlc/generate-repo-facts.py` once to fill the markers. Later edits run the same command.

## Open Questions

None.
