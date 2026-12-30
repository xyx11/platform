import request from '@/utils/request'

export function listMyMessages(params) {
  return request({ url: '/system/message/my-messages', method: 'get', params, cache: false })
}

export function getUnreadCount() {
  return request({ url: '/system/message/unread-count', method: 'get', cache: false })
}

export function markMessageRead(id) {
  return request({ url: `/system/message/mark-read/${id}`, method: 'post' })
}

export function batchMarkRead(ids) {
  return request({ url: '/system/message/batch-mark-read', method: 'post', data: ids })
}

export function deleteMyMessage(id) {
  return request({ url: `/system/message/my/${id}`, method: 'delete' })
}

export function cleanupMessages(days) {
  return request({ url: '/system/message/cleanup', method: 'post', params: days ? { days } : {} })
}
