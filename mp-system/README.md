# MP System - 系统管理服务

`mp-system` 模块是系统的核心管理模块，提供用户、角色、菜单、部门、字典等基础管理功能。

## 目录结构

```
mp-system/
├── src/main/java/com/micro/platform/system/
│   ├── controller/
│   │   ├── SysUserController.java      # 用户管理
│   │   ├── SysRoleController.java      # 角色管理
│   │   ├── SysMenuController.java      # 菜单管理
│   │   ├── SysDeptController.java      # 部门管理
│   │   ├── SysDictController.java      # 字典管理
│   │   ├── SysNoticeController.java    # 通知管理
│   │   └── ...
│   ├── service/
│   │   ├── ISysUserService.java
│   │   ├── ISysRoleService.java
│   │   ├── ISysMenuService.java
│   │   ├── ISysDeptService.java
│   │   ├── ISysDictService.java
│   │   └── ...
│   ├── service/impl/
│   │   ├── SysUserServiceImpl.java
│   │   └── ...
│   ├── mapper/
│   │   ├── SysUserMapper.java
│   │   └── ...
│   ├── entity/
│   │   ├── SysUser.java
│   │   ├── SysRole.java
│   │   ├── SysMenu.java
│   │   ├── SysDept.java
│   │   ├── SysDictType.java
│   │   ├── SysDictData.java
│   │   └── ...
│   └── SystemApplication.java
└── src/main/resources/
    ├── application.yml
    └── mapper/
        ├── SysUserMapper.xml
        └── ...
```

## 功能模块

### 1. 用户管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 用户列表 | GET /system/user/list | 分页查询用户 |
| 用户详情 | GET /system/user/{id} | 获取用户详情 |
| 新增用户 | POST /system/user | 创建用户 |
| 修改用户 | PUT /system/user | 更新用户 |
| 删除用户 | DELETE /system/user/{ids} | 批量删除 |
| 重置密码 | PUT /system/user/resetPwd | 重置密码 |
| 导入导出 | POST/GET /system/user/import/export | Excel 导入导出 |

**实体类**: `SysUser`

```java
@Table(name = "sys_user")
public class SysUser {
    @Id
    private Long id;
    private String userName;
    private String password;
    private String nickName;
    private String email;
    private String phone;
    private String sex;
    private String avatar;
    private Long deptId;
    private String status;
    // ... getters and setters
}
```

---

### 2. 角色管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 角色列表 | GET /system/role/list | 分页查询角色 |
| 角色详情 | GET /system/role/{id} | 获取角色详情 |
| 新增角色 | POST /system/role | 创建角色 |
| 修改角色 | PUT /system/role | 更新角色 |
| 删除角色 | DELETE /system/role/{ids} | 批量删除 |
| 分配菜单 | POST /system/role/menu | 分配菜单权限 |
| 分配用户 | POST /system/role/user | 分配用户 |

**实体类**: `SysRole`

```java
@Table(name = "sys_role")
public class SysRole {
    @Id
    private Long id;
    private String roleName;
    private String roleKey;
    private Integer sort;
    private String status;
    // ... getters and setters
}
```

---

### 3. 菜单管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 菜单列表 | GET /system/menu/list | 获取菜单树 |
| 菜单详情 | GET /system/menu/{id} | 获取菜单详情 |
| 新增菜单 | POST /system/menu | 创建菜单 |
| 修改菜单 | PUT /system/menu | 更新菜单 |
| 删除菜单 | DELETE /system/menu/{id} | 删除菜单 |

**菜单类型**:
- `M` - 目录
- `C` - 菜单
- `F` - 按钮

**实体类**: `SysMenu`

```java
@Table(name = "sys_menu")
public class SysMenu {
    @Id
    private Long id;
    private Long parentId;
    private String menuName;
    private String menuType;
    private String path;
    private String component;
    private String icon;
    private Integer sort;
    private String perms;
    // ... getters and setters
}
```

