# 项目开发规范

本文档定义了 Micro Platform 项目的开发规范，所有贡献者应遵循这些规范以保证代码质量和一致性。

---

## 1. 代码规范

### 1.1 Java 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 类名 | 大驼峰命名 | `UserController`, `SysUserService` |
| 接口名 | 大驼峰命名，I 前缀 | `ISysUserService` |
| 方法名 | 小驼峰命名 | `getUserById`, `createUser` |
| 变量名 | 小驼峰命名 | `userName`, `orderList` |
| 常量名 | 全大写，下划线分隔 | `MAX_RETRY_COUNT`, `DEFAULT_PAGE_SIZE` |
| 包名 | 全小写，点号分隔 | `com.micro.platform.system.controller` |

### 1.2 代码格式

```java
// 类定义
public class UserService {

    // 常量定义
    private static final int MAX_RETRY_COUNT = 5;

    // 静态变量
    private static volatile ServiceInstance instance;

    // 实例变量
    private Long userId;
    private String userName;

    // 构造方法
    public UserService() {
        super();
    }

    // Getter/Setter
    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    // 业务方法
    public User getUserById(Long id) {
        // 方法实现
    }

    // 私有方法
    private void validateUser(User user) {
        // 方法实现
    }
}
```

### 1.3 注释规范

```java
/**
 * 用户服务类
 * <p>
 * 提供用户相关的 CRUD 操作和权限验证功能
 * </p>
 *
 * @author Micro Platform
 * @since 1.0.0
 */
@Service
public class UserService {

    /**
     * 根据 ID 获取用户信息
     *
     * @param id 用户 ID
     * @return 用户实体
     * @throws BusinessException 用户不存在时抛出
     */
    public User getUserById(Long id) {
        // ...
    }
}
```

---

## 2. 分层规范

### 2.1 项目分层

```
com.micro.platform.system/
├── controller/        # 控制层
│   └── UserController.java
├── service/           # 服务层接口
│   ├── ISysUserService.java
│   └── ...
├── service/impl/      # 服务层实现
│   └── SysUserServiceImpl.java
├── mapper/            # 数据访问层
│   └── SysUserMapper.java
├── entity/            # 实体类
│   └── SysUser.java
├── vo/                # 视图对象
│   ├── UserVO.java
│   └── UserDTO.java
└── query/             # 查询对象
    └── UserQuery.java
```

### 2.2 各层职责

| 层次 | 职责 | 命名规范 |
|------|------|----------|
| Controller | 接收请求，参数验证，调用 Service | `XxxController` |
| Service | 业务逻辑，事务控制 | `IXxxService`, `XxxServiceImpl` |
| Mapper | 数据库操作 | `XxxMapper` |
| Entity | 数据库实体 | `Xxx` |
| VO/DTO | 数据传输对象 | `XxxVO`, `XxxDTO` |
| Query | 查询条件封装 | `XxxQuery` |

### 2.3 Controller 规范

```java
@RestController
@RequestMapping("/system/user")
@Tag(name = "用户管理 API")
public class UserController {

    @Autowired
    private ISysUserService userService;

    @GetMapping("/list")
    @Operation(summary = "获取用户列表")
    @PreAuthorize("@ss.hasPermission('system:user:list')")
    public Result<PageResult<UserVO>> list(UserQuery query) {
        PageResult<UserVO> page = userService.page(query);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取用户详情")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }

    @PostMapping
    @Operation(summary = "新增用户")
    public Result<Void> add(@RequestBody @Validated UserAddDTO dto) {
        userService.add(dto);
        return Result.success();
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改用户")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody @Validated UserUpdateDTO dto) {
        userService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @Operation(summary = "删除用户")
    public Result<Void> delete(@PathVariable Long[] ids) {
        userService.delete(ids);
        return Result.success();
    }
}
```

---

## 3. 数据库规范

### 3.1 表命名

| 类型 | 前缀 | 示例 |
|------|------|------|
| 系统表 | sys_ | sys_user, sys_role |
| 业务表 | biz_ | biz_order, biz_product |
| 关联表 | rel_ | rel_user_role |
| 日志表 | log_ | log_operation, log_login |
| 配置表 | cfg_ | cfg_parameter |

