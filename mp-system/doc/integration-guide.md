# 数据权限规则系统集成指南

## 1. 概述

本文档详细说明了如何将数据权限规则系统集成到现有的微服务架构中，包括API调用、配置要求和最佳实践。

## 2. 集成方式

### 2.1 API集成
数据权限规则系统提供RESTful API接口，支持标准HTTP请求：

```http
POST /system/data-permission-rule/test
Content-Type: application/json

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

### 2.2 SDK集成（可选）
提供Java SDK便于在应用中直接调用：

```java
DataPermissionService service = new DataPermissionServiceImpl();
TestDataPermissionRuleResponse response = service.testRule(expression, contextVariables);
```

## 3. 配置要求

### 3.1 网络配置
- 确保微服务能够访问数据权限规则系统
- 配置防火墙允许相关端口通信
- 设置适当的超时时间

### 3.2 认证配置
```yaml
# 安全配置示例
security:
  oauth2:
    client-id: your-client-id
    client-secret: your-client-secret
    access-token-uri: http://auth-server/oauth/token
```

### 3.3 数据库配置
```yaml
spring:
  datasource:
    url: jdbc:mysql://permission-db:3306/data_permission_db
    username: permission_user
    password: secure_password
    driver-class-name: com.mysql.cj.jdbc.Driver
```

## 4. 集成流程

### 4.1 规则获取
```java
// 获取用户权限规则
List<SysDataPermissionRule> rules = dataPermissionRuleService.selectByRoleId(userId);
```

### 4.2 数据过滤
```java
// 应用权限规则过滤数据
for (SysDataPermissionRule rule : rules) {
    if (rule.getPermissionType() == 1) { // 行级权限
        // 应用行级过滤条件
        String filterCondition = rule.getRuleExpression();
        // 执行过滤逻辑
    }
}
```

### 4.3 权限验证
```java
// 验证用户是否有权限访问特定数据
boolean hasPermission = dataPermissionService.checkPermission(userId, tableName, condition);
```

## 5. 最佳实践

### 5.1 性能优化
- 合理使用缓存机制
- 避免复杂嵌套表达式
- 定期清理无效规则

### 5.2 安全建议
- 所有表达式必须经过验证
- 使用参数化查询防止SQL注入
- 实施适当的访问控制

### 5.3 监控告警
```yaml
monitoring:
  rules:
    - name: "权限规则执行时间"
      threshold: 1000 # 毫秒
      alert: true
    - name: "缓存未命中率"
      threshold: 0.1
      alert: true
```

## 6. 错误处理

### 6.1 常见错误码
| 错误码 | 说明 |
|--------|------|
| 400 | 请求参数错误 |
| 401 | 未授权访问 |
| 403 | 权限不足 |
| 500 | 系统内部错误 |

### 6.2 错误处理示例
```java
try {
    TestDataPermissionRuleResponse response = dataPermissionService.testRule(expression, context);
    if (!response.getPassed()) {
        // 处理测试失败
        logger.warn("权限规则测试失败: {}", response.getMessage());
    }
} catch (Exception e) {
    // 处理系统异常
    logger.error("权限验证异常", e);
}
```

## 7. 部署集成

### 7.1 Docker部署
```dockerfile
FROM openjdk:8-jre-alpine
COPY target/data-permission-service.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### 7.2 Kubernetes部署
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: data-permission-deployment
spec:
  replicas: 2
  selector:
    matchLabels:
      app: data-permission
  template:
    metadata:
      labels:
        app: data-permission
    spec:
      containers:
      - name: data-permission
        image: data-permission-service:latest
        ports:
        - containerPort: 8080
```

## 8. 测试指南

### 8.1 单元测试
```java
@Test
public void testRuleValidation() {
    String expression = "#userId == 1";
    ExpressionValidationResponse response = service.validateExpression(expression, null);
    assertTrue(response.isValid());
}
```

### 8.2 集成测试
```java
@Test
public void testPermissionCheck() {
    // 模拟用户请求
    boolean result = permissionService.checkPermission(1L, "users", "#userId == 1");
    assertTrue(result);
}
```

## 9. 监控指标

### 9.1 关键指标
- 权限规则执行时间
- 缓存命中率
- 表达式验证成功率
- 请求响应时间

### 9.2 告警配置
```yaml
alert:
  rules:
    - name: "权限验证失败"
      condition: "count > 10 in last 5 minutes"
      action: "email,slack"
    - name: "系统负载过高"
      condition: "cpu > 80% in last 10 minutes"
      action: "email"
```

## 10. 版本兼容性

### 10.1 API版本
- v1.0：基础权限控制功能
- v1.1：增强的表达式支持
- v1.2：性能优化和安全加固

### 10.2 向后兼容
系统保证向后兼容性，升级时不会影响现有功能。

## 11. 故障排除

### 11.1 常见问题
1. **连接超时**：检查网络连通性和配置
2. **权限验证失败**：检查规则配置和表达式语法
3. **性能下降**：优化缓存策略和数据库索引

### 11.2 调试工具
- 提供详细的日志输出
- 内置表达式调试器
- 性能监控面板

## 12. 支持与维护

### 12.1 技术支持
- 官方文档和API参考
- GitHub Issues支持
- 企业级技术支持服务

### 12.2 维护计划
- 定期安全更新
- 性能优化版本发布
- 新功能特性开发

## 13. 未来规划

### 13.1 功能扩展
- 支持更多表达式语法
- 增强的权限管理界面
- 更智能的规则推荐系统

### 13.2 性能提升
- 分布式缓存支持
- 更高效的查询算法
- 实时权限计算优化

通过以上集成指南，可以快速将数据权限规则系统集成到现有的微服务架构中，实现安全可靠的数据访问控制。