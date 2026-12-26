# patched-dependencies — delta

## Purpose

Runtime dependencies stay at or above the patched release of each known HIGH/CRITICAL CVE.

## MODIFIED Requirements

### Requirement: Patched runtime libraries

The backend runtime classpath SHALL use releases at or above the fixed version of every known HIGH/CRITICAL CVE on the release line in use, for embedded Tomcat and Jackson 2 and 3, as managed by the Spring Boot parent with no hand-made version override of them in `pom.xml`.

#### Scenario: Patched Tomcat

- **WHEN** the backend classpath is resolved
- **THEN** tomcat-embed-core reports 11.0.29 or later on the 11.0 line

#### Scenario: Patched Jackson

- **WHEN** the backend classpath is resolved
- **THEN** jackson-core and jackson-databind report at least 2.21.9 (2.21 line) or 2.22.3 (2.22 line), and 3.1.9 (3.1 line) or 3.2.3 (3.2 line)

#### Scenario: No hand-made override of a Boot-managed version

- **WHEN** the root `pom.xml` is read
- **THEN** it sets none of `tomcat.version`, `jackson-2-bom.version` and `jackson-bom.version`
