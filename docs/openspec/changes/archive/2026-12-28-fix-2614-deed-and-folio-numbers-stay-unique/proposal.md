# Deed numbers, folio numbers and a folio's deed stay unique (#2614)

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan (scenarios, tests, write set, decision, threats) is the change record
> [`../deed-and-folio-numbers-stay-unique.md`](../../deed-and-folio-numbers-stay-unique.md) (factory intent NOTA-4).

| Field | Value |
|-------|-------|
| GitHub Issue | #2614 |
| Use Case | CU28 – Ingresar nuevos folios; CU81 – Gestión de Trámites en Protocolo Auxiliar; CU86 – Controlar Numeración Correlativa de Escrituras; CU87 – Vincular Escritura a Folio y Copia a Testimonio |
| Branch | `factory/NOTA-4` |
| Gate 1 status | passed (`openspec validate --strict`, `validate-sdlc-plan.sh`) |

## Objetivo

The protocol is the official record of which deed has which number and which folio. Today the backend checks a number or a folio and then saves it as a separate step, so two people working at once can both pass the check. After this change the database refuses a repeated number or a taken folio, and a refused save names the number or folio.

## What Changes

- PostgreSQL refuses a second deed with a folio under the same number, and a second folio with the same number, within one notary, year and protocol.
- Every write path obeys and answers 409 with the taken number or folio: create and edit a deed, create, edit and delete a folio, link a folio, start an auxiliary deed, and change a folio type between protocols.
- A folio is taken only while it is free. Deed and folio are saved together or not at all.
- A linked folio is in use whatever its status says. `Utilizado` without a deed keeps its protection.
- Auxiliary deeds started at once get consecutive numbers, with no repeat and no gap.
- The three pages show the refusal in Spanish and in English and keep what was typed.
- Operators get V56, a read-only check, an operator page and R56.

Unchanged: the gap rule and its 400, the notary types principal deed numbers, the routes and the permissions.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| No two deeds with a folio in the same notary, year and protocol share a number | CU86, #2614 | Changed |
| No two folios of the same notary, year and protocol share a number | CU28, #2614 | New |
| A folio linked to a deed cannot be given to another deed, unlinked by an old form or deleted | CU87, #2614 | Changed |
| A folio marked `Utilizado` without a deed stays protected | CU87, #838 | Made explicit |
| Auxiliary deeds of one notary and year get consecutive numbers without a gap | CU81, #2614 | Changed |
| A gap in the deed numbers still needs a justification | CU86, #2545 | Made explicit |

## Capabilities

### New Capabilities

- none: the four existing specifications below carry the new rules.

### Modified Capabilities

- `numeracion-escrituras`: uniqueness is held by the database, every path that can repeat a deed number answers 409, and the refusal names the number.
- `folio-vinculacion-escritura`: a folio is taken only while free, a missing folio stores no deed, and a linked folio stays with its deed.
- `folio-instance-hexagon`: in use follows the link or `Utilizado`; folio numbers are unique in one notary, year and protocol.
- `protocolo-auxiliar`: concurrent starts get consecutive numbers; a taken folio answers 409; a failed start gives the number back.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | V56, guard, named 409, auxiliary numbering, search by number |
| `frontend` | yes | Deeds, folios and auxiliary pages show the refusal and keep typed data |
| `frontend-swing` | no | Retired |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: Deed, Folio, FolioType
- Endpoints: `POST /deeds`, `PUT /deeds/{id}`, `POST /folios`, `PUT /folios/{id}`, `DELETE /folios/{id}`, `POST /auxiliary-protocol/deeds`, `PUT /folio-types/{id}`. A refusal is 409 with `ErrorResponse`. The folio 409 body changes from empty to `ErrorResponse` (**BREAKING** if `oasdiff` reports it).
- Database (Flyway `V56`): `V56__protocol_number_rules.sql`; rollback `R56__protocol_number_rules.sql`
- Configuration / `.env`: none
- Dependencies: PostgreSQL extension `btree_gist`

### Write set

