#!/usr/bin/env bash
missing=0

for tool in docker minikube kubectl openssl curl; do
    if command -v "$tool" >/dev/null 2>&1; then
        echo "ok        $tool"
    else
        echo "MISSING   $tool"
        missing=1
    fi
done

if command -v docker >/dev/null 2>&1 && ! docker info >/dev/null 2>&1; then
    echo "MISSING   docker is installed but not running"
    missing=1
fi

for tool in make cloudflared mvn; do
    if command -v "$tool" >/dev/null 2>&1; then
        echo "ok        $tool (optional)"
    else
        echo "optional  $tool not found"
    fi
done

if [ "$missing" -eq 1 ]; then
    echo
    echo "Install what is missing, see the Setup section of the README."
    exit 1
fi
