# ADR-040: Kubernetes services run without root

**Status:** Accepted — 2026-12-28
**Date:** 2026-12-28
**Deciders:** Factory intent NOTA-22. Issue #2641. Use case CU77.
**Related:** ADR-017 (container base images), ADR-019 (secrets)

## Context

The four Kubernetes services of Notaire — postgres, backend, frontend and reverse-proxy — started with the user and privileges of their images. Trivy 0.75.0 reported 12 HIGH findings on those manifests (KSV-0014 and KSV-0118). An intruder who entered one container could act as root, change its files and gain more rights. The backend and frontend images already run as users 1000 and 1001 (ADR-017). The official postgres and nginx images expect to start as root. `nginx.conf` is shared with the production compose installation and must keep port 80. The plan named ADR-039; that number is already the budget money rules, so this decision is ADR-040.

## Decision

1. The shared Kustomize base declares five restrictions for every container of the four services: a user that is not root, a read-only file system, no privilege escalation, no capabilities, and the default system call filter. Staging and production inherit them.
2. Users are those of the images: postgres 999, backend 1000, frontend 1001, reverse-proxy 101.
3. Writable places are declared one by one: postgres `/var/lib/postgresql/data` and `/var/run/postgresql`; backend `/tmp`; reverse-proxy `/tmp`; frontend none.
4. The proxy keeps container port 80. The pod sets the safe sysctl `net.ipv4.ip_unprivileged_port_start` to 80. `nginx.conf` does not change.
5. The database chooses its data folder from what the volume holds, so a volume written before this change still opens, and a volume that holds something else never starts empty beside the old files.
6. Image versions stay pinned as ADR-017 requires.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| Restrictions in the shared base, official images kept, sysctl for port 80, folder chosen from the volume | Manifests, a folder-choice command, and an operation page | Each overlay inherits one declaration | Port 80, compose file and old volumes stay | Accepted |
| A high port for the proxy | Changes the shared file or needs a second copy | Two configs can differ | Compose would change | Rejected |
| The capability to open low ports | Small | "No capabilities" would no longer be true | Port 80 | Rejected |
| An init container that runs as root to take the volume | One extra container | One container of the service would be root | Volume ownership | Rejected |
| `PGDATA` always in a subfolder | Small | A volume written before would look empty | A new database could start beside the old one | Rejected |
| Restrictions in each overlay | Two copies | The base would stay open | Same runtime | Rejected |

## Consequences

- A cluster older than Kubernetes 1.22, or one whose policy forbids that sysctl, refuses the proxy pod.
- The database folder depends on which version first wrote the volume; undo asks `show data_directory`.
- An update stops the database for a moment (`Recreate`).
- The database still sits on temporary storage (NOTA-15). An update without a verified copy erases it.
- The production compose installation is unchanged.

## Security

SR-19: takeover of a service container. The five restrictions limit root, writes and extra privileges. Proof: `infra/tests/_restrictions.py` and the cluster check.

## Operational and testing

Operators copy and verify the database before an update, then follow `infra/docs/OPERATION.md`. `python3 infra/tests/test_staging_kustomize.py` fails when a restriction is missing. `python3 infra/scripts/cluster_check.py` starts a throwaway cluster.
