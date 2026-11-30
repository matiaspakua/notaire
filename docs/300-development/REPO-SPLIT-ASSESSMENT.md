# Four-repository split assessment

Date: 2026-11-30. This assessment covers `notaire` at `f83f04b79dfe`,
`infrastructure` at `a00954720ef8`, `notaire-security` at `654c7512cfb0`, and
`notaire-testing` at `9ee236dbc851`. Ownership uses the planning assumption:
NT-3 notaire, NT-4 infrastructure, NT-5 notaire-security, NT-6
notaire-testing, and NT-7 cross-repo-refs.

## Boundaries

Notaire is the product and fleet repository. Infrastructure and security are
gitlink submodules; notaire-testing is a reusable workflow dependency and
`testing/` is a stub. Infrastructure reads the published `ops/system.yaml`
seam. No code was moved in this assessment.

## Submodules and pins

`.gitmodules` pins `infra` to `a00954720ef8` and `security` to
`654c7512cfb0`, matching the satellite bases. It also pins the AI-SDLC and
RepoLens framework gitlinks. Testing is a workflow SHA, not a gitlink. The
checker can resolve an uninitialised gitlink against a satellite passed by
`--repo`.

## Paths and references

The checker is `workspace/sdlc/check-broken-paths.py`. Run it from notaire:

```bash
python3 workspace/sdlc/check-broken-paths.py --repo infrastructure=../infrastructure --repo notaire-security=../notaire-security --repo notaire-testing=../notaire-testing
```

It indexes tracked files once per repository, ignores archive paths, URLs,
anchors, globs, templates, and fenced Markdown, and is tested by
`workspace/tests/test_check_broken_paths.py`, the first guard in
`workspace/verify.sh`.

### Baseline output

The baseline command exits 1 with `summary: 253 finding(s)` because the baseline
is not yet a zero-findings gate. When a submodule is initialised, the checker
resolves against its working tree (`git -C <sub> ls-files`); otherwise it
resolves against the pinned commit via `--repo` (matching `infra` to
`infrastructure` and `security` to `notaire-security` via `.gitmodules` URLs).
Exact output is deterministic; selected output that establishes every
split-specific broken class follows.

```text
infrastructure/MODULE.md:25: link -> ../workspace/modules.yaml (missing)
notaire/.github/workflows/sdlc-process.yml:131: workdir -> testing/e2e (missing)
notaire/.github/workflows/sdlc-process.yml:197: workdir -> testing/e2e (missing)
notaire/.aisdlc/project.yml:34: path -> ^testing/e2e/tests/ (missing)
notaire/frontend/README.md:47: link -> ../testing/e2e (missing)
notaire/workspace/modules.yaml:40: manifest -> framework/ai-sdlc/verify.sh (unresolved)
notaire/workspace/modules.yaml:52: manifest -> framework/repolens/verify.sh (unresolved)
notaire-testing/MODULE.md:5: call -> workspace/sdlc/preflight.sh (missing)
```

### Finding map

| Satellite | Standalone skipped | As submodule skipped |
|---|---:|---:|
| infrastructure | 41 | 0 |
| notaire-security | 56 | 2 |
| notaire-testing | 4 | 0 |

| Finding | Owner | Disposition |
|---|---|---|
| `.github/workflows/sdlc-process.yml:131` `testing/e2e` | cross-repo-refs (NT-7) | Remove stale workdir or check out QA. |
| `.github/workflows/sdlc-process.yml:197` `testing/e2e` | cross-repo-refs (NT-7) | Same in scheduled job. |
| `.aisdlc/project.yml:34` `^testing/e2e/tests/` | notaire (NT-3) | Replace obsolete classification. |
| `frontend/README.md:47` `../testing/e2e` | notaire (NT-3) | Point readers to QA contract. |
| `workspace/modules.yaml:20` `infra/verify.sh` | infrastructure (NT-4) | Handle absent pin clearly. |
| `workspace/modules.yaml:64` `security/verify.sh` | notaire-security (NT-5) | Handle absent pin clearly. |
| `testing/README.md:1` workflow-only topology | notaire-testing (NT-6) | Document standalone checkout. |
| `workspace/verify.sh:6` gitlink requirement | cross-repo-refs (NT-7) | Add initialise-or-pin failure mode. |
| `workspace/sdlc/preflight.sh:259` `kit self-tests` (`framework/ai-sdlc/tests` lacks `__init__.py`, fails even initialised) | notaire (NT-3) | Fix discovery or add package marker. |
| `workspace/sdlc/preflight.sh:491` `pages vitest` (`anatomy`, `artifacts`, `factory-status`, `repolens-pages`) fails when submodules uninitialised | notaire (NT-3) | Skip when `framework/repolens` or `framework/ai-sdlc` is absent. |
| `workspace/sdlc/preflight.sh:495` `pages build + link check` (`generate-repolens-bench.py`) fails when submodules uninitialised | notaire (NT-3) | Skip when `framework/repolens` or `framework/ai-sdlc` is absent. |

