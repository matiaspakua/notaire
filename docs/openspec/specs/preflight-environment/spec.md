# preflight-environment Specification

## Purpose

TBD - created by archiving change fix-2442-preflight-e2e-deps. Update Purpose after archive.

## Requirements

### Requirement: Playwright runs with its dependencies installed

`preflight.sh` SHALL install `testing/e2e` dependencies when they are missing before any step that runs
the e2e suite's binaries, including the server-backed Playwright run.

#### Scenario: a fresh worktree reaches the server-backed suites

- **GIVEN** a worktree without `testing/e2e/node_modules`
- **WHEN** a full preflight reaches the Playwright step
- **THEN** the dependencies are installed first and Playwright runs

### Requirement: The OpenAPI types check leaves no file behind

`npm run openapi:types:check` SHALL remove its temporary file whether the comparison passes or fails, and
SHALL still exit non-zero when the types differ.

#### Scenario: the generated types are stale

- **GIVEN** a spec whose types differ from `src/types/api.generated.ts`
- **WHEN** the check runs
- **THEN** it exits non-zero and `src/types/api.generated.check.ts` does not exist

### Requirement: The gate gives the same verdict closed in

The pull-request gate (`aisdlc gate pre-push`) SHALL give the same verdict with network and closed in (no network, writes only in the checkout and the given `TMPDIR`), after the one preparation command has run with network. It SHALL read only prepared data (scanners, vulnerability data, Maven plugins and artifacts, npm packages) on every run.

#### Scenario: Closed-in run of a clean main passes

- **WHEN** the gate runs closed in on macOS after `bash workspace/sdlc/prepare-gate.sh`, with every unit-level group selected
- **THEN** it exits 0, with 0 failed self-test files, and writes nothing outside the checkout and `TMPDIR`

#### Scenario: A planted defect fails at the same check

- **WHEN** a code finding, a secret, a failing test or Tomcat 11.0.26 is planted
- **THEN** the gate fails at the same check with network and closed in

#### Scenario: Missing prepared data fails and says what to run

- **WHEN** a Maven plugin, a scanner or the vulnerability data is missing
- **THEN** the closed-in gate fails and names the missing item and the preparation command

#### Scenario: A GitHub check is never passed closed in

- **WHEN** a check that needs GitHub cannot reach it
- **THEN** the report lists it as not checked and never counts it as passed

#### Scenario: Pass record that cannot be written

- **WHEN** the gate passes in a git worktree whose shared git folder is not writable
- **THEN** it still exits 0 and prints that the pass was not recorded

### Requirement: Every gate temp file honours TMPDIR

Every temporary file or folder a script of the gate or its self-tests makes SHALL be under `TMPDIR`, or under the system's own temp folder when `TMPDIR` is unset.

#### Scenario: Two closed-in runs at once

- **WHEN** two closed-in runs go at once, each with its own checkout and `TMPDIR`
- **THEN** they share no temp file and each gives the verdict it gives alone

#### Scenario: No TMPDIR set

- **WHEN** a developer runs the gate with no `TMPDIR` set, on macOS or Linux
- **THEN** it still passes

#### Scenario: A script that ignores TMPDIR

- **WHEN** a gate script makes a temp file with a bare `mktemp`, `mktemp -t`, `mktemp -d` without a `TMPDIR` template, or a fixed `/tmp/` path
- **THEN** a self-test fails and names the file and line
