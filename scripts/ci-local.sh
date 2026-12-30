#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$SELF_DIR/.." && pwd)"
cd "$ROOT"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

SKIP_BUILD=0
WITH_DELIVERY=0
WITH_IMAGE=0
RELEASE="v0.15.0"

usage() {
  cat <<'USAGE'
用法: ci-local.sh [选项]
  --skip-build       跳过 mvn test / npm build（复用已有产物）
  --with-delivery    跑安装/升级/备份/恢复冒烟（需要本地 MySQL/Redis、mysql 客户端、DB_PASSWORD）
  --with-image       构建镜像并跑容器冒烟（需要 BASE_IMAGE_TAR 或已存在基础镜像）
  --release v0.15.0   发布版本
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --skip-build) SKIP_BUILD=1; shift ;;
    --with-delivery) WITH_DELIVERY=1; shift ;;
    --with-image) WITH_IMAGE=1; shift ;;
    --release) RELEASE="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

if [ "$SKIP_BUILD" = "0" ]; then
  : "${JAVA_HOME:?需要 JAVA_HOME=JDK17}"
  log "1/6 后端测试"
  mvn -B clean verify

  log "2/6 前端构建与路由权限/工作流表单契约"
  (cd mp-vue && npm ci && npm run build && npm run test:route-permissions && npm run test:workflow-forms && npm run test:web-performance)
else
  log "跳过构建"
fi

log "3/6 脚本静态检查"
while IFS= read -r -d '' script; do
  bash -n "$script"
done < <(find scripts -type f -name '*.sh' -print0)
if command -v shellcheck >/dev/null 2>&1; then
  shellcheck -x scripts/*.sh scripts/lib/*.sh
else
  warn "未安装 shellcheck，仅执行 bash -n"
fi
if command -v python3 >/dev/null 2>&1; then
  python3 scripts/test-upgrade-lock.py
else
  warn "未安装 python3，跳过升级锁 FD 继承回归"
fi
bash scripts/test-upgrade-retention.sh

log "4/6 打包与发布包校验"
bash scripts/package.sh --skip-build "$RELEASE"
bash scripts/verify-package.sh "dist/micro-platform-${RELEASE}.tar.gz"

log "5/6 compose 配置校验"
if command -v docker >/dev/null 2>&1; then
  docker compose config >/dev/null
else
  warn "未安装 docker，跳过 compose config"
fi

if [ "$WITH_DELIVERY" = "1" ]; then
  log "6/6 交付脚本冒烟"
  : "${DB_PASSWORD:?--with-delivery 需要 DB_PASSWORD}"
  bash scripts/smoke-delivery.sh \
    --package "dist/micro-platform-${RELEASE}.tar.gz" \
    --db-host "${SMOKE_DB_HOST:-127.0.0.1}" \
    --db-port "${SMOKE_DB_PORT:-3306}" \
    --db-user "${SMOKE_DB_USER:-root}" \
    --db-password "$DB_PASSWORD" \
    --redis-host "${SMOKE_REDIS_HOST:-127.0.0.1}" \
    --redis-port "${SMOKE_REDIS_PORT:-6379}" \
    --port "${SMOKE_APP_PORT:-18087}"
fi

if [ "$WITH_IMAGE" = "1" ]; then
  log "构建镜像并冒烟"
  : "${BASE_IMAGE_TAR:?--with-image 需要 BASE_IMAGE_TAR}"
  BASE_IMAGE_TAR="$BASE_IMAGE_TAR" BASE_IMAGE_NAME="${BASE_IMAGE_NAME:-micro-platform/jre:17}" \
    bash scripts/build-image-offline.sh "$RELEASE"
  bash scripts/smoke-container.sh --version "$RELEASE" \
    --image-tar "dist/micro-platform-system-${RELEASE}.tar" \
    --port "${SMOKE_IMAGE_PORT:-18088}"
fi

log "本地门禁通过"
