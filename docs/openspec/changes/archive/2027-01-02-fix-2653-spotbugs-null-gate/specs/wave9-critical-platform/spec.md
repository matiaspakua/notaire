# wave9-critical-platform — delta

## MODIFIED Requirements

### Requirement: CI scanners fail the build

Trivy SHALL fail the job on CRITICAL findings; Checkstyle and SpotBugs SHALL
fail when findings exceed the recorded ratchet baseline (#566). SpotBugs SHALL
also fail the pull request gate and the Code Quality job when the report holds
any unsuppressed `NP_NULL_ON_SOME_PATH`, whatever the total (#573). Every
silenced case SHALL name one exact class and a written reason.

#### Scenario: Trivy CRITICAL fails CI

- **WHEN** Trivy reports one or more CRITICAL vulnerabilities in the gated scan
- **THEN** the CI job fails

#### Scenario: Every filter entry names a class and a reason

- **WHEN** the check reads the delivered SpotBugs filter
- **THEN** it passes, and an entry without a class, without a reason, or broad
  enough to hide a null path elsewhere fails the build and is named

#### Scenario: The build reads the filter

- **WHEN** the SpotBugs plugin runs
- **THEN** it reads `backend-api/spotbugs-exclude.xml` and the analysis is not
  narrowed

#### Scenario: An incomplete report never passes

- **WHEN** the SpotBugs report is missing, cut, old, empty, or covers fewer
  classes than were compiled
- **THEN** the check fails

#### Scenario: Preflight stops before the kit records a pass

- **WHEN** the pull request gate finds a null path
- **THEN** it exits 1 and the kit is never called

#### Scenario: A null path fails below the maximum

- **WHEN** a new `NP_NULL_ON_SOME_PATH` enters the backend and the total is
  below the recorded maximum
- **THEN** the pull request gate and the Code Quality job fail and name its
  class, method and line

#### Scenario: A copy of a testimony with no movements still answers

- **WHEN** a copy of a testimony with no movements is requested
- **THEN** the API gives its defined answer and no server error

#### Scenario: A property update with no cadastral designation still answers

- **WHEN** a property is updated with no cadastral designation
- **THEN** the API answers 400 and no server error
