#!/usr/bin/env bash
# Cursor Cloud Agent — start Notaire stack on every boot.
# Nested Docker: host networking via docker-compose.cloud.yml (bridge CNI fails).
set -euo pipefail
cd /workspace

sudo update-alternatives --set iptables /usr/sbin/iptables-legacy 2>/dev/null || true
sudo update-alternatives --set ip6tables /usr/sbin/ip6tables-legacy 2>/dev/null || true
sudo mkdir -p /etc/docker
printf '%s\n' '{' '  "storage-driver": "fuse-overlayfs",' '  "iptables": true' '}' | sudo tee /etc/docker/daemon.json >/dev/null

if ! docker info >/dev/null 2>&1; then
  sudo pkill dockerd 2>/dev/null || true
  sleep 1
  sudo rm -f /var/run/docker.pid
  sudo dockerd >/tmp/dockerd.log 2>&1 &
  for i in $(seq 1 40); do
    if docker info >/dev/null 2>&1; then break; fi
    sleep 1
  done
fi
sudo chmod 666 /var/run/docker.sock 2>/dev/null || true

if [ ! -f .env ]; then
  cp .env.example .env
  sed -i 's|^JWT_SECRET=.*|JWT_SECRET=cloud-agent-dev-jwt-secret-at-least-32-bytes-ok|' .env
fi

# Identify with this folder's project name so an existing cloud volume stays in use.
# Production is refused; the development start never replaces it (#2612).
# shellcheck disable=SC1091
. /workspace/workspace/stack/installation.sh
CLOUD_PROJECT="$(installation_project_name /workspace)"
if ! installation_identify "$CLOUD_PROJECT" start /workspace; then
  echo "$INSTALLATION_REASON" >&2
  echo "Nothing was changed." >&2
  echo "docker compose -f docker-compose.prod.yml --env-file .env up -d --build" >&2
  exit 1
fi
if installation_volume_exists "${CLOUD_PROJECT}_postgres_data"; then
  echo "Data kept in volume ${CLOUD_PROJECT}_postgres_data"
else
  echo "Data created in volume ${CLOUD_PROJECT}_postgres_data"
fi

# Mint the actuator scrape password before Compose reads .env. start-infra.sh
# replaces a change-me placeholder later; if the API is already running with
# the placeholder, Prometheus gets HTTP 401 on /actuator/prometheus.
if [ -f infra/scripts/ensure-mfa-encryption-key.sh ]; then
  bash infra/scripts/ensure-mfa-encryption-key.sh .env
fi

if [ -f infra/scripts/ensure-actuator-credentials.sh ]; then
  bash infra/scripts/ensure-actuator-credentials.sh .env
else
  current="$(grep -E '^ACTUATOR_PASSWORD=' .env | tail -1 | cut -d= -f2- | tr -d '\r' || true)"
  case "$current" in
    ""|change-me*)
      generated="$(openssl rand -hex 24)"
      tmp="$(mktemp)"
      grep -vE '^ACTUATOR_PASSWORD=' .env > "$tmp" || true
      printf 'ACTUATOR_PASSWORD=%s\n' "$generated" >> "$tmp"
      cat "$tmp" > .env
      rm -f "$tmp"
      grep -qE '^ACTUATOR_USER=' .env || printf 'ACTUATOR_USER=notaire-metrics\n' >> .env
      ;;
  esac
fi

export COMPOSE_FILE=docker-compose.yml:docker-compose.cloud.yml
docker compose --env-file .env up -d postgres backend frontend

# Wait for readiness (do not fail the boot script hard — agent can still work)
for i in $(seq 1 90); do
  if curl -sf http://127.0.0.1:8080/actuator/health/liveness >/dev/null 2>&1 \
     && curl -sf -o /dev/null http://127.0.0.1:3000/login; then
    echo "notaire stack ready"
    exit 0
  fi
  sleep 2
done
echo "notaire stack start timed out; check docker ps / logs" >&2
docker ps -a || true
exit 0
