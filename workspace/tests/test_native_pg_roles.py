#!/usr/bin/env python3
"""Guards #2546: native.sh must bootstrap the notaire role as the initdb superuser.

initdb -A trust on a non-root account creates a superuser named after the OS
user, not postgres. Returning as soon as the server is up also skipped creating
the notaire role and database.
"""
from __future__ import annotations

import unittest
from pathlib import Path

NATIVE = Path(__file__).resolve().parents[2] / "workspace" / "stack" / "native.sh"


def pg_up_body(text: str) -> str:
    return text.split("pg_up()", 1)[1].split("\nbackend_jar()", 1)[0]


class NativePgRolesTest(unittest.TestCase):
    def test_role_setup_runs_even_when_postgres_is_already_up(self):
        body = pg_up_body(NATIVE.read_text(encoding="utf-8"))
        self.assertNotIn("pg_running && return 0", body)
        self.assertIn("create role", body)
        self.assertIn("create database", body)

    def test_connects_as_the_initdb_superuser(self):
        text = NATIVE.read_text(encoding="utf-8")
        body = pg_up_body(text)
        self.assertIn("pg_superuser", text)
        self.assertNotIn("-U postgres", body)
        self.assertIn('id -un', text)


if __name__ == "__main__":
    unittest.main()
