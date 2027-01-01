# AGENTS.md — Notaire Agent Reference

Single entry point for coding agents. `CLAUDE.md` imports this file.

## Authority

**[`CONSTITUTION.md`](CONSTITUTION.md) is highest process authority.**  
Always-loaded digest: [`CONSTITUTION-AGENT-CARD.md`](CONSTITUTION-AGENT-CARD.md).  
Load the full Constitution when deciding gates, exceptions, or DoD.

**Principles (CONSTITUTION §2):** KISS — Keep It Simple; bounded Boy Scout — leave
touched code cleaner in the same PR without behavior change; **self-improve while
delivering (P12)** — feed friction into gates, skills, docs and follow-on Issues
(see full Constitution). Same duty applies in `framework/ai-sdlc`.

## Mandatory workflow (load on change)

Before any code change:

1. Confirm GitHub Issue + Use Case.
2. OpenSpec Gate 1 from `docs/` (`openspec` + `bash workspace/sdlc/validate-sdlc-plan.sh`).
3. Branch `<type>/<#>_description` from updated `main`.
4. TDD — failing tests first, then implement.
5. Tests of the touched modules; Playwright specs for UI changes. A PR is ready when `bash workspace/sdlc/preflight.sh` (the pre-push hook) has passed locally; GitHub does not re-run it on the pull request (#2001, #2493). Before a release: `bash workspace/sdlc/preflight.sh --all` and `bash workspace/sdlc/run_pipeline.sh` (security phase: `python3 security/run_gates.py --profile local`). A high-risk PR (auth, Flyway on existing rows, REST contract) opts in with `PREFLIGHT_FULL=1 git push`.
6. Permanent docs + Conventional Commits + PR (`Closes #…`). Owner coverage **target >90%** across the pyramid (#2046); enforced JaCoCo/Vitest floors are raise-only and may lag — never lower without ADR; never claim 90% while floors lag.

Operational detail (load when implementing): `.claude/rules/ai-agent-workflow.md` and
`.claude/skills/ai-agent-workflow/SKILL.md`.

## On-demand rules (do not always-load)

| When touching | Load |
|---------------|------|
| Any Java/backend | `.claude/rules/programming.md`, `.claude/rules/code-quality.md`, `.claude/skills/java/SKILL.md`, `.claude/skills/backend/SKILL.md` |
| Flyway / schema | `.claude/rules/database-migrations.md`, `.claude/skills/flyway/SKILL.md` |
| Frontend / forms / theme | `.claude/rules/ui-ux-design.md`, `.claude/skills/frontend-design/SKILL.md`, vendored `.claude/skills/impeccable/SKILL.md` (pbakaus/impeccable 4.8.1, Apache-2.0) |
| Any backend/frontend structure, ports, adapters | `.claude/rules/hexagonal-architecture.md`, `.claude/skills/hexagonal-arch/SKILL.md` (ADR-030) |
| Refactors | `.claude/rules/refactoring.md` |
| CI / Docker / observability | `.claude/agents/devops-engineer.md`, `.claude/skills/devops/SKILL.md` |
| Security review | `.claude/agents/security-auditor.md`, `.claude/skills/secure-threat-modeling/SKILL.md` |
| OpenSpec propose/apply | `.claude/skills/openspec-*/SKILL.md` |
| Milestones, roadmap, lanes | `.claude/agents/project-manager.md`, `.claude/skills/project-management/SKILL.md`, `docs/300-development/305-project-management/` |

All agent fleets share the Roadmap, KANBAN, Agent queue, and derived-lane
claim protocol documented in `docs/300-development/305-project-management/`;
do not create a runtime-specific backlog or `lane:*` labels.

General hygiene (short): `.claude/rules/general.md` — load at session start if needed;
prefer skills over pasting full rule bodies into context.

## Repository knowledge (repolens)

RepoLens lives in the git submodule `framework/repolens`
([`draclab/repolens`](https://github.com/draclab/repolens)). After clone or pull:
`git submodule update --init --recursive`. It is the default mechanism for code
knowledge and navigation in this factory. The kit reaches it through the
`[knowledge]` command (`aisdlc knowledge` and the MCP server). It does not
import the package.

Route the lookup. Do not send every question to RepoLens.

- You do not know the file or symbol: `repolens search` first. If the top hit is not usable, `rg`, then `repolens miss "<query>"`.
- You know the exact symbol, path, or string: `rg` first. A search costs about 2s here; a direct `rg` is usually under 0.2s and was as accurate or better on exact lookups in the factory loop.
- You need callers of a known symbol: `repolens impact <symbol>`. If it returns no production file, `rg` and `repolens miss "<symbol> callers"`.
- After a merge or pull, run `bash framework/repolens/bin/repolens refresh --background` if the git hooks are not installed. A query that still sees a stale index starts that same refresh and answers immediately. It does not wait for the refresh.

Sample a paired grep-vs-repolens locate every third implemented issue, and on every miss. Do not pair them on every issue. Numbers: `framework/repolens/bench/results/factory-kpis.json` and `factory-loop-comparison.md`. Health: `bash framework/repolens/bin/repolens doctor`. Usage: `… report` (#2298). Refresh benches, snapshots and factory metrics: `python3 workspace/ci/refresh-factory-evidence.py` (`--check` for staleness, #2469).

## Modules

```bash
python3 workspace/modules.py list
python3 workspace/modules.py affected <path>
python3 workspace/modules.py verify <module>|--all
```

See `workspace/modules.yaml` and each module’s `MODULE.md`.

## Cloud fleet

Cursor Cloud AI SDLC: `docs/300-development/304-ai-sdlc-cloud/`.
Foreman: `.claude/agents/cloud-foreman.md`. Does not use `local-ai/`.
Hex-fleet do/don’t (#1693): `docs/300-development/304-ai-sdlc-cloud/FLEET-LESSONS-HEX-1693.md`
(+ `MAC-LOCAL-VS-CI.md`).

## Submodules and fleet pins (#2512 / #2514)

After clone or pull: `git submodule update --init --recursive`.

| Path | Product | Release pin |
|------|---------|-------------|
| `infra/` | https://github.com/matiaspakua/infrastructure | tag `infra-v1.2.1` (`440aa6837744de039b034a34e7d3b924c9b1dd17`) |
| `security/` | https://github.com/matiaspakua/notaire-security | tag `security-v1.0.6` (`385a642dae5c840adf729ddbb9690776c2296486`) |
| `framework/ai-sdlc/` | https://github.com/draclab/ai_sdlc | `maint/1.1` `27918ec2326f0093613d1cbb7f4baa6ff7550a99` (kit 2.0.0; includes #29; no git tag on this commit) |
| `framework/repolens/` | https://github.com/draclab/repolens | `main` `6f6a74cd05e75ceb4cb1d4ceae73d5d86bf26cab` (0.12.0; no git tag) |
| (workflows) | https://github.com/matiaspakua/notaire-testing | tag `testing-v1.1.0` (`769896822a658bd5d87a8b0b91054977ca617a6c`) |
Notaire publishes [`ops/system.yaml`](ops/system.yaml) so infrastructure can manage the system
(metrics/logs/traces + descriptor). Kit releases are owned by `draclab/ai_sdlc`, not this repo.
Four-fleet sync: [`docs/300-development/MULTI-TEAM-CONTRACT.md`](docs/300-development/MULTI-TEAM-CONTRACT.md).
Local QA suites: set `NOTAIRE_TESTING_ROOT` to a clone of `notaire-testing` (see `testing/README.md`).

`NOTAIRE_GH_SECRET` is a classic PAT for private `draclab` checkouts only. Never print it, log it, or commit it, and do not replace the `matiaspakua` insteadOf. Configure git with:

```bash
git config --global url."https://x-access-token:${NOTAIRE_GH_SECRET}@github.com/draclab/".insteadOf "https://github.com/draclab/"
```

## AI SDLC framework (#1958)

Stack-agnostic kit submodule `framework/ai-sdlc/` (Notaire profile `.aisdlc/aisdlc.toml`):
`python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate --list`.
Baselines only shrink (`… ratchet`); the skills catalog is linted (`… skills`).

## Context budget (#1259)

Always-loaded set must stay ≤8,000 tokens (bytes/4) per
`python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml budget` (`[context]` in the profile).
Do not re-add bulk `@` rule imports or `alwaysApply: true` on large skills.