---

### 4. 部门管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 部门列表 | GET /system/dept/list | 获取部门树 |
| 部门详情 | GET /system/dept/{id} | 获取部门详情 |
| 新增部门 | POST /system/dept | 创建部门 |
| 修改部门 | PUT /system/dept | 更新部门 |
| 删除部门 | DELETE /system/dept/{id} | 删除部门 |

**实体类**: `SysDept`

```java
@Table(name = "sys_dept")
public class SysDept {
    @Id
    private Long id;
    private Long parentId;
    private String deptName;
    private String ancestors;
    private Integer sort;
    private String leader;
    private String phone;
    private String email;
    // ... getters and setters
}
```

---

### 5. 字典管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 类型列表 | GET /system/dict/type/list | 字典类型列表 |
| 数据列表 | GET /system/dict/data/list | 字典数据列表 |
| 新增类型 | POST /system/dict/type | 创建字典类型 |
| 新增数据 | POST /system/dict/data | 创建字典数据 |
| 刷新缓存 | DELETE /system/dict/refreshCache | 刷新字典缓存 |

**实体类**:
- `SysDictType` - 字典类型
- `SysDictData` - 字典数据

```java
@Table(name = "sys_dict_type")
public class SysDictType {
    @Id
    private Long id;
    private String dictName;
    private String dictType;
    private Integer status;
    // ... getters and setters
}
```

---

### 6. 通知管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 通知列表 | GET /system/notice/list | 分页查询通知 |
| 通知详情 | GET /system/notice/{id} | 获取通知详情 |
| 新增通知 | POST /system/notice | 创建通知 |
| 修改通知 | PUT /system/notice | 更新通知 |
| 删除通知 | DELETE /system/notice/{id} | 删除通知 |

**通知类型**:
- `1` - 通知
- `2` - 公告

---

### 7. 操作日志

| 功能 | 接口 | 说明 |
|------|------|------|
| 日志列表 | GET /system/operationLog/list | 分页查询日志 |
| 日志详情 | GET /system/operationLog/{id} | 获取日志详情 |
| 删除日志 | DELETE /system/operationLog/{ids} | 批量删除 |
| 清空日志 | DELETE /system/operationLog/clean | 清空日志 |

**实体类**: `SysOperationLog`

```java
@Table(name = "sys_operation_log")
public class SysOperationLog {
    @Id
    private Long id;
    private String title;
    private String businessType;
    private String method;
    private String requestMethod;
    private String operatorName;
    private String operUrl;
    private String operIp;
    private String operLocation;
    private Date operTime;
    // ... getters and setters
}
```

---

## 使用示例

### 用户查询

```java
@RestController
@RequestMapping("/system/user")
public class SysUserController {

    @Autowired
    private ISysUserService userService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermission('system:user:list')")
    public Result<PageInfo> list(SysUser user, PageQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        List<SysUser> list = userService.selectList(user);
        return Result.success(new PageInfo(list));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermission('system:user:query')")
    public Result<SysUser> info(@PathVariable Long id) {
        return Result.success(userService.selectById(id));
    }
}
```

---

## 数据库表

| 表名 | 说明 |
|------|------|
| sys_user | 用户表 |
| sys_role | 角色表 |
| sys_menu | 菜单表 |
| sys_dept | 部门表 |
| sys_dict_type | 字典类型表 |
| sys_dict_data | 字典数据表 |
| sys_notice | 通知公告表 |
| sys_operation_log | 操作日志表 |
| sys_audit_log | 审计日志表 |
| sys_job | 定时任务表 |
| sys_tenant | 租户表 |
| sys_tenant_package | 租户套餐表 |

---

## 相关文档

- [用户管理 API](../docs/api/user.md)
- [角色管理 API](../docs/api/role.md)
- [菜单管理 API](../docs/api/menu.md)
- [部门管理 API](../docs/api/dept.md)
- [字典管理 API](../docs/api/dict.md)