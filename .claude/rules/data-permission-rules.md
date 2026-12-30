# 数据权限规则设计文档

## 概述
本文档定义了数据权限规则的设计和实现规范，用于实现细粒度的数据访问控制。

## 规则类型
1. **行级权限**：控制用户能够查看的记录范围
2. **列级权限**：控制用户能够访问的字段范围
3. **字段级权限**：控制用户对特定字段的读写权限

## 规则表达式
使用SpEL（Spring Expression Language）语法定义规则表达式：
- `#userId` - 当前用户ID
- `#roleIds` - 用户角色ID列表
- `#deptId` - 用户部门ID
- `#request` - 请求对象

## 示例规则
```spel
// 只能查看自己部门的数据
#deptId == #request.deptId

// 管理员可以查看所有数据
#roleIds.contains(1L)

// 只能查看自己的数据
#userId == #request.createBy
```

## 权限控制流程
1. 用户发起请求
2. 系统获取用户权限信息
3. 根据规则表达式生成SQL过滤条件
4. 执行查询并返回结果

## 数据库表结构
```sql
CREATE TABLE sys_data_permission_rule (
    id BIGINT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    table_name VARCHAR(100) NOT NULL,
    permission_type INT NOT NULL,
    rule_expression TEXT NOT NULL,
    allowed_columns TEXT,
    denied_columns TEXT,
    data_filter TEXT,
    status INT DEFAULT 1,
    remark TEXT,
    create_by BIGINT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by BIGINT,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);
```

## 实现要求
- 支持动态规则表达式解析
- 支持多条件组合规则
- 支持规则缓存以提高性能
- 提供规则测试功能