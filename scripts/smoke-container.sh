#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

RELEASE="v0.15.0"
IMAGE=""
IMAGE_TAR=""
PORT="18086"

usage() {
  cat <<'USAGE'
用法: smoke-container.sh [选项]
  --version v0.15.0       镜像版本，默认 v0.15.0
  --image NAME           直接使用镜像
  --image-tar FILE       docker load 后再用
  --port PORT            宿主机端口，默认 18086
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --version) RELEASE="$2"; shift 2 ;;
    --image) IMAGE="$2"; shift 2 ;;
    --image-tar) IMAGE_TAR="$2"; shift 2 ;;
    --port) PORT="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

BUILD_VERSION="${RELEASE#v}"
[ -n "$IMAGE" ] || IMAGE="micro-platform/system:${RELEASE}"
require_cmd docker
require_cmd python3

NET="mp-smoke-${RELEASE//[^a-zA-Z0-9]/}"
MYSQL="mp-smoke-mysql-${RELEASE//[^a-zA-Z0-9]/}"
REDIS="mp-smoke-redis-${RELEASE//[^a-zA-Z0-9]/}"
APP="mp-smoke-app-${RELEASE//[^a-zA-Z0-9]/}"

cleanup() {
  docker rm -f "$APP" "$MYSQL" "$REDIS" >/dev/null 2>&1 || true
  docker network rm "$NET" >/dev/null 2>&1 || true
}
trap cleanup EXIT

[ -n "$IMAGE_TAR" ] && docker load -i "$IMAGE_TAR" >/dev/null
docker image inspect "$IMAGE" >/dev/null 2>&1 || die "镜像不存在: $IMAGE"

log "启动 MySQL/Redis/应用容器"
docker network rm "$NET" >/dev/null 2>&1 || true
docker network create "$NET" >/dev/null
docker run -d --name "$MYSQL" --network "$NET" \
  -e MYSQL_ROOT_PASSWORD=root123 -e MYSQL_DATABASE=micro_platform \
  mysql:8.0 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci >/dev/null
docker run -d --name "$REDIS" --network "$NET" redis:latest >/dev/null

for i in $(seq 1 60); do
  docker exec "$MYSQL" mysqladmin ping -h 127.0.0.1 -uroot -proot123 --silent >/dev/null 2>&1 && break
  [ "$i" -eq 60 ] && die "MySQL 未就绪"
  sleep 1
done

docker run -d --name "$APP" --network "$NET" -p "$PORT:8082" \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL='jdbc:mysql://'"$MYSQL"':3306/micro_platform?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true' \
  -e DB_USERNAME=root -e DB_PASSWORD=root123 \
  -e REDIS_HOST="$REDIS" -e REDIS_PORT=6379 \
  -e FILE_UPLOAD_PATH=/tmp/uploads \
  --restart no "$IMAGE" >/dev/null

for i in $(seq 1 120); do
  if curl -fsS "http://127.0.0.1:$PORT/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; then
    break
  fi
  [ "$i" -eq 120 ] && { docker logs "$APP" | tail -100; die "应用未就绪"; }
  sleep 1
done

log "健康检查/版本"
info=$(curl -fsS "http://127.0.0.1:$PORT/actuator/info")
printf '%s' "$info" | grep -q "\"version\":\"$BUILD_VERSION\"" || die "版本不匹配: $info"

log "匿名 401"
code=$(curl -s -o /tmp/mp-smoke-anon.json -w '%{http_code}' "http://127.0.0.1:$PORT/system/user/list")
[ "$code" = "401" ] || die "期望 401，实际 $code"

log "登录"
curl -fsS "http://127.0.0.1:$PORT/auth/captcha" >/tmp/mp-smoke-captcha.json
KEY=$(python3 -c 'import json;print(json.load(open("/tmp/mp-smoke-captcha.json"))["data"]["captchaKey"])')
CODE=$(docker exec "$REDIS" redis-cli --raw get "captcha:$KEY" | tr -d '"')
python3 - "$PORT" "$KEY" "$CODE" <<'PY' >/tmp/mp-smoke-token.json
import json,sys,urllib.request
port,key,code=sys.argv[1:4]
req=urllib.request.Request(f'http://127.0.0.1:{port}/auth/login',
  data=json.dumps({'username':'admin','password':'admin123','captchaKey':key,'captchaCode':code}).encode(),
  headers={'Content-Type':'application/json'})
print(urllib.request.urlopen(req).read().decode())
PY
TOKEN=$(python3 -c 'import json;print(json.load(open("/tmp/mp-smoke-token.json"))["data"]["accessToken"])')
AUTH=(-H "Authorization: Bearer $TOKEN")

log "工单/模板/消息"
curl -fsS "${AUTH[@]}" "http://127.0.0.1:$PORT/system/notification/template/list?pageNum=1&pageSize=10" >/tmp/mp-smoke-tpl.json
python3 -c 'import json;d=json.load(open("/tmp/mp-smoke-tpl.json"));assert d["code"]==200,d;assert int(d["data"]["total"])>=3,d'
curl -fsS -X POST "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d "{\"title\":\"${RELEASE} container smoke\",\"equipmentName\":\"pump\",\"priority\":2}" \
  "http://127.0.0.1:$PORT/system/workorder" >/tmp/mp-smoke-wo.json
WO=$(python3 -c 'import json;d=json.load(open("/tmp/mp-smoke-wo.json"));print(d["data"]["workOrderId"])')
curl -fsS -X PUT "${AUTH[@]}" \
  "http://127.0.0.1:$PORT/system/workorder/$WO/assign?assigneeId=1" >/dev/null
curl -fsS "${AUTH[@]}" "http://127.0.0.1:$PORT/system/message/my-messages?pageNum=1&pageSize=10" >/tmp/mp-smoke-msg.json
python3 - <<'PY'
import json
d=json.load(open('/tmp/mp-smoke-msg.json'))
assert d['code']==200, d
rows=d['data']['records']
assert rows, 'no message'
assert rows[0]['title'].startswith('新维修工单：'), rows[0]['title']
assert rows[0].get('expireTime'), rows[0]
print('message:', rows[0]['title'])
PY

log "清理接口"
curl -fsS -X POST "${AUTH[@]}" "http://127.0.0.1:$PORT/system/message/cleanup?days=90" >/tmp/mp-smoke-cleanup.json
python3 -c 'import json;d=json.load(open("/tmp/mp-smoke-cleanup.json"));assert d["code"]==200,d'

log "邮件关闭保护"
curl -fsS -X POST "${AUTH[@]}" "http://127.0.0.1:$PORT/system/notification/outbox/dispatch?limit=20" >/tmp/mp-smoke-dispatch.json
python3 -c 'import json;d=json.load(open("/tmp/mp-smoke-dispatch.json"));assert d["code"]==400,d'

log "容器冒烟通过: $RELEASE"
