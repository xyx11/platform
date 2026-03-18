# MP Vue - 前端项目

基于 Vue 3 + Vite + Element Plus 的前端项目。

## 技术栈

- **Vue 3** - 渐进式 JavaScript 框架
- **Vite** - 下一代前端构建工具
- **Element Plus** - Vue 3 组件库
- **Pinia** - Vue 3 状态管理
- **Vue Router** - Vue 官方路由
- **Axios** - HTTP 客户端
- **SCSS** - CSS 预处理器
- **ECharts** - 数据可视化

## 目录结构

```
mp-vue/
├── public/                  # 静态资源
├── src/
│   ├── api/                 # API 接口
│   │   ├── system/          # 系统管理 API
│   │   ├── workflow/        # 工作流 API
│   │   └── common/          # 通用 API
│   ├── assets/              # 资源文件
│   │   ├── images/          # 图片
│   │   ├── styles/          # 样式文件
│   │   │   ├── index.scss   # 全局样式
│   │   │   ├── variables.scss  # 变量
│   │   │   └── mixins.scss  # 混合
│   │   └── icons/           # 图标
│   ├── components/          # 公共组件
│   │   ├── IconSelect/      # 图标选择器
│   │   ├── FileUpload/      # 文件上传
│   │   ├── ImageUpload/     # 图片上传
│   │   ├── Editor/          # 富文本编辑器
│   │   ├── Pagination/      # 分页组件
│   │   └── ...
│   ├── layout/              # 布局组件
│   │   ├── components/
│   │   │   ├── Sidebar/     # 侧边栏
│   │   │   ├── Navbar/      # 顶部导航
│   │   │   ├── TagsView/    # 标签页
│   │   │   └── AppMain/     # 主内容区
│   │   └── index.vue
│   ├── router/              # 路由配置
│   │   └── index.js
│   ├── stores/              # Pinia 状态管理
│   │   ├── app.js           # 应用状态
│   │   ├── user.js          # 用户状态
│   │   ├── tagsView.js      # 标签页状态
│   │   └── permission.js    # 权限状态
│   ├── utils/               # 工具类
│   │   ├── request.js       # Axios 封装
│   │   ├── auth.js          # 认证工具
│   │   ├── permission.js    # 权限工具
│   │   ├── validate.js      # 验证工具
│   │   └── index.js
│   ├── views/               # 页面组件
│   │   ├── login/           # 登录页
│   │   ├── dashboard/       # 首页
│   │   ├── system/          # 系统管理
│   │   │   ├── user/        # 用户管理
│   │   │   ├── role/        # 角色管理
│   │   │   ├── menu/        # 菜单管理
│   │   │   ├── dept/        # 部门管理
│   │   │   ├── dict/        # 字典管理
│   │   │   └── notice/      # 通知管理
│   │   ├── workflow/        # 工作流
│   │   │   ├── designer/    # 流程设计器
│   │   │   ├── form-designer/ # 表单设计器
│   │   │   ├── todo/        # 待办任务
│   │   │   └── process/     # 流程实例
│   │   └── ...
│   ├── App.vue
│   └── main.js
├── index.html
├── package.json
├── vite.config.js
└── vue.config.js
```

## 快速开始

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
```

访问 http://localhost:5173

### 构建生产版本

```bash
npm run build
```

### 预览构建结果

```bash
npm run preview
```

## 环境配置

### .env.development

```
VITE_APP_BASE_API=/system
VITE_APP_TITLE=Micro Platform
```

### .env.production

```
VITE_APP_BASE_API=/system
VITE_APP_TITLE=Micro Platform
```

## API 调用

### Axios 封装

```javascript
// src/utils/request.js
import axios from 'axios'

const service = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API,
  timeout: 30000
})

// 请求拦截器
service.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
  }
  return config
})

