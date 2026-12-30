# 私有化安装（v0.15.0）

## 前置

- Linux（推荐 Ubuntu 22.04/24.04）+ systemd + Nginx（可选）
- JDK 17（必须）
- MySQL 8.0、Redis 6+
- 一个已解析的域名/端口规划

> 生产主路径是「发布包 + systemd + Nginx」。Docker compose 仅用于本地评测，不承诺生产前端容器化。

## 1. 准备数据库

```sql
CREATE DATABASE micro_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'micro_platform'@'127.0.0.1' IDENTIFIED BY '替换为强密码';
GRANT ALL PRIVILEGES ON micro_platform.* TO 'micro_platform'@'127.0.0.1';
FLUSH PRIVILEGES;
```

Flyway 会在应用启动时执行 V1–V16；DB 用户需要该库的 DDL/DML 权限。

Redis 建议设置密码并通过内网访问；本包不修改 Redis 配置。

## 2. 校验发布包

```bash
tar -xzf micro-platform-v0.15.0.tar.gz -C /tmp/micro-platform-release
cd /tmp/micro-platform-release
sha256sum -c SHA256SUMS   # 校验包内文件
cat VERSION               # 0.15.0
cat manifest.json
```

发布包包含 `app/`、`frontend/`、`deploy/`、`scripts/`、`docs/`。

## 3. 安装

```bash
sudo DB_PASSWORD='你的数据库密码' bash scripts/install.sh \
  --package /tmp/micro-platform-v0.15.0.tar.gz \
  --prefix /opt/micro-platform \
  --port 8082 \
  --db-host 127.0.0.1 --db-port 3306 --db-name micro_platform \
  --db-username micro_platform \
  --redis-host 127.0.0.1 --redis-port 6379 \
  --start-mode systemd \
  --with-nginx \
  --yes
```

安装脚本会：

1. 校验 `SHA256SUMS`、JDK 17、端口、磁盘；
2. 创建服务用户与目录，释放到 `releases/0.15.0`，切换 `current`；
3. 生成 `/opt/micro-platform/conf/micro-platform.env`（600）；
4. 安装 systemd unit，可选写入 Nginx 配置；
5. 启动并校验 `/actuator/health` 与 `/actuator/info` 版本。

安装完成后：

- 地址：`http://<host>:8082`
- 默认账号：`admin / admin123`，**首次登录立即修改密码**
- 环境文件：`/opt/micro-platform/conf/micro-platform.env`
- 服务：`systemctl status micro-platform`

### 不带 Nginx / 非 root 验证

```bash
DB_PASSWORD='...' bash scripts/install.sh \
  --package ... --prefix /tmp/mp-test --port 18085 \
  --start-mode process --skip-nginx --yes ...
```

process 模式仅用于验证/CI；生产请使用 systemd。

## 3.1 企业 LDAP/AD 登录（可选）

默认关闭。启用前先确认本地已有用户/角色，或开启自动开户并指定默认角色：

```bash
AUTH_LDAP_ENABLED=true
AUTH_LDAP_URL=ldaps://ad.example.com:636
AUTH_LDAP_BASE_DN=ou=people,dc=example,dc=com
AUTH_LDAP_USER_SEARCH_FILTER=(sAMAccountName={0})
AUTH_LDAP_BIND_DN=cn=svc-platform,ou=service,dc=example,dc=com
AUTH_LDAP_BIND_PASSWORD=***
AUTH_LDAP_DISPLAY_NAME_ATTRIBUTE=displayName
AUTH_LDAP_EMAIL_ATTRIBUTE=mail
# 可选：自动开户
AUTH_LDAP_AUTO_PROVISION=true
AUTH_LDAP_DEFAULT_ROLE_CODE=technician
# 严格 SSO 建议 false；保留本地管理员应急则 true
AUTH_LDAP_LOCAL_FALLBACK=true
# 组 → 角色（自动开户时生效）
AUTH_LDAP_MEMBER_OF_ATTRIBUTE=memberOf
AUTH_LDAP_GROUP_ROLE_MAP='cn=platform-admins,ou=groups,dc=example,dc=com=admin;cn=platform-tech,ou=groups,dc=example,dc=com=technician'
```

登录安全默认值：5 次失败锁 15 分钟；密码 8–72 位且含大写/小写/数字。可通过
`AUTH_SECURITY_*` 调整，详见 [Phase 13](PHASE13.md)。

