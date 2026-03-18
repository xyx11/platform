# 部门管理 API

## 概述

部门管理 API 用于管理组织架构中的部门信息。

**基础路径**: `/system/dept`

**认证方式**: Bearer Token (Sa-Token)

---

## API 接口

### 1. 获取部门列表

```http
GET /system/dept/list
```

**请求参数**:
- `deptName` - 部门名称 (可选，模糊查询)
- `status` - 部门状态 (可选)

**响应示例**:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "parentId": 0,
      "deptName": "总公司",
      "sort": 1,
      "status": 1,
      "leader": "张三",
      "phone": "13800138000",
      "email": "admin@example.com",
      "children": [
        {
          "id": 2,
          "parentId": 1,
          "deptName": "研发部",
          "sort": 1,
          "status": 1,
          "leader": "李四",
          "phone": "13900139000",
          "email": "dev@example.com"
        }
      ]
    }
  ]
}
```

---

### 2. 获取部门树

```http
GET /system/dept/tree
```

**响应示例**:

```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "label": "总公司",
      "children": [
        {
          "id": 2,
          "label": "研发部"
        }
      ]
    }
  ]
}
```

---

### 3. 获取部门详情

```http
GET /system/dept/{id}
```

**路径参数**:
- `id` - 部门 ID

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": 2,
    "parentId": 1,
    "deptName": "研发部",
    "ancestors": "1",
    "sort": 1,
    "leader": "李四",
    "phone": "13900139000",
    "email": "dev@example.com",
    "status": 1
  }
}
```

---

### 4. 新增部门

```http
POST /system/dept
```

**请求体**:

```json
{
  "parentId": 1,
  "deptName": "测试部",
  "sort": 2,
  "leader": "王五",
  "phone": "13700137000",
  "email": "test@example.com",
  "status": 1
}
```

**参数说明**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| parentId | Long | 是 | 父部门 ID |
| deptName | String | 是 | 部门名称 |
| sort | Integer | 否 | 显示排序 |
| leader | String | 否 | 部门负责人 |
| phone | String | 否 | 联系电话 |
| email | String | 否 | 邮箱 |
| status | Integer | 是 | 状态 (1-正常 0-停用) |

---

### 5. 修改部门

```http
PUT /system/dept
```

**请求体**:

```json
{
  "id": 3,
  "parentId": 1,
  "deptName": "测试部",
  "ancestors": "1",
  "sort": 2,
  "leader": "赵六",
  "phone": "13600136000",
  "email": "qa@example.com",
  "status": 1
}
```

---

### 6. 删除部门

```http
DELETE /system/dept/{id}
```

**路径参数**:
- `id` - 部门 ID

**响应示例**:

```json
{
  "code": 200,
  "message": "删除成功"
}
```

---

### 7. 获取部门下拉列表

```http
GET /system/dept/selectOptions
```

**响应示例**:

```json
{
  "code": 200,
  "data": [
    {
      "value": 1,
      "label": "总公司",
      "children": [
        {
          "value": 2,
          "label": "研发部"
        }
      ]
    }
  ]
}
```

---

## 部门状态说明

| 状态 | 代码 | 说明 |
|------|------|------|
| 正常 | 1 | 部门正常使用中 |
| 停用 | 0 | 部门已停用 |

---

## 错误码说明

| 错误码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未授权 |
| 403 | 无权限 |
| 404 | 部门不存在 |
| 500 | 服务器内部错误 |

---

## 相关文档

- [用户管理 API](./user.md)
- [角色管理 API](./role.md)
- [菜单管理 API](./menu.md)