# docs-quality Specification

## Purpose

Documentation checks that run on every PR. Source: #1582; archived change(s) `2026-10-13-fix-1582-docs-tests-main`.

## Requirements
### Requirement: Docs checks pass on main

The repository SHALL keep a single section per change type under [Unreleased] and SHALL use absolute links in release templates, so docs/tests pass.

#### Scenario: Duplicate section

- **WHEN** CHANGELOG [Unreleased]
- **THEN** one ### Changed

#### Scenario: Placeholder link

- **WHEN** RELEASE.md template
- **THEN** absolute URL accepted by the link check

### Requirement: Every relative Markdown link opens a tracked file

The repository SHALL keep every relative link in every tracked Markdown document pointing at a tracked file, and the pull-request check SHALL read every tracked Markdown document, archives included.

#### Scenario: Every tracked document is read

- **WHEN** the check runs on main after this change
- **THEN** it reads every tracked Markdown document, archives included, and reports 0 broken relative links

#### Scenario: Constitution links one or two folders short

- **WHEN** archived documents whose Constitution link is one or two folders short are repaired
- **THEN** each link opens the root `CONSTITUTION.md`, and links that were already right are unchanged

#### Scenario: Gone target becomes plain text

- **WHEN** a link's target no longer exists anywhere and the link is turned into plain text
- **THEN** its words remain, and the pull request lists the document and the old target

#### Scenario: Repair changes only link targets

- **WHEN** the repair is compared with the version before
- **THEN** only link targets differ, apart from the listed links turned into plain text

#### Scenario: Second repair changes nothing

- **WHEN** the repair runs again
- **THEN** it changes no file

#### Scenario: No match or several matches

- **WHEN** a missing target has no match or several possible matches
- **THEN** the repair leaves the link and lists the document, the line and the candidates

#### Scenario: Failure names document, line, target and repair

- **WHEN** a pull request adds a broken link, in an archived change too
- **THEN** the gate fails and names the document, the line, the target and the repair command

#### Scenario: Moved or deleted target

- **WHEN** a pull request only moves or deletes a file that a document links to
- **THEN** the gate fails and names that document

#### Scenario: Case, outside, untracked

- **WHEN** a link differs from the file only in case, leaves the repository or points to an untracked file
- **THEN** the check fails, on macOS and Linux alike

#### Scenario: Addresses, anchors, code, spaces, accents

- **WHEN** a document has web addresses, same-page links and link examples inside code
- **THEN** none is reported, and file names with spaces and accents are resolved

#### Scenario: No document or unreadable document

- **WHEN** the check finds no document or cannot read one
- **THEN** it fails and says so

#### Scenario: Exemption faults

- **WHEN** an exemption covers a folder, has no reason or issue, or is no longer needed
- **THEN** the check fails and names it

#### Scenario: Seeded change has working links

- **WHEN** a change has just been created from the templates
- **THEN** all its links open

#### Scenario: Archive keeps links open

- **WHEN** the finishing command archives an active change with links to the Constitution, to permanent documents and between its own files
- **THEN** every one opens from the archive

#### Scenario: Hand archive is repaired by the named command

- **WHEN** a change was archived without the finishing command
- **THEN** the gate fails on its broken links, and the repair command it names corrects them

#### Scenario: Missing submodule is not verified

- **WHEN** there is no network and the submodules are not checked out
- **THEN** the verdict on the repository's own files is the same, and links into a missing submodule are listed as not verified

#### Scenario: Large archive repair reopens no change

- **WHEN** the branch carries the repair of about 2,700 documents
- **THEN** the pull-request gate passes without an exception label, and no archived change is treated as reopened

