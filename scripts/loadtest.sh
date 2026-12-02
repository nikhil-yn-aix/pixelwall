#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -uo pipefail

cd "$(dirname "$0")/.."
NS="pixelwall"

kubectl -n "$NS" delete job k6 --ignore-not-found >/dev/null
kubectl -n "$NS" create configmap k6-script --from-file=k6.js=loadtest/k6.js --dry-run=client -o yaml | kubectl apply -f - >/dev/null
kubectl apply -f loadtest/job.yaml >/dev/null

echo "Load test running inside the cluster (about 90 seconds, up to 80 virtual users)..."
echo "Autoscaler, every 15 seconds:"
for _ in $(seq 1 24); do
    state="$(kubectl -n "$NS" get job k6 -o jsonpath='{.status.succeeded}{"/"}{.status.failed}' 2>/dev/null)"
    echo "  cpu $(kubectl -n "$NS" get hpa canvas-service -o jsonpath='{.status.currentMetrics[0].resource.current.averageUtilization}' 2>/dev/null)%  replicas $(kubectl -n "$NS" get hpa canvas-service -o jsonpath='{.status.currentReplicas}' 2>/dev/null)"
    case "$state" in
        1/*|*/1) break ;;
    esac
    sleep 15
done

echo
kubectl -n "$NS" logs job/k6 | grep -vE '^\s*$' | tail -35
echo
echo "Canvas pods after the test:"
kubectl -n "$NS" get pods -l app=canvas-service -o wide
kubectl -n "$NS" top pods -l app=canvas-service 2>/dev/null || true

if [ "$(kubectl -n "$NS" get job k6 -o jsonpath='{.status.succeeded}')" = "1" ]; then
    echo "Load test passed its thresholds"
else
    echo "Load test failed its thresholds"
    exit 1
fi
