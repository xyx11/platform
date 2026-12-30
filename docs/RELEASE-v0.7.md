# v0.7.0 私有化交付基线

日期：2026-11-28
主题：安装/升级/备份/恢复 + 版本健康契约 + CI 实跑

## 包含

- 统一版本 `0.7.0`，`/actuator/info` 公开返回版本与构建信息。
- `application-prod.yml` 环境变量配置；移除明文数据库密码。
- 发布包：`VERSION`、`manifest.json`、`SHA256SUMS`、`app/mp-system.jar`。
- 安装：`install.sh`（systemd/process、可选 Nginx、健康检查）。
- 升级：`upgrade.sh`（备份、软链切换、健康/版本断言、失败回滚与数据库恢复）。
- 备份/恢复：`backup.sh`、`restore.sh`（校验和、保留期、DROP/重建选项）。
- 服务管理：`service.sh`（systemd/process）。
- 发布包校验：`verify-package.sh`。
- CI：backend/frontend/delivery/delivery-smoke/image-smoke；本机 `ci-local.sh`。
- 容器冒烟：`smoke-container.sh`。

## 不包含

- SSO/LDAP/OIDC、License/激活、短信、数据权限重做。
- K8s、多实例/高可用、数据库高可用。
- 生产前端容器镜像/Docker 生产编排。
- 在线自动升级器。

## 验证

- 后端：`mvn -B clean verify` 通过（38 tests / 0 failures / 3 skipped）。
- 前端：`npm ci && npm run build` 通过。
- 发布包：`v0.7.0`，`verify-package.sh` 校验和/布局通过。
- 本机 process 模式：安装 → 健康/版本 → 备份 → 恢复 → 失败回滚注入 → 正常升级全部通过。
- v0.7.0 容器冒烟：健康、版本、匿名 401、登录、模板、工单、站内信、清理、邮件关闭保护全部通过。
- GitHub Actions 工作流已定义；远端首次执行需推送后确认。

## 升级

从 v0.6 手工目录迁移：

1. 旧环境停止服务，备份 `micro_platform` 数据库与 `uploads/`。
2. 按 `docs/INSTALL.md` 安装 v0.7.0。
3. 用 `restore.sh` 或手工导入旧库/上传文件；Flyway 会校验 V1–V12。
4. 登录后修改 admin 密码，检查通知/工单数据。

v0.7.0 之后使用 `upgrade.sh`，不要手工覆盖 `current`。

## 已知限制

- systemd/Nginx 需要在 Linux VM 做一次真实加载验收；本机 macOS 只验证了 process 模式。
- 回滚恢复数据库依赖升级前备份；升级窗口内新写入的数据会丢失，需在维护窗口执行。
- 多实例部署未实现分布式升级锁；`upgrade.sh` 的锁是单机目录锁/flock。
