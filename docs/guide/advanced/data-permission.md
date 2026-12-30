# 数据权限

> **实现状态**：行级数据权限已接入 MyBatis-Plus 查询链路，但**只有标注了
> `@DataScope` 的 Service 方法生效**。目前接入的是维修工单列表
> （`MaintWorkOrderServiceImpl.selectWorkOrderPage`）、详情
> （`getVisibleWorkOrder`）与统计（`stats`，`menuId = 3000`），以及用户读接口
> （列表 `selectUserPage`、详情 `getVisibleUser` / `getVisibleUserDetail`、
> `getUserRoles`、`getUserStats`、`exportUser`）和角色用户列表/统计
> （`getRoleUsers`、`getRoleStats`、`getRoleUserCount`、`selectRolePage`，
> `menuId = 6301`），以及部门用户统计（`getDeptStats`、`getDeptUserCount`、
> `getDeptWithChildrenUserCount`，`menuId = 6301`），以及首页和岗位统计中的用户
> 聚合（`SysIndexServiceImpl.getStatistics`、`getUserDistribution`、
> `getDeptUserDistribution`、`SysPostServiceImpl.getPostStats`，`menuId = 6301`）。
> 它不自动保护所有接口，也不代表列级/字段级权限已实现；未覆盖的接口仍须依赖
> 各自的业务权限校验。

## 当前生效范围

- 维修工单列表、详情与统计：`@DataScope(type = "maint_work_order", menuId = 3000L)`；
  详情与统计在行级规则之外还复用 `WorkOrderAccess` 的本人报修/被指派可见性条件。
- 用户读接口：`@DataScope(type = "sys_user", menuId = 6301L)` 应用于
  `SysUserServiceImpl.selectUserPage`、`getVisibleUser`、`getVisibleUserDetail`、
  `getUserRoles`、`getUserStats` 和 `exportUser`。用户仍须先有 `system:user:query`
  的业务权限；在其上再叠加 `sys_user` 表的行级规则（例如按 `dept_id` 或 `user_id`
  限制）。列表、单条详情、角色、统计聚合（无参数与指定 `userId`）和导出使用同一范围；
  超出范围的行与不存在用户一样返回 404。无匹配规则时查询结果与未启用数据权限前一致。
  个人中心的 `GET /system/user/detail` 读取当前登录人，仍调用不带范围注解的
  `getUserDetail`，不受此规则影响。
  用户导出的部门筛选与列表一致；导出对象使用 `SysUserExportDTO` 白名单列，绝不写出
  `password` 哈希、登录 IP 或密码更新时间。列的可见性仍应与 `system:user:query`
  权限及 `sys_user` 行级规则一起评估。
- 角色用户接口：`GET /system/role/users/{roleId}`、role stats 的 `userCount` 与角色
  列表中的用户数量使用 `@DataScope(type = "sys_user", menuId = 6301L)`；查询先以
  `sys_user` 为外层表取出该角色的 user_id 集合，再应用用户的 `sys_user` 行级规则。
  因此只有 `system:role:query` 权限的角色不能借该接口绕过用户数据范围；管理员无匹配
  规则时仍不受限。
- 部门用户统计：`SysDeptServiceImpl.getDeptStats`、`getDeptUserCount`、
  `getDeptWithChildrenUserCount` 共享 `@DataScope(type = "sys_user", menuId = 6301L)`。
  指定部门的 `userCount`、`userCountWithChildren`、无参统计的 `totalUserCount`
  以及 `deptStats` 内各级用户数量都受 `sys_user` 行级规则过滤；只有
  `system:dept:query` 权限不能绕过用户数据范围。
- 首页与岗位聚合：`SysIndexServiceImpl.getStatistics`（`userCount`、
  `activeUserCount`）、`getUserDistribution`（性别、状态、部门分布）、
  `getDeptUserDistribution` 和 `SysPostServiceImpl.getPostStats`
  （`totalUserWithPost`）应用 `@DataScope(type = "sys_user", menuId = 6301L)`。
  `/system/index/statistics` 仍只要求登录（其 dashboard 调用需要保持对普通角色可用），
  `/system/index/userDistribution`、`/system/index/deptDistribution` 仍要求
  `system:index:query`，`/system/post/stats` 仍要求 `system:post:query`；
  数据范围不会放宽这些业务权限检查。
