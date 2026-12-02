#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -euo pipefail

PORT="${PORT:-8080}"

if ! command -v cloudflared >/dev/null 2>&1; then
    echo "cloudflared is not installed, see the Setup section of the README."
    exit 1
fi

kubectl -n pixelwall port-forward svc/api-gateway "${PORT}:80" >/dev/null &
forward_pid=$!
trap 'kill "$forward_pid" 2>/dev/null || true' EXIT
for _ in $(seq 1 30); do
    curl -fs -o /dev/null "http://localhost:${PORT}/" && break
    sleep 1
done

echo "Look for the https://....trycloudflare.com link below and share it."
cloudflared tunnel --url "http://localhost:${PORT}" ${PROTOCOL:+--protocol "$PROTOCOL"}
