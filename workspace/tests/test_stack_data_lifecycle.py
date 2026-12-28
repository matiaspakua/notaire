#!/usr/bin/env python3
"""Real-Docker proof that a start keeps a saved record and a reset is explicit (#2612).

Without Docker the tests are skipped by name on a developer's machine and fail
in CI, so a skip is never a pass. The pinned Nginx image stands in for the
backend and the frontend.
"""

from __future__ import annotations

import json
import os
import shutil
import socket
import subprocess
import tempfile
import time
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
START = REPO / "workspace" / "stack" / "start.sh"
STOP = REPO / "workspace" / "stack" / "stop.sh"
LIB = REPO / "workspace" / "stack" / "installation.sh"
NGINX = "nginx:1.27.5-alpine"
POSTGRES = "postgres:16.15"


def in_ci() -> bool:
    return os.environ.get("CI", "").lower() in ("1", "true", "yes") or bool(os.environ.get("GITHUB_ACTIONS"))


def docker_ok() -> bool:
    if not shutil.which("docker"):
        return False
    result = subprocess.run(["docker", "info"], capture_output=True, text=True)
    return result.returncode == 0


def require_docker(test: unittest.TestCase) -> None:
    if docker_ok():
        return
    if in_ci():
        test.fail("Docker is required in CI; a skip is never a pass")
    test.skipTest("Docker is not available")


def free_port() -> int:
    sock = socket.socket()
    sock.bind(("127.0.0.1", 0))
    port = sock.getsockname()[1]
    sock.close()
    return port


