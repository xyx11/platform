#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"
# shellcheck source=scripts/lib/service.sh
. "$SELF_DIR/lib/service.sh"

PACKAGE=""
PREFIX="/opt/micro-platform"
START_MODE="systemd"
ASSUME_YES=0
DB_ROLLBACK=1
ALLOW_SAME=0
HEALTH_URL=""
KEEP_RELEASES=3

usage() {
  cat <<'USAGE'
用法: upgrade.sh --package FILE [选项]
  --package FILE          新版本发布包（必填）
  --prefix DIR            安装目录，默认 /opt/micro-platform
  --mode MODE             systemd | process，默认 systemd
  --yes                   非交互确认
  --no-db-rollback        健康检查失败时只回滚程序，不恢复数据库
  --allow-same-version    允许同版本重装（演练用）
  --health-url URL        覆盖健康检查地址（测试回滚路径用）
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --package) PACKAGE="$2"; shift 2 ;;
    --prefix) PREFIX="$2"; shift 2 ;;
    --mode) START_MODE="$2"; shift 2 ;;
    --yes) ASSUME_YES=1; shift ;;
    --no-db-rollback) DB_ROLLBACK=0; shift ;;
    --allow-same-version) ALLOW_SAME=1; shift ;;
    --health-url) HEALTH_URL="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -n "$PACKAGE" ] || { usage; die "--package 必填"; }
[ -f "$PACKAGE" ] || die "发布包不存在: $PACKAGE"
[ -f "$PREFIX/conf/micro-platform.env" ] || die "未安装: $PREFIX/conf/micro-platform.env"
load_env "$PREFIX/conf/micro-platform.env"
: "${SERVER_PORT:?}"

CURRENT_VERSION=$(cat "$PREFIX/current/VERSION" 2>/dev/null || echo "unknown")

TMP_DIR=$(mktemp -d)
cleanup_tmp() { rm -rf "$TMP_DIR"; }
trap cleanup_tmp EXIT
tar -xzf "$PACKAGE" -C "$TMP_DIR"
verify_sha256sums "$TMP_DIR"
NEW_VERSION=$(cat "$TMP_DIR/VERSION")
[ -n "$NEW_VERSION" ] || die "发布包缺少 VERSION"
if [ "$NEW_VERSION" = "$CURRENT_VERSION" ] && [ "$ALLOW_SAME" != "1" ]; then
  die "当前已是 ${CURRENT_VERSION}；如为演练请加 --allow-same-version"
fi

check_disk_space "$(dirname "$PREFIX")" 1024

# 目录锁：flock 可用则用，否则用 mkdir 锁
LOCK_DIR="$PREFIX/run/upgrade.lock.d"
mkdir -p "$PREFIX/run"
if command -v flock >/dev/null 2>&1; then
  exec 9>"$PREFIX/run/upgrade.lock"
  flock -n 9 || die "已有升级在执行"
else
  mkdir "$LOCK_DIR" 2>/dev/null || die "已有升级在执行（${LOCK_DIR}）"
  trap 'rmdir "$LOCK_DIR" 2>/dev/null || true; rm -rf "$TMP_DIR"' EXIT
fi

confirm "升级 ${CURRENT_VERSION} → ${NEW_VERSION}，先备份数据库/文件，继续？"

STAMP=$(date '+%Y%m%d-%H%M%S')
BACKUP_DIR="$PREFIX/backup/pre-upgrade-${NEW_VERSION}-${STAMP}"
BACKUP_SCRIPT="$PREFIX/current/scripts/backup.sh"
[ -x "$BACKUP_SCRIPT" ] || die "当前版本缺少 backup.sh，无法安全升级"
log "升级前备份"
"$BACKUP_SCRIPT" --prefix "$PREFIX" --out "$BACKUP_DIR" --with-app

RELEASE_NAME="$NEW_VERSION"
RELEASE_DIR="$PREFIX/releases/$RELEASE_NAME"
if [ -d "$RELEASE_DIR" ]; then
  if [ "$ALLOW_SAME" = "1" ]; then
    RELEASE_NAME="${NEW_VERSION}-${STAMP}"
    RELEASE_DIR="$PREFIX/releases/$RELEASE_NAME"
  else
    die "版本目录已存在: $RELEASE_DIR"
  fi
fi
mkdir -p "$RELEASE_DIR"
cp -R "$TMP_DIR/app" "$TMP_DIR/frontend" "$TMP_DIR/deploy" "$TMP_DIR/scripts" \
      "$TMP_DIR/docs" "$TMP_DIR/VERSION" "$TMP_DIR/manifest.json" "$TMP_DIR/SHA256SUMS" \
      "$RELEASE_DIR/"

OLD_TARGET=$(readlink "$PREFIX/current")
log "停止服务，切换 $OLD_TARGET → releases/$NEW_VERSION"
START_MODE="$START_MODE" PREFIX="$PREFIX" service_stop
ln -sfn "releases/$RELEASE_NAME" "$PREFIX/current"
START_MODE="$START_MODE" PREFIX="$PREFIX" service_start

HEALTH_URL="${HEALTH_URL:-http://127.0.0.1:${SERVER_PORT}}"
if "$PREFIX/current/scripts/healthcheck.sh" --url "$HEALTH_URL" \
      --expect-version "$NEW_VERSION" --retries 60; then
  log "升级成功: $NEW_VERSION"
else
  warn "新版本健康检查失败，开始回滚到 $CURRENT_VERSION"
  START_MODE="$START_MODE" PREFIX="$PREFIX" service_stop || true
  ln -sfn "$OLD_TARGET" "$PREFIX/current"
  START_MODE="$START_MODE" PREFIX="$PREFIX" service_start || true
  if [ "$DB_ROLLBACK" = "1" ]; then
    log "恢复升级前数据库/文件: $BACKUP_DIR"
    "$PREFIX/current/scripts/restore.sh" --backup "$BACKUP_DIR" --prefix "$PREFIX" \
      --mode "$START_MODE" --yes --drop --db-only || warn "数据库回滚失败，请手工恢复 $BACKUP_DIR"
  fi
  "$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:${SERVER_PORT}" \
    --expect-version "$CURRENT_VERSION" --retries 30 || true
  die "升级失败，已回滚到 ${CURRENT_VERSION}；备份: ${BACKUP_DIR}"
fi

# 保留当前 + 最近 N-1 个 release（按实际目录时间排序，当前和最近旧版本不被删）
prune_releases "$PREFIX" "$KEEP_RELEASES"

log "升级完成: $NEW_VERSION"