写入 `conf/micro-platform.env` 后重启服务。验证：

1. 用目录账号登录，响应 `authSource=ldap`；
2. 关闭/改错 LDAP 密码，确认 LDAP 失败且本地兜底行为符合预期；
3. 检查 `sys_operation_log.oper_param` 中密码字段为 `***`；
4. `ldaps` 自签证书需把 CA 导入运行用户 JVM 信任库。

详细配置/限制见 [Phase 12](PHASE12.md)、[ADR 0007](adr/0007-ldap-authentication.md)。

## 3.2 OIDC / 企业 IdP 登录（可选）

默认关闭。先在 IdP 注册回调：

- 后端回调：`https://<平台域名>/api/auth/oidc/callback`
- 前端回调：`https://<平台域名>/#/oidc-callback`

配置示例：

```bash
AUTH_OIDC_ENABLED=true
AUTH_OIDC_ISSUER=https://idp.example.com/realms/platform
AUTH_OIDC_CLIENT_ID=micro-platform
AUTH_OIDC_CLIENT_SECRET=***
AUTH_OIDC_REDIRECT_URI=https://platform.example.com/api/auth/oidc/callback
AUTH_OIDC_FRONTEND_CALLBACK_URL=https://platform.example.com/#/oidc-callback
AUTH_OIDC_USERNAME_CLAIM=preferred_username
AUTH_OIDC_AUTO_PROVISION=false
AUTH_OIDC_DEFAULT_ROLE_CODE=
AUTH_OIDC_PROVIDER_NAME=企业登录
```

写入 `conf/micro-platform.env` 后重启服务。登录页出现“企业登录”按钮；成功登录后响应
`authSource=oidc`。详细流程/限制见 [Phase 14](PHASE14.md)、[ADR 0009](adr/0009-oidc-login.md)。

## 3.3 MFA（TOTP，可选）

MFA 默认逻辑启用，但必须配置加密密钥后才能绑定：

```bash
# 生成 Base64 32 字节密钥（只生成一次，变更后已有 MFA 密钥将无法解密）
openssl rand -base64 32
AUTH_MFA_ENABLED=true
AUTH_MFA_ISSUER=Micro Platform
AUTH_MFA_SECRET_KEY=<上一步输出>
```

用户在“个人中心 → 安全设置（MFA）”绑定身份验证器；启用后登录会进入二次验证。
关闭/重置：用户可在个人中心关闭；管理员可调用 `DELETE /system/user/{id}/mfa` 重置。
详见 [Phase 15](PHASE15.md)。

## 3.4 会话策略（可选）

```bash
# 默认多端登录；严格单点登录改为 false/false
SA_TOKEN_IS_CONCURRENT=false
SA_TOKEN_IS_SHARE=false
SA_TOKEN_MAX_LOGIN_COUNT=1
```

在线用户页面可查看当前 token、用户名、IP、浏览器、登录时间，并支持强制下线。

## 3.5 离线 License（可选）

```bash
LICENSE_ENABLED=true
LICENSE_ENFORCE=true           # 首次部署可先 false 验证，确认后改为 true
LICENSE_FILE=/opt/micro-platform/conf/license.json
LICENSE_PUBLIC_KEY=<签发工具输出的 Base64 DER 公钥>
# 可选；留空时使用 /opt/micro-platform/conf/license.json.last-seen
LICENSE_STATE_FILE=
# 允许 NTP 小幅校时的时钟回拨容差，单位秒
LICENSE_CLOCK_ROLLBACK_TOLERANCE_SECONDS=120
```

`LICENSE_ENFORCE=false` 只记录状态。设为 `true` 后：

- 启动时 License 无效、过期或时钟回拨会阻止应用启动；
- 运行期间到达 `expiresAt` 后，业务接口返回 HTTP 403（`code=40301`），后台定时任务也会跳过；
- 登录/验证码、`/system/license/**`、健康检查与静态资源保持可用，管理员可登录后替换 License 文件，在 `/system/license` 点击“重新加载”续期；
- 服务进程需要对 `LICENSE_STATE_FILE`（或默认同目录水位文件）所在目录有写权限，用于检测系统时钟回拨。

签发：

```bash
bash scripts/license-tool.sh keygen --out /secure/license-keys
bash scripts/license-tool.sh sign --key /secure/license-keys/private.pem \
  --payload payload.json --out license.json
```

