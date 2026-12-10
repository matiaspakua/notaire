> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).

## Context

See proposal.md. The site renders English on the server and chooses Spanish in the browser.

## Goals / Non-Goals

**Goals:** a count is formatted when it is shown, from the active locale. A translation key does not contain that count.

**Non-Goals:** no date formatting. No change to the counts themselves.

## Decisions

- `es-AR` for Spanish (`1.135`, `0,904`). English stays `en-US`.
- Numeric `Fill` values are formatted in the component. Call sites pass the number.
- Alternative discarded: one dictionary entry per rendered sentence. It goes stale on the next metrics refresh.

## Riesgos / Trade-offs

- [A new page formats with `toLocaleString("en-US")` again] → the formatter test does not scan every file. Review should reject a new hardcoded `en-US` count.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| 1135 and 0.904 in both locales | unit | `github-page/tests/format-number.test.ts` |

- TDD: the assertions name the Spanish and English forms. The implementation uses `Intl`.
- Coverage impact: pages Vitest. Floor unchanged.
- Pages Playwright, including the Spanish coverage smoke, runs because `github-page/` is in the diff.

## Regression Strategy

- Existing tests affected: i18n coverage and outcomes tests.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno: not selected.
- Legacy paths at risk: none.

## Playwright Strategy

The pages group runs Playwright. No product UI change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order: next Pages build.
- Configuration or `.env` keys: none.
- Feature flag: no
- Smoke test after deploy: a Spanish page shows `1.135` for a four-digit count.

## Rollback Strategy

- Revert safe: yes. Counts go back to `en-US` on Spanish pages.
- Database rollback: none.
- Data written under the new behavior after revert: none.
- Blast radius if rollback is delayed: none.
