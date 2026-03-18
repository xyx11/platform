# Micro Platform - 微服务开发平台

<div align="center">

[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-green.svg)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.x-blue.svg)](https://vuejs.org/)

[简介](#简介) • [特性](#特性) • [技术栈](#技术栈) • [快速开始](#快速开始) • [模块说明](#模块说明) • [文档](#文档)

</div>

---

## 简介

Micro Platform 是一个基于 **Spring Boot 3.x** + **Vue 3** 的企业级微服务开发平台，采用前后端分离架构，集成了常用的企业级功能组件，帮助开发者快速构建业务系统。

### 核心能力

- 🚀 **快速开发** - 代码生成器，根据数据库表结构自动生成 CRUD 代码
- 🔐 **权限管理** - 基于 RBAC 的权限控制，支持数据权限和多租户
- 📝 **工作流引擎** - 集成 Flowable BPMN 引擎，支持流程设计和表单配置
- 📊 **表单设计器** - 可视化表单设计，拖拽式组件配置
- 📋 **操作日志** - 完整的操作日志记录，支持查询和导出
- 🏢 **多租户支持** - 共享数据库 + 租户 ID 的数据隔离方案

---

## 特性

| 特性 | 说明 |
|------|------|
| 微服务架构 | 基于 Spring Cloud Alibaba，支持 Nacos 服务发现和配置中心 |
| 工作流引擎 | 集成 Flowable，支持 BPMN 2.0 流程定义和表单绑定 |
| 表单设计器 | 可视化表单设计，支持多种组件和校验规则 |
| 权限管理 | 菜单权限、按钮权限、数据权限、多租户隔离 |
| 代码生成 | 根据数据库表自动生成 CRUD 代码、前端页面和 API 文档 |
| 操作日志 | 基于 AOP 的操作日志记录，支持自定义操作类型 |
| 缓存管理 | 多级缓存支持，支持自定义缓存注解 |
| 限流熔断 | 支持接口限流、防重复提交 |
| 响应式设计 | 支持 PC 端和移动端，自适应不同屏幕尺寸 |

---

## 技术栈

### 后端技术

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 | 基础编程语言 |
| Spring Boot | 3.2.5 | 应用框架 |
| Spring Cloud Alibaba | Latest | 微服务架构 |
| MyBatis-Plus | Latest | ORM 框架 |
| MySQL | 8.0 | 关系型数据库 |
| Redis | 6.0 | 缓存中间件 |
| Flowable | 6.x | 工作流引擎 |
| Nacos | 2.2 | 服务发现与配置中心 |
| Sa-Token | Latest | 权限认证框架 |

### 前端技术

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.x | 渐进式 JavaScript 框架 |
| Vite | Latest | 下一代前端构建工具 |
| Element Plus | Latest | Vue 3 组件库 |
| Pinia | Latest | Vue 3 状态管理 |
| Vue Router | Latest | Vue 官方路由 |
| Axios | Latest | HTTP 客户端 |

---

## 快速开始

### 环境要求

- JDK 17+
- MySQL 8.0+
- Redis 6.0+
- Node.js 18+
- Maven 3.6+

### 1. 克隆项目

```bash
git clone https://github.com/xyx11/platform.git
cd platform
```

### 2. 数据库初始化

```bash
# 创建数据库
mysql -u root -p -e "CREATE DATABASE micro_platform DEFAULT CHARACTER SET utf8mb4;"

# 导入表结构
mysql -u root -p micro_platform < schema.sql
```

### 3. 修改配置

编辑 `mp-gateway/src/main/resources/application.yml`，配置数据库和 Redis 连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/micro_platform?useSSL=false&serverTimezone=UTC
    username: root
    password: your_password
  redis:
    host: localhost
    port: 6379
    password: your_password
```

### 4. 构建并启动后端

```bash
# 编译打包
mvn clean package -DskipTests

# 启动网关服务
java -jar mp-gateway/target/mp-gateway-1.0.0.jar

# 启动认证服务
java -jar mp-auth/target/mp-auth-1.0.0.jar

# 启动系统服务
java -jar mp-system/target/mp-system-1.0.0.jar
```

### 5. 启动前端

```bash
cd mp-vue

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 访问 http://localhost:5173
```

### 6. 默认账号

- 用户名：`admin`
- 密码：`admin123`

---

## 模块说明

```
micro-platform/
├── mp-gateway/          # 网关服务 (Spring Cloud Gateway)
├── mp-auth/             # 认证授权服务
├── mp-system/           # 系统管理服务 (用户、角色、菜单等)
├── mp-generator/        # 代码生成器
├── mp-job/              # 定时任务调度
├── mp-common/           # 公共模块
│   ├── mp-common-core/  # 核心工具类、注解、切面
│   ├── mp-common-redis/ # Redis 工具类
│   └── mp-common-security/ # 安全认证工具
├── mp-vue/              # Vue 3 前端项目
└── docs/                # VitePress 文档站点
```

### 模块详情

| 模块 | 说明 | 详细文档 |
|------|------|----------|
| mp-gateway | API 网关，负责路由转发和统一鉴权 | [文档](docs/guide/modules.md) |
| mp-auth | 用户认证授权，JWT 令牌管理 | [文档](docs/api/auth.md) |
| mp-system | 系统管理核心功能 | [查看](mp-system/README.md) |
| mp-generator | 代码生成，支持自定义模板 | [文档](docs/guide/advanced/generator.md) |
| mp-job | 定时任务调度，支持 Cron 表达式 | [文档](docs/guide/scheduled-tasks.md) |
| mp-common-core | 通用工具类、注解、切面 | [查看](mp-common/mp-common-core/README.md) |

---

## 文档

### 📚 在线文档

- [项目简介](docs/guide/introduction.md)
- [快速开始](docs/guide/quickstart.md)
- [架构设计](docs/guide/architecture.md)
- [API 文档](docs/api/overview.md)
- [工作流指南](docs/guide/workflow/overview.md)

### 📖 VitePress 文档站点

```bash
cd docs
npm install
npm run docs:dev
# 访问 http://localhost:5173
```

---

## 项目截图

### 登录页面
简洁现代的登录界面，支持验证码校验。

### 工作台
![Dashboard](docs/public/dashboard.png)

### 用户管理
可视化的用户管理界面，支持批量操作和数据导出。

### 流程设计器
![Workflow Designer](docs/public/workflow-designer.png)

### 表单设计器
![Form Designer](docs/public/form-designer.png)

---

## 贡献指南

我们欢迎任何形式的贡献！

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/amazing-feature`)
3. 提交你的修改 (`git commit -m 'Add amazing feature'`)
4. 推送到分支 (`git push origin feature/amazing-feature`)
5. 提交 Pull Request

---

## 许可证

本项目基于 [MIT License](LICENSE) 开源协议。

---

## 联系方式

- GitHub: [@xyx11](https://github.com/xyx11)
- Email: [your-email@example.com]
- 问题反馈：[Issues](https://github.com/xyx11/platform/issues)

---

<div align="center">

**Micro Platform** • 让开发更简单

如果这个项目对你有帮助，请给一个 ⭐️ Star 支持一下！

</div>