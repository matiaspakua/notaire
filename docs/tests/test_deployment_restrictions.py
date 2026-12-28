#!/usr/bin/env python3
"""Guide and changelog of the Kubernetes restrictions (#2641, NOTA-22).

The users and writable places in the deployment guide are those of the
manifests in infra. The changelog asks for a copy of the database before
an update, because that database sits on temporary storage.
"""

from __future__ import annotations

import subprocess
import unittest
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
GUIDE = ROOT / "docs" / "200-architecture" / "209-deployment" / "README.md"
CHANGELOG = ROOT / "CHANGELOG.md"
INFRA = ROOT / "infra"
BASE = INFRA / "deploy" / "kustomize" / "base"

SERVICES = {
    "postgres": {"user": 999, "writable": ("/var/lib/postgresql/data", "/var/run/postgresql")},
    "backend": {"user": 1000, "writable": ("/tmp",)},
    "frontend": {"user": 1001, "writable": ()},
    "reverse-proxy": {"user": 101, "writable": ("/tmp",)},
}


def unreleased_text() -> str:
    lines = CHANGELOG.read_text(encoding="utf-8").splitlines()
    collecting = False
    out = []
    for line in lines:
        if line.startswith("## [Unreleased]"):
            collecting = True
            continue
        if collecting and line.startswith("## "):
            break
        if collecting:
            out.append(line)
    return "\n".join(out)


def kustomize_build(path: Path) -> list:
    result = subprocess.run(
        ["kustomize", "build", str(path)],
        check=False,
        capture_output=True,
        text=True,
        cwd=str(ROOT),
    )
    if result.returncode != 0:
        raise AssertionError(result.stderr or result.stdout)
    return [doc for doc in yaml.safe_load_all(result.stdout) if doc]


def app_label(resource: dict) -> str | None:
    labels = (resource.get("metadata") or {}).get("labels") or {}
    return labels.get("app") or labels.get("app.kubernetes.io/name")


def writable_mounts(deployment: dict) -> set[str]:
    spec = ((deployment.get("spec") or {}).get("template") or {}).get("spec") or {}
    paths = set()
    for container in (spec.get("initContainers") or []) + (spec.get("containers") or []):
        for mount in container.get("volumeMounts") or []:
            if mount.get("readOnly") is True:
                continue
            if mount.get("mountPath"):
                paths.add(mount["mountPath"])
    return paths


class DeploymentRestrictionsTest(unittest.TestCase):
    def test_changelog_asks_for_a_copy_before_updating(self):
        text = unreleased_text().lower()
        self.assertTrue(text.strip(), "CHANGELOG.md has no [Unreleased] section")
        self.assertRegex(
            text,
            r"copy the database|copy of the database|pg_dump",
            "the changelog must ask operators to copy the database before updating",
        )
        self.assertTrue(
            "before" in text and ("updat" in text),
            "the changelog must place that copy before the update",
        )
        self.assertTrue(
            "eras" in text or "temporary" in text,
            "the changelog must say an update without a copy erases the database on temporary storage",
        )
        self.assertIn("#2641", unreleased_text())

    def test_guide_matches_the_manifests(self):
        guide = GUIDE.read_text(encoding="utf-8")
        docs = kustomize_build(BASE)
        deployments = {
            app_label(doc): doc
            for doc in docs
            if doc.get("kind") == "Deployment"
        }
        missing = []
        for service, expected in SERVICES.items():
            if service not in guide:
                missing.append(f"guide does not name {service}")
            if str(expected["user"]) not in guide:
                missing.append(f"guide does not name user {expected['user']} of {service}")
            deployment = deployments.get(service)
            self.assertIsNotNone(deployment, f"infra manifests lack {service}")
            mounts = writable_mounts(deployment)
            if mounts != set(expected["writable"]):
                missing.append(
                    f"infra {service} writable places {sorted(mounts)} "
                    f"are not {sorted(expected['writable'])}"
                )
            for place in expected["writable"]:
                if place not in guide:
                    missing.append(f"guide does not name {place} of {service}")
            for place in mounts:
                if place not in guide:
                    missing.append(f"guide is missing manifest writable place {place}")
        spec_users = []
        for service, deployment in deployments.items():
            if service not in SERVICES:
                continue
            pod = ((deployment.get("spec") or {}).get("template") or {}).get("spec") or {}
            user = (pod.get("securityContext") or {}).get("runAsUser")
            spec_users.append((service, user))
            if user != SERVICES[service]["user"]:
                missing.append(
                    f"infra {service} runAsUser is {user!r}, not {SERVICES[service]['user']}"
                )
        self.assertEqual(missing, [], "\n".join(missing))


if __name__ == "__main__":
    unittest.main()
