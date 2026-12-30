# 数据权限规则系统文档

## 1. 系统概述

数据权限规则系统是微服务架构中的核心安全组件，用于实现细粒度的数据访问控制。通过配置不同的权限规则，可以精确控制用户对数据的访问权限，确保数据安全。

## 2. 文档目录

### 2.1 使用文档
- [数据权限规则使用指南](data-permission-rule-guide.md)
- [数据权限规则API文档](data-permission-rule-api.md)
- [数据权限规则使用示例](data-permission-rule-example.md)

### 2.2 配置文档
- [数据权限规则配置说明](data-permission-rule-config.md)
- [系统集成指南](integration-guide.md)

### 2.3 开发文档
- [开发规范](development-guide.md)
- [测试指南](test-guide.md)
- [部署文档](deployment-guide.md)

## 3. 系统特性

### 3.1 核心功能
- 多维度权限控制（行级、列级、字段级）
- SpEL表达式引擎支持
- 在线规则测试验证
- 智能缓存优化机制
- 安全防护机制

### 3.2 技术特性
- 基于Spring Boot的微服务架构
- RESTful API接口设计
- 支持前后端分离开发
- 模块化设计，易于扩展

## 4. 快速开始

### 4.1 环境要求
- Java 8+
- MySQL 5.7+
- Maven 3.6+
- Node.js 12+

### 4.2 部署步骤
```bash
# 克隆项目
git clone https://github.com/your-repo/data-permission-system.git
cd data-permission-system

# 编译后端服务
mvn clean package -DskipTests

# 启动服务
java -jar target/data-permission-service.jar
```

## 5. 系统架构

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

## 6. API参考

### 6.1 主要接口
- `POST /system/data-permission-rule/test` - 测试规则
- `POST /system/data-permission-rule/validate` - 验证表达式
- `GET /system/data-permission-rule/list` - 获取规则列表
- `POST /system/data-permission-rule/save` - 保存规则
- `DELETE /system/data-permission-rule/delete` - 删除规则

### 6.2 请求参数格式
```json
{
  "expression": "SpEL表达式",
  "contextVariables": {
    "变量名": "变量值"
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

## 9. 贡献指南

欢迎提交Issue和Pull Request来改进系统功能。

## 10. 许可证

MIT License

## 11. 联系方式

如有问题，请联系：developer@example.com