## ADDED Requirements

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
