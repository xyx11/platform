# 运维手册（v0.15.0）

## 目录布局

```
/opt/micro-platform/
  releases/<version>/        # 不可变发布目录（app/frontend/scripts/deploy/docs）
  current -> releases/<version>
  conf/micro-platform.env    # 600，数据库/Redis/端口/JVM 参数
  data/uploads/              # 业务附件，必须纳入备份
  logs/app.log               # process 模式日志；systemd 模式看 journal
  backup/                    # 备份与升级前快照
  run/                       # PID/锁
```

## 服务管理

```bash
# systemd（默认）
sudo /opt/micro-platform/current/scripts/service.sh --prefix /opt/micro-platform --mode systemd status
sudo systemctl restart micro-platform
sudo journalctl -u micro-platform -f

# process 模式（CI/macOS；生产不推荐）
/opt/micro-platform/current/scripts/service.sh --prefix /opt/micro-platform --mode process status
```

## 健康与版本

```bash
curl -s http://127.0.0.1:8082/actuator/health
curl -s http://127.0.0.1:8082/actuator/info
/opt/micro-platform/current/scripts/healthcheck.sh --url http://127.0.0.1:8082 --expect-version 0.15.0
```

`/actuator/info` 只暴露构建版本/时间，不暴露环境变量；`metrics`/`prometheus` 未公开。

## 环境变量

配置文件：`/opt/micro-platform/conf/micro-platform.env`（权限 600）。

| 变量 | 说明 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | 固定 `prod` |
| `SERVER_PORT` | 应用端口，默认 8082 |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 数据库连接 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | 备份/恢复脚本使用 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | Redis |
| `FILE_UPLOAD_PATH` | 上传目录，默认 `<prefix>/data/uploads` |
| `JAVA_BIN` / `JAVA_OPTS` | JDK 17 路径与 JVM 参数 |
| `API_DOCS_ENABLED` | 默认 false；内网调试可临时 true |

修改环境变量后重启服务。不要把真实密码写进仓库或工单。

## 备份

```bash
sudo /opt/micro-platform/current/scripts/backup.sh \
  --prefix /opt/micro-platform \
  --out /opt/micro-platform/backup/backup-$(date +%F) \
  --retention-days 14
```

- 包含：`mysqldump`（事务一致性）、`data/uploads`、`conf/`、`VERSION`、`SHA256SUMS`、`manifest.json`。
- 目录权限 700，文件 600。
- 建议 cron：`15 2 * * *`。
- 定期做恢复演练；备份目录不要与应用同盘。

## 恢复

```bash
sudo /opt/micro-platform/current/scripts/restore.sh \
  --backup /opt/micro-platform/backup/backup-2026-11-28 \
  --prefix /opt/micro-platform --mode systemd --yes --drop
```

- `--drop` 会 DROP/CREATE 数据库，务必确认备份可用。
- 默认只恢复上传文件，不覆盖 `conf/`；需要恢复配置加 `--with-config`（会覆盖环境变量）。
- 恢复后 `healthcheck.sh` 校验版本与健康。

## 升级与回滚

```bash
sudo /opt/micro-platform/current/scripts/upgrade.sh \
  --package /tmp/micro-platform-v0.15.0.tar.gz \
  --prefix /opt/micro-platform --mode systemd --yes
```

顺序：目录锁 → 预升级备份 → 释放新 release → 切换 `current` → 重启 → 健康/版本校验。
失败：切回旧 release、重启、按预升级备份恢复数据库；输出备份路径与手工恢复命令。

- 预升级备份在 `backup/pre-upgrade-*`，不自动清理。
- 正常升级后保留当前 + 最近两个 release。
- 多实例部署前需另行设计共享锁/滚动升级；当前锁只保证单机。

## 发布包

```bash
bash scripts/package.sh v0.15.0
bash scripts/verify-package.sh dist/micro-platform-v0.15.0.tar.gz
```

- `VERSION` 为构建版本（0.15.0）；`manifest.json` 记录 release/构建时间/jar SHA。
- `SHA256SUMS` 覆盖包内文件；安装/升级前必须校验。

## Nginx / TLS