The scan includes `MODULE.md`, `.gitmodules`, `repolens.toml`,
`.aisdlc/project.yml`, `docs/openspec/config.yaml`, workflows, compose files,
agent rules (`AGENTS.md`, `.claude/`, `.codex/`, `.junie/`, `.cursor/`), and
docs. Remaining historical and third-party-skill examples are follow-up:
classify them before a blocking ratchet rather than treating absent pins as
valid.

## Documentation

`MULTI-TEAM-CONTRACT.md` documents the fleet contract and the module manifest
documents the testing stub. Old `testing/e2e` references are findings above.
This report is linked from both documentation indexes and checked by the
Markdown link verifier.

## Tests

Baseline commands and observed output:

```text
$ bash infrastructure/verify.sh
Ran 3 tests in 0.457s
OK
$ bash notaire-security/verify.sh
Ran 32 tests in 0.356s
OK (skipped=4)
$ bash notaire-testing/verify.sh
Ran 10 tests in 0.001s
OK
$ python3 workspace/modules.py verify --all
bash infra/verify.sh
bash: infra/verify.sh: No such file or directory
verify failed: infra
$ mvn -q test
Exit 0; tests passed. Mockito dynamic-agent and expected controller-validation
warnings were emitted.
$ markdownlint
Run through the repository Markdown lint configuration after adding this report.
$ cd notaire && aisdlc gate pre-push
stage pre-push · G3 verified · base origin/main
  FAIL  preflight (local mirror of CI) (exit 1, 41.5s)
        |   - playwright e2e / bruno api / docker build
        | failed:  10
        |   ✗ product version coherence
        |   ✗ commit messages
        |   ✗ tdd evidence
        |   ✗ agent rule files
        |   ✗ aisdlc gate signal (ratchet+skills → evidence)
        |   ✗ kit self-tests
        |   ✗ process script self-tests
        |   ✗ security gates (local)
        |   ✗ pages vitest
        |   ✗ pages build + link check
        |
        | PREFLIGHT FAILED — these fail the local pull-request gate.
        | Try: bash workspace/sdlc/preflight.sh --fix
  PASS  always-loaded context ≤ 8k tokens (exit 0, 0.1s)
stage pre-push: FAILED
```

In `aisdlc gate pre-push`, `product version coherence`, `commit messages`,
`tdd evidence`, `agent rule files`, `aisdlc gate signal (ratchet+skills → evidence)`,
`process script self-tests`, and `security gates (local)` also fail on
`origin/main` as baseline; `kit self-tests`, `pages vitest`, and
`pages build + link check` are recorded for NT-3 above.

With uninitialised submodules, `python3 workspace/modules.py verify --all` and
`bash workspace/verify.sh` fail before satellite verification; that is baseline
evidence, not a pass. Run `git submodule update --init --recursive` for an
initialised-mode rerun.

| Satellite | Standalone skipped | As submodule skipped | One-mode test |
|---|---:|---:|---|
| infrastructure | 41 | 0 | Parent-dependent checks run only as submodule. |
| notaire-security | 56 | 2 | Two parent-dependent checks remain skipped. |
| notaire-testing | 4 | 0 | QA checkout checks need its repository. |

The table preserves the intent baseline pending a re-measurement in a fully
initialised checkout.

## Agent readiness

Notaire has `AGENTS.md` and runtime-specific agent directories. The checker
exposes their executable path references, including framework paths unavailable
while gitlinks are uninitialised. Satellites have minimal AI-SDLC profiles but
need a cross-repository bootstrap command; NT-7 owns that follow-up.

## ADRs

### ADR-S1: Keep testing workflow-pinned until topology is decided

Do not make `notaire-testing` a `testing/` submodule in NT-2. NT-6 carries the
comparison and NT-7 carries caller changes.

### ADR-S2: Do not move deprecated code during assessment

Retain `deprecated/` unchanged. Deferred: ownership and retention require a
separate decision before archival or deletion.

### ADR-S3: Keep the checker informative before it is ratcheted

Do not add a zero-findings CI gate while baseline findings exist. NT-7 carries
the ratchet and decision whether it replaces the docs-only checker.

### ADR-S4: Preserve explicit shared seams

Retain `ops/system.yaml` and `NOTAIRE_APP_ROOT` / `NOTAIRE_TESTING_ROOT`.
NT-4, NT-6, and NT-7 carry their respective contract tests.

## Follow-ups

- Re-measure every satellite in a fully initialised notaire checkout.
- Classify all remaining baseline findings before the ratchet.
- Confirm the NT-3 through NT-7 ownership assumption.
