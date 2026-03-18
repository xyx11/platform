# 字典管理 API

## 概述

字典管理 API 用于管理系统中的字典类型和字典数据。

**基础路径**: `/system/dict`

**认证方式**: Bearer Token (Sa-Token)

---

## 字典类型 API

### 1. 获取字典类型列表

```http
GET /system/dict/type/list
```

**请求参数**:
- `pageNum` - 页码 (默认 1)
- `pageSize` - 每页大小 (默认 10)
- `dictName` - 字典名称 (可选，模糊查询)
- `dictType` - 字典类型 (可选，模糊查询)
- `status` - 状态 (可选)

**响应示例**:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "rows": [
      {
        "id": 1,
        "dictName": "用户性别",
        "dictType": "user_sex",
        "status": 1,
        "remark": "用户性别字典",
        "createTime": "2026-03-01 10:00:00"
      }
    ],
    "total": 10
  }
}
```

---

### 2. 获取字典类型详情

```http
GET /system/dict/type/{id}
```

**路径参数**:
- `id` - 字典类型 ID

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": 1,
    "dictName": "用户性别",
    "dictType": "user_sex",
    "status": 1,
    "remark": "用户性别字典"
  }
}
```

---

### 3. 新增字典类型

```http
POST /system/dict/type
```

**请求体**:

```json
{
  "dictName": "用户性别",
  "dictType": "user_sex",
  "status": 1,
  "remark": "用户性别字典"
}
```

**参数说明**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| dictName | String | 是 | 字典名称 |
| dictType | String | 是 | 字典类型 (字母标识) |
| status | Integer | 是 | 状态 (1-正常 0-停用) |
| remark | String | 否 | 备注 |

---

### 4. 修改字典类型

```http
PUT /system/dict/type
```

**请求体**:

```json
{
  "id": 1,
  "dictName": "用户性别",
  "dictType": "user_sex",
  "status": 1,
  "remark": "用户性别字典"
}
```

---

### 5. 删除字典类型

```http
DELETE /system/dict/type/{id}
```

**路径参数**:
- `id` - 字典类型 ID

**响应示例**:

```json
{
  "code": 200,
  "message": "删除成功"
}
```

---

### 6. 刷新字典缓存

```http
DELETE /system/dict/type/refreshCache
```

**响应示例**:

```json
{
  "code": 200,
  "message": "刷新成功"
}
```

---

## 字典数据 API

### 7. 获取字典数据列表

```http
GET /system/dict/data/list
```

**请求参数**:
- `pageNum` - 页码 (默认 1)
- `pageSize` - 每页大小 (默认 10)
- `dictType` - 字典类型 (必填)
- `dictLabel` - 字典标签 (可选，模糊查询)
- `status` - 状态 (可选)

**响应示例**:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "rows": [
      {
        "id": 1,
        "dictType": "user_sex",
        "dictLabel": "男",
        "dictValue": "1",
        "dictSort": 1,
        "status": 1,
        "colorType": "primary",
        "cssClass": "",
        "remark": "男性"
      },
      {
        "id": 2,
        "dictType": "user_sex",
        "dictLabel": "女",
        "dictValue": "2",
        "dictSort": 2,
        "status": 1,
        "colorType": "danger",
        "cssClass": "",
        "remark": "女性"
      }
    ],
    "total": 2
  }
}
```

---

### 8. 获取字典数据详情

```http
GET /system/dict/data/{id}
```

**路径参数**:
- `id` - 字典数据 ID

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": 1,
    "dictType": "user_sex",
    "dictLabel": "男",
    "dictValue": "1",
    "dictSort": 1,
    "status": 1,
    "colorType": "primary",
    "cssClass": ""
  }
}
```

---

### 9. 新增字典数据

```http
POST /system/dict/data
```

**请求体**:

```json
{
  "dictType": "user_sex",
  "dictLabel": "未知",
  "dictValue": "0",
  "dictSort": 0,
  "status": 1,
  "colorType": "info",
  "cssClass": "",
  "remark": "未知性别"
}
```

**参数说明**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| dictType | String | 是 | 字典类型 |
| dictLabel | String | 是 | 字典标签 (显示值) |
| dictValue | String | 是 | 字典值 (存储值) |
| dictSort | Integer | 否 | 显示排序 |
| status | Integer | 是 | 状态 (1-正常 0-停用) |
| colorType | String | 否 | 回显样式 (primary/success/info/warning/danger) |
| cssClass | String | 否 | CSS 样式 |
| remark | String | 否 | 备注 |

---

### 10. 修改字典数据

```http
PUT /system/dict/data
```

**请求体**:

```json
{
  "id": 3,
  "dictType": "user_sex",
  "dictLabel": "未知",
  "dictValue": "0",
  "dictSort": 0,
  "status": 1,
  "colorType": "info",
  "cssClass": ""
}
```

---

### 11. 删除字典数据

```http
DELETE /system/dict/data/{id}
```

**路径参数**:
- `id` - 字典数据 ID

**响应示例**:

```json
{
  "code": 200,
  "message": "删除成功"
}
```

---

### 12. 刷新字典缓存

```http
DELETE /system/dict/data/refreshCache
```

**响应示例**:

```json
{
  "code": 200,
  "message": "刷新成功"
}
```

---

## 系统内置字典类型

| 字典类型 | 名称 | 说明 |
|----------|------|------|
| user_sex | 用户性别 | 男/女/未知 |
| common_status | 系统开关 | 正常/停用 |
| common_yes_no | 是否 | 是/否 |
| system_show_hide | 显示隐藏 | 显示/隐藏 |
| system_normal_disable | 正常停用 | 正常/停用 |

---

## 错误码说明

| 错误码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未授权 |
| 403 | 无权限 |
| 404 | 字典不存在 |
| 500 | 服务器内部错误 |

---

## 相关文档

- [用户管理 API](./user.md)
- [角色管理 API](./role.md)
- [通用响应格式](./response.md)