- `backend-api/src/main/java/com/licensis/notaire/adapter/in/web/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/deed/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/folio/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/notebook/**`
- `backend-api/src/main/java/com/licensis/notaire/application/**`
- `backend-api/src/main/java/com/licensis/notaire/config/GlobalExceptionHandler.java`
- `backend-api/src/main/java/com/licensis/notaire/domain/folio/**`
- `backend-api/src/main/java/com/licensis/notaire/exception/**`
- `backend-api/src/main/java/com/licensis/notaire/repository/**`
- `backend-api/src/main/resources/db/migration/V56__protocol_number_rules.sql`
- `backend-api/src/main/resources/db/migration/R56__protocol_number_rules.sql`
- `backend-api/tools/check-protocol-numbers.sql`
- `backend-api/src/test/java/com/licensis/notaire/**`
- `backend-api/src/test/resources/**`
- `backend-api/openapi/openapi.yaml`
- `backend-api/openapi/accepted-breaking-changes.d/2614-protocol-numbers.txt`
- `frontend/src/types/**`
- `frontend/src/lib/mutation-error.ts`
- `frontend/src/hooks/**`
- `frontend/src/app/dashboard/deeds/**`
- `frontend/src/app/dashboard/administration/folios/**`
- `frontend/src/app/dashboard/protocol/auxiliary/**`
- `frontend/src/tests/unit/**`
- `frontend/messages/es.json`
- `frontend/messages/en.json`
- `docs/openspec/changes/deed-and-folio-numbers-stay-unique.md`
- `docs/openspec/changes/fix-2614-deed-and-folio-numbers-stay-unique/**`
- `docs/openspec/changes/archive/*-fix-2614-deed-and-folio-numbers-stay-unique/**`
- `docs/openspec/specs/**`
- `docs/100-business/102-use-cases/CU28 – Ingresar nuevos folios.md`
- `docs/100-business/102-use-cases/CU81 – Gestión de Trámites en Protocolo Auxiliar.md`
- `docs/100-business/102-use-cases/CU86 – Controlar Numeración Correlativa de Escrituras.md`
- `docs/100-business/102-use-cases/CU87 – Vincular Escritura a Folio y Copia a Testimonio.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/202-ADR/ADR-041-protocol-number-rules.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/205-data-model/Diccionario de Datos.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/209-deployment/PROTOCOL-NUMBERS-UPGRADE.md`
- `docs/300-development/303-testing/**`
- `CHANGELOG.md`

### Architecture review

PostgreSQL holds the uniqueness rules on copies that a trigger and cascading foreign keys keep true. One guard locks the notary, then the folio, and names the refusal. Recorded as ADR-041. LikeC4 is unchanged: no new container, route or store.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/202-ADR/ADR-041-protocol-number-rules.md` | New ADR: database rules, guard, named refusal |
| `docs/200-architecture/202-ADR/README.md` | Index row for ADR-041 |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | `folios.deed_number`, `folios.is_auxiliary`, unique and exclusion rules |
| `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md` | Threats T1 to T7 |
| `docs/200-architecture/209-deployment/PROTOCOL-NUMBERS-UPGRADE.md` | Operator page for the pre-upgrade check |
| `docs/200-architecture/209-deployment/README.md` | Link to the operator page |
| `docs/100-business/102-use-cases/CU28 – Ingresar nuevos folios.md` | Folio numbers unique; linked folio in use |
| `docs/100-business/102-use-cases/CU81 – Gestión de Trámites en Protocolo Auxiliar.md` | Concurrent starts; taken folio 409 |
| `docs/100-business/102-use-cases/CU86 – Controlar Numeración Correlativa de Escrituras.md` | Database uniqueness; 409 names the number |
| `docs/100-business/102-use-cases/CU87 – Vincular Escritura a Folio y Copia a Testimonio.md` | Folio taken only while free |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | `TS-0164` and `TS-0165` |
| `docs/openspec/specs/numeracion-escrituras/spec.md` | Permanent specification, from this change's delta |
| `docs/openspec/specs/folio-vinculacion-escritura/spec.md` | Permanent specification, from this change's delta |
| `docs/openspec/specs/folio-instance-hexagon/spec.md` | Permanent specification, from this change's delta |
| `docs/openspec/specs/protocolo-auxiliar/spec.md` | Permanent specification, from this change's delta |
| `CHANGELOG.md` | Deed and folio numbers stay unique under concurrent writes |

## Out of Scope

- Renumbering or correcting duplicates that already exist
- Assigning deed numbers automatically in the principal protocol
- Refusing to change, unsign or delete a signed deed
- Refusing to save a deed from an outdated screen
- Releasing a folio linked by mistake
- Offering only free folios on the deeds page, and editing deeds with several folios
- Making notebook and registration draft numbers unique
- Alerting the office when folio numbers are missing from the sequence (#95)
