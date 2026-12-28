# ADR-041: Protocol number rules

- Status: Accepted
- Date: 2026-12-28
- Issue: #2614
- Scope: Deeds, folios, folio types and the auxiliary protocol

## Context

The backend read a deed number or a folio, decided, then wrote. The database had no uniqueness rule of its own. Two people working at once could both pass the check. `linkFolio` overwrote a taken folio and ignored a missing one. `isInUse` read only the status text. The next auxiliary number was the highest plus one, read without a lock.

## Decision

PostgreSQL refuses a repeated deed or folio number in one notary, year and protocol. Copies `folios.deed_number` and `folios.is_auxiliary` are kept true by a trigger and by foreign keys `ON UPDATE CASCADE`. Folio numbers use unique index `uq_folios_protocol_number`. Deed numbers use exclusion constraint `ex_folios_protocol_deed_number`, so several folios of one deed stay legal.

One guard, `ProtocolNumberGuard`, locks the notary rows in ascending order, then the folio, then checks the rules. A refusal answers 409 with `details.rule` (`DEED_NUMBER_TAKEN`, `FOLIO_NUMBER_TAKEN`, `FOLIO_TAKEN`, `FOLIO_IN_USE`) and the numbering fields. A linked folio is in use whatever its status says. `Utilizado` without a deed keeps its protection. Auxiliary numbers are the highest of that notary, year and protocol plus one, read under the lock.

V56 stops on existing duplicates and lists them. `check-protocol-numbers.sql` is the same query, read-only. R56 removes the rules and keeps every row.

What must always hold:

1. Two deeds with a folio never share notary, year, protocol and number.
2. Two folios never share notary, year, protocol and number.
3. The number and protocol copied on a folio always equal those of its deed and its type.
4. The deed of a folio, once set, does not change and does not vanish.
5. No deed exists because of a request that was refused.
6. Auxiliary numbers given by the system to one notary and year have no gap.
7. The migration and the check before it list the same rows.

## Options weighed

| Option | Why it was not chosen |
|---|---|
| Only a lock in the application | Direct writes and a forgotten path escape it |
| Only database rules | They cannot say which number is taken, nor number auxiliary deeds without gaps |
| A plain unique index on deed numbers | A deed may have several folios |
| Notary, year and protocol as columns of `deeds` | A deed without a folio has none |
| A table of claimed numbers kept by triggers | More code, and a claim can outlive its deed |
| A trigger that looks for duplicates | Two transactions at once do not see each other's rows |
| A sequence for auxiliary numbers | A sequence does not give a number back after a failure |
| `SERIALIZABLE` transactions | Failures appear at commit and need a retry on every path |

## Consequences

- A repeated number or a taken folio is refused even when someone writes directly in the database.
- A write waits while another write of the same notary runs. No lock timeout is added.
- `btree_gist` must be allowed on a managed database.
- V56 blocks writes on three tables while it runs. Upgrade outside office hours.
- H2 has none of the V56 rules. The PostgreSQL tests prove them.

## Requirements

CU28, CU81, CU86, CU87. Issue #2614.