// 响应拦截器
service.interceptors.response.use(response => {
  const { code, data, message } = response.data
  if (code === 200) {
    return data
  }
  return Promise.reject(new Error(message || 'Error'))
}, error => {
  return Promise.reject(error)
})

export default service
```

### API 模块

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

export function createUser(data) {
  return request({
    url: '/system/user',
    method: 'post',
    data
  })
}

export function updateUser(data) {
  return request({
    url: '/system/user',
    method: 'put',
    data
  })
}

export function deleteUser(id) {
  return request({
    url: `/system/user/${id}`,
    method: 'delete'
  })
}
```

## 组件使用

### 分页组件

```vue
<template>
  <Pagination
    v-model:total="total"
    v-model:page="pageNum"
    v-model:limit="pageSize"
    @pagination="getList"
  />
</template>

<script setup>
import Pagination from '@/components/Pagination/index.vue'

const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const getList = () => {
  userList({ pageNum: pageNum.value, pageSize: pageSize.value })
    .then(({ rows, total }) => {
      total.value = total
    })
}
</script>
```

### 文件上传

```vue
<template>
  <FileUpload v-model="fileList" :limit="5" />
</template>

<script setup>
import { ref } from 'vue'
import FileUpload from '@/components/FileUpload/index.vue'

const fileList = ref([])
</script>
```

## 状态管理

### User Store

```javascript
// src/stores/user.js
import { defineStore } from 'pinia'
import { login, getUserInfo } from '@/api/common'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: null,
    roles: [],
    permissions: []
  }),

  actions: {
    async login(loginForm) {
      const { token } = await login(loginForm)
      this.token = token
      localStorage.setItem('token', token)
    },

    async getUserInfo() {
      const userInfo = await getUserInfo()
      this.userInfo = userInfo
      this.roles = userInfo.roles
      this.permissions = userInfo.permissions
    },

    logout() {
      this.token = ''
      this.userInfo = null
      this.roles = []
      this.permissions = []
      localStorage.removeItem('token')
    }
  }
})
```

## 权限控制

### 路由守卫

```javascript
// src/router/index.js
import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/login/index.vue')
    },
    {
      path: '/',
      component: () => import('@/layout/index.vue'),
      children: [
        {
          path: 'dashboard',
          component: () => import('@/views/dashboard/index.vue')
        }
      ]
    }
  ]
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  if (to.path === '/login') {
    next()
    return
  }

  if (!userStore.token) {
    next('/login')
    return
  }

  if (!userStore.userInfo) {
    await userStore.getUserInfo()
    await permissionStore.generateRoutes()
    permissionStore.accessRoutes.forEach(route => {
      router.addRoute(route)
    })
    next({ ...to, replace: true })
  } else {
    next()
  }
})
```

### 按钮权限

```vue
<template>
  <el-button v-hasPermission="['system:user:add']" @click="handleAdd">
    新增
  </el-button>
</template>

<script setup>
import { hasPermission } from '@/utils/permission'

const handleAdd = () => {
  // 新增逻辑
}
</script>
```

## 样式指南

### 全局样式变量

```scss
// src/assets/styles/variables.scss
$primary-color: #409eff;
$success-color: #67c23a;
$warning-color: #e6a23c;
$danger-color: #f56c6c;
$info-color: #909399;

$sidebar-width: 210px;
$header-height: 50px;
```

### 混合

```scss
// src/assets/styles/mixins.scss
@mixin flex-center {
  display: flex;
  justify-content: center;
  align-items: center;
}

@mixin ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
```

## 常见问题

### 1. 跨域问题

开发环境下，Vite 代理配置：

```javascript
// vite.config.js
export default defineConfig({
  server: {
    proxy: {
      '/system': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

### 2. 打包后路径问题

```javascript
// vite.config.js
export default defineConfig({
  base: './'
})
```

---

## 相关文档

- [前端增强总结](../docs/前端增强总结.md)
- [Element Plus 官方文档](https://element-plus.org/)
- [Vue 3 官方文档](https://vuejs.org/)