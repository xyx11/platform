import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import router from '@/router'
import { logger } from '@/utils/logger'

// 刷新 token：并发 401 复用同一个 Promise
let refreshPromise = null
let reloginPromptShown = false

// 请求去重
const pendingRequests = new Map()

function isAuthEndpoint(url = '') {
  return url.includes('/auth/login') || url.includes('/auth/refresh')
}

function clearAuthState() {
  localStorage.removeItem('access_token')
  localStorage.removeItem('refresh_token')
  localStorage.removeItem('user_info')
  localStorage.removeItem('user_permissions')
  localStorage.removeItem('user_roles')
  localStorage.removeItem('is_refreshing')
  localStorage.removeItem('is_relogin')
  pendingRequests.clear()
}

function showReloginOnce() {
  if (reloginPromptShown) return
  reloginPromptShown = true
  ElMessageBox.confirm('登录状态已过期，请重新登录', '提示', {
    confirmButtonText: '重新登录',
    cancelButtonText: '取消',
    type: 'warning',
    closeOnClickModal: false,
    showClose: false
  }).finally(() => {
    clearAuthState()
    reloginPromptShown = false
    if (window.location.pathname !== '/login') {
      window.location.href = '/login'
    }
  })
}

function refreshAccessToken() {
  if (refreshPromise) return refreshPromise
  const refreshToken = localStorage.getItem('refresh_token')
  if (!refreshToken) return Promise.reject(new Error('没有可用的 refresh token'))

  refreshPromise = service.post(
    '/auth/refresh',
    { refreshToken },
    { cache: false, _skipAuthRefresh: true }
  ).then(res => {
    const data = res.data
    if (!data || !data.accessToken) throw new Error('刷新 Token 失败')
    localStorage.setItem('access_token', data.accessToken)
    if (data.refreshToken) localStorage.setItem('refresh_token', data.refreshToken)
    return data.accessToken
  }).finally(() => {
    refreshPromise = null
  })
  return refreshPromise
}

async function handleUnauthorized(config) {
  if (!config || config._retry || config._skipAuthRefresh || isAuthEndpoint(config.url)) {
    return Promise.reject(new Error('未授权'))
  }
  config._retry = true
  try {
    const token = await refreshAccessToken()
    config.headers = config.headers || {}
    config.headers.Authorization = 'Bearer ' + token
    return service(config)
  } catch (e) {
    clearAuthState()
    showReloginOnce()
    return Promise.reject(e)
  }
}

// 创建 axios 实例
const service = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json;charset=UTF-8'
  }
})

// 添加请求方法别名 - 使用箭头函数绑定 this
service.get = (url, params = {}, config = {}) => {
  // 支持 { params: ... } 格式或直接传递 params 对象
  const finalParams = params && params.params ? params.params : params
  return service({ url, method: 'get', params: finalParams, ...config })
}
service.post = (url, data, config = {}) => {
  return service({ url, data, method: 'post', ...config })
}
service.put = (url, data, config = {}) => {
  return service({ url, data, method: 'put', ...config })
}
service.delete = (url, params) => {
  // 支持 { data: ... } 参数格式
  if (params && params.data) {
    return service({ url, data: params.data, method: 'delete' })
  }
  return service({ url, params, method: 'delete' })
}

// 请求拦截器
service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('access_token')
    if (token) {
      // 确保 token 以 Bearer 开头
      if (!token.startsWith('Bearer ')) {
        config.headers['Authorization'] = 'Bearer ' + token
      } else {
        config.headers['Authorization'] = token
      }
    }
    // 如果是 FormData（文件上传），删除默认的 Content-Type，让 axios 自动设置 multipart/form-data 和 boundary
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type']
    }
    
    // 开发环境日志
    logger.log('[Request]', config.method.toUpperCase(), config.url, config.params || '')
    return config
  },
  error => {
    logger.error('[Request Error]', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  response => {
    // 如果是 blob 类型（文件下载），直接返回
    if (response.config.responseType === 'blob' || response.headers['content-type']?.includes('application/vnd.openxmlformats-officedocument')) {
      return response.data
    }
    
    const res = response.data

    // 如果返回的状态码不是 200，说明接口有错误
    if (res.code !== 200) {
      // 401: 未登录或 token 过期
      if (res.code === 401) {
        return handleUnauthorized(response.config)
      }
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  error => {
    logger.error('[Response Error]', error)
    let message = '网络错误'

    if (error.response) {
      if (error.response.status === 401) {
        return handleUnauthorized(error.config).catch(() => Promise.reject(error))
      }
      switch (error.response.status) {
        case 403:
          message = error.response.data?.message || '拒绝访问'
          break
        case 404:
          message = '请求地址不存在'
          break
        case 500:
          message = '服务器内部错误'
          break
        case 502:
          message = '网关错误'
          break
        case 503:
          message = '服务不可用'
          break
        case 504:
          message = '网关超时'
          break
        default:
          message = error.message || '网络错误'
      }
    } else if (error.code === 'ECONNABORTED') {
      message = '请求超时'
    }

    ElMessage.error(message)
    return Promise.reject(error)
  }
)

function shouldDedupe(config) {
  if (!config || !['post', 'put', 'delete'].includes(String(config.method || '').toLowerCase())) {
    return false
  }
  if (config._skipDedupe === true) return false
  return !(typeof FormData !== 'undefined' && config.data instanceof FormData)
}

function pendingKeyFor(config) {
  let payload = ''
  try {
    payload = JSON.stringify({ params: config.params ?? null, data: config.data ?? null })
  } catch (e) {
    payload = ''
  }
  return `${String(config.method).toLowerCase()}:${config.url}:${payload}`
}

// 可调用的 request 包装器：仅在并发 POST/PUT/DELETE 完全相同时复用同一个 Promise。
// 不能把响应 Promise 直接从请求拦截器返回，否则 Axios 会把它当成请求 config。
function request(config) {
  if (!shouldDedupe(config)) return service(config)
  const pendingKey = pendingKeyFor(config)
  const pending = pendingRequests.get(pendingKey)
  if (pending) {
    logger.warn('[Duplicate Request]', String(config.method).toUpperCase(), config.url)
    return pending
  }
  let promise
  promise = service(config).finally(() => {
    if (pendingRequests.get(pendingKey) === promise) {
      pendingRequests.delete(pendingKey)
    }
  })
  pendingRequests.set(pendingKey, promise)
  return promise
}

request.get = service.get
request.post = (url, data, config = {}) => request({ url, data, method: 'post', ...config })
request.put = (url, data, config = {}) => request({ url, data, method: 'put', ...config })
request.delete = (url, params) => {
  if (params && params.data) {
    return request({ url, data: params.data, method: 'delete' })
  }
  return request({ url, params, method: 'delete' })
}
request.defaults = service.defaults
request.interceptors = service.interceptors

export default request
