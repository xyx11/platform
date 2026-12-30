import { createRouter, createWebHashHistory } from 'vue-router'
import { hasPermission } from '@/utils/permission'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/reset-password',
    name: 'ResetPassword',
    component: () => import('@/views/ResetPassword.vue'),
    meta: { title: '忘记密码' }
  },
  {
    path: '/oidc-callback',
    name: 'OidcCallback',
    component: () => import('@/views/OidcCallback.vue'),
    meta: { title: '企业登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'HomeFilled' }
      }
    ]
  },
  {
    path: '/user',
    redirect: '/system/user'
  },
  {
    path: '/system',
    component: () => import('@/layout/index.vue'),
    redirect: '/system/user',
    meta: { title: '系统管理', icon: 'Setting' },
    children: [
      {
        path: 'user',
        name: 'SysUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', icon: 'User', permission: 'system:user:query' }
      },
      {
        path: 'role',
        name: 'SysRole',
        component: () => import('@/views/system/role/index.vue'),
        meta: { title: '角色管理', icon: 'Avatar', permission: 'system:role:query' }
      },
      {
        path: 'menu',
        name: 'SysMenu',
        component: () => import('@/views/system/menu/index.vue'),
        meta: { title: '菜单管理', icon: 'Menu', permission: 'system:menu:query' }
      },
      {
        path: 'dept',
        name: 'SysDept',
        component: () => import('@/views/system/dept/index.vue'),
        meta: { title: '部门管理', icon: 'OfficeBuilding', permission: 'system:dept:query' }
      },
      {
        path: 'dict',
        name: 'SysDict',
        component: () => import('@/views/system/dict/index.vue'),
        meta: { title: '字典管理', icon: 'Collection', permission: 'system:dict:query' }
      },
      {
        path: 'post',
        name: 'SysPost',
        component: () => import('@/views/system/post/index.vue'),
        meta: { title: '岗位管理', icon: 'Postcard', permission: 'system:post:query' }
      },
      {
        path: 'config',
        name: 'SysConfig',
        component: () => import('@/views/system/config/index.vue'),
        meta: { title: '参数设置', icon: 'Tools', permission: 'system:config:query' }
      },
      {
        path: 'log',
        name: 'SysLog',
        component: () => import('@/views/system/log/index.vue'),
        meta: { title: '操作日志', icon: 'Document', permission: 'system:log:query' }
      },
      {
        path: 'loginlog',
        name: 'SysLoginLog',
        component: () => import('@/views/system/loginlog/index.vue'),
        meta: { title: '登录日志', icon: 'Document', permission: 'system:loginlog:query' }
      },
      {
        path: 'notice',
        name: 'SysNotice',
        component: () => import('@/views/system/notice/index.vue'),
        meta: { title: '通知公告', icon: 'Bell', permission: 'system:notice:query' }
      },
      {
        path: 'message',
        name: 'SysMessage',
        component: () => import('@/views/system/message/index.vue'),
        meta: { title: '消息中心', icon: 'ChatDotRound' }
      },
      {
        path: 'license',
        name: 'SystemLicense',
        component: () => import('@/views/system/license/index.vue'),
        meta: { title: 'License 授权', icon: 'Postcard', permission: 'system:license:query' }
      },
      {
        path: 'notification-template',
        name: 'NotificationTemplate',
        component: () => import('@/views/system/notification-template/index.vue'),
        meta: { title: '通知模板', icon: 'Message', permission: 'system:notification:template:list' }
      },
      {
        path: 'notification-outbox',
        name: 'NotificationOutbox',
        component: () => import('@/views/system/notification-outbox/index.vue'),
        meta: { title: '邮件队列', icon: 'Promotion', permission: 'system:notification:outbox:list' }
      },
      {
        path: 'workorder',
        name: 'MaintWorkOrder',
        component: () => import('@/views/system/workorder/index.vue'),
        meta: { title: '维修工单', icon: 'Tools', permission: 'workorder:query' }
      },
      {
        path: 'data-permission',
        name: 'DataPermission',
        component: () => import('@/views/system/data-permission/index.vue'),
        meta: { title: '数据权限', icon: 'Lock', permission: 'system:data-permission:query' }
      },
      {
        path: 'todo',
        name: 'SysTodo',
        component: () => import('@/views/system/todo/index.vue'),
        meta: { title: '待办事项', icon: 'List', permission: 'system:todo:query' }
      },
      {
        path: 'todo/recycle-bin',
        name: 'TodoRecycleBin',
        component: () => import('@/views/system/todo/recycle-bin.vue'),
        meta: { title: '待办回收站', icon: 'Delete' }
      },
      {
        path: 'todo/tag-manager',
        name: 'TodoTagManager',
        component: () => import('@/views/system/todo/tag.vue'),
        meta: { title: '标签管理', icon: 'PriceTag' }
      },
      {
        path: 'workflow/stats',
        name: 'WorkflowStats',
        component: () => import('@/views/system/workflow/stats.vue'),
        meta: { title: '工作流统计', icon: 'TrendCharts', permission: 'system:workflow:query' }
      },
      {
        path: 'online-user',
        name: 'SysOnlineUser',
        component: () => import('@/views/system/online-user/index.vue'),
        meta: { title: '在线用户', icon: 'Connection' }
      },
      {
        path: 'workflow-designer',
        name: 'WorkflowDesigner',
        component: () => import('@/views/system/workflow/designer/index.vue'),
        meta: { title: '流程设计器', icon: 'EditPen', permission: 'system:workflow:query' }
      },
      {
        path: 'workflow-form',
        name: 'WorkflowForm',
        component: () => import('@/views/system/workflow-form/index.vue'),
        meta: { title: '流程表单', icon: 'FileText', permission: 'system:workflow:query' }
      },
      {
        path: 'workflow-form-designer',
        name: 'WorkflowFormDesigner',
        component: () => import('@/views/system/workflow-form-designer/index.vue'),
        meta: { title: '表单设计器', icon: 'Document', permission: 'system:workflow:query' }
      },
      {
        path: 'websocket',
        name: 'WebSocket',
        component: () => import('@/views/system/websocket/index.vue'),
        meta: { title: '消息推送', icon: 'Connection' }
      },
      {
        path: 'workflow-definition',
        name: 'WorkflowDefinition',
        component: () => import('@/views/system/workflow-definition/index.vue'),
        meta: { title: '流程定义', icon: 'Flowchart', permission: 'system:workflow:query' }
      },
      {
        path: 'workflow-task',
        name: 'WorkflowTask',
        component: () => import('@/views/system/workflow-task/index.vue'),
        meta: { title: '我的待办', icon: 'DocumentChecked' }
      },
      {
        path: 'start-process',
        name: 'StartProcess',
        component: () => import('@/views/system/start-process/index.vue'),
        meta: { title: '发起新流程', icon: 'VideoPlay', permission: 'system:workflow:query' }
      },
      {
        path: 'process-instance',
        name: 'ProcessInstance',
        component: () => import('@/views/system/process-instance/index.vue'),
        meta: { title: '流程实例监控', icon: 'Monitor', permission: 'system:workflow:query' }
      },
      {
        path: 'task',
        name: 'TaskManagement',
        component: () => import('@/views/system/task/index.vue'),
        meta: { title: '任务管理', icon: 'List' }
      },
      {
        path: 'form-definition',
        name: 'FormDefinition',
        component: () => import('@/views/system/form-definition/index.vue'),
        meta: { title: '表单定义', icon: 'Document', permission: 'system:workflow:query' }
      }
    ]
  },
  {
    path: '/monitor',
    component: () => import('@/layout/index.vue'),
    redirect: '/monitor/overview',
    meta: { title: '系统监控', icon: 'Monitor' },
    children: [
      {
        path: 'overview',
        name: 'SystemOverview',
        component: () => import('@/views/system/monitor/overview.vue'),
        meta: { title: '监控总览', icon: 'Monitor' }
      },
      {
        path: 'online',
        name: 'OnlineUser',
        component: () => import('@/views/system/monitor/online.vue'),
        meta: { title: '在线用户', icon: 'User' }
      },
      {
        path: 'redis',
        name: 'RedisMonitor',
        component: () => import('@/views/system/monitor/redis.vue'),
        meta: { title: 'Redis 监控', icon: 'Folder' }
      },
      {
        path: 'server',
        name: 'ServerMonitor',
        component: () => import('@/views/system/monitor/server.vue'),
        meta: { title: '服务器监控', icon: 'Platform' }
      },
      {
        path: 'cache',
        name: 'CacheMonitor',
        component: () => import('@/views/system/monitor/cache.vue'),
        meta: { title: '缓存监控', icon: 'DataLine' }
      }
    ]
  },
  {
    path: '/tool',
    component: () => import('@/layout/index.vue'),
    redirect: '/tool/build',
    meta: { title: '系统工具', icon: 'Tools' },
    children: [
      {
        path: 'build',
        name: 'ToolBuild',
        component: () => import('@/views/tool/build/index.vue'),
        meta: { title: '表单构建', icon: 'EditPen' }
      }
    ]
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/profile/index.vue'),
    meta: { title: '个人中心' }
  },
  {
    path: '/system/file',
    name: 'SysFile',
    component: () => import('@/views/system/file/index.vue'),
    meta: { title: '文件管理', icon: 'Folder' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/404.vue'),
    meta: { title: '404' }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  // 设置页面标题
  if (to.meta.title) {
    document.title = `${to.meta.title} - Micro Platform`
  }

  const token = localStorage.getItem('access_token')

  if (to.path === '/login') {
    // 已登录则跳转到首页
    if (token) {
      next({ path: '/dashboard', replace: true })
    } else {
      next()
    }
    return
  }

  // 公开页面：OIDC 回调与忘记密码
  if (to.path === '/oidc-callback' || to.path === '/reset-password') {
    next()
    return
  }

  // 其他路由检查登录状态
  if (token) {
    if (to.meta.permission && !hasPermission(to.meta.permission)) {
      next({ path: '/dashboard', replace: true })
      return
    }
    next()
  } else {
    next({ path: '/login', replace: true })
  }
})

export default router