### 3.2 字段命名

```sql
-- 主键
id BIGINT PRIMARY KEY COMMENT '主键 ID'

-- 通用字段
create_time DATETIME COMMENT '创建时间'
create_by VARCHAR(64) COMMENT '创建人'
update_time DATETIME COMMENT '更新时间'
update_by VARCHAR(64) COMMENT '更新人'
deleted TINYINT DEFAULT 0 COMMENT '删除标志（0-正常 1-删除）'
tenant_id BIGINT DEFAULT 0 COMMENT '租户 ID'

-- 业务字段
user_name VARCHAR(64) COMMENT '用户名'
nick_name VARCHAR(64) COMMENT '昵称'
user_status TINYINT DEFAULT 1 COMMENT '状态（1-正常 0-停用）'
```

### 3.3 索引规范

```sql
-- 单列索引
CREATE INDEX idx_user_name ON sys_user(user_name);

-- 联合索引（最左前缀原则）
CREATE INDEX idx_user_dept_status ON sys_user(dept_id, status, create_time);

-- 唯一索引
CREATE UNIQUE INDEX uk_user_name ON sys_user(user_name);
```

---

## 4. 接口规范

### 4.1 RESTful 风格

| 操作 | 方法 | URL | 说明 |
|------|------|-----|------|
| 查询列表 | GET | /api/resource | 获取资源列表 |
| 查询详情 | GET | /api/resource/{id} | 获取单个资源 |
| 新增 | POST | /api/resource | 创建资源 |
| 修改 | PUT | /api/resource/{id} | 更新资源 |
| 删除 | DELETE | /api/resource/{id} | 删除资源 |
| 批量删除 | DELETE | /api/resource/{ids} | 批量删除 |

### 4.2 统一响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": 1710768000000
}
```

### 4.3 错误码规范

```java
public enum ResultCode {
    SUCCESS(200, "操作成功"),

    // 客户端错误（4xx）
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权或登录过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),

    // 服务端错误（5xx）
    INTERNAL_SERVER_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务不可用");

    private final int code;
    private final String message;
}
```

---

## 5. 日志规范

### 5.1 日志级别使用

| 级别 | 使用场景 |
|------|----------|
| ERROR | 系统错误、异常堆栈 |
| WARN | 警告信息、业务异常 |
| INFO | 重要流程、关键操作 |
| DEBUG | 调试信息、详细参数 |
| TRACE | 详细跟踪、性能分析 |

### 5.2 日志格式

```java
// 正确示例
log.info("用户登录成功：userId={}, username={}, ip={}", userId, username, ip);
log.error("用户登录失败：userId={}, error={}", userId, e.getMessage(), e);

// 错误示例
log.info("用户登录成功：" + userId);  // 禁止字符串拼接
log.error("登录失败", e);  // 必须包含错误信息
```

---

## 6. 事务规范

### 6.1 事务注解使用

```java
@Service
public class UserServiceImpl implements ISysUserService {

    /**
     * 新增用户（需要事务）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(UserAddDTO dto) {
        // 检查用户名是否存在
        checkUserNameExists(dto.getUserName());

        // 保存用户
        User user = convertToEntity(dto);
        userMapper.insert(user);

        // 保存用户角色关联
        if (dto.getRoleIds() != null) {
            saveUserRoles(user.getId(), dto.getRoleIds());
        }
    }

    /**
     * 查询用户（只读事务）
     */
    @Override
    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userMapper.selectById(id);
    }
}
```

### 6.2 事务传播

| 传播行为 | 说明 | 使用场景 |
|----------|------|----------|
| REQUIRED | 如果存在事务则加入，否则新建 | 默认值，大多数场景 |
| REQUIRES_NEW | 新建事务，挂起当前事务 | 日志记录、独立操作 |
| NESTED | 嵌套事务 | 部分回滚场景 |
| NOT_SUPPORTED | 不支持事务 | 查询操作 |

---

## 7. 缓存规范

### 7.1 缓存注解使用

```java
@Service
public class UserServiceImpl implements ISysUserService {

