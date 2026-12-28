#!/usr/bin/env python3
"""Starting or recovering Notaire keeps the office's data (#2612, CU77).

A fake docker records every call. The first failing case is the current start:
it removes the volumes of an installation that already holds data.
"""

from __future__ import annotations

import json
import os
import shutil
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path

from _fake_docker import (
    changing_calls,
    install,
    load as load_state,
    save as save_state,
    seed_container,
    seed_volume,
    volume_removed,
)

REPO = Path(__file__).resolve().parents[2]
STACK = REPO / "workspace" / "stack"
FAKE = Path(__file__).resolve().parent / "_fake_docker.py"
PROD_CMD = "docker compose -f docker-compose.prod.yml --env-file .env up -d --build"
START_OPTIONS = (
    [],
    ["--skip-build"],
    ["--no-admin"],
    ["--frontend"],
    ["--no-frontend"],
    ["--admin"],
    ["--skip-build", "--no-admin"],
)
PRODUCTION_CASES_OTHER_FOLDER = (
    "another folder, running, with marker",
    "another folder, running, without marker",
    "another folder, stopped, with marker",
    "another folder, stopped, without marker",
    "another folder, volumes only, with marker",
    "another folder, volumes only, without marker",
)


def compose_project_from_folder(name: str) -> str:
    cleaned = "".join(ch for ch in name.lower() if ch.isalnum() or ch in "_-")
    return cleaned.lstrip("_-") or "notaire"


class Harness:
    def __init__(self, folder_name: str = "notaire"):
        self.root = Path(tempfile.mkdtemp(prefix="nota2-"))
        self.repo = self.root / folder_name
        self.bin = self.root / "bin"
        self.state_path = self.root / "docker.json"
        self.build_marker = self.root / "built"
        self._copy_repo()
        install(self.bin, FAKE)
        self.write_state({"volumes": {}, "containers": {}, "calls": [], "fail": [], "password": "admin"})

    def _copy_repo(self) -> None:
        (self.repo / "workspace" / "stack").mkdir(parents=True)
        (self.repo / "infra" / "scripts").mkdir(parents=True)
        for name in ("start.sh", "start-all.sh", "stop.sh", "native.sh"):
            src = STACK / name
            if src.is_file():
                shutil.copy2(src, self.repo / "workspace" / "stack" / name)
        lib = STACK / "installation.sh"
        if lib.is_file():
            shutil.copy2(lib, self.repo / "workspace" / "stack" / "installation.sh")
        for compose in ("docker-compose.yml", "docker-compose.prod.yml", "docker-compose.cloud.yml"):
            src = REPO / compose
            if src.is_file():
                shutil.copy2(src, self.repo / compose)
        for script in ("ensure-actuator-credentials.sh", "ensure-mfa-encryption-key.sh"):
            src = REPO / "infra" / "scripts" / script
            if src.is_file():
                shutil.copy2(src, self.repo / "infra" / "scripts" / script)
        start_infra = self.repo / "infra" / "scripts" / "start-infra.sh"
        start_infra.write_text("#!/bin/bash\nexit 0\n", encoding="utf-8")
        start_infra.chmod(start_infra.stat().st_mode | stat.S_IEXEC)
        self.env_file = self.repo / ".env"
        self.env_file.write_text(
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
                    "PGADMIN_DEFAULT_EMAIL=admin@notaire.com",
                    "PGADMIN_DEFAULT_PASSWORD=admin",
                    "",
                ]
            ),
            encoding="utf-8",
        )

    def write_state(self, state: dict) -> None:
        self.state_path.write_text(json.dumps(state), encoding="utf-8")

    def state(self) -> dict:
        os.environ["FAKE_DOCKER_STATE"] = str(self.state_path)
        return load_state()

    def env(self, extra: dict | None = None) -> dict:
        env = os.environ.copy()
        env["PATH"] = str(self.bin) + os.pathsep + env.get("PATH", "")
        env["FAKE_DOCKER_STATE"] = str(self.state_path)
        env["FAKE_DOCKER_BUILD_MARKER"] = str(self.build_marker)
        env["COMPOSE_PROJECT_NAME"] = env.get("COMPOSE_PROJECT_NAME", "")
        if extra:
            env.update(extra)
        if env.get("COMPOSE_PROJECT_NAME") == "":
            env.pop("COMPOSE_PROJECT_NAME", None)
        return env

    def run(self, script: str, args: list[str] | None = None, extra: dict | None = None, timeout: int = 40):
        cmd = ["bash", str(self.repo / "workspace" / "stack" / script), *(args or [])]
        return subprocess.run(
            cmd,
            cwd=self.repo,
            env=self.env(extra),
            capture_output=True,
            text=True,
            timeout=timeout,
        )

    def env_bytes(self) -> bytes:
        return self.env_file.read_bytes()

    def close(self) -> None:
        shutil.rmtree(self.root, ignore_errors=True)


