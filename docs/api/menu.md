# 菜单管理 API

## 概述

菜单管理 API 用于管理系统菜单和权限配置。

**基础路径**: `/system/menu`

**认证方式**: Bearer Token (Sa-Token)

---

## API 接口

### 1. 获取菜单列表

```http
GET /system/menu/list
```

**请求参数**:
- `menuName` - 菜单名称 (可选，模糊查询)
- `status` - 菜单状态 (可选)
- `menuType` - 菜单类型 (可选)

**响应示例**:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "parentId": 0,
      "menuName": "系统管理",
      "menuType": "M",
      "path": "system",
      "component": "Layout",
      "icon": "setting",
      "sort": 1,
      "status": 1,
      "children": [
        {
          "id": 2,
          "parentId": 1,
          "menuName": "用户管理",
          "menuType": "C",
          "path": "user",
          "component": "system/user/index",
          "icon": "user",
          "sort": 1,
          "status": 1
        }
      ]
    }
  ]
}
```

---

### 2. 获取菜单树

```http
GET /system/menu/tree
```

**响应示例**:

```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "label": "系统管理",
      "children": [
        {
          "id": 2,
          "label": "用户管理"
        }
      ]
    }
  ]
}
```

---

### 3. 获取菜单详情

```http
GET /system/menu/{id}
```

**路径参数**:
- `id` - 菜单 ID

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": 2,
    "parentId": 1,
    "menuName": "用户管理",
    "menuType": "C",
    "path": "user",
    "component": "system/user/index",
    "icon": "user",
    "sort": 1,
    "status": 1,
    "perms": "system:user:list",
    "visible": 1
  }
}
```

---

### 4. 新增菜单

```http
POST /system/menu
```

**请求体**:

```json
{
  "parentId": 1,
  "menuName": "用户管理",
  "menuType": "C",
  "path": "user",
  "component": "system/user/index",
  "icon": "user",
  "sort": 1,
  "status": 1,
  "perms": "system:user:list",
  "visible": 1
}
```

**参数说明**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| parentId | Long | 是 | 父菜单 ID |
| menuName | String | 是 | 菜单名称 |
| menuType | String | 是 | 菜单类型 (M-目录 C-菜单 F-按钮) |
| path | String | 是 | 路由路径 |
| component | String | 是 | 组件路径 |
| icon | String | 否 | 菜单图标 |
| sort | Integer | 否 | 显示排序 |
| status | Integer | 是 | 状态 (1-正常 0-停用) |
| perms | String | 否 | 权限标识 |
| visible | Integer | 否 | 是否可见 (1-可见 0-隐藏) |

---

### 5. 修改菜单

```http
PUT /system/menu
```

**请求体**:

```json
{
  "id": 2,
  "parentId": 1,
  "menuName": "用户管理",
  "menuType": "C",
  "path": "user",
  "component": "system/user/index",
  "icon": "user",
  "sort": 1,
  "status": 1,
  "perms": "system:user:list",
  "visible": 1
}
```

---

### 6. 删除菜单

```http
DELETE /system/menu/{id}
```

**路径参数**:
- `id` - 菜单 ID

**响应示例**:

```json
{
  "code": 200,
  "message": "删除成功"
}
```

---

### 7. 获取角色菜单树

```http
GET /system/menu/roleTree/{roleId}
```

**路径参数**:
- `roleId` - 角色 ID

**响应示例**:

```json
{
  "code": 200,
  "data": [1, 2, 3, 5, 8]
}
```

---

### 8. 保存角色菜单权限

```http
POST /system/menu/roleMenu
```

**请求体**:

```json
{
  "roleId": 1,
  "menuIds": [1, 2, 3, 5, 8]
}
```

---

## 菜单类型说明

| 类型 | 代码 | 说明 |
|------|------|------|
| 目录 | M | 一级或二级菜单目录 |
| 菜单 | C | 具体功能页面 |
| 按钮 | F | 页面中的操作按钮 |

---

## 错误码说明

| 错误码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未授权 |
| 403 | 无权限 |
| 404 | 菜单不存在 |
| 500 | 服务器内部错误 |

---

## 相关文档

- [角色管理 API](./role.md)
- [用户管理 API](./user.md)
- [权限说明](./auth.md)