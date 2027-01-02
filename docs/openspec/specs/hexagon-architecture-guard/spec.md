# hexagon-architecture-guard Specification

## Purpose

TBD - created by archiving change test-1695-archunit-hexagon-rules. Update Purpose after archive.
## Requirements
### Requirement: Hexagon dependency rules are enforced with a shrink-only baseline

The build MUST fail when production code adds a dependency forbidden by the hexagon rules, and MUST fail when the baseline lists a dependency that no longer exists.

#### Scenario: new violation fails

- **WHEN** a class in adapter.in depends on a repository class that is not in the baseline
- **THEN** the guard fails and names the dependency

#### Scenario: stale baseline entry fails

- **WHEN** the baseline lists a dependency that production code no longer has
- **THEN** the guard fails and asks for the entry to be removed

#### Scenario: current state passes

- **WHEN** the guard runs on the code at the time the baseline was written
- **THEN** it passes

### Requirement: Application framework use is an explicit allow-list

Classes in the application layer MUST NOT depend on Spring except Service and Transactional, nor on JPA, Hibernate or Jackson.

#### Scenario: allow-list

- **WHEN** an application class uses a Spring type other than Service or Transactional
- **THEN** it is reported as a violation

### Requirement: ArchUnit guards every legacy package

`LegacyPackageArchitectureTest` (rule R8) SHALL report every dependency from outside the legacy packages on
`com.licensis.notaire.repository`, `.business` or `.dto`, which covers ports and use cases that speak legacy web
DTOs. Existing dependencies are recorded once in `legacy-dependents-baseline.txt`, a new shrink-only baseline
registered as an `aisdlc` ratchet.

#### Scenario: A new port on a legacy DTO fails

- **WHEN** a class in `application.*` imports a class from `com.licensis.notaire.dto` that is not in the baseline
- **THEN** `LegacyPackageArchitectureTest` fails with an R8 new violation

#### Scenario: A new dependent of the legacy JPA model fails

- **WHEN** a class outside the legacy packages starts using a class from `business` or `repository` that is not in the baseline
- **THEN** `LegacyPackageArchitectureTest` fails with an R8 new violation

#### Scenario: Fixing a recorded dependency shrinks the baseline

- **WHEN** a recorded dependency disappears
- **THEN** the test fails until `-Darchitecture.baseline=shrink` removes the line, and `aisdlc ratchet` refuses any added line

### Requirement: The audit package uses no old entity or repository

No class of `com.licensis.notaire.audit` SHALL depend on
`com.licensis.notaire.business` or `com.licensis.notaire.repository`. A source
file of that package SHALL NOT name Person, User or AuditRecord of the old
business package, by import (even unused) or by full name in code. The rule
has no list of exceptions.

#### Scenario: No compiled class of the audit package depends on an old entity or repository

- **WHEN** the architecture tests run
- **THEN** no class of `com.licensis.notaire.audit` depends on
  `com.licensis.notaire.business` or `com.licensis.notaire.repository`

#### Scenario: The R8 list lost its three AuditAspect lines

- **WHEN** the R8 list is read
- **THEN** it no longer holds the three `AuditAspect` lines and has gained none

#### Scenario: A source of the audit package names no old entity or repository

- **WHEN** a class of the audit package names Person, User or AuditRecord, by
  import (even unused) or by full name in code
- **THEN** one test fails and names the class and the entity, even if the R8
  list holds that line

#### Scenario: Every way of naming an old entity is reported

- **WHEN** a sample source names an old entity by unused import, static import,
  full name in code or wildcard import
- **THEN** the test reports the class and the entity, and a name that appears
  only in a comment is not reported

