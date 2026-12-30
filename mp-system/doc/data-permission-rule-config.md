# 数据权限规则配置说明

## 1. 概述

本配置文档详细说明了数据权限规则系统的所有配置项，包括数据库配置、缓存配置和安全配置等。

## 2. 数据库配置

### 2.1 表结构说明

#### sys_data_permission_rule 表
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 规则ID |
| role_id | BIGINT | 角色ID |
| menu_id | BIGINT | 菜单ID |
| table_name | VARCHAR(100) | 表名 |
| permission_type | INT | 权限类型 (1-行级权限, 2-列级权限, 3-字段级权限) |
| rule_expression | TEXT | 规则表达式（SpEL） |
| allowed_columns | VARCHAR(500) | 允许访问的字段 |
| denied_columns | VARCHAR(500) | 禁止访问的字段 |
| data_filter | TEXT | 数据过滤条件 |
| status | INT | 状态 (0:停用 1:启用) |
| remark | VARCHAR(500) | 备注 |
| create_by | BIGINT | 创建者ID |
| create_time | DATETIME | 创建时间 |
| update_by | BIGINT | 更新者ID |
| update_time | DATETIME | 更新时间 |
| deleted | INT | 删除标志 (0:正常 1:删除) |

### 2.2 索引配置

```sql
-- 角色索引
CREATE INDEX idx_role_id ON sys_data_permission_rule(role_id);

-- 表名索引
CREATE INDEX idx_table_name ON sys_data_permission_rule(table_name);

-- 状态索引
CREATE INDEX idx_status ON sys_data_permission_rule(status);

-- 菜单索引
CREATE INDEX idx_menu_id ON sys_data_permission_rule(menu_id);
```

## 3. 缓存配置

### 3.1 缓存策略
- 规则缓存：角色ID作为key，规则列表作为value
- 缓存过期时间：默认30分钟
- 缓存刷新：规则变更时自动刷新

### 3.2 缓存配置项
```yaml
# 缓存配置
data-permission:
  cache:
    enabled: true
    expire-time: 1800
    max-size: 1000
```

## 4. 安全配置

### 4.1 表达式安全检查
- 禁止JavaScript函数调用
- 禁止SQL注入关键字
- 长度限制：1000字符
- 括号匹配检查

### 4.2 访问控制
- 只有管理员可以创建和修改规则
- 规则必须经过验证才能启用
- 支持规则测试功能

## 5. 系统配置

### 5.1 配置文件示例
```yaml
# 数据权限配置
data-permission:
  # 是否启用数据权限
  enabled: true
  
  # 安全检查
  security:
    # 是否启用表达式安全检查
    check-expression: true
    
    # 允许的字符集
    allowed-chars: "a-zA-Z0-9_\\(\\)\\[\\]\\{\\}\\.\\s\\<\\>\\=\\!\\&\\|\\+\\-\\*\\/\\%"
    
    # 禁止的关键字
    forbidden-keywords:
      - javascript:
      - eval
      - setTimeout
      - setInterval
      - new Function
      
    # SQL注入关键字
    sql-injection-keywords:
      - select
      - insert
      - update
      - delete
      - drop
      - create
      - alter
```

### 5.2 环境配置
```bash
# 开发环境
DATA_PERMISSION_ENABLED=true
DATA_PERMISSION_CACHE_EXPIRE=1800

# 生产环境
DATA_PERMISSION_ENABLED=true
DATA_PERMISSION_CACHE_EXPIRE=3600
```

## 6. API配置

### 6.1 请求参数验证
```json
{
  "expression": {
    "required": true,
    "type": "string",
    "max_length": 1000,
    "pattern": "^[a-zA-Z0-9_\\(\\[\\{\\.\\s\\<\\>\\=\\!\\&\\|\\+\\-\\*\\/\\%]+$"
  },
  "contextVariables": {
    "type": "object",
    "required": false
  }
}
```

### 6.2 响应格式
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "valid": true,
    "message": "表达式语法正确",
    "error": null
  }
}
```

## 7. 监控配置

### 7.1 性能监控
- 规则执行时间监控
- 缓存命中率统计
- 表达式验证耗时统计

### 7.2 安全监控
- 异常表达式记录
- 安全检查失败统计
- 访问权限日志

## 8. 部署配置

### 8.1 服务启动参数
```bash
java -jar data-permission-service.jar \
  --data.permission.enabled=true \
  --data.permission.cache.expire=1800 \
  --data.permission.security.check-expression=true
```

### 8.2 系统要求
- Java 8+
- MySQL 5.7+
- Redis (可选，用于缓存)
- 最小内存：2G

## 9. 维护指南

### 9.1 日常维护
1. 定期检查权限规则的有效性
2. 监控系统性能指标
3. 备份重要的权限配置

### 9.2 故障处理
- 表达式验证失败时的处理流程
- 缓存异常时的降级策略
- 数据库连接异常的恢复机制

## 10. 版本说明

### 10.1 版本历史
- v1.0.0: 初始版本，支持基本权限控制
- v1.1.0: 增加表达式验证功能
- v1.2.0: 支持缓存优化和性能提升

### 10.2 升级说明
升级时需要：
1. 备份现有规则数据
2. 检查新版本的配置要求
3. 测试所有权限规则的兼容性