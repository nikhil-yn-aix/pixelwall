#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -euo pipefail

NS="pixelwall"

section() {
    echo
    echo "=== $1 ==="
}

section "Nodes"
kubectl get nodes

section "Deployments"
kubectl -n "$NS" get deployments

section "Pods and the nodes they run on"
kubectl -n "$NS" get pods -o wide

section "Services"
kubectl -n "$NS" get services

section "Autoscaler"
kubectl -n "$NS" get hpa

section "Config"
kubectl -n "$NS" get configmap pixelwall-config -o jsonpath='{.data}'
echo

section "Registered in Eureka"
kubectl get --raw "/api/v1/namespaces/${NS}/services/discovery-server:8761/proxy/eureka/apps" \
    | grep -oE '"instanceId":"[^"]+' | cut -d'"' -f4

section "Scaling canvas-service to 5 replicas"
kubectl -n "$NS" scale deployment/canvas-service --replicas=5
kubectl -n "$NS" rollout status deployment/canvas-service --timeout=240s
kubectl -n "$NS" get pods -l app=canvas-service -o wide

section "Scaling back to 3 replicas"
kubectl -n "$NS" scale deployment/canvas-service --replicas=3
kubectl -n "$NS" rollout status deployment/canvas-service --timeout=240s
kubectl -n "$NS" get pods -l app=canvas-service
