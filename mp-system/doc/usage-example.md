# 数据权限规则系统使用示例

## 1. 场景描述

假设我们有一个用户管理系统，需要实现以下权限控制：
- 管理员可以查看所有用户信息
- 普通用户只能查看自己的信息
- 部门经理可以看到自己部门的所有用户

## 2. 规则配置

### 2.1 管理员角色规则
```sql
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    1, 1001, 'users', 1,
    '#userId == 1', 1, '管理员角色，可查看所有用户'
);
```

### 2.2 普通用户规则
```sql
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    2, 1001, 'users', 1,
    '#userId == #request.userId', 1, '普通用户，只能查看自己的信息'
);
```

### 2.3 部门经理规则
```sql
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    3, 1001, 'users', 1,
    '#deptId in #user.getSubDeptIds()', 1, '部门经理，可查看下属部门用户'
);
```

## 3. 表达式测试

### 3.1 测试管理员规则
```json
{
  "expression": "#userId == 1",
  "contextVariables": {
    "userId": 1
  }
}
```
**测试结果**: 测试通过

### 3.2 测试普通用户规则
```json
{
  "expression": "#userId == #request.userId",
  "contextVariables": {
    "userId": 1,
    "request": {
      "userId": 1
    }
  }
}
```
**测试结果**: 测试通过

### 3.3 测试部门经理规则
```json
{
  "expression": "#deptId in #user.getSubDeptIds()",
  "contextVariables": {
    "deptId": 2,
    "user": {
      "subDeptIds": [1, 2, 3]
    }
  }
}
```
**测试结果**: 测试通过

## 4. 实际应用代码示例

### 4.1 权限检查服务
```java
@Service
public class UserPermissionService {
    
    @Autowired
    private DataPermissionRuleService dataPermissionRuleService;
    
    public boolean canAccessUser(Long userId, Long targetUserId) {
        // 获取用户的角色权限规则
        List<SysDataPermissionRule> rules = 
            dataPermissionRuleService.selectByRoleId(userId);
        
        // 验证是否有权限访问目标用户
        for (SysDataPermissionRule rule : rules) {
            if (rule.getTableName().equals("users")) {
                // 使用规则表达式进行验证
                Map<String, Object> context = new HashMap<>();
                context.put("userId", userId);
                context.put("targetUserId", targetUserId);
                
                TestDataPermissionRuleResponse response = 
                    dataPermissionRuleService.testRule(
                        rule.getRuleExpression(), 
                        context
                    );
                    
                if (response.getPassed()) {
                    return true;
                }
            }
        }
        
        return false;
    }
}
```

### 4.2 数据查询过滤
```java
@Service
public class UserService {
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private DataPermissionRuleService dataPermissionRuleService;
    
    public List<User> getUsersByRole(Long roleId) {
        // 获取权限规则
        List<SysDataPermissionRule> rules = 
            dataPermissionRuleService.selectByRoleId(roleId);
        
        // 构建查询条件
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        
        for (SysDataPermissionRule rule : rules) {
            if (rule.getTableName().equals("users") && 
                rule.getPermissionType() == 1) { // 行级权限
                
                // 这里可以将规则表达式转换为实际的查询条件
                String expression = rule.getRuleExpression();
                // 根据表达式构建具体的查询条件...
            }
        }
        
        return userMapper.selectList(wrapper);
    }
}
```

## 5. API调用示例

### 5.1 测试规则API
```bash
curl -X POST http://localhost:8080/system/data-permission-rule/test \
  -H "Content-Type: application/json" \
  -d '{
    "expression": "#userId == 1 && #deptId == #request.deptId",
    "contextVariables": {
      "userId": 1,
      "deptId": 2,
      "request": {
        "deptId": 2
      }
    }
  }'
```

### 5.2 验证表达式API
```bash
curl -X POST http://localhost:8080/system/data-permission-rule/validate-expression \
  -H "Content-Type: application/json" \
  -d '{
    "expression": "#userId == 1 && #deptId == #request.deptId",
    "contextVariables": {}
  }'
```

## 6. 监控和日志

### 6.1 权限验证日志
```
2023-01-01 10:00:00 INFO  PermissionService - User 1 trying to access user 5
2023-01-01 10:00:00 DEBUG PermissionService - Applying rule: #userId == 1
2023-01-01 10:00:00 INFO  PermissionService - Access granted for user 1 to user 5
```

### 6.2 性能监控指标
```json
{
  "rule_execution_time": {
    "avg": 15,
    "max": 45,
    "min": 2
  },
  "cache_hit_rate": 0.95,
  "validation_success_rate": 0.99
}
```

## 7. 总结

通过以上示例可以看出，数据权限规则系统能够：
- 灵活配置不同角色的访问权限
- 支持复杂的表达式逻辑
- 提供完整的测试验证机制
- 实现安全可靠的数据访问控制

这种基于规则的权限控制系统具有高度的可扩展性和维护性，能够适应各种复杂的企业级应用场景。