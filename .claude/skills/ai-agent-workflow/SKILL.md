---
name: ai-agent-workflow
description: Operational guide for any AI coding agent implementing a Notaire change under CONSTITUTION.md: Issue + Use Case, OpenSpec Gate 1, branch, TDD, gates, docs, PR. Use for any code, test or documentation change.
---

# AI Agent Development Skill

## Overview

This skill provides comprehensive guidance for AI coding agents (OpenCode, Claude Code, GitHub Copilot) to implement changes in the Notaire project following the mandatory development process defined in `CONSTITUTION.md`.

## When to Use This Skill

Invoke this skill when:

- Implementing new features
- Fixing bugs
- Refactoring code
- Writing tests
- Creating documentation
- ANY code change requested by the user

## Core Workflow

### The Golden Rule

> **Every task → One Use Case → One open Issue → One Branch → One PR**

Do not open a new GitHub issue unless it is necessary (a security problem, or a finding that must be tracked across agents). Work the open queue first. Note other findings in the factory learning log.

### Locate code

RepoLens is the default code-knowledge mechanism (`[knowledge]` in the profile,
MCP server `repolens`, `aisdlc knowledge`). Follow `AGENTS.md`: `repolens search`
when the file or symbol is unknown; `rg` for an exact symbol or path;
`repolens impact` for callers. If you fall back, run `repolens miss "<query>"`.
Pair grep against repolens every third implemented issue, and on every miss,
not on every issue. Tool calls, tokens and latency stay in `.repolens/usage.jsonl`
(`repolens report`) and in `.aisdlc/evidence/knowledge.jsonl`.
Record the run with `aisdlc intent start` / `aisdlc intent end` or
`aisdlc intent run --id <intent> --type implement -- <command>`.
Set `AISDLC_KNOWLEDGE=none` to repeat the same intent without RepoLens.
Compare with `aisdlc metrics intents compare --a knowledge=repolens --b knowledge=none`.

### Workflow Summary

```text
START
  │
  ▼
[0. CHECK ISSUE + USE CASE] — create both if missing
  │
  ▼
[1. CREATE BRANCH] — from updated main, conventional naming
  │
  ▼
[1.5 MOVE ISSUE TO IN PROGRESS]
  │
  ▼
[2. TDD: WRITE FAILING TESTS FIRST] — MANDATORY
  │
  ▼
[3. IMPLEMENT] — make tests pass
  │
  ▼
[4. REFACTOR] — KIS, SRP, remove dead/duplicate code
  │
  ▼
[5. RUN ALL TESTS] — unit + integration + E2E Playwright
  │
  ├── FAIL → FIX & RETEST
  │
  ▼
[6. COMMIT] — Conventional Commits + Closes #issue
  │
  ▼
[7. PUSH TO REMOTE]
  │
  ▼
[8. UPDATE DOCUMENTATION] — business + engineering docs
  │
  ▼
[9. CREATE PR + CLOSE ISSUE]
  │
  ▼
END
```

---

## Step 0: Issue + Use Case Verification

### Check Existing Issue

```bash
gh issue list --state open --search "user authentication"
gh issue view 253
```

### Create New Issue (with Use Case reference)

Every issue MUST reference a Use Case (Caso de Uso). If no Use Case exists, create the documentation first.

```bash
gh issue create \
  --title "feat: Add user authentication with JWT" \
  --body "$(cat <<'EOF'
## Description
Implement JWT-based authentication for the Notaire API.

## Use Case (Caso de Uso)
UC-12: User authentication

## Acceptance Criteria
- [ ] POST /api/v1/auth/login returns JWT on valid credentials
- [ ] Protected endpoints return 401 without valid token
- [ ] Tokens expire after configured time

## Technical Notes
- Use Spring Security with JWT
EOF
)" \
  --label "feature" \
  --assignee "@me"
```

**Output**: Issue number (e.g., `253`) + Use Case reference.

---

## Step 0.5: OpenSpec Gate 1 (specification)