    /**
     * 查询用户（加缓存）
     */
    @Override
    @Cacheable(value = "userCache", key = "#id", expire = 300)
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    /**
     * 更新用户（清除缓存）
     */
    @Override
    @CacheEvict(value = "userCache", key = "#user.id")
    public void update(User user) {
        userMapper.updateById(user);
    }

    /**
     * 删除用户（清除所有缓存）
     */
    @Override
    @CacheEvict(value = "userCache", allEntries = true)
    public void delete(Long[] ids) {
        userMapper.deleteBatchIds(Arrays.asList(ids));
    }
}
```

### 7.2 缓存 Key 规范

```
用户信息：user:{userId}
角色信息：role:{roleId}
菜单信息：menu:{menuId}
字典数据：dict:{dictType}
会话信息：session:{token}
```

---

## 8. 安全规范

### 8.1 密码加密

```java
// 使用 BCrypt 加密
String encodedPassword = BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));

// 验证密码
boolean matches = BCrypt.checkpw(rawPassword, encodedPassword);
```

### 8.2 权限注解

```java
@RestController
@RequestMapping("/system/user")
public class UserController {

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermission('system:user:list')")
    public Result<PageResult<UserVO>> list() {
        // ...
    }

    @PostMapping("/add")
    @PreAuthorize("@ss.hasPermission('system:user:add')")
    public Result<Void> add(@RequestBody UserAddDTO dto) {
        // ...
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermission('system:user:edit')")
    public Result<Void> update(@PathVariable Long id, @RequestBody UserUpdateDTO dto) {
        // ...
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermission('system:user:remove')")
    public Result<Void> delete(@PathVariable Long[] ids) {
        // ...
    }
}
```

---

## 9. Git 规范

### 9.1 分支管理

```
main          # 主分支（生产环境）
dev           # 开发分支
feature/*     # 功能分支
bugfix/*      # Bug 修复分支
hotfix/*      # 紧急修复分支
release/*     # 发布分支
```

### 9.2 提交信息格式

```
<type>(<scope>): <subject>

<body>

<footer>
```

### 9.3 Type 类型

| 类型 | 说明 |
|------|------|
| feat | 新功能 |
| fix | Bug 修复 |
| docs | 文档更新 |
| style | 代码格式（不影响功能） |
| refactor | 重构 |
| perf | 性能优化 |
| test | 测试相关 |
| chore | 构建/工具变动 |

### 9.4 提交示例

```bash
# 新功能
git commit -m "feat(user): 添加用户批量导入功能"

# Bug 修复
git commit -m "fix(auth): 修复 Token 过期未跳转登录页问题"

# 文档更新
git commit -m "docs: 更新 API 文档说明"

# 重构
git commit -m "refactor(system): 重构用户服务代码结构"
```

---

## 10. 前端规范

### 10.1 Vue 组件命名

```vue
<!-- 多词大驼峰命名 -->
<script setup>
// 组件名
const name = 'UserManagement'
</script>
```

### 10.2 API 调用规范

```javascript
// src/api/system/user.js
import request from '@/utils/request'

export function userList(query) {
  return request({
    url: '/system/user/list',
    method: 'get',
    params: query
  })
}

export function getUserById(id) {
  return request({
    url: `/system/user/${id}`,
    method: 'get'
  })
}
```

### 10.3 组件使用规范

```vue
<template>
  <div class="user-management">
    <el-table :data="userList" v-loading="loading">
      <el-table-column prop="userName" label="用户名" />
      <el-table-column prop="nickName" label="昵称" />
    </el-table>

    <Pagination
      v-model:total="total"
      v-model:page="pageNum"
      v-model:limit="pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { userList } from '@/api/system/user'

const loading = ref(false)
const userList = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const getList = async () => {
  loading.value = true
  try {
    const { rows, total: count } = await userList({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    userList.value = rows
    total.value = count
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getList()
})
</script>
```

---

## 相关文档

- [Java 编码规范](https://google.github.io/styleguide/javaguide.html)
- [Vue.js 风格指南](https://vuejs.org/style-guide/)
- [RESTful API 设计规范](https://restfulapi.net/)
- [Git 提交规范](https://www.conventionalcommits.org/)