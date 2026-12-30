#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$ROOT/scripts/lib/common.sh"
cd "$ROOT"

SKIP_BUILD=0
RELEASE=""
for arg in "$@"; do
  case "$arg" in
    --skip-build) SKIP_BUILD=1 ;;
    -h|--help)
      echo "用法: package.sh [--skip-build] [v0.15.0]"
      exit 0
      ;;
    -*) echo "未知参数: $arg" >&2; exit 2 ;;
    *) RELEASE="$arg" ;;
  esac
done

if [ -z "$RELEASE" ]; then
  project_version=$(sed -n 's:.*<version>\(.*\)</version>.*:\1:p' pom.xml | head -1)
  RELEASE="v${project_version}"
fi
BUILD_VERSION="${RELEASE#v}"

if [ "$SKIP_BUILD" = "0" ]; then
  if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '17'; then
    echo "ERROR: JAVA_HOME must point to JDK 17" >&2
    exit 1
  fi
  echo "==> backend"
  # 加密插件在 package 阶段执行；当前仓库的占位测试不在打包链路编译。
  mvn -B -Dmaven.test.skip=true clean package

  echo "==> frontend"
  (cd mp-vue && npm ci && npm run build)
else
  echo "==> skip build, reuse existing jar/frontend"
fi

JAR=$(find mp-system/target -maxdepth 1 -name 'mp-system-*-encrypted.jar' | head -1)
[ -n "$JAR" ] || { echo "ERROR: 加密 mp-system jar 不存在，先构建" >&2; exit 1; }
[ -f mp-vue/dist/index.html ] || { echo "ERROR: mp-vue/dist 不存在，先构建" >&2; exit 1; }

OUT="$ROOT/dist/$RELEASE"
rm -rf "$OUT"
mkdir -p "$OUT/app" "$OUT/frontend" "$OUT/deploy" "$OUT/scripts/lib" "$OUT/docs"

cp "$JAR" "$OUT/app/mp-system.jar"
cp -R mp-vue/dist/. "$OUT/frontend/"
cp -R deploy/. "$OUT/deploy/"
cp scripts/install.sh scripts/upgrade.sh scripts/backup.sh scripts/restore.sh \
   scripts/healthcheck.sh scripts/service.sh scripts/run-jar.sh \
   "$OUT/scripts/"
cp scripts/lib/*.sh "$OUT/scripts/lib/"
chmod +x "$OUT"/scripts/*.sh

cp docs/INSTALL.md "$OUT/docs/" 2>/dev/null || true
cp docs/OPERATIONS.md "$OUT/docs/" 2>/dev/null || true
SHORT_RELEASE="${RELEASE%.*}"
for candidate in "docs/RELEASE-${RELEASE}.md" "docs/RELEASE-${SHORT_RELEASE}.md"                  "docs/RELEASE-v${BUILD_VERSION}.md"; do
  if [ -f "$candidate" ]; then
    cp "$candidate" "$OUT/docs/"
    break
  fi
done
cp docs/PHASE*.md "$OUT/docs/" 2>/dev/null || true
cp -R docs/adr "$OUT/docs/" 2>/dev/null || true

printf '%s\n' "$BUILD_VERSION" >"$OUT/VERSION"
jar_sha=$(sha256_file "$JAR")
cat >"$OUT/manifest.json" <<JSON
{
  "name": "micro-platform",
  "release": "${RELEASE}",
  "version": "${BUILD_VERSION}",
  "buildTime": "$(date -u '+%Y-%m-%dT%H:%M:%SZ')",
  "jarSha256": "${jar_sha}",
  "classEncrypted": true,
  "java": "17"
}
JSON

(
  cd "$OUT"
  : >SHA256SUMS
  find . -type f ! -name SHA256SUMS -print0 | sort -z | while IFS= read -r -d '' file; do
    printf '%s  %s\n' "$(sha256_file "$file")" "${file#./}" >>SHA256SUMS
  done
)

tar -czf "$ROOT/dist/micro-platform-${RELEASE}.tar.gz" -C "$OUT" .
echo "artifact: dist/micro-platform-${RELEASE}.tar.gz"
echo "version:  $BUILD_VERSION"
