> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

See proposal.md — Objetivo. `DeedService.validateNumbering` reads `Deed.idFolio` (`@Transient`) or, for an already stored deed, the folio linked by id. `DeedOpsAdapter.create` calls `save` and only then `linkFolio`. `applyCommand` never calls `setIdFolio`.

## Goals / Non-Goals

**Goals:**

- The deed passed to `save` on create carries `command.idFolio()`.
- The unit test that asserts that id is seen failing while the copy is missing.

**Non-Goals:**

- No change to the HTTP mapping. `DuplicateDeedNumberException` already uses 409.
- No change to gap rules. `DeedServiceTest` already covers them when `idFolio` is set.

## Decisions

- Set the transient id inside `applyCommand`, which create and update both use. An update that sends `idFolio` is validated against that folio. An update that omits it sets null, and the service falls back to the folio already linked by deed id.
- Alternative discarded: call `linkFolio` before `save`. The folio's deed foreign key would point at an unsaved deed.

## Riesgos / Trade-offs

- [An update with a wrong `idFolio` validates against the wrong folio] → the command already means "this folio". The previous code ignored it on update as well as create.
- [TS-0160 is not in this repo] → the unit test locks the adapter. Preflight `--full` runs Playwright when the testing checkout and the stack are present.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Duplicate number on a folio-linked create | unit | `DeedOpsAdapterStatusTest.createCopiesFolioIdBeforeSave` plus `DeedServiceTest.shouldRejectSaveWhenNumberIsDuplicate` |

- New unit tests: the adapter method above.
- New integration tests: none. The service test already throws `DuplicateDeedNumberException` when `idFolio` is set.
- TDD: the adapter test failed with `Expecting actual not to be null` before the copy.
- Coverage impact: one extra line in an already tested class. The JaCoCo floor is not lowered.

## Regression Strategy

- Existing tests affected: `DeedOpsAdapterStatusTest.createDefaultsStatus` still creates with a null folio.
- Full suite command: `bash workspace/sdlc/preflight.sh --full`.
- HTTP/Bruno API suite: included in that `--full` run when the stack starts.
- Legacy paths at risk: none.

## Playwright Strategy

n/a - no UI surface in this repository. TS-0160 lives in notaire-testing and calls the API. The product screen is unchanged.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: the API change ships with the next image tag, not with this merge (#2001).
- Configuration or `.env` keys to add: none.
- Feature flag: no
- Smoke test after deploy (Gate 5): the second create of the same number for one folio returns 409.

## Rollback Strategy

- Revert safe: yes. Reverting the adapter restores the old 201 on duplicates. No schema change.
- Database rollback: none needed
- Data written under the new behavior after revert: deeds created after the fix stay. A duplicate that was rejected was not stored.
- Blast radius if rollback is delayed: duplicates are refused. That is the intended rule.