- 在原有 `WorkOrderAccess.applyVisibility` 的可见性条件之上，再追加
  `sys_data_permission_rule` 中匹配当前用户角色、菜单和表的行级条件。两者是叠加关系。
- 只改写目标表的 SELECT（包括分页 count）；不改变其他表，也不改变写操作。
- `permission_type = 1` 的行级规则参与过滤；列级（2）、字段级（3）规则
  （`allowed_columns`、`denied_columns`、`data_filter`）**当前不会执行**。

## 注解用法

```java
@Service
public class MaintWorkOrderServiceImpl {

    @DataScope(type = "maint_work_order", menuId = 3000L)
    public Page<MaintWorkOrder> selectWorkOrderPage(
            MaintWorkOrder query, Integer pageNum, Integer pageSize) {
        // MyBatis-Plus 查询会自动经过数据权限插件
    }
}
```

- `type`：真实 SQL 表名，必须与实际表名一致（忽略大小写）；不能再用旧的别名写法。
- 表名匹配会先去掉首尾空白；`SYS_USER`、`sys_user` 与 `" sys_user "` 等价。
- `menuId`：真实的 `sys_menu.menu_id`，用于按“角色 + 菜单”查找规则，不能是占位值。
- 两个属性都必须显式配置；缺少时切面抛出 `IllegalStateException`，而不是静默放行。
- 注解必须放在 Service 方法上。只对经过 MyBatis-Plus 拦截器的查询生效，不会改写任意
  手写 SQL 或非 MyBatis-Plus 访问。
- 新接入一个列表前，需要显式指定该业务列表对应的菜单 ID，确认菜单归属后再开启过滤。

## 规则存储与匹配

规则存放在 `sys_data_permission_rule`，由 `SysDataPermissionRuleMapper.selectByRoleAndMenu`
按 `role_id`、`menu_id`、`status = 1`、`deleted = 0` 查询。一条可用规则还需要满足：

1. `permission_type` 为 `1`（或历史数据未填时的兼容缺省）；
2. `rule_expression` 非空；
3. `table_name` 与 `@DataScope.type` 一致（规则未填表名时兼容旧数据）；
4. 规则表达式能通过 JSqlParser 严格解析。

**`rule_expression` 是原始 SQL 谓词，不是 SpEL。** 例如：

```sql
assignee_id = 9001 OR reporter_id = 9001
dept_id IN (1, 2)
```

它必须由具有数据权限管理权限的可信配置写入，**不得拼接用户输入**。字段注释里的
“SpEL”是旧设计遗留；`evaluateSpelExpression` 目前只是独立的受限评估工具，并不参与这里
的行级 SQL 执行。`PaginationInnerInterceptor` 位于数据权限插件之后，因此 count 和列表
查询使用同一份条件。

## 执行语义

1. `DataScopeAspect` 在带 `@DataScope` 的方法执行前，实时从数据库读取当前用户启用的
   角色（`status=1 AND deleted=0`）与菜单；不使用登录时写入 `LoginUser` 的角色快照，
   因此角色停用/恢复后旧会话立即生效。
2. 已登录用户没有角色：抛出业务异常（`code=403`，`当前用户没有角色，无法访问数据`），
   **拒绝访问**，不会视为“全部数据”，也不会把 `1 = 0` 拼入 SQL（会被 Druid Wall 拦截）。
3. 每个角色分别读取规则并用 `generateSqlWhereCondition` 生成该角色的条件；同一角色内
   多条规则以 `AND` 连接。不同角色的条件用 `OR` 取并集，因为多角色权限应更宽松。
4. 当前用户所有角色都没有可用规则时不追加条件（保留原有业务可见性过滤）；已有角色
   有规则时，只对规则命中的行放行。
5. 条件按目标表名存入当前线程的 `DataScopeContext` 栈，执行完在 `finally` 中弹出，
   不会泄漏到同线程的下一次查询或嵌套调用的外层。
6. `DataPermissionSqlHandler` 用 `CCJSqlParserUtil.parseCondExpression(condition, false)`
   严格解析表达式（不接受只解析出前缀的残缺表达式），外层加括号后交给
   `DataPermissionInterceptor`，与原有 WHERE 以 `AND` 合并。
