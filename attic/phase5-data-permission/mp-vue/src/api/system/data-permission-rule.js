import request from '@/utils/request'

/**
 * 获取数据权限规则列表
 * @param {Object} params - 查询参数
 */
export function listDataPermissionRules(params) {
  return request({
    url: '/system/data-permission/rule/list',
    method: 'get',
    params
  })
}

/**
 * 获取数据权限规则详情
 * @param {Number} id - 规则ID
 */
export function getDataPermissionRule(id) {
  return request({
    url: `/system/data-permission/rule/${id}`,
    method: 'get'
  })
}

/**
 * 创建数据权限规则
 * @param {Object} data - 规则数据
 */
export function createDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rule',
    method: 'post',
    data
  })
}

/**
 * 更新数据权限规则
 * @param {Object} data - 规则数据
 */
export function updateDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rule',
    method: 'put',
    data
  })
}

/**
 * 删除数据权限规则
 * @param {Number} id - 规则ID
 */
export function deleteDataPermissionRule(id) {
  return request({
    url: `/system/data-permission/rule/${id}`,
    method: 'delete'
  })
}

/**
 * 测试数据权限规则
 * @param {Object} data - 测试参数
 */
export function testDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rule/test',
    method: 'post',
    data
  })
}

/**
 * 测试数据权限规则
 * @param {Object} data - 测试参数
 */
export function testDataPermissionRule(data) {
  return request({
    url: '/system/data-permission/rule/test',
    method: 'post',
    data
  })
}