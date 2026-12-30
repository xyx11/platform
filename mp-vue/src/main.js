import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/dark/css-vars.css'
import { ElMessage, ElMessageBox, ElNotification, ElLoading } from 'element-plus'
import 'element-plus/es/components/loading/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/notification/style/css'

import App from './App.vue'
import router from './router'
import request from './utils/request'
import permission from './directives/permission'
import { elementPlusIcons } from './plugins/elementPlusIcons'

// 导入全局组件
import RightToolbar from './components/RightToolbar.vue'
import Pagination from './components/Pagination.vue'

const app = createApp(App)
const pinia = createPinia()

// 注册全局组件
app.component('RightToolbar', RightToolbar)
app.component('Pagination', Pagination)
app.directive('permission', permission)

// 只注册项目实际使用的图标，避免把整套图标打进首屏
for (const [key, component] of Object.entries(elementPlusIcons)) {
  app.component(key, component)
}

// 配置全局方法
app.config.globalProperties.request = request

// 封装 modal 对象
app.config.globalProperties.$modal = {
  msgSuccess: (message) => {
    ElMessage.success(message)
  },
  msgError: (message) => {
    ElMessage.error(message)
  },
  msgWarning: (message) => {
    ElMessage.warning(message)
  },
  msgInfo: (message) => {
    ElMessage.info(message)
  },
  confirm: (message, title, options) => {
    return ElMessageBox.confirm(message, title || '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
      ...options
    })
  },
  prompt: (message, title, options) => {
    return ElMessageBox.prompt(message, title || '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
      ...options
    })
  },
  alert: (message, title, options) => {
    return ElMessageBox.alert(message, title || '提示', {
      confirmButtonText: '确定',
      type: 'info',
      ...options
    })
  },
  closeLoading: () => {
    ElLoading.service().close()
  },
  loading: (message) => {
    return ElLoading.service({
      lock: true,
      text: message || '加载中...',
      background: 'rgba(0, 0, 0, 0.7)'
    })
  }
}

// 表单重置方法
app.config.globalProperties.resetForm = function(refName) {
  if (refName && this[refName]) {
    this[refName].resetFields()
  }
}

app.use(pinia)
app.use(router)

app.mount('#app')
