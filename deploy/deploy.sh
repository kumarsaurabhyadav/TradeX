#!/usr/bin/env bash

set -Eeuo pipefail

TARGET_REF="${1:-origin/main}"
COMPOSE_FILE="docker-compose.prod.yml"
ENV_FILE=".env.production"
HEALTH_URL="http://127.0.0.1:8080/api/v1/health"

cd "$(dirname "$0")/.."

if [[ ! -f "$ENV_FILE" ]]; then
    echo "Missing $ENV_FILE" >&2
    exit 1
fi

git fetch --prune origin main

PREVIOUS_REF="$(git rev-parse HEAD)"

rollback() {
    trap - ERR

    echo "Deployment failed; rolling back to $PREVIOUS_REF" >&2

    git checkout --detach "$PREVIOUS_REF"

    docker compose \
        --env-file "$ENV_FILE" \
        -f "$COMPOSE_FILE" \
        up -d --build || true
}

trap rollback ERR

git checkout --detach "$TARGET_REF"

docker compose \
    --env-file "$ENV_FILE" \
    -f "$COMPOSE_FILE" \
    up -d --build

for attempt in $(seq 1 60); do
    if curl -fsS "$HEALTH_URL" >/dev/null; then
        trap - ERR
        echo "Production health check passed"
        exit 0
    fi

    sleep 2
done

echo "Production health check failed" >&2
rollback
exit 1
