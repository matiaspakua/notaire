#!/usr/bin/env python3
"""
Generated counts for the SAD and the test plan (#2505, CU-76).

The marked block is the only place those documents repeat a number. `check`
fails when a block is missing or differs from the tree. Nothing here is typed
by hand: a missing tree yields zero, a missing source "—", and Playwright comes from the vendored
suites or from `testing-fleet-facts.json` when the suites live in notaire-testing.
"""
from __future__ import annotations

import json
import re
from pathlib import Path

BEGIN = "<!-- repo-facts -->"
END = "<!-- /repo-facts -->"
BLOCK = re.compile(re.escape(BEGIN) + r"\n(.*?)" + re.escape(END), re.S)

TARGETS = (
    Path("docs/200-architecture/201-SAD/sad.md"),
    Path("docs/300-development/303-testing/TEST-PLAN.md"),
)

JAVA = Path("backend-api/src/main/java/com/licensis/notaire")
FLYWAY = Path("backend-api/src/main/resources/db/migration")
R8 = Path("backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt")
HEXAGON = Path("backend-api/src/test/resources/architecture/hexagon-baseline.txt")
FLEET = Path("github-page/lib/testing-fleet-facts.json")

ORDER = (
    "Backend test classes",
    "Frontend Vitest files",
    "Playwright specs",
    "Bruno requests",
    "Flyway version",
    "Domain contexts",
    "Use-case contexts",
    "Web contexts",
    "Persistence contexts",
    "Entities",
    "Entities in business",
    "Repository files",
    "Application files that import web DTOs",
    "Frontend contexts",
    "R8 baseline lines",
    "Hexagon baseline lines",
)
ENTITY = re.compile(r"^@Entity\b", re.M)
WEB_DTO = re.compile(r"^import com\.licensis\.notaire\.dto\.", re.M)


def folders(path: Path) -> int:
    if not path.is_dir():
        return 0
    return sum(1 for child in path.iterdir() if child.is_dir() and not child.name.startswith("."))


def _java(folder: Path, pattern: re.Pattern[str]) -> str:
    return str(sum(1 for path in folder.rglob("*.java") if pattern.search(path.read_text(encoding="utf-8"))))


def _lines(path: Path) -> int:
    if not path.is_file():
        return 0
    count = 0
    for line in path.read_text(encoding="utf-8").splitlines():
        text = line.strip()
        if text and not text.startswith("#"):
            count += 1
    return count


def _flyway(root: Path) -> str:
    versions = []
    folder = root / FLYWAY
    if folder.is_dir():
        for path in folder.glob("V*.sql"):
            match = re.match(r"V(\d+)__", path.name)
            if match:
                versions.append(int(match.group(1)))
    return f"V{max(versions)}" if versions else "—"


def _playwright(root: Path) -> tuple[str, str]:
    folder = root / "testing" / "e2e" / "tests"
    if folder.is_dir():
        specs = [path for path in folder.rglob("*.spec.ts") if path.is_file()]
        if specs:
            return str(len(specs)), "`testing/e2e/tests/**/*.spec.ts`"
    fleet = root / FLEET
    if not fleet.is_file():
        return "—", f"no suites and no `{FLEET}`"
    data = json.loads(fleet.read_text(encoding="utf-8"))
    pin = data.get("pin", "unpinned")
    return str(int(data["e2eSpecCount"])), f"`github-page/lib/testing-fleet-facts.json` ({pin})"


def _bruno(root: Path) -> int:
    folder = root / "backend-api" / "api-test"
    if not folder.is_dir():
        return 0
    count = 0
    for path in folder.rglob("*.yml"):
        if path.name in {"folder.yml", "opencollection.yml"}:
            continue
        if "environments" in path.parts:
            continue
        count += 1
    return count


