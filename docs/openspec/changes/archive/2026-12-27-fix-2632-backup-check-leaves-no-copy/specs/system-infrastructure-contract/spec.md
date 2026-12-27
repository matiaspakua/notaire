# system-infrastructure-contract — delta

## ADDED Requirements

### Requirement: The backup check leaves no copy of the office's data

The backup check MUST leave no dump file and no test database after a success, a failure or an interruption. A later check MUST remove what a forced stop left. The application's database MUST stay as it was.

#### Scenario: A finished check leaves no copy

- **WHEN** the backup check ends, whether it passed, failed or was interrupted
- **THEN** no dump file and no test database remains, and the application's database still holds the same records

#### Scenario: The documents name one infrastructure version

- **WHEN** a current document names an infrastructure version
- **THEN** that version is the one `AGENTS.md` names
