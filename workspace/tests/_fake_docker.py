#!/usr/bin/env python3
"""Fake docker for the installation-safety tests (#2612).

The binary keeps containers and volumes in a JSON file and records every call.
A query that is told to fail exits non-zero: an error is never an empty answer.
"""

from __future__ import annotations

import json
import os
import sys
from pathlib import Path

CHANGING = (
    "down",
    "up",
    "rm",
    "stop",
    "kill",
    "restart",
    "start",
    "create",
    "volume rm",
    "volume create",
    "volume prune",
    "system prune",
    "container prune",
)


def state_path() -> Path:
    raw = os.environ.get("FAKE_DOCKER_STATE")
    if not raw:
        raise SystemExit("FAKE_DOCKER_STATE is not set")
    return Path(raw)


def load() -> dict:
    path = state_path()
    if not path.is_file():
        return {"volumes": {}, "containers": {}, "calls": [], "fail": [], "password": "admin"}
    return json.loads(path.read_text(encoding="utf-8"))


def save(state: dict) -> None:
    state_path().write_text(json.dumps(state, indent=2), encoding="utf-8")


def project_name() -> str:
    return os.environ.get("COMPOSE_PROJECT_NAME") or "notaire"


def record(state: dict, argv: list[str]) -> None:
    state.setdefault("calls", []).append(
        {
            "argv": argv,
            "project": os.environ.get("COMPOSE_PROJECT_NAME"),
            "compose_file": os.environ.get("COMPOSE_FILE"),
        }
    )


def build_marker() -> Path | None:
    raw = os.environ.get("FAKE_DOCKER_BUILD_MARKER")
    return Path(raw) if raw else None


def failed(state: dict, argv: list[str]) -> bool:
    joined = " ".join(argv)
    for token in state.get("fail") or []:
        if token in joined or token in argv:
            return True
    marker = build_marker()
    if marker is not None and marker.is_file():
        for token in state.get("fail_after_build") or []:
            if token in joined or token in argv:
                return True
    return False


def is_changing(argv: list[str]) -> bool:
    joined = " ".join(argv)
    if argv[:2] == ["volume", "rm"] or argv[:2] == ["volume", "create"]:
        return True
    if argv[:1] == ["rm"] or argv[:1] == ["stop"] or argv[:1] == ["kill"]:
        return True
    if "compose" in argv[:2] or (argv and argv[0] == "compose"):
        return any(word in argv for word in ("down", "up", "rm", "stop", "kill", "restart", "start"))
    return any(token in joined for token in (" down", " up ", " volume rm", " volume create"))


def changing_calls(state: dict) -> list[dict]:
    return [call for call in state.get("calls") or [] if is_changing(call["argv"])]


def volume_removed(state: dict, name: str | None = None) -> bool:
    for call in state.get("calls") or []:
        argv = call["argv"]
        joined = " ".join(argv)
        if "--volumes" in argv or "-v" in argv and "down" in argv:
            return True
        if argv[:2] == ["volume", "rm"]:
            if name is None or name in argv:
                return True
        if "volume rm" in joined and (name is None or name in joined):
            return True
    return False


def install(bin_dir: Path, fake_py: Path) -> None:
    bin_dir.mkdir(parents=True, exist_ok=True)
    docker = bin_dir / "docker"
    docker.write_text(
        "#!/bin/sh\nexec python3 " + json.dumps(str(fake_py)) + ' "$@"\n',
        encoding="utf-8",
    )
    docker.chmod(0o755)
    compose = bin_dir / "docker-compose"
    compose.write_text(
        "#!/bin/sh\nexec python3 " + json.dumps(str(fake_py)) + ' compose "$@"\n',
        encoding="utf-8",
    )
    compose.chmod(0o755)
    curl = bin_dir / "curl"
    curl.write_text(
        """#!/bin/sh
for arg in "$@"; do
  case "$arg" in
    *actuator/health*) printf '%s\\n' '{"status":"UP"}'; exit 0 ;;
  esac
done
exit 0
""",
        encoding="utf-8",
    )
    curl.chmod(0o755)
    sleep = bin_dir / "sleep"
    sleep.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
    sleep.chmod(0o755)
    mvn = bin_dir / "mvn"
    mvn.write_text(
        """#!/bin/sh
marker="${FAKE_DOCKER_BUILD_MARKER:-}"
if [ -n "$marker" ]; then
  mkdir -p "$(dirname "$marker")"
  : > "$marker"
fi
if [ "${FAKE_DOCKER_AFTER_BUILD:-}" = "production" ] && [ -n "${FAKE_DOCKER_STATE:-}" ]; then
  python3 - "$FAKE_DOCKER_STATE" <<'PY'
import json, sys
from pathlib import Path
path = Path(sys.argv[1])
state = json.loads(path.read_text(encoding="utf-8"))
state.setdefault("volumes", {})["notaire_production_marker"] = {"labels": {}}
path.write_text(json.dumps(state), encoding="utf-8")
PY
fi
exit 0
""",
        encoding="utf-8",
    )
    mvn.chmod(0o755)


