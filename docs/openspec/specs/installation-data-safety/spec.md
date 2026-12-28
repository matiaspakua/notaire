# installation-data-safety Specification

## Purpose
TBD - created by archiving change fix-2612-start-keeps-office-data. Update Purpose after archive.
## Requirements
### Requirement: Start keeps existing data

A start of the stack MUST keep existing data unless the operator asks for `--reset`. The output MUST say whether the data was kept, created or erased, and MUST name the volume.

#### Scenario: Every start except reset keeps the data

- **WHEN** data exists and the stack starts with any option except `--reset`, or through `start-all.sh`
- **THEN** no volume is removed and the output says the data was kept

#### Scenario: A saved record survives stop and start

- **WHEN** a record is saved in a development installation and the stack is stopped and started again
- **THEN** the record is still there

### Requirement: Production and unknown data refuse

The development start script MUST refuse a production installation and data it cannot identify. A refusal MUST change nothing.

#### Scenario: Production refuses start and reset

- **WHEN** the development start script runs on a production installation
- **THEN** it changes nothing, exits non-zero and names the production command

#### Scenario: Unknown data refuses

- **WHEN** the data's installation cannot be identified, or Docker does not answer the check
- **THEN** the reset refuses, says why and removes nothing

### Requirement: Reset is explicit and scoped

`--reset` MUST be the only stack option that erases data. It MUST remove only that installation's volumes, and MUST refuse production.

#### Scenario: Reset removes only this installation

- **WHEN** the reset runs on a development installation
- **THEN** only that installation's volumes are removed, the output names them and the stack starts empty

#### Scenario: Unknown option changes nothing

- **WHEN** the start script gets an unknown or mistyped option
- **THEN** it exits non-zero and starts, stops and removes nothing

### Requirement: A wrong password keeps the data

When the configured credentials cannot open the existing data, the start MUST fail, keep the data, and MUST NOT suggest a reset.

#### Scenario: A wrong password keeps the data

- **WHEN** the configured credentials cannot open the existing data and the stack starts
- **THEN** it fails with a message that says so, keeps the data and does not suggest a reset

