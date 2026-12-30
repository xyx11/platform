#!/usr/bin/env bash
set -euo pipefail

# Build the v1 system image without Docker Hub access.
# Requires a JRE/JDK 17 base image tar (e.g. produced by `docker save` on a connected machine).
#
# Usage:
#   BASE_IMAGE_TAR=/path/to/jre17.tar BASE_IMAGE_NAME=eclipse-temurin:17-jre \
#     bash scripts/build-image-offline.sh v0.15.0

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="${1:-v0.15.0}"
BASE_IMAGE_TAR="${BASE_IMAGE_TAR:-}"
BASE_IMAGE_NAME="${BASE_IMAGE_NAME:-micro-platform/jre:17}"
IMAGE_NAME="micro-platform/system:${VERSION}"

if [ -z "$BASE_IMAGE_TAR" ] || [ ! -f "$BASE_IMAGE_TAR" ]; then
  echo "ERROR: BASE_IMAGE_TAR must point to a JDK/JRE 17 image tar" >&2
  echo "  docker save -o jre17.tar <jdk17-base-image>   # on a connected machine" >&2
  exit 1
fi

if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '17'; then
  echo "ERROR: JAVA_HOME must point to JDK 17" >&2
  exit 1
fi

cd "$ROOT"

JAR=$(find mp-system/target -maxdepth 1 -name 'mp-system-*-encrypted.jar' | head -1)
if [ -z "$JAR" ]; then
  echo "==> building encrypted jar"
  mvn -B -Dmaven.test.skip=true -pl mp-system -am package
  JAR=$(find mp-system/target -maxdepth 1 -name 'mp-system-*-encrypted.jar' | head -1)
fi
[ -n "$JAR" ] || { echo "ERROR: encrypted jar not found" >&2; exit 1; }

echo "==> loading base image: $BASE_IMAGE_TAR"
docker load -i "$BASE_IMAGE_TAR"

echo "==> validating base image: $BASE_IMAGE_NAME"
docker run --rm --entrypoint java "$BASE_IMAGE_NAME" -version 2>&1 | grep -q '17'

echo "==> building $IMAGE_NAME"
docker build \
  --build-arg "BASE_IMAGE=$BASE_IMAGE_NAME" \
  --label "org.opencontainers.image.version=${VERSION}" \
  -f Dockerfile.system \
  -t "$IMAGE_NAME" \
  .

mkdir -p dist
echo "==> saving $IMAGE_NAME"
docker save "$IMAGE_NAME" -o "dist/micro-platform-system-${VERSION}.tar"
echo "image tar: dist/micro-platform-system-${VERSION}.tar"
