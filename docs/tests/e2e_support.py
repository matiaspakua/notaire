"""Resolve Playwright suites after the testing extract (#2515).

Suites live in matiaspakua/notaire-testing. A local run uses
NOTAIRE_TESTING_ROOT/e2e/tests when that directory exists, otherwise
repo/testing/e2e/tests. When neither is present, skip_without_e2e() skips
the test instead of failing on a missing vendored tree.
"""

from __future__ import annotations

import os
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
_MARKER = "testing/e2e/tests"
_INSTALLED = False


def e2e_tests_dir() -> Path:
    """Suite directory: the satellite checkout when it is present, else the in-repo path."""
    env = os.environ.get("NOTAIRE_TESTING_ROOT", "").strip()
    if env:
        satellite = Path(env).expanduser() / "e2e" / "tests"
        if satellite.is_dir():
            return satellite
    return REPO / "testing" / "e2e" / "tests"


def skip_without_e2e() -> Path:
    """Return the suite directory, or skip when it is not checked out locally."""
    path = e2e_tests_dir()
    if not path.is_dir():
        raise unittest.SkipTest(
            "Playwright suites are not checked out locally "
            "(set NOTAIRE_TESTING_ROOT to a notaire-testing clone)"
        )
    return path


def rewrite_e2e_path(path: Path) -> Path:
    """Map a vendored testing/e2e/tests path onto the resolved suite directory."""
    posix = path.as_posix()
    index = posix.find(_MARKER)
    if index < 0:
        return path
    root = skip_without_e2e()
    if posix.startswith(root.as_posix()):
        return path
    rest = posix[index + len(_MARKER) :].lstrip("/")
    return root / rest if rest else root


def install_e2e_reads() -> None:
    """Send Path.read_text of testing/e2e/tests through the satellite, or skip."""
    global _INSTALLED
    if _INSTALLED:
        return
    original = Path.read_text

    def read_text(self: Path, *args: object, **kwargs: object) -> str:
        return original(rewrite_e2e_path(self), *args, **kwargs)

    Path.read_text = read_text  # type: ignore[method-assign]
    _INSTALLED = True
