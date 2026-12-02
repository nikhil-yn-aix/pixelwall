#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -euo pipefail

PORT="${PORT:-8080}"

echo "Pixel Wall (through the gateway) on http://localhost:${PORT}"
exec kubectl -n pixelwall port-forward --address 0.0.0.0 svc/api-gateway "${PORT}:80"
