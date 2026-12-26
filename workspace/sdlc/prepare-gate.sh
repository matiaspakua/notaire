#!/usr/bin/env bash
# Fetch everything the pull-request gate needs before a closed-in run (#2611).
# Run with network: bash workspace/sdlc/prepare-gate.sh
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$REPO_ROOT"

if [ -f security/tools/ensure_local_tools.sh ]; then
  bash security/tools/ensure_local_tools.sh
  bash security/tools/ensure_local_tools.sh --db
else
  echo "security/tools/ensure_local_tools.sh is missing" >&2
  exit 1
fi

MAVEN_REPO="${NOTAIRE_MAVEN_REPO:-$REPO_ROOT/.cache/m2}"
if [ ! -d "$MAVEN_REPO" ] && [ -d "$REPO_ROOT/../.factory/cache/m2" ]; then
  MAVEN_REPO="$(cd "$REPO_ROOT/../.factory/cache/m2" && pwd)"
fi
mkdir -p "$MAVEN_REPO"
mvn -q -Dmaven.repo.local="$MAVEN_REPO" -DskipTests dependency:go-offline
mvn -q -Dmaven.repo.local="$MAVEN_REPO" -DskipTests -pl backend-api dependency:resolve dependency:resolve-plugins
mvn -q -Dmaven.repo.local="$MAVEN_REPO" -DskipTests -pl backend-api dependency:properties
# spring-boot-maven-plugin:repackage needs buildpack-platform and loader-tools,
# which go-offline / resolve-plugins do not fetch.
mvn -q -Dmaven.repo.local="$MAVEN_REPO" -DskipTests -pl backend-api package

if [ -f frontend/package-lock.json ]; then
  (cd frontend && npm ci --ignore-scripts)
elif [ -f frontend/package.json ]; then
  (cd frontend && npm install --ignore-scripts)
fi

echo "prepare-gate: scanners, Trivy DB, Maven artifacts and npm packages are ready"
