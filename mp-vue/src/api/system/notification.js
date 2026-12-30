import request from '@/utils/request'

export function listNotificationTemplates(params) {
  return request({ url: '/system/notification/template/list', method: 'get', params, cache: false })
}

export function addNotificationTemplate(data) {
  return request({ url: '/system/notification/template', method: 'post', data })
}

export function updateNotificationTemplate(data) {
  return request({ url: '/system/notification/template', method: 'put', data })
}

export function deleteNotificationTemplate(id) {
  return request({ url: `/system/notification/template/${id}`, method: 'delete' })
}

export function listNotificationOutbox(params) {
  return request({ url: '/system/notification/outbox/list', method: 'get', params, cache: false })
}

export function retryNotificationOutbox(id) {
  return request({ url: `/system/notification/outbox/${id}/retry`, method: 'post' })
}

export function dispatchNotificationOutbox(limit = 20) {
  return request({ url: '/system/notification/outbox/dispatch', method: 'post', params: { limit } })
}
