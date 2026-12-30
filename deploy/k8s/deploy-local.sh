#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
export KUBECONFIG="${KUBECONFIG:-$ROOT/.kube/config}"
KUBECTL="${KUBECTL:-kubectl}"
NS="micro-platform"

if ! "$KUBECTL" config current-context >/dev/null 2>&1; then
    echo "No active kube context. Create the local kind cluster first." >&2
    exit 1
fi

"$KUBECTL" apply -f "$ROOT/deploy/k8s/namespace.yaml"

if ! "$KUBECTL" -n "$NS" get secret micro-platform-secrets >/dev/null 2>&1; then
    db_password="$(openssl rand -hex 16)"
    redis_password="$(openssl rand -hex 16)"
    "$KUBECTL" -n "$NS" create secret generic micro-platform-secrets \
        --from-literal=DB_PASSWORD="$db_password" \
        --from-literal=REDIS_PASSWORD="$redis_password"
fi

"$KUBECTL" apply -f "$ROOT/deploy/k8s/mysql.yaml" -f "$ROOT/deploy/k8s/redis.yaml"
"$KUBECTL" -n "$NS" rollout status statefulset/mysql --timeout=300s
"$KUBECTL" -n "$NS" rollout status deployment/redis --timeout=120s

"$KUBECTL" apply -f "$ROOT/deploy/k8s/backend.yaml"
"$KUBECTL" -n "$NS" rollout status deployment/micro-system --timeout=300s

"$KUBECTL" apply -f "$ROOT/deploy/k8s/frontend.yaml"
"$KUBECTL" -n "$NS" rollout status deployment/micro-frontend --timeout=120s

echo "Local UI:   http://127.0.0.1:18080"
echo "Direct API: http://127.0.0.1:18082/actuator/health"
