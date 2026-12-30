#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

KIND_BIN="${KIND_BIN:-$ROOT/.tools/bin/kind}"
CLUSTER="${CLUSTER:-micro-platform}"
MIRROR="${IMAGE_MIRROR:-docker.m.daocloud.io/library}"
JAR="$ROOT/mp-system/target/mp-system-0.15.0-encrypted.jar"

ensure_mirror_image() {
    local name="$1" target="$2"
    local mirror_image="$MIRROR/$name"
    if ! docker image inspect "$mirror_image" >/dev/null 2>&1; then
        docker pull --platform linux/arm64 "$mirror_image"
    fi
    # Always retag from the arm64 mirror image: a bare mysql:8.0 tag on the
    # developer machine may refer to an old amd64 image.
    docker tag "$mirror_image" "$target"
}

ensure_mirror_image "mysql:8.0" "micro-platform/mysql:8.0"
ensure_mirror_image "redis:7-alpine" "micro-platform/redis:7-alpine"
ensure_mirror_image "nginx:1.27-alpine" "nginx:1.27-alpine"

if [ ! -f "$JAR" ]; then
    echo "Missing $JAR; run: mvn -B verify -DskipTests=false" >&2
    exit 1
fi

if [ "${SKIP_FRONTEND_BUILD:-0}" != "1" ]; then
    npm --prefix "$ROOT/mp-vue" run build
fi

docker build --platform linux/arm64 \
    --build-arg BASE_IMAGE=micro-platform/jre:17 \
    -f Dockerfile.system \
    -t micro-platform/system:k8s-local .

docker build --platform linux/arm64 \
    -f deploy/k8s/frontend.Dockerfile \
    -t micro-platform/frontend:k8s-local .

# kind v0.33.0's `load docker-image` passes --all-platforms to ctr, which
# fails on these Docker Desktop-generated archives with "content digest
# ... not found". Import the arm64 platform explicitly instead.
load_image() {
    local image="$1"
    local archive
    archive="$(mktemp /tmp/dsh-kind-image.XXXXXX.tar)"
    docker save -o "$archive" "$image"
    for node in $("$KIND_BIN" get nodes --name "$CLUSTER"); do
        docker exec -i "$node" ctr --namespace=k8s.io images import \
            --platform linux/arm64 --digests --snapshotter=overlayfs - \
            < "$archive" >/dev/null
    done
    rm -f "$archive"
}

load_image micro-platform/system:k8s-local
load_image micro-platform/frontend:k8s-local
load_image micro-platform/mysql:8.0
load_image micro-platform/redis:7-alpine

echo "Images loaded into kind cluster $CLUSTER."