- 模板：`deploy/nginx/micro-platform.conf`，安装时 `--with-nginx` 写入 `/etc/nginx/conf.d/`。
- `/api/` 反代到 8082 并去掉 `/api` 前缀；`/ws` 支持 WebSocket upgrade。
- TLS 建议在 Nginx 或上游负载均衡终止；本包不生成证书。
- 生产关闭 API 文档：`API_DOCS_ENABLED=false`。

## 离线镜像

```bash
BASE_IMAGE_TAR=/path/jre17-ubuntu-image.tar \
BASE_IMAGE_NAME=micro-platform/jre:17 \
  bash scripts/build-image-offline.sh v0.15.0
```

镜像用于评测/离线交付；宿主 systemd 安装仍是主路径。

## LDAP/AD 登录

- 配置在 `conf/micro-platform.env` 的 `AUTH_LDAP_*`；默认关闭。
- 登录响应 `authSource`：`local` / `ldap` / `local-fallback`。
- 自动开户用户默认随机本地密码，不能绕过 LDAP 本地登录。
- 严格 SSO 客户设置 `AUTH_LDAP_LOCAL_FALLBACK=false`；保留本地管理员应急则保持 true。
- 自签 LDAPS 证书需导入 JVM 信任库；不要在生产使用 trust-all。
- 排障：
  - 服务账号能否 bind；
  - `user-search-filter` 是否包含 `{0}`，AD 用 `sAMAccountName`；
  - `base-dn`/用户名大小写；
  - 查看 `sys_login_log.msg`（LDAP 登录成功 / 本地兜底登录成功）；
  - 操作日志只记录脱敏后的参数。

## 登录安全

- 失败锁定：默认 5 次/15 分钟，按 用户名+IP 计数；返回 code 429。
- 密码策略：默认 8–72 位、含大写/小写/数字；特殊字符可选。
- 关闭锁定：`AUTH_SECURITY_ENABLED=false`（不推荐）。
- 调整阈值：`AUTH_SECURITY_MAX_FAILURES`、`AUTH_SECURITY_LOCK_MINUTES`。
- LDAP 组映射：`AUTH_LDAP_GROUP_ROLE_MAP`，只在自动开户时生效；已有用户角色不被覆盖。
- 认证错误码：400 凭据错误、429 锁定、503 LDAP 不可用/配置错误。

## OIDC / 企业 IdP

- 配置 `AUTH_OIDC_*`；默认关闭。
- 回调地址必须与 IdP 注册值完全一致：后端 `.../api/auth/oidc/callback`，前端 `.../#/oidc-callback`。
- 后端只回传一次性 code（120 秒），令牌不进入 URL。
- 自动开户默认关闭；开启后使用 `AUTH_OIDC_DEFAULT_ROLE_CODE`。
- 排障：
  - discovery `issuer` 是否与配置完全一致；
  - IdP 是否允许该 client 的 redirect_uri；
  - ID Token 是否 RS* 签名、aud/nonce 是否匹配；
  - 系统日志中的 `ID Token ...`/`OIDC state` 警告；
  - 反向代理是否把 `/api/auth/oidc/callback` 正确转发。

## MFA（TOTP）

- `AUTH_MFA_SECRET_KEY` 必须是 Base64 32 字节；变更后已有用户 MFA 密钥无法解密，需要管理员重置。
- 用户绑定：个人中心 → 安全设置（MFA）→ 显示密钥/otpauth URI → 输入 6 位验证码启用。
- 登录：第一因素通过后返回 `mfaRequired=true` 与短期 ticket；`/auth/mfa/verify` 验证后签发 token。
- 管理员重置：`DELETE /system/user/{userId}/mfa`（需要 `system:user:edit`）。
- ticket 5 分钟有效、一次性；验证码错误需重新登录。
- 未配置密钥时 MFA 绑定返回 503，登录不受影响。

## 会话与单点登录

- 在线用户：`/monitor/online/list`，最多 1000 条。
- 强制下线按 token 精确处理；批量下线使用 `/monitor/online/batch`。
- 默认 `SA_TOKEN_IS_CONCURRENT=true`、`SA_TOKEN_IS_SHARE=true`。
- 严格单点登录：设置两者为 `false`，`SA_TOKEN_MAX_LOGIN_COUNT=1`；新登录会踢掉旧会话。
- 被踢下线的前端提示仍为通用“登录状态失效”，后续可细化。

## 加密 JAR / 源码保护

