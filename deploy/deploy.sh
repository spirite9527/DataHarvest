#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "Missing .env — run: cp .env.example .env && edit credentials"
  exit 1
fi

# shellcheck disable=SC1091
source .env

find_container() {
  local pattern="$1"
  docker ps --format '{{.Names}}' | grep -iE "$pattern" | head -1 || true
}

MYSQL_CONTAINER="${MYSQL_CONTAINER:-$(find_container 'mysql|mariadb')}"
REDIS_CONTAINER="${REDIS_CONTAINER:-$(find_container 'redis')}"

if [[ -z "$MYSQL_CONTAINER" ]]; then
  echo "ERROR: MySQL container not found. Set MYSQL_CONTAINER in .env"
  exit 1
fi

echo "==> MySQL container: ${MYSQL_CONTAINER}"
echo "==> Redis container: ${REDIS_CONTAINER:-not found, using REDIS_HOST from .env}"

MYSQL_NETWORK="$(docker inspect -f '{{range $k,$v := .NetworkSettings.Networks}}{{$k}} {{end}}' "$MYSQL_CONTAINER" | awk '{print $1}')"
if [[ -z "$MYSQL_NETWORK" ]]; then
  echo "ERROR: Cannot detect docker network for ${MYSQL_CONTAINER}"
  exit 1
fi

export DOCKER_NETWORK="$MYSQL_NETWORK"
export DB_HOST="${DB_HOST:-$MYSQL_CONTAINER}"

if [[ -n "$REDIS_CONTAINER" ]]; then
  export REDIS_HOST="${REDIS_HOST:-$REDIS_CONTAINER}"
fi

if [[ "$MYSQL_NETWORK" == "bridge" ]]; then
  # 默认 bridge 网络不支持 compose external 挂载，改走 host 网络 + 宿主机端口
  export DB_HOST="127.0.0.1"
  export REDIS_HOST="127.0.0.1"
  cat > docker-compose.override.yml <<YAML
services:
  dataharvest:
    network_mode: host
YAML
  echo "==> Using host network (mysql/redis via 127.0.0.1)"
else
  cat > docker-compose.override.yml <<YAML
services:
  dataharvest:
    networks:
      - backend

networks:
  backend:
    name: ${MYSQL_NETWORK}
    external: true
YAML
  echo "==> Using docker network: ${MYSQL_NETWORK}"
fi

echo "==> DB_HOST=${DB_HOST}, REDIS_HOST=${REDIS_HOST:-}"

echo "==> Creating database ${DB_NAME}..."
docker exec -i "$MYSQL_CONTAINER" mysql -u"${DB_USERNAME}" -p"${DB_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS ${DB_NAME}
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
SQL

echo "==> Building DataHarvest image (first build may take 5-10 min)..."
docker compose down 2>/dev/null || true
docker compose build
docker compose up -d

echo "==> Waiting for startup + Flyway migrations..."
APP_PORT="${APP_PORT:-8080}"
for i in $(seq 1 45); do
  if curl -sf "http://localhost:${APP_PORT}/actuator/health" >/dev/null 2>&1; then
    echo ""
    echo "========================================="
    echo " DataHarvest deployed successfully!"
    echo " Health: http://localhost:${APP_PORT}/actuator/health"
    echo " Tables created by Flyway automatically."
    echo "========================================="
    docker compose ps
    docker compose logs --tail=20 dataharvest
    exit 0
  fi
  printf "."
  sleep 3
done

echo ""
echo "WARN: Health check timeout. Container may still be starting."
docker compose ps
docker compose logs --tail=50 dataharvest
exit 1
