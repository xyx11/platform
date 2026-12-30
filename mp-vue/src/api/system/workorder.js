import request from '@/utils/request'

export function listWorkOrder(query) {
  return request({ url: '/system/workorder/list', method: 'get', params: query })
}

export function getWorkOrderStats() {
  return request({ url: '/system/workorder/stats', method: 'get' })
}

export function listAssignees() {
  return request({ url: '/system/workorder/assignees', method: 'get' })
}

export function getWorkOrder(id) {
  return request({ url: '/system/workorder/' + id, method: 'get' })
}

export function addWorkOrder(data) {
  return request({ url: '/system/workorder', method: 'post', data })
}

export function assignWorkOrder(id, assigneeId) {
  return request({ url: `/system/workorder/${id}/assign`, method: 'put', params: { assigneeId } })
}

export function startWorkOrder(id) {
  return request({ url: `/system/workorder/${id}/start`, method: 'put' })
}

export function submitWorkOrder(id) {
  return request({ url: `/system/workorder/${id}/submit`, method: 'put' })
}

export function acceptWorkOrder(id) {
  return request({ url: `/system/workorder/${id}/accept`, method: 'put' })
}

export function cancelWorkOrder(id) {
  return request({ url: `/system/workorder/${id}/cancel`, method: 'put' })
}

export function getWorkOrderDetail(id) {
  return request({ url: `/system/workorder/${id}/detail`, method: 'get', cache: false })
}

export function addWorkOrderComment(id, content) {
  return request({ url: `/system/workorder/${id}/comments`, method: 'post', data: { content } })
}

export function deleteWorkOrderComment(id, commentId) {
  return request({ url: `/system/workorder/${id}/comments/${commentId}`, method: 'delete' })
}

export function deleteWorkOrderAttachment(id, attachmentId) {
  return request({ url: `/system/workorder/${id}/attachments/${attachmentId}`, method: 'delete' })
}

export function downloadWorkOrderAttachment(id, attachmentId) {
  return request.get(`/system/workorder/${id}/attachments/${attachmentId}/download`, {}, {
    responseType: 'blob',
    cache: false
  })
}