7. 表达式解析失败会抛出 `IllegalStateException` 并中止查询，不会退化为“无过滤条件”的
   查询。没有登录上下文的内部调用直接放行；HTTP 入口仍由 Sa-Token 鉴权保护。

## 管理入口

管理员可在「系统管理 → 数据权限」页面查看、筛选、新增、修改和删除规则。页面入口与
按钮使用 V19 提供的 `system:data-permission:query/add/edit/remove` 权限，默认不授予
普通角色。管理接口为：

- `GET /system/data-permission/rules/page`：分页查询，可同时返回停用规则；
- `POST /system/data-permission/rules`：新增规则；
- `PUT /system/data-permission/rules`：修改规则；
- `DELETE /system/data-permission/rules/{ruleId}`：删除规则。

写入只接受 `permission_type = 1` 的行级规则，并校验角色、菜单、表名及表达式；
`rule_expression` 必须能被 JSqlParser 完整解析，且不能带 SQL 注释或分隔符。列级和
字段级类型尚未执行，因此管理接口会拒绝这两类配置。保存后的规则没有额外缓存，运行时
按角色、菜单和表名直接查询启用规则；规则变更审计策略仍待完善。

## 配置示例

以下 SQL 仅用于说明字段含义，实际配置应通过上述管理接口/页面写入：

```sql
INSERT INTO sys_data_permission_rule
  (id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted)
VALUES
  (990000000038001, 11, 3000, 'maint_work_order', 1,
   'assignee_id = 9001 OR reporter_id = 9001', 1, 0);
```

停用规则应将 `status` 设为 `0`（或逻辑删除 `deleted = 1`）。规则管理接口用于读取、评估
和配置规则，它们本身不是过滤触发点；真正的过滤只在带 `@DataScope` 的业务查询上发生。

## 测试与边界

- `DataScopeAspectTest`：登录上下文、角色并集（OR）、同角色规则（AND）、空角色拒绝、
  嵌套上下文清理、缺少注解属性时报错。
- `DataPermissionSqlHandlerTest`：目标表匹配、括号优先级、严格解析失败关闭、不泄漏到
  其他表。
- `AuthWorkOrderApiTest`：通过真实 MySQL/Redis 容器验证角色 11 添加规则后维修工单列表
  被过滤、移除规则后恢复，并验证管理员和原业务可见性条件不受破坏。另验证临时授予
  `system:user:query` 菜单 6301 的技师角色：`user_id = 1` 规则只返回该用户，管理员
  无匹配规则时仍不受限，移除规则后用户列表恢复；同一规则还会让超出范围的
  `/system/user/{id}`、`detail/{id}`、`roles/{id}`、`stats?userId` 返回 404，无参
  stats 的 `totalUserCount=1`，导出的 xlsx 只有 1 个数据行，个人中心资料接口仍可用。
  另有 `roleUserListHonorsUserDataScope` 验证角色用户列表与 role stats `userCount`
  在用户行级规则下只返回范围内用户，管理员不受限，删除规则后恢复。
- `departmentUserCountsRespectUserDataScope` 验证根/子部门计数、stats 的
  `userCount` / `userCountWithChildren` 和无参 `totalUserCount` 均应用
  `sys_user` 行级规则；管理员不受限，移除规则后恢复。
- 仍未实现：列级/字段级过滤、其余业务查询绑定、规则变更缓存与审计策略。
- 旧文档中的 `deptAlias`/`userAlias`、`PUT /system/role/dataScope` 和“自动按部门范围追加”
  属于未实现的目标设计，当前代码中不存在这些行为。

服务层权限兜底（例如 `/system/todo/attachment/list` 没有 `@SaCheckPermission`，由
`SecurityUtil.hasPermission("system:todo:query")` 判断本人或管理权限）同样必须实时读取
Sa-Token 权限：`SecurityUtil.hasPermission` / `hasAnyPermission` 委托 `StpUtil.hasPermission`
查询数据库，不读取 `LoginUser.permissions` 登录快照。角色或菜单停用后，依赖该兜底的
待办附件、评论、标签接口会对已登录 token 立即返回 403。