def seed_volume(state: dict, name: str, labels: dict | None = None) -> None:
    state.setdefault("volumes", {})[name] = {"labels": labels or {}}


def seed_container(
    state: dict,
    name: str,
    *,
    project: str,
    status: str = "running",
    labels: dict | None = None,
    mounts: list[str] | None = None,
    config_files: str = "",
) -> None:
    merged = {
        "com.docker.compose.project": project,
        "com.docker.compose.project.config_files": config_files,
    }
    merged.update(labels or {})
    state.setdefault("containers", {})[name] = {
        "name": name,
        "state": status,
        "labels": merged,
        "mounts": mounts or [],
        "project": project,
    }


def _print_ps(state: dict, argv: list[str]) -> None:
    fmt = ""
    if "--format" in argv:
        fmt = argv[argv.index("--format") + 1]
    quiet = "-q" in argv or "--quiet" in argv
    show_all = "-a" in argv or "--all" in argv
    names_only = "{{.Names}}" in fmt or "{{.Name}}" in fmt
    for container in state.get("containers", {}).values():
        if not show_all and container.get("state") != "running":
            continue
        if quiet or not fmt:
            print(container["name"])
            continue
        if names_only:
            print(container["name"])
            continue
        labels = ",".join(f"{k}={v}" for k, v in container["labels"].items())
        mounts = ",".join(container.get("mounts") or [])
        line = fmt
        replacements = {
            "{{.ID}}": container["name"],
            "{{.Names}}": container["name"],
            "{{.Name}}": container["name"],
            "{{.State}}": container["state"],
            "{{.Status}}": container["state"],
            "{{.Labels}}": labels,
            "{{.Mounts}}": mounts,
            "{{json .}}": json.dumps(
                {
                    "Names": container["name"],
                    "State": container["state"],
                    "Labels": labels,
                    "Mounts": mounts,
                }
            ),
        }
        for key, value in replacements.items():
            line = line.replace(key, value)
        if line == fmt:
            print(
                json.dumps(
                    {
                        "Names": container["name"],
                        "State": container["state"],
                        "Labels": container["labels"],
                        "Mounts": container.get("mounts") or [],
                    }
                )
            )
        else:
            print(line)


def _inspect(state: dict, names: list[str], argv: list[str]) -> int:
    fmt = ""
    if "--format" in argv:
        fmt = argv[argv.index("--format") + 1]
    objects = []
    for name in names:
        clean = name.lstrip("/")
        if clean in (state.get("vanish_on_inspect") or []):
            state.get("containers", {}).pop(clean, None)
            state.get("volumes", {}).pop(clean, None)
            save(state)
            print(f"Error: No such object: {name}", file=sys.stderr)
            return 1
        if clean in (state.get("inspect_fails_listed") or []):
            print(f"Error: inspect failed: {name}", file=sys.stderr)
            return 1
        if clean in state.get("containers", {}):
            container = state["containers"][clean]
            objects.append(
                {
                    "Name": "/" + container["name"],
                    "State": {"Status": container["state"]},
                    "Config": {"Labels": container["labels"]},
                    "Mounts": [{"Name": mount, "Type": "volume"} for mount in container.get("mounts") or []],
                }
            )
        elif clean in state.get("volumes", {}):
            volume = state["volumes"][clean]
            objects.append({"Name": clean, "Labels": volume.get("labels") or {}})
        else:
            print(f"Error: No such object: {name}", file=sys.stderr)
            return 1
    if fmt:
        for obj in objects:
            labels = obj.get("Config", {}).get("Labels") or obj.get("Labels") or {}
            mounts = obj.get("Mounts") or []
            line = fmt
            line = line.replace("{{json .}}", json.dumps(obj))
            line = line.replace("{{json .Config.Labels}}", json.dumps(labels))
            line = line.replace("{{json .Labels}}", json.dumps(labels))
            line = line.replace("{{.Name}}", obj.get("Name", ""))
            line = line.replace("{{.State.Status}}", obj.get("State", {}).get("Status", ""))
            for key, value in labels.items():
                line = line.replace('{{index .Config.Labels "' + key + '"}}', value)
                line = line.replace("{{index .Config.Labels `" + key + "`}}", value)
                line = line.replace('{{index .Labels "' + key + '"}}', value)
            if "{{range .Mounts}}" in fmt:
                line = "".join(mount.get("Name", "") for mount in mounts)
            print(line)
        return 0
    print(json.dumps(objects))
    return 0


