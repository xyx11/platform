import request from '@/utils/request'

export function listDataPermissionRules(params) {
  return request({
    url: '/system/data-permission/rules/page',
    method: 'get',
    params
  })
}

export function createDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rules',
    method: 'post',
    data
  })
}

export function updateDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rules',
    method: 'put',
    data
  })
}

export function deleteDataPermissionRule(ruleId) {
  return request({
    url: '/system/data-permission/rules/' + ruleId,
    method: 'delete'
  })
}