class StackDataLifecycleTest(unittest.TestCase):
    def setUp(self):
        require_docker(self)
        self.token = f"n2{os.getpid()}{int(time.time()) % 10000}"
        self.project = f"nota2{self.token}"
        self.neighbour = f"nota2nb{self.token}"
        self.root = Path(tempfile.mkdtemp(prefix="nota2-life-"))
        self.pg_port = free_port()
        self.backend_port = free_port()
        self.frontend_port = free_port()
        self.admin_port = free_port()
        self._write_checkout()
        self.addCleanup(self._cleanup)

    def _write_checkout(self) -> None:
        stack = self.root / "workspace" / "stack"
        stack.mkdir(parents=True)
        shutil.copy2(START, stack / "start.sh")
        shutil.copy2(STOP, stack / "stop.sh")
        if LIB.is_file():
            shutil.copy2(LIB, stack / "installation.sh")
        (self.root / "infra" / "scripts").mkdir(parents=True)
        for script in ("ensure-actuator-credentials.sh", "ensure-mfa-encryption-key.sh"):
            src = REPO / "infra" / "scripts" / script
            if src.is_file():
                shutil.copy2(src, self.root / "infra" / "scripts" / script)
        nginx_conf = self.root / "nginx.conf"
        nginx_conf.write_text(
            "server { listen 8080; location / { default_type application/json; return 200 '{\"status\":\"UP\"}'; } }\n"
            "server { listen 3000; location / { return 200 'ok'; } }\n",
            encoding="utf-8",
        )
        (self.root / "docker-compose.yml").write_text(
            f"""
services:
  postgres:
    image: {POSTGRES}
    container_name: ${{NOTAIRE_POSTGRES_CONTAINER_NAME:-{self.project}-postgres}}
    environment:
      POSTGRES_DB: ${{POSTGRES_DB:-notaire}}
      POSTGRES_USER: ${{POSTGRES_USER:-admin}}
      POSTGRES_PASSWORD: ${{POSTGRES_PASSWORD:-admin}}
    ports:
      - "${{POSTGRES_PORT:-{self.pg_port}}}:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $${{POSTGRES_USER:-admin}} -d $${{POSTGRES_DB:-notaire}}"]
      interval: 2s
      timeout: 5s
      retries: 20
  backend:
    image: {NGINX}
    container_name: ${{NOTAIRE_BACKEND_CONTAINER_NAME:-{self.project}-backend}}
    ports:
      - "${{BACKEND_PORT:-{self.backend_port}}}:8080"
    volumes:
      - ./nginx.conf:/etc/nginx/conf.d/default.conf:ro
    depends_on:
      postgres:
        condition: service_healthy
  frontend:
    image: {NGINX}
    container_name: ${{NOTAIRE_FRONTEND_CONTAINER_NAME:-{self.project}-frontend}}
    ports:
      - "${{FRONTEND_PORT:-{self.frontend_port}}}:3000"
    volumes:
      - ./nginx.conf:/etc/nginx/conf.d/default.conf:ro
  pgadmin:
    image: {NGINX}
    container_name: ${{NOTAIRE_PGADMIN_CONTAINER_NAME:-{self.project}-pgadmin}}
    ports:
      - "${{PGADMIN_PORT:-{self.admin_port}}}:80"
volumes:
  postgres_data:
  pgadmin_data:
""",
            encoding="utf-8",
        )
        (self.root / ".env").write_text(
            "\n".join(
                [
                    "POSTGRES_DB=notaire",
                    "POSTGRES_USER=admin",
                    "POSTGRES_PASSWORD=admin",
                    "JWT_SECRET=nota2-test-jwt-secret-of-at-least-32-bytes",
                    "ACTUATOR_USER=notaire-metrics",
                    "ACTUATOR_PASSWORD=nota2-actuator-password",
                    "APP_ADMIN_USER=admin",
                    "APP_ADMIN_PASSWORD=admin",
                    "NOTAIRE_MFA_ENCRYPTION_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                    f"POSTGRES_PORT={self.pg_port}",
                    f"BACKEND_PORT={self.backend_port}",
                    f"FRONTEND_PORT={self.frontend_port}",
                    f"PGADMIN_PORT={self.admin_port}",
                    f"NOTAIRE_POSTGRES_CONTAINER_NAME={self.project}-postgres",
                    f"NOTAIRE_BACKEND_CONTAINER_NAME={self.project}-backend",
                    f"NOTAIRE_FRONTEND_CONTAINER_NAME={self.project}-frontend",
                    f"NOTAIRE_PGADMIN_CONTAINER_NAME={self.project}-pgadmin",
                    "",
                ]
            ),
            encoding="utf-8",
        )

    def env(self, **extra) -> dict:
        env = os.environ.copy()
        env["COMPOSE_PROJECT_NAME"] = self.project
        env["NOTAIRE_POSTGRES_CONTAINER_NAME"] = f"{self.project}-postgres"
        env["NOTAIRE_BACKEND_CONTAINER_NAME"] = f"{self.project}-backend"
        env["NOTAIRE_FRONTEND_CONTAINER_NAME"] = f"{self.project}-frontend"
        env["NOTAIRE_PGADMIN_CONTAINER_NAME"] = f"{self.project}-pgadmin"
        env["POSTGRES_PORT"] = str(self.pg_port)
        env["BACKEND_PORT"] = str(self.backend_port)
        env["FRONTEND_PORT"] = str(self.frontend_port)
        env["PGADMIN_PORT"] = str(self.admin_port)
        env.update(extra)
        return env

    def run_script(self, name: str, args: list[str] | None = None, timeout: int = 180):
        return subprocess.run(
            ["bash", str(self.root / "workspace" / "stack" / name), *(args or [])],
            cwd=self.root,
            env=self.env(),
            capture_output=True,
            text=True,
            timeout=timeout,
        )

    def psql(self, sql: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                "docker",
                "exec",
                "-e",
                "PGPASSWORD=admin",
                f"{self.project}-postgres",
                "psql",
                "-U",
                "admin",
                "-d",
                "notaire",
                "-tAc",
                sql,
            ],
            capture_output=True,
            text=True,
        )

    def volume_exists(self, name: str) -> bool:
        result = subprocess.run(["docker", "volume", "inspect", name], capture_output=True)
        return result.returncode == 0

    def _cleanup(self) -> None:
        subprocess.run(
            ["docker", "compose", "-p", self.project, "down", "--volumes", "--remove-orphans"],
            cwd=self.root,
            env=self.env(),
            capture_output=True,
        )
        subprocess.run(["docker", "volume", "rm", "-f", f"{self.neighbour}_postgres_data"], capture_output=True)
        shutil.rmtree(self.root, ignore_errors=True)

    def start_labelled(self):
        result = self.run_script("start.sh", ["--skip-build", "--no-admin"])
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        return result

    def test_start_keeps_existing_data_and_names_the_volume(self):
        self.start_labelled()
        again = self.run_script("start.sh", ["--skip-build", "--no-admin"])
        output = again.stdout + again.stderr
        self.assertEqual(0, again.returncode, output)
        self.assertIn("kept", output.lower(), output)
        self.assertIn(f"{self.project}_postgres_data", output, output)
        self.assertTrue(self.volume_exists(f"{self.project}_postgres_data"))

    def test_record_survives_stop_and_start(self):
        """Bug: a stop and start used to erase the saved record (#2612)."""
        self.start_labelled()
        written = self.psql("CREATE TABLE nota2_keep(id int); INSERT INTO nota2_keep VALUES (42);")
        self.assertEqual(0, written.returncode, written.stderr)
        stopped = self.run_script("stop.sh")
        self.assertEqual(0, stopped.returncode, stopped.stdout + stopped.stderr)
        started = self.run_script("start.sh", ["--skip-build", "--no-admin"])
        self.assertEqual(0, started.returncode, started.stdout + started.stderr)
        read = self.psql("SELECT id FROM nota2_keep;")
        self.assertEqual("42", read.stdout.strip(), read.stdout + read.stderr)

    def test_wrong_password_says_so_keeps_data_and_does_not_suggest_reset(self):
        """Bug: the password check used the trusted local socket and could not fail (#2612)."""
        self.start_labelled()
        written = self.psql("CREATE TABLE nota2_keep(id int); INSERT INTO nota2_keep VALUES (7);")
        self.assertEqual(0, written.returncode, written.stderr)
        env_path = self.root / ".env"
        env_path.write_text(env_path.read_text(encoding="utf-8").replace("POSTGRES_PASSWORD=admin", "POSTGRES_PASSWORD=other-password"), encoding="utf-8")
        result = self.run_script("start.sh", ["--skip-build", "--no-admin"])
        output = (result.stdout + result.stderr).lower()
        self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("credential", output)
        self.assertIn("kept", output)
        self.assertNotIn("reset", output)
        env_path.write_text(env_path.read_text(encoding="utf-8").replace("POSTGRES_PASSWORD=other-password", "POSTGRES_PASSWORD=admin"), encoding="utf-8")
        read = self.psql("SELECT id FROM nota2_keep;")
        self.assertEqual("7", read.stdout.strip(), read.stdout + read.stderr)

    def test_reset_removes_only_this_installation_and_names_the_volumes(self):
        self.start_labelled()
        written = self.psql("CREATE TABLE nota2_keep(id int); INSERT INTO nota2_keep VALUES (1);")
        self.assertEqual(0, written.returncode, written.stderr)
        subprocess.run(["docker", "volume", "create", f"{self.neighbour}_postgres_data"], check=True, capture_output=True)
        result = self.run_script("start.sh", ["--reset", "--skip-build", "--no-admin"])
        output = result.stdout + result.stderr
        self.assertEqual(0, result.returncode, output)
        self.assertIn(f"{self.project}_postgres_data", output)
        self.assertIn(f"{self.project}_pgadmin_data", output)
        self.assertTrue(self.volume_exists(f"{self.neighbour}_postgres_data"))
        read = self.psql("SELECT id FROM nota2_keep;")
        self.assertNotEqual(0, read.returncode)

    def test_library_project_name_matches_compose(self):
        """The library's project name is the name real Compose reports."""
        self.assertTrue(LIB.is_file(), "workspace/stack/installation.sh is missing")
        for folder in ("notaire", "notaire-0.12.0", "Office_1", "-odd"):
            with self.subTest(folder=folder):
                with tempfile.TemporaryDirectory(prefix="nota2-name-") as raw:
                    path = Path(raw) / folder
                    path.mkdir()
                    (path / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
                    rendered = subprocess.run(
                        [
                            "docker",
                            "compose",
                            "-f",
                            str(path / "docker-compose.yml"),
                            "config",
                            "--format",
                            "json",
                        ],
                        cwd=path,
                        capture_output=True,
                        text=True,
                        timeout=30,
                    )
                    self.assertEqual(0, rendered.returncode, rendered.stderr)
                    given = json.loads(rendered.stdout)["name"]
                    lib = subprocess.run(
                        [
                            "bash",
                            "-c",
                            'source "$1"; installation_project_name "$2"',
                            "bash",
                            str(LIB),
                            str(path),
                        ],
                        capture_output=True,
                        text=True,
                        timeout=30,
                    )
                    self.assertEqual(0, lib.returncode, lib.stderr)
                    self.assertEqual(given, lib.stdout.strip(), rendered.stdout)


if __name__ == "__main__":
    unittest.main()