def collect(root: Path) -> dict[str, str]:
    root = Path(root)
    playwright, playwright_source = _playwright(root)
    facts = {
        "Backend test classes": str(len(list((root / "backend-api" / "src" / "test").rglob("*Test.java"))))
        if (root / "backend-api" / "src" / "test").is_dir()
        else "0",
        "Frontend Vitest files": str(
            len(list((root / "frontend" / "src").rglob("*.test.ts")))
            + len(list((root / "frontend" / "src").rglob("*.test.tsx")))
        )
        if (root / "frontend" / "src").is_dir()
        else "0",
        "Playwright specs": playwright,
        "Playwright specs source": playwright_source,
        "Bruno requests": str(_bruno(root)),
        "Flyway version": _flyway(root),
        "Domain contexts": str(folders(root / JAVA / "domain")),
        "Use-case contexts": str(folders(root / JAVA / "application" / "usecase")),
        "Web contexts": str(folders(root / JAVA / "adapter/in/web")),
        "Persistence contexts": str(folders(root / JAVA / "adapter/out/persistence")),
        "Entities": _java(root / JAVA, ENTITY),
        "Entities in business": _java(root / JAVA / "business", ENTITY),
        "Repository files": str(len(list((root / JAVA / "repository").rglob("*.java")))),
        "Application files that import web DTOs": _java(root / JAVA / "application", WEB_DTO),
        "Frontend contexts": str(folders(root / "frontend" / "src" / "core")),
        "R8 baseline lines": str(_lines(root / R8)),
        "Hexagon baseline lines": str(_lines(root / HEXAGON)),
    }
    return facts


def _source(name: str, facts: dict[str, str]) -> str:
    sources = {
        "Backend test classes": "`backend-api/src/test/**/*Test.java`",
        "Frontend Vitest files": "`frontend/src/**/*.test.ts` and `*.test.tsx`",
        "Playwright specs": facts["Playwright specs source"],
        "Bruno requests": "`backend-api/api-test/**/*.yml`, excluding folder, opencollection and environments",
        "Flyway version": "highest `V{n}__*.sql` in `backend-api/src/main/resources/db/migration`",
        "Domain contexts": "directories in `backend-api/.../domain`",
        "Use-case contexts": "directories in `backend-api/.../application/usecase`",
        "Web contexts": "directories in `backend-api/.../adapter/in/web`",
        "Persistence contexts": "directories in `backend-api/.../adapter/out/persistence`",
        "Entities": "`@Entity` classes in `backend-api/src/main/java`",
        "Entities in business": "`@Entity` classes in `backend-api/.../business`",
        "Repository files": "`backend-api/.../repository/**/*.java`",
        "Application files that import web DTOs": "imports of `com.licensis.notaire.dto` in `backend-api/.../application` (#2350)",
        "Frontend contexts": "directories in `frontend/src/core`",
        "R8 baseline lines": "non-comment lines of `legacy-dependents-baseline.txt`",
        "Hexagon baseline lines": "non-comment lines of `hexagon-baseline.txt`",
    }
    return sources[name]


def render(facts: dict[str, str]) -> str:
    lines = [
        BEGIN,
        "Generated by `python3 workspace/sdlc/generate-repo-facts.py`. Do not edit this block by hand.",
        "",
        "| Fact | Value | Source |",
        "| --- | ---: | --- |",
    ]
    for name in ORDER:
        lines.append(f"| {name} | {facts[name]} | {_source(name, facts)} |")
    lines.append(END)
    return "\n".join(lines)


def check(root: Path) -> list[str]:
    expected = render(collect(root))
    problems = []
    for relative in TARGETS:
        path = root / relative
        if not path.is_file():
            problems.append(f"{relative}: missing file")
            continue
        found = BLOCK.findall(path.read_text(encoding="utf-8"))
        if len(found) != 1:
            problems.append(f"{relative}: expected one repo-facts block, found {len(found)}")
            continue
        actual = BEGIN + "\n" + found[0] + END
        if actual != expected:
            problems.append(f"{relative}: repo-facts block drifted; run generate-repo-facts.py")
    return problems


def write(root: Path) -> None:
    expected = render(collect(root))
    for relative in TARGETS:
        path = root / relative
        text = path.read_text(encoding="utf-8")
        if BLOCK.search(text) is None:
            raise SystemExit(f"{relative}: add the {BEGIN} markers before writing")
        path.write_text(BLOCK.sub(expected, text, count=1), encoding="utf-8")
