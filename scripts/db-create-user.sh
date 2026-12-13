#!/usr/bin/env bash
# Creates/updates the app schema user in an ALREADY RUNNING Oracle container
# (e.g. an existing 'oracle-free' container not started by this docker-compose).
# Usage (WSL Ubuntu or Git Bash, from the project root):  ./scripts/db-create-user.sh
set -euo pipefail
cd "$(dirname "$0")/.."

[ -f .env ] || { echo ".env not found. Copy .env.example to .env first." >&2; exit 1; }
set -a; . ./.env; set +a

CONTAINER="${ORACLE_CONTAINER:-testmanager-oracle}"
docker exec -i \
  -e APP_USER="${APP_USER:-TESTMGR}" \
  -e APP_USER_PASSWORD="${APP_USER_PASSWORD:?set APP_USER_PASSWORD in .env}" \
  "$CONTAINER" bash -s < docker/oracle/setup/01_create_app_user.sh
