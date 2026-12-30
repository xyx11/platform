# ADR 0006：私有化交付目录、升级与回滚语义

日期：2026-11-28
状态：已采纳（v0.7.0）

## 背景

v0.6 之前只有手工启动说明：jar、前端、配置散落，根目录还保留着引用已删除模块的启动脚本。对外私有化交付需要回答四个问题：

1. 客户拿到什么、放在哪里；
2. 升级如何保证可回滚；
3. 备份包含什么、如何恢复；
4. CI 如何证明这些脚本不是“纸上流程”。

## 决策

### 1. 不可变 release + current 软链

```
/opt/micro-platform/
  releases/<version>/
  current -> releases/<version>
  conf/ data/ logs/ backup/ run/
```

- release 目录只读语义，升级只切换软链，便于原子回滚。
- 配置与上传目录不在 release 内，避免升级覆盖数据。
- 保留当前 + 最近两个 release；预升级备份不自动清理。

### 2. 交付主路径：宿主机 systemd + Nginx

- 发布包内含 systemd unit 与 Nginx 模板；安装脚本按 `--prefix` 替换路径。
- 生产使用 `prod` profile，数据库/Redis/上传目录全部来自环境文件，禁止明文密码入库。
- Docker 镜像继续用于评测/离线场景，不作为本版本生产前端方案。

### 3. 升级必须“先备份，再切换，失败恢复”

- `upgrade.sh` 在切换前调用 `backup.sh`；备份失败直接中止。
- 新版本健康/版本校验失败：切回旧 release、重启、默认 `restore.sh --drop` 恢复数据库。
- 默认恢复数据库，因为 Flyway 迁移可能不可逆；代价是升级窗口内新写入数据会丢失，必须在维护窗口执行。
- 提供 `--no-db-rollback` 供明确接受“程序回滚但数据库保留”的场景。

### 4. 健康/版本是交付契约

- `/actuator/health` 与 `/actuator/info` 匿名只读；info 仅含版本/构建时间。
- `healthcheck.sh` 同时校验 UP 与 `build.version`，安装/升级/CI 复用。

### 5. 旧脚本归档而非继续维护

根目录的多服务/Nacos/K8s 启动脚本与 v1 模块化单体方向冲突，归档到 `attic/phase11-legacy-deploy/`，避免新用户误用。

## 后果

- 交付物从“jar + 文档”变成“可校验、可安装、可升级的发布包”。
- systemd/Nginx 的最终加载仍需 Linux VM 验收；macOS 只验证 process 模式与脚本语义。
- 单机锁不支持多实例滚动升级；后续需要共享锁/编排时再扩展。
- License、SSO、在线升级器不在本 ADR 范围。

## 备选方案

- **直接覆盖 `/opt/app.jar`**：简单但无法原子回滚，否决。
- **K8s/Helm 交付**：与私有化单机客户和当前团队能力不匹配，推迟。
- **只提供 Docker compose**：客户环境/离线镜像差异大，且当前前端镜像仍是 dev server，否决为主路径。
