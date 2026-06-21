#!/usr/bin/env bash
# Run from local machine to upload and deploy to cloud server
# Usage: bash deploy/remote-deploy.sh <ssh_user>@113.45.133.59 [/remote/path]
set -euo pipefail

TARGET="${1:?Usage: remote-deploy.sh user@113.45.133.59 [/opt/DataHarvest]}"
REMOTE_DIR="${2:-/opt/DataHarvest}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"

if [[ ! -f "$ROOT_DIR/.env" ]]; then
  echo "Create .env from .env.example first (with real DB_PASSWORD and TUSHARE_TOKEN)"
  exit 1
fi

echo "==> Uploading project to ${TARGET}:${REMOTE_DIR}"
ssh "$TARGET" "mkdir -p ${REMOTE_DIR}"
rsync -avz --delete \
  --exclude target --exclude .git --exclude .idea \
  "$ROOT_DIR/" "${TARGET}:${REMOTE_DIR}/"

echo "==> Running deploy on remote server"
ssh "$TARGET" "cd ${REMOTE_DIR} && chmod +x deploy/deploy.sh && bash deploy/deploy.sh"

echo "==> Done. Check: curl http://113.45.133.59:8080/actuator/health"
