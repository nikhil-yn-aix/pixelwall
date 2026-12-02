#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -euo pipefail

cd "$(dirname "$0")/.."

bash scripts/check.sh

PROFILE="pixelwall"
NODES="${NODES:-1}"
CPUS="${CPUS:-4}"
MEMORY="${MEMORY:-5500}"
JAVA_SERVICES="discovery-server api-gateway auth-service canvas-service leaderboard-service"

if ! minikube status -p "$PROFILE" >/dev/null 2>&1; then
    echo "Starting Minikube ($NODES node, ${CPUS} cpus, ${MEMORY} MB)..."
    minikube start -p "$PROFILE" --driver=docker --nodes "$NODES" --cpus "$CPUS" --memory "$MEMORY"
fi
minikube -p "$PROFILE" addons enable metrics-server >/dev/null
kubectl config use-context "$PROFILE" >/dev/null

echo "Building images..."
export DOCKER_BUILDKIT=1
pids=()
for service in $JAVA_SERVICES; do
    docker build -q -f services/Dockerfile --build-arg SERVICE="$service" -t "pixelwall/${service}:latest" . >/dev/null &
    pids+=($!)
done
docker build -q -t pixelwall/frontend:latest frontend >/dev/null &
pids+=($!)
for pid in "${pids[@]}"; do
    wait "$pid"
done

echo "Loading images into Minikube..."
for image in $JAVA_SERVICES frontend; do
    minikube -p "$PROFILE" image load "pixelwall/${image}:latest"
done

kubectl apply -f k8s/namespace.yaml
kubectl config set-context --current --namespace=pixelwall >/dev/null

# Secrets are generated here and never stored in the repository.
ensure_secret() {
    local name="$1"
    shift
    kubectl get secret "$name" >/dev/null 2>&1 || kubectl create secret generic "$name" "$@" >/dev/null
}
ensure_secret canvas-db --from-literal=password="$(openssl rand -hex 16)"
ensure_secret leaderboard-db --from-literal=password="$(openssl rand -hex 16)"
ensure_secret auth-db --from-literal=password="$(openssl rand -hex 16)"
ensure_secret rabbitmq-auth --from-literal=username=pixelwall --from-literal=password="$(openssl rand -hex 16)"
ensure_secret jwt-secret --from-literal=secret="$(openssl rand -hex 32)"

already_running=false
if kubectl get deployment canvas-service >/dev/null 2>&1; then
    already_running=true
fi

kubectl apply -f k8s/

if [ "$already_running" = true ]; then
    kubectl rollout restart deployment/api-gateway deployment/auth-service deployment/canvas-service \
        deployment/leaderboard-service deployment/discovery-server deployment/frontend
fi

for name in valkey-canvas valkey-leaderboard valkey-auth rabbitmq discovery-server auth-service \
    leaderboard-service canvas-service api-gateway frontend; do
    kubectl rollout status "deployment/${name}" --timeout=300s
done

echo
echo "Pixel Wall is running on Minikube."
echo "Open it with:   make forward   then   http://localhost:${PORT:-8080}"
