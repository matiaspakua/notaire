#!/usr/bin/env bash
# Cursor Cloud Agent — idempotent install for Notaire AI SDLC.
# Installs toolchains + project deps. Must terminate. No long-running servers.
set -euo pipefail
cd /workspace

export DEBIAN_FRONTEND=noninteractive

# --- JDK 26 (repo java.version=26; CI uses Temurin 26) ---
# Recurring Cloud builds fail with "release version 26 not supported" on JDK 21 images.
if ! java -version 2>&1 | grep -q '"26'; then
  curl -fsSL https://packages.adoptium.net/artifactory/api/gpg/key/public \
    | sudo gpg --batch --yes --dearmor -o /usr/share/keyrings/adoptium.gpg
  echo "deb [signed-by=/usr/share/keyrings/adoptium.gpg] https://packages.adoptium.net/artifactory/deb $(. /etc/os-release && echo "$VERSION_CODENAME") main" \
    | sudo tee /etc/apt/sources.list.d/adoptium.list >/dev/null
  sudo apt-get update -qq
  sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq temurin-26-jdk
fi
if [ -d /usr/lib/jvm/temurin-26-jdk-amd64 ]; then
  export JAVA_HOME=/usr/lib/jvm/temurin-26-jdk-amd64
  export PATH="$JAVA_HOME/bin:$PATH"
  sudo ln -sfn "$JAVA_HOME/bin/java" /usr/local/bin/java
  sudo ln -sfn "$JAVA_HOME/bin/javac" /usr/local/bin/javac
fi

# --- Node on default PATH (login shells + sudo) ---
NODE_BIN=""
if [ -x /home/ubuntu/.nvm/versions/node/v22.22.2/bin/node ]; then
  NODE_BIN=/home/ubuntu/.nvm/versions/node/v22.22.2/bin
elif command -v node >/dev/null 2>&1; then
  NODE_BIN="$(dirname "$(command -v node)")"
fi
if [ -n "$NODE_BIN" ]; then
  sudo ln -sfn "$NODE_BIN/node" /usr/local/bin/node
  sudo ln -sfn "$NODE_BIN/npm" /usr/local/bin/npm
  sudo ln -sfn "$NODE_BIN/npx" /usr/local/bin/npx
fi

# --- Maven 3.9+ ---
if ! command -v mvn >/dev/null 2>&1; then
  curl -fsSL https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.tar.gz -o /tmp/maven.tgz
  sudo tar -xzf /tmp/maven.tgz -C /opt
  sudo ln -sfn /opt/apache-maven-3.9.9/bin/mvn /usr/local/bin/mvn
fi

# --- Docker + compose (nested VM: fuse-overlayfs + iptables-legacy) ---
# python3-venv: ensurepip for security/run_gates.py → security/.tools/venv (#2217 / CU76).
# Without it, preflight --full apt-fails mid-run when creating the Semgrep venv.
sudo apt-get update -qq
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq \
  ca-certificates curl gnupg fuse3 fuse-overlayfs iptables \
  docker.io docker-compose-v2 postgresql-client bc python3-venv \
  -o Dpkg::Options::="--force-confnew" || true
sudo update-alternatives --set iptables /usr/sbin/iptables-legacy 2>/dev/null || true
sudo update-alternatives --set ip6tables /usr/sbin/ip6tables-legacy 2>/dev/null || true
sudo mkdir -p /etc/docker
printf '%s\n' '{' '  "storage-driver": "fuse-overlayfs",' '  "iptables": true' '}' | sudo tee /etc/docker/daemon.json >/dev/null

# --- OpenSpec CLI ---
mkdir -p "$HOME/.local"
npm config set prefix "$HOME/.local"
npm install -g @fission-ai/openspec@1.14.0
sudo ln -sfn "$HOME/.local/bin/openspec" /usr/local/bin/openspec

# --- Spec Kit CLI (method plugin github-spec-kit, #2123; dry plan only until allow) ---
if ! command -v uv >/dev/null 2>&1; then
  curl -LsSf https://astral.sh/uv/install.sh | sh
fi
export PATH="$HOME/.local/bin:$PATH"
uv tool install "specify-cli==1.3.2"
sudo ln -sfn "$HOME/.local/bin/specify" /usr/local/bin/specify
specify --version || true

# --- Bruno CLI (OpenCollection needs ≥4.x; CI uses unpinned npx @usebruno/cli) ---
npm install -g @usebruno/cli@4.2.0
# Prefer npm-global bin; fall back to package entry
if [ -x "$HOME/.local/bin/bru" ]; then
  sudo ln -sfn "$HOME/.local/bin/bru" /usr/local/bin/bru
elif [ -f "$(npm root -g)/@usebruno/cli/bin/bru.js" ]; then
  sudo ln -sfn "$(npm root -g)/@usebruno/cli/bin/bru.js" /usr/local/bin/bru
fi
command -v bru >/dev/null
bru --version || true

# --- Env files (dev placeholders; override via Cursor secrets when needed) ---
if [ ! -f .env ]; then
  cp .env.example .env
  sed -i 's|^JWT_SECRET=.*|JWT_SECRET=cloud-agent-dev-jwt-secret-at-least-32-bytes-ok|' .env
fi
if [ -f frontend/.env.local.example ] && [ ! -f frontend/.env.local ]; then
  cp frontend/.env.local.example frontend/.env.local
fi

# --- Frontend deps + Playwright Chromium ---
(
  cd frontend
  if [ -f package-lock.json ]; then npm ci; else npm install; fi
  npx playwright install --with-deps chromium
)

# --- Playwright browsers for preflight --full (#2217 / CU76) ---
# Install from each package dir so browser revisions match that package's Playwright
# major (github-page ≠ notaire-testing/e2e ≠ frontend). e2e mobile (iPhone SE) needs WebKit.
if [ -n "${NOTAIRE_TESTING_ROOT:-}" ] && [ -d "$NOTAIRE_TESTING_ROOT/e2e" ]; then
  (
    cd "$NOTAIRE_TESTING_ROOT/e2e"
    if [ -f package-lock.json ]; then npm ci; else npm install; fi
    npx playwright install --with-deps chromium webkit
  )
else
  echo "skipping E2E browser install; set NOTAIRE_TESTING_ROOT to a notaire-testing clone"
fi
(
  cd github-page
  if [ -f package-lock.json ]; then npm ci; else npm install; fi
  npx playwright install --with-deps chromium
)

# --- Maven reactor (backend) ---
mvn -DskipTests clean install -pl backend-api -am

# --- Pre-build Docker images while dockerd is available (best-effort) ---
if ! docker info >/dev/null 2>&1; then
  sudo pkill dockerd 2>/dev/null || true
  sudo dockerd >/tmp/dockerd-install.log 2>&1 &
  for i in $(seq 1 30); do
    docker info >/dev/null 2>&1 && break
    sleep 1
  done
  sudo chmod 666 /var/run/docker.sock 2>/dev/null || true
fi
if docker info >/dev/null 2>&1; then
  export COMPOSE_FILE=docker-compose.yml:docker-compose.cloud.yml
  docker compose --env-file .env build backend frontend || true
fi

# --- repolens (#2298): dependencies for the repository-knowledge MCP server (.cursor/mcp.json) ---
# Shared environment $REPOLENS_HOME/venv; the server builds its index on first start. Never fails the install.
bash framework/repolens/bin/repolens setup --install --only gitignore || true

echo "notaire cloud install complete"
