#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

PACKAGE="${1:-}"
[ -n "$PACKAGE" ] || die "用法: verify-package.sh <package.tar.gz>"
[ -f "$PACKAGE" ] || die "发布包不存在: $PACKAGE"

TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT
tar -xzf "$PACKAGE" -C "$TMP_DIR"

for file in VERSION manifest.json SHA256SUMS app/mp-system.jar \
            frontend/index.html scripts/install.sh scripts/upgrade.sh \
            scripts/backup.sh scripts/restore.sh scripts/healthcheck.sh \
            scripts/run-jar.sh \
            deploy/systemd/micro-platform.service deploy/nginx/micro-platform.conf; do
  [ -e "$TMP_DIR/$file" ] || die "发布包缺少: $file"
done

[ -x "$TMP_DIR/scripts/install.sh" ] || die "install.sh 无可执行权限"
[ -x "$TMP_DIR/scripts/upgrade.sh" ] || die "upgrade.sh 无可执行权限"
[ -x "$TMP_DIR/scripts/run-jar.sh" ] || die "run-jar.sh 无可执行权限"
verify_sha256sums "$TMP_DIR"

VERSION=$(cat "$TMP_DIR/VERSION")
MANIFEST_VERSION=$(sed -n 's/.*"version"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$TMP_DIR/manifest.json" | head -1)
[ "$VERSION" = "$MANIFEST_VERSION" ] || die "VERSION($VERSION) 与 manifest($MANIFEST_VERSION) 不一致"

if command -v unzip >/dev/null 2>&1; then
  unzip -tqq "$TMP_DIR/app/mp-system.jar" >/dev/null || die "jar 损坏"
  unzip -p "$TMP_DIR/app/mp-system.jar" META-INF/MANIFEST.MF >"$TMP_DIR/jar-manifest.txt"
  grep -q '^Premain-Class: com.gitee.lcm742320521.classfinal.CoreAgent' "$TMP_DIR/jar-manifest.txt" \
    || die "JAR 未包含 ClassFinal 解密 agent"
  unzip -l "$TMP_DIR/app/mp-system.jar" >"$TMP_DIR/jar-listing.txt"
  grep -q 'META-INF/\.classes/' "$TMP_DIR/jar-listing.txt" || die "JAR 没有加密类"
  if grep -qE '\.java$' "$TMP_DIR/jar-listing.txt"; then
    die "JAR 包含 .java 源文件"
  fi
  rm -f "$TMP_DIR/jar-manifest.txt" "$TMP_DIR/jar-listing.txt"
fi
grep -q '"classEncrypted": true' "$TMP_DIR/manifest.json" || die "manifest 未标记加密 JAR"

if grep -R "Hpi12345" "$TMP_DIR" >/dev/null 2>&1; then
  die "发布包包含历史明文数据库密码"
fi
if find "$TMP_DIR" -maxdepth 2 -name '.env' -o -name '*.pem' | grep -q .; then
  die "发布包包含不应分发的 .env/.pem"
fi

log "发布包校验通过: version=$VERSION size=$(du -h "$PACKAGE" | awk '{print $1}')"