在 payload 的 `expiresAt` 写入 UTC 到期时间（例如 `2027-11-28T00:00:00Z`）。
状态页：`/system/license`；接口 `/system/license/status`。详见 [Phase 19](PHASE19.md)。

> License 到期只能约束受许可的部署期限，不能从技术上阻止有源码访问权限的人复制或删改校验逻辑。

## 3.6 加密 JAR 启动

发布包内的 `app/mp-system.jar` 已使用 ClassFinal 加密，**必须**通过
`scripts/run-jar.sh` 启动（安装脚本生成的 systemd unit 已使用该入口）。
不要手动执行 `java -jar app/mp-system.jar`。本地验证：

```bash
bash scripts/run-jar.sh mp-system/target/mp-system-0.15.0-encrypted.jar
```

当前为无密码启动模式，不需要额外环境变量。ClassFinal 只加密项目类字节码，第三方依赖、
配置和接口签名仍可见；有主机调试权限的人仍可从内存提取类，不能视为绝对防破解。
完整说明见 [OPERATIONS](OPERATIONS.md) 的“加密 JAR / 源码保护”。

## 4. 验证

```bash
curl -s http://127.0.0.1:8082/actuator/health
curl -s http://127.0.0.1:8082/actuator/info
/opt/micro-platform/current/scripts/healthcheck.sh \
  --url http://127.0.0.1:8082 --expect-version 0.15.0
```

- `/actuator/health` → `{"status":"UP"}`
- `/actuator/info` → `build.version=0.15.0`
- 匿名访问 `/system/user/list` → HTTP 401
- 浏览器登录成功，工单/消息/通知模板页面可打开

## 5. 从 v0.6 迁移

v0.6 是手工目录，不支持被 `upgrade.sh` 直接接管。迁移窗口内：

1. 停止旧服务，备份旧库与 `uploads/`：
   ```bash
   mysqldump --single-transaction -u root -p micro_platform | gzip > old-db.sql.gz
   tar -czf old-uploads.tar.gz -C <旧目录> uploads
   ```
2. 按第 1–3 节全新安装 v0.15.0。
3. 导入旧库（Flyway V1–V16 已存在，直接导入业务数据）：
   ```bash
   gunzip -c old-db.sql.gz | mysql -u micro_platform -p micro_platform
   ```
4. 将旧 `uploads/` 复制到 `/opt/micro-platform/data/uploads/`，修正属主。
5. 重启服务，检查工单/消息/附件；确认 `/actuator/info` 为 0.15.0。

> 若旧库包含与新库不一致的 Flyway 历史，先在测试库演练；不要在生产直接反复启动失败的应用。

## 6. 升级 / 备份 / 恢复

```bash
# 升级（自动备份、健康校验、失败回滚）
sudo /opt/micro-platform/current/scripts/upgrade.sh \
  --package /tmp/micro-platform-v0.15.0.tar.gz \
  --prefix /opt/micro-platform --mode systemd --yes

# 备份
sudo /opt/micro-platform/current/scripts/backup.sh \
  --prefix /opt/micro-platform --out /opt/micro-platform/backup/backup-$(date +%F)

# 恢复（--drop 会重建库）
sudo /opt/micro-platform/current/scripts/restore.sh \
  --backup /opt/micro-platform/backup/backup-2026-11-28 \
  --prefix /opt/micro-platform --mode systemd --yes --drop
```

详见 [运维手册](OPERATIONS.md)。

## 7. 端口与反向代理

```bash
MYSQL_PORT=3307 REDIS_PORT=6380 SYSTEM_PORT=8082 docker compose up -d   # 仅评测
```

Nginx 模板：`deploy/nginx/micro-platform.conf`，安装时用 `--with-nginx` 写入。
`/api/` 反代到应用 8082 并去掉前缀；`/ws` 支持 WebSocket；TLS 在 Nginx/负载均衡终止。

## 8. 卸载

```bash
sudo systemctl disable --now micro-platform
sudo rm -f /etc/systemd/system/micro-platform.service
sudo rm -f /etc/nginx/conf.d/micro-platform.conf
# 确认备份后删除 /opt/micro-platform；数据库按需保留
```

## 9. 已知限制

- 未提供 License/激活、SSO、自动在线升级器。
- 未验证多实例/高可用；`upgrade.sh` 的锁是单机锁。
- 生产前端容器镜像不在本版本范围；使用发布包 `frontend/` + Nginx。
