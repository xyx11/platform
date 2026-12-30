let permissionsCacheRaw = null
let permissionsCache = []
let rolesCacheRaw = null
let rolesCache = []

export function getPermissions() {
  let raw = '[]'
  try {
    raw = localStorage.getItem('user_permissions') || '[]'
  } catch (e) {
    return []
  }
  if (raw === permissionsCacheRaw) return permissionsCache
  try {
    const parsed = JSON.parse(raw)
    permissionsCache = Array.isArray(parsed) ? parsed : []
  } catch (e) {
    permissionsCache = []
  }
  permissionsCacheRaw = raw
  return permissionsCache
}

export function getRoles() {
  let raw = '[]'
  try {
    raw = localStorage.getItem('user_roles') || '[]'
  } catch (e) {
    return []
  }
  if (raw === rolesCacheRaw) return rolesCache
  try {
    const parsed = JSON.parse(raw)
    rolesCache = Array.isArray(parsed) ? parsed : []
  } catch (e) {
    rolesCache = []
  }
  rolesCacheRaw = raw
  return rolesCache
}

export function hasPermission(permission) {
  const permissions = getPermissions()
  return permissions.includes('*') || permissions.includes(permission)
}

export function hasRole(role) {
  return getRoles().includes(role)
}
