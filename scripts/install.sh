#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"
# shellcheck source=scripts/lib/service.sh
. "$SELF_DIR/lib/service.sh"

PACKAGE=""
PREFIX="/opt/micro-platform"
PORT="8082"
DB_HOST="127.0.0.1"
DB_PORT="3306"
DB_NAME="micro_platform"
DB_USERNAME="micro_platform"
DB_PASSWORD="${DB_PASSWORD:-}"
DB_PASSWORD_FILE=""
REDIS_HOST="127.0.0.1"
REDIS_PORT="6379"
REDIS_PASSWORD="${REDIS_PASSWORD:-}"
REDIS_PASSWORD_FILE=""
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/java}"
JAVA_BIN="${JAVA_BIN:-java}"
START_MODE=""
WITH_NGINX=0
SERVICE_USER="micro-platform"
ASSUME_YES=0

usage() {
  cat <<'USAGE'
用法: install.sh --package FILE [选项]
  --package FILE             发布包（必填）
  --prefix DIR               安装目录，默认 /opt/micro-platform
  --port PORT                应用端口，默认 8082
  --db-host HOST             默认 127.0.0.1
  --db-port PORT             默认 3306
  --db-name NAME             默认 micro_platform
  --db-username USER         默认 micro_platform
  --db-password-file FILE    从文件读取数据库密码；也可用 DB_PASSWORD 环境变量
  --redis-host HOST          默认 127.0.0.1
  --redis-port PORT          默认 6379
  --redis-password-file FILE 可选；也可用 REDIS_PASSWORD 环境变量
  --java PATH                JDK 17 的 java 可执行文件
  --start-mode MODE          systemd | process；默认有 systemd 用 systemd
  --with-nginx               安装并 reload Nginx 配置
  --user USER                服务用户，默认 micro-platform（root 安装时）
  --yes                      非交互
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --package) PACKAGE="$2"; shift 2 ;;
    --prefix) PREFIX="$2"; shift 2 ;;
    --port) PORT="$2"; shift 2 ;;
    --db-host) DB_HOST="$2"; shift 2 ;;
    --db-port) DB_PORT="$2"; shift 2 ;;
    --db-name) DB_NAME="$2"; shift 2 ;;
    --db-username|--db-user) DB_USERNAME="$2"; shift 2 ;;
    --db-password-file) DB_PASSWORD_FILE="$2"; shift 2 ;;
    --redis-host) REDIS_HOST="$2"; shift 2 ;;
    --redis-port) REDIS_PORT="$2"; shift 2 ;;
    --redis-password-file) REDIS_PASSWORD_FILE="$2"; shift 2 ;;
    --java) JAVA_BIN="$2"; shift 2 ;;
    --start-mode) START_MODE="$2"; shift 2 ;;
    --with-nginx) WITH_NGINX=1; shift ;;
    --skip-nginx) WITH_NGINX=0; shift ;;
    --user) SERVICE_USER="$2"; shift 2 ;;
    --yes) ASSUME_YES=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -n "$PACKAGE" ] || { usage; die "--package 必填"; }
[ -f "$PACKAGE" ] || die "发布包不存在: $PACKAGE"
PACKAGE="$(cd "$(dirname "$PACKAGE")" && pwd)/$(basename "$PACKAGE")"

[ -n "$DB_PASSWORD_FILE" ] && DB_PASSWORD=$(cat "$DB_PASSWORD_FILE")
[ -n "$REDIS_PASSWORD_FILE" ] && REDIS_PASSWORD=$(cat "$REDIS_PASSWORD_FILE")
if [ -z "$DB_PASSWORD" ]; then
  if [ -t 0 ]; then
    read -r -s -p "数据库密码: " DB_PASSWORD
    echo
  else
    die "缺少数据库密码：使用 DB_PASSWORD 或 --db-password-file"
  fi
fi
[ -n "$DB_PASSWORD" ] || die "数据库密码不能为空"

[ -x "$JAVA_BIN" ] || die "Java 不存在或不可执行: $JAVA_BIN"
if ! "$JAVA_BIN" -version 2>&1 | grep -q 'version "17'; then
  die "需要 JDK 17，当前: $("$JAVA_BIN" -version 2>&1 | head -1)"
fi

IS_ROOT=0
[ "$(id -u)" -eq 0 ] && IS_ROOT=1
if [ -z "$START_MODE" ]; then
  if [ "$IS_ROOT" = "1" ] && command -v systemctl >/dev/null 2>&1; then
    START_MODE="systemd"
  else
    START_MODE="process"
  fi
fi
case "$START_MODE" in systemd|process) ;; *) die "未知 --start-mode: $START_MODE" ;; esac

if [ "$START_MODE" = "systemd" ] && [ "$IS_ROOT" != "1" ]; then
  die "systemd 模式需要 root；或使用 --start-mode process --prefix 可写目录"
fi
if [ "$IS_ROOT" != "1" ] && [ "$PREFIX" = "/opt/micro-platform" ]; then
  die "非 root 不能安装到 /opt/micro-platform，请指定 --prefix"
fi

if command -v lsof >/dev/null 2>&1; then
  if lsof -i ":$PORT" -sTCP:LISTEN >/dev/null 2>&1; then
    die "端口 $PORT 已被占用"
  fi
fi
check_disk_space "$(dirname "$PREFIX")" 1024

TMP_DIR=$(mktemp -d)
cleanup_tmp() { rm -rf "$TMP_DIR"; }
trap cleanup_tmp EXIT

log "校验发布包: $PACKAGE"
tar -xzf "$PACKAGE" -C "$TMP_DIR"
verify_sha256sums "$TMP_DIR"
VERSION=$(cat "$TMP_DIR/VERSION")
[ -n "$VERSION" ] || die "发布包缺少 VERSION"
[ -x "$TMP_DIR/scripts/install.sh" ] || die "发布包缺少安装脚本"

