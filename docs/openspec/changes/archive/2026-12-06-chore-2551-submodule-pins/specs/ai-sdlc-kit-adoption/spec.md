## REMOVED Requirements

### Requirement: AI SDLC path is a git submodule pinned to a release tag

**Reason**: The owner approved consuming `main` at kit 1.2.0. That commit has no git tag, so the requirement can no longer say the pin is `aisdlc-v1.1.0` or a later published tag.
**Migration**: The added requirement below pins `47d0f074a8c1d0b58ea4e324ca974e328090aded`.

#### Scenario: gitmodules points at the kit product

- **WHEN** a developer inspects `.gitmodules`
- **THEN** an entry with `path = framework/ai-sdlc` names the `draclab/ai_sdlc` repository

#### Scenario: pin matches aisdlc-v1.1.0

- **WHEN** the submodule is initialized
- **THEN** `framework/ai-sdlc` resolves to the commit of tag `aisdlc-v1.1.0` and the kit reports version 1.1.0

#### Scenario: profile invocation path unchanged

- **WHEN** a developer runs `python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate --list`
- **THEN** the command runs from the submodule path against the Notaire adopter profile

## ADDED Requirements

### Requirement: AI SDLC path is a git submodule pinned to the owner-approved commit

Notaire MUST record `framework/ai-sdlc` as a git submodule of
`https://github.com/draclab/ai_sdlc.git` and MUST pin the recorded commit to
`47d0f074a8c1d0b58ea4e324ca974e328090aded` (the `main` tip that reports kit
version 1.2.0 and includes the shallow-checkout fix from ai_sdlc#1). That
commit has no git tag; `aisdlc-v1.1.0` remains the previous tag and MUST NOT
be the recorded pin. Notaire MUST NOT vendor a second copy of the kit tree
and MUST NOT publish `aisdlc-v*` release tags from the Notaire repository.

#### Scenario: gitmodules points at the kit product

- **WHEN** a developer inspects `.gitmodules`
- **THEN** an entry with `path = framework/ai-sdlc` names the `draclab/ai_sdlc` repository

#### Scenario: pin matches the owner-approved 1.2.0 main commit

- **WHEN** the submodule is initialized
- **THEN** `framework/ai-sdlc` resolves to `47d0f074a8c1d0b58ea4e324ca974e328090aded` and the kit reports version 1.2.0

#### Scenario: profile invocation path unchanged

- **WHEN** a developer runs `python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate --list`
- **THEN** the command runs from the submodule path against the Notaire adopter profile
