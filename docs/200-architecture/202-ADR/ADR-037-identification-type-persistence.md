# ADR-037: Move one persistence aggregate at a time, starting with identification type

**Status:** Accepted — 2026-12-11
**Date:** 2026-12-11
**Deciders:** Decided under the 2026-12-11 policy that pending design decisions are recorded and implemented without a further owner reply. Issue #2348. Use case CU76. Epic #1693.
**Related:** ADR-030 (Ports and Adapters)

## Context

`business/` still holds the shared JPA model. ADR-030 rule 4 puts each persistence entity in `adapter.out.persistence.<context>`, with a mapper to a JDK-only domain type, and no Jackson or transport DTO on the entity. Issue #2348 lists 49 entities and asks to start with the smallest.

`IdentificationType` is that aggregate. The domain record already exists (`id`, `name`, `characters`, `version`). The JPA class was a `Persistable` with Jackson and JAXB annotations and an unused inverse collection of people. The foreign key is owned by the person row. Controllers already return DTOs, not the entity.

## Decision

1. Extract one aggregate per change. This change is identification type only. The other 48 `business` entities stay until their own change.
2. The JPA class and its Spring Data repository move to `adapter.out.persistence.identification`. The entity name stays `IdentificationType`, so queries that name the entity keep working. The table and columns do not change.
3. The entity has no Jackson, JAXB, or DTO imports. The unused inverse collection of people is not copied. Deleting a type that people still use is still refused by the usage port.
4. `Person`, `Identification`, and `DeedManagement` still point at the moved class until those aggregates move. That dependency is from the legacy model to the slice, and it is temporary.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| Move identification type first and leave the other entities | One slice, the R8 baseline shrinks by the dependents that only needed this type and its repository. | The pattern is proven on the smallest aggregate. JSON stays the DTO contract. | Catalog create, rename, and delete behave as they do today. | Accepted |
| Move all 49 entities in one change | Every repository, report, and integration test that touches the shared model changes together. | A single review cannot see one aggregate. | The same behavior, with a much larger chance of a mapping mistake. | Rejected |
| Keep the JPA class in `business` and only add a domain record | No move. The domain record already exists. | JPA stays a shared model. The issue stays open with no pattern. | No change. | Rejected |
| Rename the entity so JPQL must be rewritten | Every query that says `IdentificationType` changes. | More churn for the same table. | Risk of a query that no longer resolves. | Rejected |

## Consequences

- The next aggregates follow the same shape: slice entity, slice repository, mapper already on the adapter, R8 baseline shrunk, no JSON change.
- Legacy classes may reference this entity until they move. New code outside `adapter.out` does not.

## Security

No new endpoint and no change to who may create or delete a type.

## Operational and testing

`IdentificationTypeEntityPlacementTest` reads the slice source and requires the legacy file to be gone. The persistence adapter tests still map a stored row to the domain record. The R8 baseline only shrinks.
