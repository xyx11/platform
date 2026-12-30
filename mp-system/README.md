# 数据权限规则系统

> **v1 变更（2026-11-28）**：`mp-system` 现在是模块化单体宿主（认证已合并）；本文描述的 data-permission v2 已停放到 `attic/`，不再参与构建。请以根目录 [README](../README.md) 和 [Phase 2](../docs/PHASE2.md) 为准。

## 1. 项目概述

数据权限规则系统是微服务架构中的核心安全组件，用于实现细粒度的数据访问控制。通过配置不同的权限规则，可以精确控制用户对数据的访问权限，确保数据安全。

## 2. 功能特性

### 2.1 核心功能
- **多维度权限控制**：支持行级、列级、字段级权限控制
- **SpEL表达式引擎**：基于Spring Expression Language的灵活表达式语法
- **规则测试验证**：提供在线表达式测试和验证功能
- **缓存优化**：智能缓存机制提升性能
- **安全防护**：多重安全检查防止恶意表达式

### 2.2 技术特性
- **微服务架构**：基于Spring Boot和Spring Cloud
- **RESTful API**：标准HTTP接口，易于集成
- **响应式设计**：支持前后端分离开发
- **可扩展性**：模块化设计，易于功能扩展

## 3. 系统架构

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   前端应用      │    │   权限服务      │    │   数据库        │
│                 │    │                 │    │                 │
│  Vue/React      │───▶│  Spring Boot    │───▶│  MySQL          │
│                 │    │                 │    │                 │
└─────────────────┘    └─────────────────┘    └─────────────────┘
                              │
                              ▼
                    ┌─────────────────┐
                    │   Redis缓存     │
                    └─────────────────┘
```

## 4. 快速开始

### 4.1 环境要求
- Java 8+
- MySQL 5.7+
- Maven 3.6+
- Node.js 12+

### 4.2 编译部署
```bash
# 克隆项目
git clone https://github.com/your-repo/data-permission-system.git
cd data-permission-system

# 编译后端服务
mvn clean package -DskipTests

# 启动服务
java -jar target/data-permission-service.jar
```

### 4.3 访问系统
- 管理后台：http://localhost:8080
- API文档：http://localhost:8080/swagger-ui.html
- 测试页面：http://localhost:8080/#/system/data-permission-rule/test

## 5. 使用说明

### 5.1 规则配置
1. 进入系统管理 → 数据权限规则 → 规则管理
2. 点击"新增"按钮创建新规则
3. 填写规则信息并保存

### 5.2 表达式语法
支持SpEL语法，包括：
- 变量引用：`#userId`, `#deptId`
- 运算符：`==`, `!=`, `<`, `>`, `&&`, `||`, `!`
- 方法调用：`#user.getName()`, `#dept.getSubDeptIds()`
- 字符串操作：`contains()`, `startsWith()`, `endsWith()`

### 5.3 测试验证
- 在测试页面输入表达式和上下文变量
- 点击"测试"或"验证"按钮
- 查看详细的测试结果和验证信息

## 6. API文档

### 6.1 基础接口
```
POST /system/data-permission-rule/test         # 测试规则
POST /system/data-permission-rule/validate     # 验证表达式
GET /system/data-permission-rule/list          # 获取规则列表
POST /system/data-permission-rule/save         # 保存规则
DELETE /system/data-permission-rule/delete     # 删除规则
```

### 6.2 请求参数示例
```json
{
  "expression": "#userId == 1 && #deptId == #request.deptId",
  "contextVariables": {
    "userId": 1,
    "deptId": 2,
    "request": {
      "deptId": 2
    }
  }
}
```

## 7. 安全特性

### 7.1 表达式安全检查
- 禁止JavaScript函数调用
- 防止SQL注入攻击
- 字符长度限制（1000字符）
- 括号匹配验证

### 7.2 访问控制
- 只有管理员角色可以配置规则
- 规则必须通过验证才能生效
- 支持规则测试功能

## 8. 性能优化

### 8.1 缓存机制
- 规则缓存：角色ID作为key
- 缓存过期时间：默认30分钟
- 自动刷新机制

### 8.2 数据库优化
- 合理的索引配置
- 查询性能监控
- 批量操作支持

## 9. 配置说明

### 9.1 应用配置
```yaml
data-permission:
  enabled: true
  cache:
    enabled: true
    expire-time: 1800
  security:
    check-expression: true
```

### 9.2 数据库配置
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/data_permission_db?useUnicode=true&characterEncoding=utf8
    username: root
    password: password
```

## 10. 开发指南

### 10.1 项目结构
```
src/
├── main/
│   ├── java/
│   │   └── com.example.permission/
│   │       ├── controller/     # 控制器层
│   │       ├── service/        # 服务层
│   │       ├── mapper/         # 数据访问层
│   │       ├── entity/         # 实体类
│   │       └── config/         # 配置类
│   └── resources/
│       ├── application.yml     # 应用配置
│       └── mapper/             # MyBatis映射文件
└── test/
    └── java/                   # 测试代码
```

### 10.2 开发规范
- 遵循Spring Boot开发规范
- 使用MyBatis进行数据访问
- 提供完整的单元测试
- 详细的文档说明

## 11. 常见问题

### 11.1 表达式验证失败
- 检查括号是否匹配
- 确保没有包含不安全的函数
- 验证表达式长度是否超过限制

### 11.2 性能问题
- 合理设计权限规则
- 定期清理无效规则
- 监控缓存命中率

## 12. 贡献指南

欢迎提交Issue和Pull Request来改进系统功能。

## 13. 许可证

MIT License

## 14. 联系方式

如有问题，请联系：developer@example.com