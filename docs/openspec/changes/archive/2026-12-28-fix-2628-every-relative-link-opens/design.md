> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

The link check skips `docs/000-archive`, `docs/openspec/changes/archive` and the templates. `openspec archive` moves a change one folder deeper and corrects no link. `seed-openspec-change.sh` copies templates whose Constitution link is one folder too long for an active change. Targets are resolved today by asking the file system, so macOS accepts a name that differs only in case.

## Goals / Non-Goals

**Goals:**

- Every relative link in every tracked Markdown document opens a tracked file.
- Repair each broken link from the document's real folder.
- Keep links right when a change is seeded and when it is archived.

**Non-Goals:**

- External addresses, section anchors, rewriting archived prose, changing `CONSTITUTION.md` or the templates.

## Decisions

1. Resolve against git's tracked paths, not the file system, so macOS and Linux agree.
2. Work out each target by origin, then ancestors, then ending; apply only when exactly one candidate exists. A same-name match is listed and never applied.
3. One module serves the check, the repair, the finishing command and the seeding command.
4. Correct the seeded copy; leave the owner-protected templates as they are.
5. Turning a gone link into plain text is a named step, not an automatic repair.
6. Keep the check in `docs/tests`; the gate already runs it on every pull request.

## Riesgos / Trade-offs

- [About 2,700 files change] → The repair touches only the two archive trees, so it can be reviewed apart. Running `repair` after a merge settles a conflict.
- [A document links to an active change] → The finishing command already stops on that dangling link, and the gate now fails on it.
- [`run_pipeline.sh` lints every changed Markdown file] → The pull-request gate does not run it.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Every tracked document is read | unit | `docs/tests/test_docs_links.py` |
| Constitution links one or two folders short | unit | `workspace/tests/test_markdown_links.py` |
| Gone target becomes plain text | unit | `workspace/tests/test_markdown_links.py` |
| Repair changes only link targets | unit | `workspace/tests/test_markdown_links.py` |
| Second repair changes nothing | unit | `workspace/tests/test_markdown_links.py` |
| No match or several matches | unit | `workspace/tests/test_markdown_links.py` |
| Failure names document, line, target and repair | unit | `docs/tests/test_docs_links.py` |
| Moved or deleted target | unit | `workspace/tests/test_markdown_links.py` |
| Case, outside, untracked | unit | `workspace/tests/test_markdown_links.py` |
| Addresses, anchors, code, spaces, accents | unit | `workspace/tests/test_markdown_links.py` |
| No document or unreadable document | unit | `workspace/tests/test_markdown_links.py` |
| Exemption faults | unit | `docs/tests/test_docs_links.py` |
| Seeded change has working links | unit | `workspace/tests/test_validate_sdlc_plan.py` |
| Archive keeps links open | unit | `workspace/tests/test_finish_openspec_change.py` |
| Hand archive is repaired by the named command | unit | `workspace/tests/test_markdown_links.py` |
| Missing submodule is not verified | unit | `workspace/tests/test_markdown_links.py` |
| Large archive repair reopens no change | unit | `workspace/tests/test_openspec_archive_hygiene.py` |

- New unit tests: the Python files above. No Java tests.
- New integration tests: the finishing command with the real OpenSpec CLI and markdownlint.
- Coverage impact: none on JaCoCo; this change is documentation tooling.

## Regression Strategy

- Existing tests affected: `docs/tests/test_docs_links.py`, `workspace/tests/test_finish_openspec_change.py`, `workspace/tests/test_finish_openspec_change_real_tools.py`, `workspace/tests/test_validate_sdlc_plan.py`, `workspace/tests/test_openspec_archive_hygiene.py`.
- Full suite command: `python3 docs/tests/test_docs_links.py` and the workspace unittest files named above. The factory gate runs `mvn -q test`.
- HTTP/Bruno API suite: n/a — no API change
- Legacy paths at risk: none

## Playwright Strategy

n/a — no UI surface. This change repairs documentation links and the check that keeps them.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: none
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): `python3 docs/tests/test_docs_links.py` reports 0 broken relative links

## Rollback Strategy

- Revert safe: yes. Revert the repair or the tools. If only the repair is reverted, the check fails until it is run again.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: readers keep opening repaired links; a revert restores the old targets

## Migration Plan

1. Write the module, the check and the two commands.
2. Turn the four gone `INDEX.md` links into plain text, then run `repair`.
3. Update the permanent documents.

## Open Questions

- The intent asks for the repair in its own commit; the factory commits each stage. The repair touches only the two archive trees, so it can be split by path.
