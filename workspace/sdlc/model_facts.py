#!/usr/bin/env python3
"""
What the architecture model repeats from the repository (#2626, CU-76).

Prints one JSON object: `counts` (by fact name), `pins` (framework submodules, from
workspace/modules.yaml), `environments` (service and image of each of the five) and
`product` (the version the application images carry). A value that this checkout cannot
give, because its folder is not there, is null: the reader keeps what it had and says so.
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from repo_facts import ORDER, collect as collect_repo_facts

ROOT = Path(__file__).resolve().parents[2]
OBSERVABILITY = "infra/observability/"
OVERLAYS = "infra/deploy/kustomize/overlays/"

COMPOSE = {
    "dev": ("docker-compose.yml", OBSERVABILITY + "docker-compose.yml"),
    "cloud": (
        "docker-compose.yml",
        "docker-compose.cloud.yml",
        OBSERVABILITY + "docker-compose.yml",
        OBSERVABILITY + "docker-compose.cloud.yml",
    ),
    "prod": ("docker-compose.prod.yml",),
}
KUSTOMIZE = {"staging": OVERLAYS + "staging", "prodKubernetes": OVERLAYS + "prod"}

# Every count is read from backend-api, except these.
COUNT_FOLDERS = {
    "Frontend Vitest files": "frontend",
    "Playwright specs": "github-page/lib",
    "Frontend contexts": "frontend",
}


def _counts(root: Path) -> dict[str, str | None]:
    facts = collect_repo_facts(root)
    return {name: facts[name] if (root / COUNT_FOLDERS.get(name, "backend-api")).is_dir() else None for name in ORDER}


def _pins(root: Path) -> dict[str, str]:
    manifest = (root / "workspace/modules.yaml").read_text(encoding="utf-8")
    found = re.finditer(r"^  ([\w-]+):\n(?:    .*\n)*?    responsibility: .*?@ ([0-9a-f]{7,40})\b", manifest, re.M)
    return {match.group(1): match.group(2) for match in found}


def _compose_services(text: str) -> dict[str, str | None]:
    services: dict[str, str | None] = {}
    section = name = ""
    for line in text.splitlines():
        if top := re.match(r"([\w-]+):", line):
            section = top.group(1)
        elif section == "services" and (service := re.match(r"  ([\w.-]+):\s*(?:#.*)?$", line)):
            name = service.group(1)
            services[name] = None
        elif section == "services" and (image := re.match(r"    image:\s*(\S+)", line)):
            services[name] = image.group(1)
    return services


def _compose(root: Path, files: tuple[str, ...]) -> list[dict[str, str]] | None:
    merged: dict[str, str] = {}
    for relative in files:
        path = root / relative
        if not path.is_file():
            return None
        for service, image in _compose_services(path.read_text(encoding="utf-8")).items():
            merged[service] = image or merged.get(service, "")
    return [{"service": service, "image": image} for service, image in sorted(merged.items())]


def _kustomize(root: Path, overlay: str) -> list[dict[str, str]] | None:
    path = root / overlay / "kustomization.yaml"
    base = root / "infra/deploy/kustomize/base"
    if not path.is_file() or not base.is_dir():
        return None
    replaced = {
        match.group(1): f"{match.group(2)}:{match.group(3)}"
        for match in re.finditer(
            r"^  - name: (\S+)\n    newName: (\S+)\n    newTag: (\S+)", path.read_text(encoding="utf-8"), re.M
        )
    }
    services = []
    for resource in re.findall(r"^  - (\S+\.yaml)$", (base / "kustomization.yaml").read_text(encoding="utf-8"), re.M):
        text = (base / resource).read_text(encoding="utf-8")
        images = re.findall(r"^\s+image: (\S+)", text, re.M)
        if images:
            shown = [replaced.get(image.rsplit(":", 1)[0], image) for image in images]
            services.append({"service": re.search(r"^  name: (\S+)", text, re.M).group(1), "image": ", ".join(shown)})
    return sorted(services, key=lambda item: item["service"])


def _product(root: Path) -> str | None:
    pom = root / "backend-api/pom.xml"
    return re.search(r"<version>([^<]+)</version>", pom.read_text(encoding="utf-8")).group(1) if pom.is_file() else None


def collect(root: Path) -> dict:
    root = Path(root)
    return {
        "counts": _counts(root),
        "pins": _pins(root),
        "environments": {
            **{name: _compose(root, files) for name, files in COMPOSE.items()},
            **{name: _kustomize(root, overlay) for name, overlay in KUSTOMIZE.items()},
        },
        "product": _product(root),
    }


def main(argv: list[str] | None = None) -> dict:
    facts = collect(ROOT)
    print(json.dumps(facts, indent=2, sort_keys=True))
    return facts


if __name__ == "__main__":
    main(sys.argv[1:])
