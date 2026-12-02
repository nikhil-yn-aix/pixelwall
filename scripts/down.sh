#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -euo pipefail

minikube delete -p pixelwall
