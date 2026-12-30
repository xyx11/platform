# MP Generator - 代码生成器

`mp-generator` 模块提供代码生成功能，根据数据库表结构自动生成 CRUD 代码、前端页面和 API 文档。

## 目录结构

```
mp-generator/
├── src/main/java/com/micro/platform/generator/
│   ├── controller/
│   │   └── GeneratorController.java   # 生成器接口
│   ├── service/
│   │   ├── GeneratorService.java      # 生成器服务
│   │   └── DbTableService.java        # 数据库表服务
│   ├── entity/
│   │   ├── TableInfo.java             # 表信息
│   │   ├── ColumnInfo.java            # 列信息
│   │   └── GenConfig.java             # 生成配置
│   ├── mapper/
│   │   └── GeneratorMapper.java
│   └── GeneratorApplication.java
├── src/main/resources/
│   ├── application.yml
│   ├── generator.yml                  # 生成器配置
│   └── templates/                     # 代码模板
│       ├── java/
│       │   ├── entity.java.vm
│       │   ├── mapper.java.vm
│       │   ├── service.java.vm
│       │   ├── serviceImpl.java.vm
│       │   ├── controller.java.vm
│       │   └── mapper.xml.vm
│       ├── vue/
│       │   ├── index.vue.vm
│       │   └── api.js.vm
│       └── sql/
│           └── menu.sql.vm
└── pom.xml
```

## 功能特性

### 1. 数据库表查询

查询数据库表列表和列信息：

```http
GET /generator/table/list
```

**响应示例**:

```json
{
  "code": 200,
  "data": [
    {
      "tableName": "sys_user",
      "tableComment": "用户表",
      "createTime": "2026-03-01 10:00:00",
      "columns": [
        {
          "columnName": "id",
          "columnType": "bigint",
          "columnComment": "主键 ID",
          "isPk": true,
          "isIncrement": true
        },
        {
          "columnName": "user_name",
          "columnType": "varchar",
          "columnComment": "用户名",
          "isPk": false,
          "isRequired": true
        }
      ]
    }
  ]
}
```

---

### 2. 代码预览

预览生成的代码：

```http
GET /generator/preview/{tableName}
```

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "entity": "package com.micro.platform.system.entity;\n\npublic class SysUser { ... }",
    "mapper": "package com.micro.platform.system.mapper;\n\npublic interface SysUserMapper { ... }",
    "service": "package com.micro.platform.system.service;\n\npublic interface ISysUserService { ... }",
    "controller": "package com.micro.platform.system.controller;\n\npublic class SysUserController { ... }"
  }
}
```

---

### 3. 代码下载

下载生成的代码压缩包：

```http
GET /generator/download/{tableName}
```

**响应**: ZIP 文件

---

### 4. 代码导入

将生成的代码导入到指定模块：

```http
POST /generator/import
```

**请求体**:

```json
{
  "tableName": "sys_user",
  "moduleName": "mp-system",
  "packageName": "com.micro.platform.system"
}
```

---

## 生成配置

### generator.yml

```yaml
generator:
  # 作者
  author: xyx
  # 默认包名
  package: com.micro.platform
  # 是否去除表前缀
  autoRemovePre: true
  # 表前缀
  tablePrefix: sys_
  # 是否覆盖已有文件
  override: false
```

---

## 模板变量

### entity.java.vm

| 变量 | 说明 |
|------|------|
| $tableName | 表名 |
| $tableComment | 表注释 |
| $className | 类名 (驼峰) |
| $pkClassName | 主键类名 |
| $columns | 列列表 |
| $packageName | 包名 |

### ColumnInfo 属性

| 属性 | 说明 |
|------|------|
| columnName | 列名 |
| columnType | 列类型 |
| columnComment | 列注释 |
| javaField | Java 字段名 |
| javaType | Java 类型 |
| isPk | 是否主键 |
| isIncrement | 是否自增 |
| isRequired | 是否必填 |
| isInsert | 是否插入字段 |
| isEdit | 是否编辑字段 |
| isList | 是否列表字段 |
| isQuery | 是否查询字段 |
| queryType | 查询方式 (EQ/LIKE/GT/LT) |
| htmlType | 表单类型 (input/select/radio/checkbox) |

---

## 使用示例

### 1. 查询可生成的表

```bash
curl http://localhost:8080/generator/table/list
```

### 2. 预览代码

```bash
curl http://localhost:8080/generator/preview/sys_user
```

### 3. 下载代码

```bash
curl -O http://localhost:8080/generator/download/sys_user
```

---

## 生成的代码结构

以 `sys_user` 表为例，生成的代码结构：

```
mp-system/
├── src/main/java/com/micro/platform/system/
│   ├── controller/
│   │   └── SysUserController.java
│   ├── service/
│   │   ├── ISysUserService.java
│   │   └── impl/
│   │       └── SysUserServiceImpl.java
│   ├── mapper/
│   │   ├── SysUserMapper.java
│   │   └── ...
│   └── entity/
│       └── SysUser.java
├── src/main/resources/mapper/
│   └── SysUserMapper.xml
└── src/main/resources/sql/
    └── menu.sql
```

前端代码:

```
mp-vue/
├── src/views/
│   └── system/
│       └── user/
│           └── index.vue
└── src/api/
    └── system/
        └── user.js
```

---

## 自定义模板

### 添加新的模板

1. 在 `templates/` 目录下创建新的模板文件
2. 在 `GeneratorService` 中注册模板
3. 在 `GeneratorController` 中添加对应的接口

### 模板语法

使用 Velocity 模板引擎：

```velocity
#if($field.isPk)
    @Id
    private $field.javaType $field.javaField;
#else
    private $field.javaType $field.javaField;
#end
```

---

## 注意事项

1. **命名规范**: 表名和字段名使用下划线命名法，自动生成驼峰命名
2. **注释**: 建议为表和字段添加注释，生成的代码更清晰
3. **主键**: 当前支持单主键，自增主键
4. **类型映射**: 数据库类型自动映射到 Java 类型

---

## 相关文档

- [开发指南](../docs/guide/development.md)
- [最佳实践](../docs/guide/best-practices.md)
- [MyBatis-Plus 官方文档](https://baomidou.com/)