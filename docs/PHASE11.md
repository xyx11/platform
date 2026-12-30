# Phase 11：私有化交付与升级基线

日期：2026-11-28
版本：v0.7.0

## 1. 版本与健康契约

- Maven 版本统一为 `0.7.0`，jar 统一打包为 `app/mp-system.jar`。
- `spring-boot-maven-plugin` 生成 `META-INF/build-info.properties`。
- 新增公开只读端点：
  - `GET /actuator/health`
  - `GET /actuator/info`（`build.version=0.7.0`）
- 新增 `scripts/healthcheck.sh`，同时校验健康状态与版本，供安装/升级/CI 使用。

## 2. 生产配置与密钥

- 新增 `application-prod.yml`：数据库、Redis、端口、上传目录全部来自环境变量。
- 新增 `deploy/env.example`；安装脚本生成 `conf/micro-platform.env`（权限 600）。
- 移除 `application-local.yml` 中的明文数据库密码，改为 `${DB_PASSWORD:}`。
- 生产默认关闭 Swagger/Knife4j，可用 `API_DOCS_ENABLED=true` 临时开启。

## 3. 发布包与交付脚本

发布包新增：

- `VERSION`、`manifest.json`、`SHA256SUMS`
- `app/mp-system.jar`
- `frontend/`
- `deploy/systemd/micro-platform.service`
- `deploy/nginx/micro-platform.conf`
- `deploy/env.example`
- `scripts/{install,upgrade,backup,restore,healthcheck,service}.sh`
- `scripts/lib/{common,service}.sh`

新增脚本：

- `install.sh`：校验包、JDK17、端口、磁盘；创建用户/目录；生成 env 与 systemd；可选 Nginx；启动并健康检查。
- `upgrade.sh`：目录锁 → 备份 → 新 release → 原子切换 `current` → 重启 → 健康/版本校验；失败切回旧 release，并按备份恢复数据库。
- `backup.sh`：mysqldump + 上传文件/配置打包 + SHA256 + 保留期。
- `restore.sh`：停服、可选 DROP/重建库、导入、恢复上传文件、启动、健康检查。
- `service.sh`：systemd/process 双模式的服务管理。
- `verify-package.sh`、`smoke-delivery.sh`、`smoke-container.sh`、`ci-local.sh`。

## 4. 目录布局与回滚

```
/opt/micro-platform/
  releases/0.7.0/          # 不可变版本目录
  current -> releases/0.7.0
  conf/micro-platform.env  # 600
  data/uploads/            # 备份范围
  logs/
  backup/
  run/
```

升级只切换 `current` 软链；保留当前 + 最近两个版本。预升级备份保留在 `backup/pre-upgrade-*`。

## 5. CI 门禁

- GitHub Actions 拆分：backend、frontend、delivery、delivery-smoke、image-smoke。
- `delivery-smoke` 在 Ubuntu + MySQL/Redis services 上真实执行安装、备份、恢复、升级与回滚注入。
- `scripts/ci-local.sh` 提供本机等价门禁；`smoke-container.sh` 固化容器冒烟。

## 6. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B clean verify` | ✅ 38 tests / 0 failures / 3 skipped（性能测试由 `RUN_PERF_TESTS=true` 控制） |
| `/actuator/info` 公开 + `build.version` | ✅ 0.7.0，匿名可访问 |
| 前端 `npm ci && npm run build` | ✅ |
| `package.sh` + `verify-package.sh` | ✅ v0.7.0 / 112MB / 校验和通过 |
| `smoke-delivery.sh`（安装/备份/恢复/升级/回滚） | ✅ 安装→健康→备份→恢复→失败回滚→正常升级 |
| `smoke-container.sh` | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |
| `ci-local.sh --skip-build --with-delivery` | ✅ 含备份/恢复/升级/回滚 |
| `shellcheck -x scripts/*.sh scripts/lib/*.sh` | ✅ |
| GitHub Actions 定义 | ✅ 已更新；远端首次运行待推送 |

## 7. 仍待处理

1. systemd/Nginx 的真实 Linux VM 验收（本机为 macOS，使用 process 模式验证脚本语义）。
2. GitHub Actions 推送后首次远端运行。
3. SSO（OIDC/LDAP）、License/激活、短信、数据权限重做。
4. 生产前端容器镜像与 Docker 生产编排。
5. 安全扫描、SBOM、依赖许可审计。
