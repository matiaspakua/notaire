# ai-sdlc-kit-adoption Specification

## Purpose

Notaire obtains the portable AI SDLC kit from its independent product repository
at the owner-approved commit (kit 2.0.0 on maint/1.1; the pin commit has no git tag)
while keeping the stable `framework/ai-sdlc` path and adopter profile under `.aisdlc/`.

## Requirements

### Requirement: AI SDLC path is a git submodule pinned to the owner-approved commit

Notaire MUST record `framework/ai-sdlc` as a git submodule of
`https://github.com/draclab/ai_sdlc.git` and MUST pin the recorded commit to
`a6437e3e629644a1ed3a3b879b4c146de45b514a` (the `maint/1.1` tip that reports kit
version 2.0.0, includes the generic lifecycle skills from ai_sdlc#29 / #2463, and
whose preflight checks one architecture model, #2626).
That commit has no git tag. Notaire MUST NOT vendor a second copy of the kit
tree and MUST NOT publish `aisdlc-v*` release tags from the Notaire repository.

#### Scenario: gitmodules points at the kit product

- **WHEN** a developer inspects `.gitmodules`
- **THEN** an entry with `path = framework/ai-sdlc` names the `draclab/ai_sdlc` repository

#### Scenario: pin matches the owner-approved 2.0.0 commit

- **WHEN** the submodule is initialized
- **THEN** `framework/ai-sdlc` resolves to `a6437e3e629644a1ed3a3b879b4c146de45b514a` and the kit reports version 2.0.0

#### Scenario: profile invocation path unchanged

- **WHEN** a developer runs `python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate --list`
- **THEN** the command runs from the submodule path against the Notaire adopter profile