No implementation before Gate 1. Notaire's OpenSpec tree lives at
`docs/openspec/` (ADR-026). The CLI hard-codes the folder name `openspec`, so
**project schema `notaire-sdlc` is only discovered when cwd is `docs/`**.
From the repository root, `openspec schemas --json` lists only packaged
`spec-driven` and `openspec new change --schema notaire-sdlc` fails (#2218).

**Preferred agent path** (creates the change + copies templates):

```bash
bash workspace/sdlc/seed-openspec-change.sh "<kebab-change-name>" \
  --issue <n> --use-case "CU76 — …" --branch "<type>/<n>_desc" --create
```

**Equivalent direct CLI**:

```bash
cd docs
openspec new change "<kebab-change-name>" --schema notaire-sdlc
cd ..
bash workspace/sdlc/seed-openspec-change.sh "<kebab-change-name>" \
  --issue <n> --use-case "CU76 — …" --branch "<type>/<n>_desc"
```

Then fill artifacts (or `python3 workspace/sdlc/scaffold-openspec-change.py scaffold <spec.json>`), and validate:

```bash
cd docs && openspec validate "<kebab-change-name>" --strict && cd ..
bash workspace/sdlc/validate-sdlc-plan.sh "<kebab-change-name>"
```

Permanent detail: `docs/openspec/NOTAIRE-ADAPTATIONS.md` (Quick CLI reference).

---

## Step 1: Create Branch

Always pull from main first:

```bash
git checkout main && git pull origin main
git checkout -b feat/253_jwt_authentication
```

### Branch Naming Convention

```text
<type>/<issue-number>_<short-description>
```

| Type | When to Use |
|------|-------------|
| `feat` | New feature or functionality |
| `fix` | Bug fix |
| `refactor` | Code refactoring (no behavior change) |
| `test` | Adding or updating tests |
| `docs` | Documentation changes |
| `chore` | Maintenance, dependencies |
| `ci` | CI/CD pipeline changes |
| `design` | Design/UI updates |

---

## Step 1.5: Move Issue to IN PROGRESS (Gate 1.6)

Prefer the honest helper (taxonomy `status:in-progress`, SKIP on integration 403):

```bash
bash workspace/sdlc/add-issue-wip-label.sh 253
```

Cursor Cloud ambient `gh` tokens often lack Issues **write** (`addLabelsToLabelable`).
When the helper prints `SKIPPED`, continue Gate 1 — do **not** mark the Issue as
in progress. Owner grants: `notaire-fleet` secrets or Cursor App Issues Read & write
(`docs/300-development/304-ai-sdlc-cloud/FLEET-IDENTITY.md`, #2221). Optional:

```bash
eval "$(bash workspace/sdlc/fleet-token.sh)"   # when FLEET_APP_* secrets exist
bash workspace/sdlc/add-issue-wip-label.sh 253
```

---

## Step 2: TDD — Write Failing Tests First

**MANDATORY order**: write tests → watch them fail → implement → watch them pass → refactor.

```bash
# Write your test class first, then verify it fails
mvn test -pl backend-api -Dtest=YourNewTestClass
# Expected: FAILURE — this is correct at this stage
```

### Test Requirements

| Change Type | Required Tests |
|-------------|----------------|
| New feature | Unit tests + Integration tests |
| Bug fix | Tests reproducing the bug first |
| Refactor | Same tests as before (verify behavior) |
| New API endpoint | Controller tests + Integration + OpenAPI |
| Database change | Repository tests + Flyway migration |
| UI screen/form | E2E Playwright tests |

### Test Structure

```text
src/test/java/com/licensis/notaire/
├── unit/
│   └── service/UserServiceTest.java
├── integration/
│   └── api/UserControllerIntegrationTest.java
└── TestBase.java

$NOTAIRE_TESTING_ROOT/e2e/
└── tests/
    └── users.spec.ts
```

### Test Naming

```java
@DisplayName("Should return user when valid ID is provided")
void shouldReturnUserWhenValidIdProvided() { }

@DisplayName("Should throw EntityNotFoundException when user not found")
void shouldThrowExceptionWhenUserNotFound() { }
```

---

## Step 3: Implement Changes

Implement only what is needed to make the failing tests pass.

### New REST Endpoint Checklist

- [ ] Implement the endpoint in the controller.
- [ ] Add service + repository methods as needed.
- [ ] Write controller tests + integration tests.
- [ ] Document in OpenAPI (`@Operation`, `@ApiResponse`).
- [ ] Verify endpoint appears in Swagger UI.
- [ ] Ensure the endpoint is called from the UI at least once (**UI traceability**).
- [ ] Add entry to `docs/` mapping the endpoint to the UI screen that calls it.

### Database Change Checklist

- [ ] Create new Flyway migration `V{n}__description.sql` in `db/migration/`.
- [ ] Flyway is the single source of truth (init-db archived at `docs/000-archive/init-db/`).
- [ ] Run `mvn test -Ppg-integration` to validate alignment.
- [ ] See `.claude/rules/database-migrations.md`.

### UI Change Checklist

- [ ] Follow `.claude/rules/ui-ux-design.md` and design system.
- [ ] Write E2E Playwright tests for every screen and form.
- [ ] Test golden path and edge cases.
- [ ] Test on mobile (320px), tablet (768px), desktop (1024px).

---

## Step 4: Refactor and Code Quality

Before running the full test suite:

1. Remove all dead code.
2. Remove duplicate code — refactor to a single reusable unit.
3. Reduce cyclomatic and cognitive complexity.
4. Remove unnecessary comments — code must be self-explanatory.
5. Apply **KIS** (Keep It Simple): simplest solution that satisfies the tests.
6. Apply **SRP** (Single Responsibility Principle): in both code and tests.

```bash
mvn checkstyle:check -pl backend-api
mvn spotbugs:check -pl backend-api -DskipSpotBugs=false
```

---

## Step 5: Run All Tests

```bash
# Backend
mvn test -pl backend-api
mvn jacoco:check -pl backend-api
mvn verify -pl backend-api

# E2E (frontend must be running; clone notaire-testing and set NOTAIRE_TESTING_ROOT)
cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test
```

### Quality Gates

| Check | Threshold |
|-------|-----------|
| Unit + Integration tests | All must pass |
| Coverage | JaCoCo ≥ 85% lines / 70% branches; Vitest ≥ 87% statements / 79% branches / 85% functions / 88% lines |
| Checkstyle | No violations |
| SpotBugs | No warnings |
| E2E Playwright | All must pass |

---

## Step 6: Commit

```bash
git commit -m "feat(auth): add JWT authentication

Implemented login endpoint returning JWT tokens.
E2E test added for the login form flow.
OpenAPI documentation updated.

Closes #253"
```

**DO NOT**:

- ❌ Commit without tests
- ❌ Commit broken code
- ❌ Leave commented-out code
- ❌ Commit secrets or credentials

---

## Step 7: Push to Remote

```bash
git push -u origin feat/253_jwt_authentication
```

---

## Step 8: Update Documentation

**MANDATORY** after every change:

1. Review and update all affected docs (business + engineering).
2. Ensure consistency and accuracy.
3. Centralize duplicated info; remove redundant documents.
4. Move outdated docs to `docs/000-archive/`.
5. If a new Use Case was created in Step 0 → verify all related docs reference it.

---

## Step 9: Create Pull Request

### PR Title

```text
[#253] feat: add user authentication with JWT
```

### PR Template

```markdown
## Summary
- JWT-based authentication implemented
- Login and token refresh endpoints added

## Testing
- [ ] Unit tests added/updated
- [ ] Integration tests pass
- [ ] E2E Playwright tests pass
- [ ] Coverage meets the JaCoCo and Vitest floors in `.claude/rules/code-quality.md`

## Documentation
- [ ] Docs updated
- [ ] OpenAPI updated
- [ ] Use Case referenced

## Checklist
- [ ] No dead code
- [ ] No hardcoded secrets
- [ ] KIS and SRP applied

Fixes #253
```

```bash
gh pr create \
  --title "[253] feat: add user authentication with JWT" \
  --body "Closes #253"
```

Ambient Cursor `gh` may return GraphQL `createPullRequest` **403** even after a
successful push. Preferred fallback: push a `cursor/<desc>` tip (optionally also
`type/#_desc`) and open via ManagePullRequest / Cursor PR tools; if that fails,
leave an Owner compare-link with the exact title and body (`Closes #n`). See
`docs/300-development/304-ai-sdlc-cloud/FLEET-IDENTITY.md` (#2231).

---

## Quick Reference

```bash
# 0. Check/create issue (verify Use Case first)
gh issue list --search "task"

# 1. Create branch from updated main
git checkout main && git pull origin main
git checkout -b feat/253_description

# 1.5 Move to IN PROGRESS (honest SKIP on addLabelsToLabelable 403)
bash workspace/sdlc/add-issue-wip-label.sh 253

# 2. Write failing tests first
mvn test -pl backend-api -Dtest=YourTest  # must FAIL

# 3. Implement

# 4. Refactor (KIS, SRP, remove dead code)
mvn checkstyle:check -pl backend-api

# 5. Run all tests (set NOTAIRE_TESTING_ROOT to a notaire-testing checkout)
mvn verify -pl backend-api
cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test

# 6. Commit
git commit -m "feat(scope): description

Closes #253"

# 7. Push
git push -u origin feat/253_description

# 8. Update docs

# 9. Create PR (on createPullRequest 403 → ManagePullRequest on cursor/*; else Owner compare)
gh pr create --title "[#253] feat: description" --body "Closes #253"
```

---

## Industry Best Practices

1. [Conventional Commits](https://www.conventionalcommits.org/)
2. [Conventional Branches](https://conventionalbranch.org/)
3. [GitHub Flow](https://docs.github.com/en/get-started/quickstart/github-flow)
4. [Test-Driven Development](https://martinfowler.com/bliki/TestDrivenDevelopment.html)
5. Clean Code — Robert C. Martin