def _volume(state: dict, argv: list[str]) -> int:
    if not argv:
        return 1
    action = argv[0]
    rest = argv[1:]
    if action == "ls":
        names = list(state.get("volumes", {}))
        if "-q" in rest or "--quiet" in rest:
            print("\n".join(names))
        else:
            for name in names:
                print(name)
        return 0
    if action == "inspect":
        names = [item for item in rest if not item.startswith("-")]
        if "--format" in rest:
            fmt_at = rest.index("--format")
            names = [
                item
                for i, item in enumerate(rest)
                if i != fmt_at and i != fmt_at + 1 and not item.startswith("-")
            ]
        return _inspect(state, names, rest)
    if action == "create":
        labels = {}
        name = rest[-1]
        i = 0
        while i < len(rest):
            if rest[i] in ("--label", "-l") and i + 1 < len(rest):
                key, _, value = rest[i + 1].partition("=")
                labels[key] = value
                i += 2
                continue
            if not rest[i].startswith("-"):
                name = rest[i]
            i += 1
        seed_volume(state, name, labels)
        print(name)
        return 0
    if action == "rm":
        names = [item for item in rest if not item.startswith("-")]
        for name in names:
            if name not in state.get("volumes", {}):
                print(f"Error: No such volume: {name}", file=sys.stderr)
                return 1
            for container in state.get("containers", {}).values():
                if name in (container.get("mounts") or []) and container.get("state") == "running":
                    print(f"Error: volume is in use: {name}", file=sys.stderr)
                    return 1
            del state["volumes"][name]
        return 0
    return 1


def _compose(state: dict, argv: list[str]) -> int:
    if not argv or argv[0] in ("version",):
        print("Docker Compose version v2.0.0")
        return 0
    # skip global flags
    i = 0
    while i < len(argv) and argv[i].startswith("-"):
        if argv[i] in ("-f", "--file", "--env-file", "-p", "--project-name") and i + 1 < len(argv):
            i += 2
            continue
        i += 1
    if i >= len(argv):
        return 0
    action = argv[i]
    rest = argv[i + 1 :]
    project = project_name()
    if action == "config":
        return 0
    if action == "ps":
        _print_ps(state, rest)
        return 0
    if action == "down":
        wipe = "--volumes" in rest or "-v" in rest
        for name, container in list(state.get("containers", {}).items()):
            if container.get("project") == project:
                del state["containers"][name]
        if wipe:
            prefix = project + "_"
            for volume in list(state.get("volumes", {})):
                if volume.startswith(prefix) or volume in (f"{project}_postgres_data", f"{project}_pgadmin_data"):
                    del state["volumes"][volume]
        return 0
    if action == "up":
        data = f"{project}_postgres_data"
        if data not in state.get("volumes", {}):
            seed_volume(state, data, {})
        seed_container(
            state,
            os.environ.get("NOTAIRE_POSTGRES_CONTAINER_NAME", "notary-postgres"),
            project=project,
            mounts=[data],
            config_files="docker-compose.yml",
        )
        seed_container(
            state,
            os.environ.get("NOTAIRE_BACKEND_CONTAINER_NAME", "notary-backend"),
            project=project,
            config_files="docker-compose.yml",
        )
        seed_container(
            state,
            os.environ.get("NOTAIRE_FRONTEND_CONTAINER_NAME", "notaire-frontend"),
            project=project,
            config_files="docker-compose.yml",
        )
        return 0
    if action == "exec":
        command = " ".join(rest)
        password = state.get("password", "admin")
        if "PGPASSWORD" in command or "psql" in command or "pg_isready" in command or "SELECT 1" in command:
            if "PGPASSWORD" in command and password not in command and f'"{password}"' not in command:
                # The new check reads the password inside the container. Honour FAKE expectation:
                expected = os.environ.get("FAKE_DOCKER_EXPECT_PASSWORD")
                if expected and expected != password:
                    print("password authentication failed", file=sys.stderr)
                    return 1
            print("1")
            return 0
        return 0
    if action in ("logs", "stop", "restart"):
        return 0
    return 0


def main(argv: list[str]) -> int:
    state = load()
    record(state, argv)
    save(state)
    if failed(state, argv):
        print("fake docker: query failed", file=sys.stderr)
        return 1
    if not argv:
        return 1
    if argv[0] == "info":
        print("Server Version: fake")
        return 0
    if argv[0] == "compose":
        rc = _compose(state, argv[1:])
        save(state)
        return rc
    if argv[0] == "ps":
        _print_ps(state, argv[1:])
        return 0
    if argv[0] == "inspect":
        names = [item for item in argv[1:] if not item.startswith("-")]
        if "--format" in argv:
            fmt_at = argv.index("--format")
            names = [item for i, item in enumerate(argv[1:], 1) if i != fmt_at and i != fmt_at + 1 and not item.startswith("-")]
        rc = _inspect(state, names, argv[1:])
        return rc
    if argv[0] == "volume":
        rc = _volume(state, argv[1:])
        save(state)
        return rc
    if argv[0] in ("rm", "stop", "kill", "restart", "start"):
        names = [item for item in argv[1:] if not item.startswith("-")]
        for name in names:
            if argv[0] == "rm":
                state.get("containers", {}).pop(name, None)
            elif name in state.get("containers", {}):
                state["containers"][name]["state"] = "exited" if argv[0] in ("stop", "kill") else "running"
        save(state)
        return 0
    if argv[0] == "network":
        return 0
    if argv[0] == "logs":
        return 0
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