if [ "$IS_ROOT" = "1" ]; then
  if ! id "$SERVICE_USER" >/dev/null 2>&1; then
    useradd --system --user-group --home-dir "$PREFIX" --shell /usr/sbin/nologin "$SERVICE_USER"
    log "已创建服务用户 $SERVICE_USER"
  fi
else
  SERVICE_USER=$(id -un)
fi
SERVICE_GROUP=$(id -gn "$SERVICE_USER")

mkdir -p "$PREFIX"/{releases,run,logs,conf,data/uploads,backup}
if [ -e "$PREFIX/current" ] || [ -d "$PREFIX/releases/$VERSION" ]; then
  die "目标已安装（$PREFIX/current 已存在）；升级请使用 upgrade.sh"
fi

RELEASE_DIR="$PREFIX/releases/$VERSION"
mkdir -p "$RELEASE_DIR"
cp -R "$TMP_DIR/app" "$TMP_DIR/frontend" "$TMP_DIR/deploy" "$TMP_DIR/scripts" \
      "$TMP_DIR/docs" "$TMP_DIR/VERSION" "$TMP_DIR/manifest.json" "$TMP_DIR/SHA256SUMS" \
      "$RELEASE_DIR/"
ln -sfn "releases/$VERSION" "$PREFIX/current"

ENV_FILE="$PREFIX/conf/micro-platform.env"
umask 077
: >"$ENV_FILE"
DB_URL="jdbc:mysql://${DB_HOST}:${DB_PORT}/${DB_NAME}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"
{
  write_env_line "$ENV_FILE" "SPRING_PROFILES_ACTIVE" "prod"
  write_env_line "$ENV_FILE" "SERVER_PORT" "$PORT"
  write_env_line "$ENV_FILE" "DB_URL" "$DB_URL"
  write_env_line "$ENV_FILE" "DB_HOST" "$DB_HOST"
  write_env_line "$ENV_FILE" "DB_PORT" "$DB_PORT"
  write_env_line "$ENV_FILE" "DB_NAME" "$DB_NAME"
  write_env_line "$ENV_FILE" "DB_USERNAME" "$DB_USERNAME"
  write_env_line "$ENV_FILE" "DB_PASSWORD" "$DB_PASSWORD"
  write_env_line "$ENV_FILE" "REDIS_HOST" "$REDIS_HOST"
  write_env_line "$ENV_FILE" "REDIS_PORT" "$REDIS_PORT"
  write_env_line "$ENV_FILE" "REDIS_PASSWORD" "$REDIS_PASSWORD"
  write_env_line "$ENV_FILE" "FILE_UPLOAD_PATH" "$PREFIX/data/uploads"
  write_env_line "$ENV_FILE" "API_DOCS_ENABLED" "false"
  write_env_line "$ENV_FILE" "JAVA_BIN" "$JAVA_BIN"
  write_env_line "$ENV_FILE" "JAVA_OPTS" "-Xms512m -Xmx1024m -XX:+UseG1GC -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  write_env_line "$ENV_FILE" "TZ" "Asia/Shanghai"
  write_env_line "$ENV_FILE" "APP_PREFIX" "$PREFIX"
} >/dev/null
chmod 600 "$ENV_FILE"

if [ "$IS_ROOT" = "1" ]; then
  chown -R "$SERVICE_USER:$SERVICE_GROUP" "$PREFIX"
fi

if [ "$START_MODE" = "systemd" ]; then
  UNIT_SRC="$RELEASE_DIR/deploy/systemd/micro-platform.service"
  UNIT_DST="/etc/systemd/system/micro-platform.service"
  [ -f "$UNIT_SRC" ] || die "发布包缺少 systemd unit"
  sed -e "s:@PREFIX@:${PREFIX}:g" \
      -e "s:@USER@:${SERVICE_USER}:g" \
      -e "s:@GROUP@:${SERVICE_GROUP}:g" \
      "$UNIT_SRC" >"$UNIT_DST"
  systemctl daemon-reload
  systemctl enable micro-platform >/dev/null
  log "已安装 systemd 服务"
fi

if [ "$WITH_NGINX" = "1" ]; then
  require_cmd nginx
  NGINX_SRC="$RELEASE_DIR/deploy/nginx/micro-platform.conf"
  NGINX_DST="/etc/nginx/conf.d/micro-platform.conf"
  [ -f "$NGINX_SRC" ] || die "发布包缺少 Nginx 配置"
  sed -e "s:@PREFIX@:${PREFIX}:g" -e "s:@PORT@:${PORT}:g" "$NGINX_SRC" >"$NGINX_DST"
  nginx -t
  nginx -s reload || systemctl reload nginx
  log "已安装 Nginx 配置（/etc/nginx/conf.d/micro-platform.conf）"
fi

START_MODE="$START_MODE" PREFIX="$PREFIX" service_start
if ! "$RELEASE_DIR/scripts/healthcheck.sh" --url "http://127.0.0.1:$PORT" \
      --expect-version "$VERSION" --retries 60; then
  warn "启动后健康检查失败，停止服务"
  START_MODE="$START_MODE" PREFIX="$PREFIX" service_stop || true
  die "安装失败；查看 $PREFIX/logs/app.log 或 journalctl -u micro-platform"
fi

cat <<SUMMARY

安装完成
  版本:      $VERSION
  目录:      $PREFIX
  地址:      http://127.0.0.1:$PORT
  环境文件:  $ENV_FILE
  服务管理:  $PREFIX/current/scripts/service.sh status --prefix $PREFIX --mode $START_MODE
  备份目录:  $PREFIX/backup

默认账号 admin/admin123，请首次登录后立即修改。
SUMMARY