def development_volume(state: dict, project: str = "notaire") -> None:
    seed_volume(
        state,
        f"{project}_postgres_data",
        {
            "notaire.installation": "development",
            "com.docker.compose.project": project,
            "com.docker.compose.volume": "postgres_data",
        },
    )
    seed_volume(state, f"{project}_pgadmin_data", {"com.docker.compose.project": project})


def production_stack(state: dict, project: str, *, status: str, marker: bool) -> None:
    seed_volume(state, f"{project}_postgres_data", {})
    if marker:
        seed_volume(state, f"{project}_production_marker", {})
    seed_container(
        state,
        "notary-postgres",
        project=project,
        status=status,
        labels={"environment": "production"},
        mounts=[f"{project}_postgres_data"],
        config_files="docker-compose.prod.yml",
    )
    seed_container(
        state,
        "notary-backend",
        project=project,
        status=status,
        labels={"environment": "production"},
        config_files="docker-compose.prod.yml",
    )


class StackInstallationTest(unittest.TestCase):
    def setUp(self):
        self.h = Harness()
        self.addCleanup(self.h.close)

    def assert_kept(self, result, volume="notaire_postgres_data"):
        output = result.stdout + result.stderr
        self.assertFalse(volume_removed(self.h.state()), output)
        self.assertIn("kept", output.lower(), output)
        self.assertIn(volume, output, output)

    def assert_refused_production(self, result, before_env: bytes):
        output = result.stdout + result.stderr
        self.assertNotEqual(0, result.returncode, output)
        self.assertIn(PROD_CMD, output, output)
        self.assertEqual([], changing_calls(self.h.state()), output)
        self.assertEqual(before_env, self.h.env_bytes())
        self.assertFalse(volume_removed(self.h.state()), output)

    def assert_refused_unknown(self, result, before_env: bytes):
        output = result.stdout + result.stderr
        self.assertNotEqual(0, result.returncode, output)
        self.assertIn("cannot be identified", output.lower(), output)
        self.assertEqual([], changing_calls(self.h.state()), output)
        self.assertEqual(before_env, self.h.env_bytes())
        self.assertFalse(volume_removed(self.h.state()), output)

    def worktree_root(self) -> Path:
        git_env = {
            **os.environ,
            "GIT_AUTHOR_NAME": "t",
            "GIT_AUTHOR_EMAIL": "t@t",
            "GIT_COMMITTER_NAME": "t",
            "GIT_COMMITTER_EMAIL": "t@t",
        }
        subprocess.run(["git", "init"], cwd=self.h.repo, check=True, capture_output=True)
        subprocess.run(["git", "add", "-A"], cwd=self.h.repo, check=True, capture_output=True)
        subprocess.run(
            ["git", "commit", "-m", "seed"],
            cwd=self.h.repo,
            check=True,
            capture_output=True,
            env=git_env,
        )
        work = self.h.root / "notaire-wt"
        subprocess.run(
            ["git", "worktree", "add", str(work)],
            cwd=self.h.repo,
            check=True,
            capture_output=True,
        )
        shutil.copytree(self.h.repo / "workspace", work / "workspace", dirs_exist_ok=True)
        shutil.copytree(self.h.repo / "infra", work / "infra", dirs_exist_ok=True)
        for compose in ("docker-compose.yml", "docker-compose.prod.yml", ".env"):
            src = self.h.repo / compose
            if src.is_file():
                shutil.copy2(src, work / compose)
        return work

    def run_at(self, root: Path, args: list[str], extra: dict | None = None):
        return subprocess.run(
            ["bash", str(root / "workspace" / "stack" / "start.sh"), *args],
            cwd=root,
            env=self.h.env(extra),
            capture_output=True,
            text=True,
            timeout=40,
        )

    def test_start_erases_existing_data_on_every_start(self):
        """Bug: start.sh runs down --volumes on every start (#2612)."""
        state = self.h.state()
        development_volume(state)
        self.h.write_state(state)
        result = self.h.run("start.sh", ["--skip-build", "--no-admin"])
        self.assert_kept(result)

    def test_every_option_except_reset_keeps_the_data(self):
        for option in START_OPTIONS:
            with self.subTest(option=option):
                self.h.close()
                self.h = Harness()
                state = self.h.state()
                development_volume(state)
                self.h.write_state(state)
                args = list(option)
                if "--skip-build" not in args:
                    args.append("--skip-build")
                if "--no-admin" not in args and "--admin" not in args:
                    args.append("--no-admin")
                result = self.h.run("start.sh", args)
                self.assert_kept(result)

    def test_start_all_keeps_the_data(self):
        state = self.h.state()
        development_volume(state)
        self.h.write_state(state)
        result = self.h.run("start-all.sh", ["--skip-build", "--no-admin"])
        self.assert_kept(result)

    def test_unknown_or_mistyped_option_starts_stops_and_removes_nothing(self):
        before = self.h.env_bytes()
        for args in (["--rest"], ["--reset-all"], ["--reset", "--no-such"]):
            with self.subTest(args=args):
                self.h.write_state({"volumes": {}, "containers": {}, "calls": [], "fail": [], "password": "admin"})
                result = self.h.run("start.sh", args)
                output = result.stdout + result.stderr
                self.assertNotEqual(0, result.returncode, output)
                self.assertEqual([], self.h.state().get("calls"), output)
                self.assertEqual(before, self.h.env_bytes())

    def test_production_start_and_reset_refuse_in_folder_notaire(self):
        cases = (
            ("running", True),
            ("running", False),
            ("exited", True),
            ("exited", False),
        )
        for status, marker in cases:
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(status=status, marker=marker, args=args):
                    self.h.close()
                    self.h = Harness("notaire")
                    state = self.h.state()
                    production_stack(state, "notaire", status=status, marker=marker)
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.h.run("start.sh", args)
                    self.assert_refused_production(result, before)

    def test_production_volume_only_refuses(self):
        for marker in (True, False):
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(marker=marker, args=args):
                    self.h.close()
                    self.h = Harness("notaire")
                    state = self.h.state()
                    seed_volume(state, "notaire_postgres_data", {})
                    if marker:
                        seed_volume(state, "notaire_production_marker", {})
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.h.run("start.sh", args)
                    self.assert_refused_production(result, before)

    def test_production_in_another_folder_refuses_start_and_reset(self):
        folder = "notaire-0.12.0"
        project = compose_project_from_folder(folder)
        self.assertEqual("notaire-0120", project)
        setups = []
        for status in ("running", "exited"):
            for marker in (True, False):
                setups.append(("stack", status, marker))
        for marker in (True, False):
            setups.append(("volume", "none", marker))
        for kind, status, marker in setups:
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(kind=kind, status=status, marker=marker, args=args):
                    self.h.close()
                    self.h = Harness(folder)
                    state = self.h.state()
                    if kind == "stack":
                        production_stack(state, project, status=status, marker=marker)
                    else:
                        seed_volume(state, f"{project}_postgres_data", {})
                        if marker:
                            seed_volume(state, f"{project}_production_marker", {})
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.h.run("start.sh", args)
                    self.assert_refused_production(result, before)

    def test_production_project_named_in_env_refuses(self):
        project = "office"
        setups = []
        for status in ("running", "exited"):
            for marker in (True, False):
                setups.append(("stack", status, marker))
        for marker in (True, False):
            setups.append(("volume", "none", marker))
        for kind, status, marker in setups:
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(kind=kind, status=status, marker=marker, args=args):
                    self.h.close()
                    self.h = Harness("notaire-0.12.0")
                    text = self.h.env_file.read_text(encoding="utf-8") + "COMPOSE_PROJECT_NAME=office\n"
                    self.h.env_file.write_text(text, encoding="utf-8")
                    state = self.h.state()
                    if kind == "stack":
                        production_stack(state, project, status=status, marker=marker)
                    else:
                        seed_volume(state, f"{project}_postgres_data", {})
                        if marker:
                            seed_volume(state, f"{project}_production_marker", {})
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.h.run("start.sh", args)
                    self.assert_refused_production(result, before)

    def test_foreign_container_on_unlabelled_volume_is_unknown(self):
        variants = (
            {},
            {"com.docker.compose.project": "notaire", "com.docker.compose.project.config_files": "backup.yml"},
            {"com.docker.compose.project": "other", "com.docker.compose.project.config_files": "docker-compose.yml"},
        )
        for labels in variants:
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(labels=labels, args=args):
                    self.h.close()
                    self.h = Harness()
                    state = self.h.state()
                    seed_volume(state, "notaire_postgres_data", {})
                    seed_container(
                        state,
                        "office-backup",
                        project=labels.get("com.docker.compose.project", ""),
                        labels=labels,
                        mounts=["notaire_postgres_data"],
                        config_files=labels.get("com.docker.compose.project.config_files", ""),
                    )
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.h.run("start.sh", args)
                    output = result.stdout + result.stderr
                    self.assertNotEqual(0, result.returncode, output)
                    self.assertEqual([], changing_calls(self.h.state()), output)
                    self.assertEqual(before, self.h.env_bytes())
                    self.assertFalse(volume_removed(self.h.state()), output)

    def test_development_label_with_production_marker_refuses_reset(self):
        state = self.h.state()
        development_volume(state)
        seed_volume(state, "notaire_production_marker", {})
        self.h.write_state(state)
        before = self.h.env_bytes()
        result = self.h.run("start.sh", ["--reset", "--skip-build", "--no-admin"])
        self.assert_refused_production(result, before)

    def test_reset_refuses_when_docker_query_fails(self):
        queries = ("info", "ps", "inspect", "volume")
        for query in queries:
            with self.subTest(query=query):
                self.h.close()
                self.h = Harness()
                state = self.h.state()
                development_volume(state)
                state["fail"] = [query]
                self.h.write_state(state)
                before = self.h.env_bytes()
                result = self.h.run("start.sh", ["--reset", "--skip-build", "--no-admin"])
                output = result.stdout + result.stderr
                self.assertNotEqual(0, result.returncode, output)
                self.assertNotIn("Unknown option", output)
                self.assertFalse(volume_removed(self.h.state()), output)
                self.assertEqual(before, self.h.env_bytes())
                self.assertTrue(output.strip(), "the refusal must say why")

    def test_older_development_without_label_keeps_on_start_and_refuses_reset(self):
        state = self.h.state()
        seed_volume(state, "notaire_postgres_data", {})
        seed_container(
            state,
            "notary-postgres",
            project="notaire",
            mounts=["notaire_postgres_data"],
            config_files="docker-compose.yml",
        )
        self.h.write_state(state)
        start = self.h.run("start.sh", ["--skip-build", "--no-admin"])
        self.assert_kept(start)
        reset = self.h.run("start.sh", ["--reset", "--skip-build", "--no-admin"])
        output = reset.stdout + reset.stderr
        self.assertNotEqual(0, reset.returncode, output)
        self.assertNotIn("Unknown option", output)
        self.assertIn("notaire_postgres_data", self.h.state().get("volumes", {}), output)

    def test_parallel_stack_and_worktree_keep_their_own_volumes(self):
        """An unlabelled volume of another project does not block a labelled parallel stack."""
        for extra, folder in (({"COMPOSE_PROJECT_NAME": "notaire_alt"}, "notaire"), ({}, "notaire")):
            with self.subTest(extra=extra, folder=folder):
                self.h.close()
                self.h = Harness(folder)
                run_root = self.h.repo if extra else self.worktree_root()
                project = extra.get("COMPOSE_PROJECT_NAME", "notaire")
                state = self.h.state()
                development_volume(state, project)
                seed_volume(state, "notaire-0120_postgres_data", {})
                self.h.write_state(state)
                result = self.run_at(run_root, ["--skip-build", "--no-admin"], extra)
                output = result.stdout + result.stderr
                self.assertEqual(0, result.returncode, output)
                self.assertFalse(volume_removed(self.h.state()), output)
                self.assertIn("kept", output.lower(), output)
                reset = self.run_at(
                    run_root,
                    ["--reset", "--skip-build", "--no-admin"],
                    extra,
                )
                reset_output = reset.stdout + reset.stderr
                self.assertEqual(0, reset.returncode, reset_output)
                self.assertIn(f"{project}_postgres_data", reset_output, reset_output)
                volumes = self.h.state().get("volumes", {})
                self.assertTrue(volume_removed(self.h.state(), f"{project}_postgres_data"), reset_output)
                self.assertIn(f"{project}_postgres_data", volumes, reset_output)
                self.assertEqual(
                    "development",
                    volumes[f"{project}_postgres_data"].get("labels", {}).get("notaire.installation"),
                    reset_output,
                )
                self.assertFalse(volume_removed(self.h.state(), "notaire-0120_postgres_data"), reset_output)
                self.assertIn("notaire-0120_postgres_data", volumes, reset_output)

    def test_worktree_or_parallel_name_refuses_unlabelled_own_volume(self):
        """Bug: a worktree or a parallel name treated its own unlabelled volume as development (#2612)."""
        cases = (
            ("worktree", {}, True),
            ("parallel", {"COMPOSE_PROJECT_NAME": "notaire_alt"}, False),
        )
        for name, extra, worktree in cases:
            for args in (["--skip-build", "--no-admin"], ["--reset", "--skip-build", "--no-admin"]):
                with self.subTest(case=name, args=args):
                    self.h.close()
                    self.h = Harness("notaire")
                    run_root = self.worktree_root() if worktree else self.h.repo
                    project = extra.get("COMPOSE_PROJECT_NAME", "notaire")
                    state = self.h.state()
                    seed_volume(state, f"{project}_postgres_data", {})
                    seed_volume(state, "notaire-0120_postgres_data", {})
                    self.h.write_state(state)
                    before = self.h.env_bytes()
                    result = self.run_at(run_root, args, extra)
                    self.assert_refused_unknown(result, before)
                    volumes = self.h.state().get("volumes", {})
                    self.assertIn(f"{project}_postgres_data", volumes)
                    self.assertIn("notaire-0120_postgres_data", volumes)

    def test_worktree_reset_still_erases_a_labelled_development_volume(self):
        self.h.close()
        self.h = Harness("notaire")
        run_root = self.worktree_root()
        state = self.h.state()
        development_volume(state)
        self.h.write_state(state)
        reset = self.run_at(run_root, ["--reset", "--skip-build", "--no-admin"])
        output = reset.stdout + reset.stderr
        self.assertEqual(0, reset.returncode, output)
        self.assertTrue(volume_removed(self.h.state(), "notaire_postgres_data"), output)
        volumes = self.h.state().get("volumes", {})
        self.assertEqual(
            "development",
            volumes["notaire_postgres_data"].get("labels", {}).get("notaire.installation"),
            output,
        )

    def test_worktree_refuses_when_production_marker_is_there(self):
        self.h.close()
        self.h = Harness("notaire")
        run_root = self.worktree_root()
        state = self.h.state()
        seed_volume(state, "notaire_postgres_data", {})
        seed_volume(state, "notaire_production_marker", {})
        self.h.write_state(state)
        before = self.h.env_bytes()
        start = self.run_at(run_root, ["--skip-build", "--no-admin"])
        self.assert_refused_production(start, before)
        reset = self.run_at(run_root, ["--reset", "--skip-build", "--no-admin"])
        self.assert_refused_production(reset, before)

    def test_parallel_stack_refuses_when_production_marker_is_there(self):
        state = self.h.state()
        seed_volume(state, "notaire_alt_postgres_data", {})
        seed_volume(state, "notaire_production_marker", {})
        self.h.write_state(state)
        before = self.h.env_bytes()
        result = self.h.run(
            "start.sh",
            ["--skip-build", "--no-admin"],
            extra={"COMPOSE_PROJECT_NAME": "notaire_alt"},
        )
        self.assert_refused_production(result, before)
        reset = self.h.run(
            "start.sh",
            ["--reset", "--skip-build", "--no-admin"],
            extra={"COMPOSE_PROJECT_NAME": "notaire_alt"},
        )
        self.assert_refused_production(reset, before)

    def test_stop_defaults_to_project_notaire_refuses_arguments_and_production(self):
        text = (STACK / "stop.sh").read_text(encoding="utf-8")
        self.assertIn('COMPOSE_PROJECT_NAME="${COMPOSE_PROJECT_NAME:-notaire}"', text)
        result = self.h.run("stop.sh", ["--volumes"])
        self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertEqual([], changing_calls(self.h.state()))
        state = self.h.state()
        production_stack(state, "notaire", status="running", marker=True)
        self.h.write_state(state)
        refused = self.h.run("stop.sh")
        self.assertNotEqual(0, refused.returncode, refused.stdout + refused.stderr)
        self.assertEqual([], changing_calls(self.h.state()))

    def test_native_says_whether_data_was_kept_or_created(self):
        text = (STACK / "native.sh").read_text(encoding="utf-8")
        self.assertTrue("kept" in text.lower() or "created" in text.lower(), text)

    def test_foreign_container_that_vanishes_between_list_and_inspect_does_not_stop_the_start(self):
        """Bug: a container of another project that ends between list and inspect refused the start (#2612)."""
        state = self.h.state()
        development_volume(state)
        seed_container(state, "other-project-backend", project="other", status="running")
        state["vanish_on_inspect"] = ["other-project-backend"]
        self.h.write_state(state)
        result = self.h.run("start.sh", ["--skip-build", "--no-admin"])
        self.assert_kept(result)

    def test_container_still_listed_whose_inspect_fails_refuses_and_changes_nothing(self):
        """Bug: a listed container whose inspect fails must refuse, not look absent (#2612)."""
        state = self.h.state()
        development_volume(state)
        seed_container(state, "other-project-backend", project="other", status="running")
        state["inspect_fails_listed"] = ["other-project-backend"]
        self.h.write_state(state)
        before = self.h.env_bytes()
        result = self.h.run("start.sh", ["--skip-build", "--no-admin"])
        output = result.stdout + result.stderr
        self.assertNotEqual(0, result.returncode, output)
        self.assertIn("Docker did not answer", output)
        self.assertEqual([], changing_calls(self.h.state()), output)
        self.assertEqual(before, self.h.env_bytes())
        self.assertFalse(volume_removed(self.h.state()), output)

    def test_reset_identifies_again_between_the_build_and_the_erasing(self):
        """The second identification runs after the build, and a refusal keeps the volume."""
        for kind in ("query-fails", "production-appears"):
            with self.subTest(kind=kind):
                self.h.close()
                self.h = Harness()
                state = self.h.state()
                development_volume(state)
                if kind == "query-fails":
                    state["fail_after_build"] = ["inspect"]
                self.h.write_state(state)
                extra = {}
                if kind == "production-appears":
                    extra["FAKE_DOCKER_AFTER_BUILD"] = "production"
                before = self.h.env_bytes()
                result = self.h.run("start.sh", ["--reset", "--no-admin"], extra=extra, timeout=60)
                output = result.stdout + result.stderr
                self.assertNotIn("Unknown option", output)
                self.assertTrue(self.h.build_marker.is_file(), "the build must run before the second identification")
                self.assertNotEqual(0, result.returncode, output)
                self.assertFalse(volume_removed(self.h.state()), output)
                self.assertIn("notaire_postgres_data", self.h.state().get("volumes", {}), output)
                self.assertEqual(before, self.h.env_bytes())
                if kind == "production-appears":
                    self.assertIn(PROD_CMD, output, output)


if __name__ == "__main__":
    unittest.main()
