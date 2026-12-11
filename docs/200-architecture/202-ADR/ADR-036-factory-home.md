# ADR-036: Where factory docs, generic skills, role templates and local-ai live

**Status:** Accepted — 2026-12-11
**Date:** 2026-12-11
**Deciders:** Decided under the 2026-12-11 policy that pending design decisions are recorded and implemented without a further owner reply. Issue #2463. Use case CU76.
**Related:** ADR-026 (module separation), `framework/ai-sdlc`, `.claude/skills`, `local-ai/`

## Context

The kit is stack-agnostic and must not name this product. #2463 asks to move the factory's own material into the kit: the framework docs, the metrics generators, the skills the profile marks generic, the role-agent templates, and a decision on `local-ai/` (harness plugin or retire).

The metrics generators already call `aisdlc.snapshots`. The ten generic skills name no product. The kit already ships role templates in `.aisdlc/agents` (foreman, implementer, planner, reviewer, steward). The pages under `docs/300-development/306-ai-sdlc-framework/` are the adopter record: they name this product, its issues and its paths. `local-ai/` is a machine harness (local models, omlx, Codex) that reads this repository's Constitution and skills.

## Decision

1. Generic lifecycle skills live in the kit (`.aisdlc/skills`). This repository keeps the same paths as symlinks so the profile, the catalog lint and agents still open `.claude/skills/<name>/SKILL.md`.
2. Generic role templates stay the kit's `.aisdlc/agents`. The agents in `.claude/agents` name this product and stay here.
3. `docs/300-development/306-ai-sdlc-framework/` stays in this repository. The portable factory pages are the kit's own `docs/`. Copying the adopter pages into the kit would put the product name in the kit.
4. `local-ai/` stays in this repository as an optional local harness. It is not moved into the kit and it is not deleted. The kit stays stdlib and names no machine-specific runner.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| Move the generic skills into the kit and leave symlinks here | One pin bump. Agents keep the same path. | One body per skill. The lint still reads the text. | Unchanged for a person who opens the skill. | Accepted |
| Keep a second full copy of each generic skill | No pin. The two copies drift. | The kit does not actually hold the skill an agent runs. | Same until the copies diverge. | Rejected |
| Move `docs/300-development/306-ai-sdlc-framework/` into the kit as-is | A large doc move. | The kit would name this product, which the independence rule forbids. | The adopter record would leave the product docs. | Rejected |
| Delete `local-ai/` | Removes a working local harness and its verify script. | Loses the machine path the module contract documents. | Local foreman and worker commands go away. | Rejected |
| Move `local-ai/` into the kit | The kit would gain omlx, Codex and this product's Constitution paths. | Breaks the stdlib, product-neutral kit. | The harness would run only where those tools exist. | Rejected |

## Consequences

- A generic skill is edited in the kit. The symlink here follows that commit once the pin moves.
- Adopter docs and `local-ai/` remain in this repository. #2463 does not delete them.
- Product role files under `.claude/agents` stay adopter configuration.

## Security

No new trust boundary. `local-ai/` still does not run inside the API process.

## Operational and testing

`docs/tests/test_factory_home.py` checks this record and that each generic `SKILL.md` is a symlink that still resolves. The kit test `tests/test_generic_skills.py` checks the skill bodies name no adopter.
