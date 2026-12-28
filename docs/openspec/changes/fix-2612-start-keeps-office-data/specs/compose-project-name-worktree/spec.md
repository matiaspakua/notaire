## ADDED Requirements

### Requirement: Stop uses the same Compose project name as start

`workspace/stack/stop.sh` MUST export `COMPOSE_PROJECT_NAME` as `notaire` when unset, so a linked worktree stops the same project that start created.

#### Scenario: unset project name on stop

- **WHEN** an operator runs `bash workspace/stack/stop.sh` without `COMPOSE_PROJECT_NAME` set
- **THEN** the script exports `COMPOSE_PROJECT_NAME=notaire`
