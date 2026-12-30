import request from '@/utils/request'

// 登录
export function login(data) {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

// 登出
export function logout() {
  return request({
    url: '/auth/logout',
    method: 'post'
  })
}

// 获取验证码
export function getCaptcha() {
  return request({
    url: '/auth/captcha',
    method: 'get'
  })
}

// 发送找回密码验证码
export function sendResetPasswordCode(data) {
  return request({
    url: '/auth/reset-password/code',
    method: 'post',
    data
  })
}

// 重置密码
export function resetPassword(data) {
  return request({
    url: '/auth/reset-password',
    method: 'post',
    data
  })
}
// OIDC 登录配置
export function getOidcConfig() {
  return request({
    url: '/auth/oidc/config',
    method: 'get',
    cache: false
  })
}

// 获取 OIDC 授权地址
export function getOidcAuthorizeUrl() {
  return request({
    url: '/auth/oidc/authorize',
    method: 'get',
    cache: false
  })
}

// 用一次性 code 换取令牌
export function exchangeOidcCode(code) {
  return request({
    url: '/auth/oidc/exchange',
    method: 'post',
    data: { code }
  })
}