- `mvn -B -Dmaven.test.skip=true -pl mp-system -am package` 会在 `package` 阶段生成
  `mp-system/target/mp-system-0.15.0-encrypted.jar`；`scripts/package.sh` 只把加密 JAR
  放进发布包的 `app/mp-system.jar`。
- 加密后的 JAR 必须带 ClassFinal agent 启动。使用 `scripts/run-jar.sh`（安装后的 systemd
  unit、process 模式、Docker 入口已统一调用），例如：

  ```bash
  bash scripts/run-jar.sh mp-system/target/mp-system-0.15.0-encrypted.jar
  ```

  不要用 `java -jar` 直接启动加密包，它不会加载 class 解密 agent。
- 加密覆盖 `com.micro.platform` 下的应用类以及 `mp-common-*.jar` 中的项目类；第三方依赖、
  Spring 配置、Mapper XML、静态资源和类/方法签名仍可在 JAR 中看到，但业务方法体已被清空，
  真实字节码以密文形式存于 `META-INF/.classes/`。当前采用 ClassFinal 的无密码启动模式
  （插件生成随机密钥并内嵌在 JAR 中），不需要额外的启动密码。
- `scripts/verify-package.sh` 会检查 ClassFinal agent、密文条目及 `manifest.json` 的
  `classEncrypted` 标记。不要把 `mp-system/target/mp-system-0.15.0.jar`（未加密构建产物）对外分发；
  仓库源码与构建机器仍需按敏感资产管理。
- 这是提高反编译门槛，不是绝对防破解：有主机执行/调试权限的人可在类加载到内存后 dump
  字节码，也可修改 agent。若需要更强保护，请结合最小权限部署、闭源交付、法律授权等。

## License

- 状态：`GET /system/license/status`（`system:license:query`）。
- 重新加载：`POST /system/license/reload`（`system:license:reload`）；替换文件后无需重启。
- `LICENSE_ENFORCE=false`（默认）只记录状态，不阻断；true 时无效/过期会阻止启动，
  运行期到期后会拒绝业务接口（HTTP 403，`code=40301`）并跳过后台定时任务。
- `/auth/**`、`/system/license/**`、健康检查、接口文档和静态资源保持可用，方便管理员登录、
  替换 License 文件并在 `/system/license` 点击“重新加载”。
- 时钟回拨检测的水位默认写入 License 文件同目录的 `<文件名>.last-seen`，可用
  `LICENSE_STATE_FILE` 改到服务用户可写的目录；`LICENSE_CLOCK_ROLLBACK_TOLERANCE_SECONDS`
  可放宽 NTP 小幅校时的容差，默认 120 秒。水位文件不是可信硬件时钟，删除文件或改系统时钟
  仍可能影响保护，生产环境应限制主机与文件权限并启用 NTP。
- 从旧版升级后首次启用建议先 `LICENSE_ENFORCE=false` 验证 `/system/license` 状态，再改为 true。
- 私钥只保存在签发机器，不进入服务器；公钥通过 `LICENSE_PUBLIC_KEY` 配置。
- `maxUsers`/`features` 当前只展示，不强制。

## 故障排查

| 现象 | 排查 |
|---|---|
| 启动失败/health DOWN | `journalctl -u micro-platform -n 200`；检查 DB/Redis、`conf` 权限 |
| Flyway 迁移失败 | 不要重复启动；用预升级备份恢复，检查 DB 用户 DDL 权限 |
| 登录 401/验证码失败 | 检查 Redis 连接与 `REDIS_PASSWORD`；查看登录日志 |
| 端口占用 | `ss -ltnp \| grep 8082`；安装脚本会预检 |
| 附件 404 | 检查 `FILE_UPLOAD_PATH` 是否存在、是否在备份范围 |
| 升级后版本不对 | 检查 `current` 软链与 `/actuator/info`；查看 `backup/pre-upgrade-*` |
| Nginx 502 | 应用是否监听 8082；`proxy_pass` 与 `SERVER_PORT` 是否一致 |

## CI

- GitHub Actions：`.github/workflows/ci-cd.yml`。
- 本地等价门禁：

```bash
export JAVA_HOME=<JDK17>
DB_PASSWORD=... bash scripts/ci-local.sh --with-delivery
```

- 推送后首次运行需确认 GitHub Runner 的 Docker 可用；Testcontainers 测试会拉取 MySQL/Redis 镜像。
