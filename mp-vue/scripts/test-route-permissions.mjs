// Guards the workflow page entry points against regressions in route metadata.
// The backend contains the actual authorization check; this metadata keeps
// unauthorized links out of the sidebar and redirects direct URL navigation.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const vueRoot = dirname(dirname(fileURLToPath(import.meta.url)))
const routerSource = readFileSync(join(vueRoot, 'src/router/index.js'), 'utf8')
const layoutSource = readFileSync(join(vueRoot, 'src/layout/index.vue'), 'utf8')

function metaFor(source, name) {
  const match = source.match(
    new RegExp(`name:\\s*'${name}'[\\s\\S]{0,500}?meta:\\s*\\{([^}]*)\\}`)
  )
  assert.ok(match, `missing route/menu definition for ${name}`)
  return match[1]
}

// Pages whose first API call is guarded by @SaCheckPermission("system:workflow:query").
const protectedRoutes = [
  'WorkflowStats',
  'WorkflowDesigner',
  'WorkflowForm',
  'WorkflowFormDesigner',
  'WorkflowDefinition',
  'StartProcess',
  'ProcessInstance',
  'FormDefinition'
]

for (const name of protectedRoutes) {
  assert.match(metaFor(routerSource, name), /permission:\s*'system:workflow:query'/,
    `router entry ${name} must require system:workflow:query`)
}

// These pages query "my own tasks" via endpoints without a workflow permission
// annotation. Task assignees must still be able to open them.
for (const name of ['WorkflowTask', 'TaskManagement']) {
  assert.doesNotMatch(metaFor(routerSource, name), /permission\s*:/,
    `self-service task route ${name} must remain accessible without a role permission`)
}

// The sidebar has its own static copy of routes and filters on meta.permission.
for (const name of ['WorkflowStats', 'WorkflowDesigner', 'WorkflowForm',
  'WorkflowDefinition', 'ProcessInstance']) {
  assert.match(metaFor(layoutSource, name), /permission:\s*'system:workflow:query'/,
    `sidebar entry ${name} must require system:workflow:query`)
}
assert.doesNotMatch(metaFor(layoutSource, 'TaskManagement'), /permission\s*:/,
  'self-service task sidebar entry must remain accessible')

// Data-permission rule management must not be shown to users without its query permission.
assert.match(metaFor(routerSource, 'DataPermission'), /permission:\s*'system:data-permission:query'/,
  'data-permission route must require system:data-permission:query')
assert.match(metaFor(layoutSource, 'DataPermission'), /permission:\s*'system:data-permission:query'/,
  'data-permission sidebar entry must require system:data-permission:query')

// Standard management pages are already filtered in the sidebar. Their router
// entries must carry the same query permission so direct URL navigation gets
// the same guard as sidebar navigation.
const systemQueryRoutes = {
  SysUser: 'system:user:query',
  SysRole: 'system:role:query',
  SysMenu: 'system:menu:query',
  SysDept: 'system:dept:query',
  SysDict: 'system:dict:query',
  SysPost: 'system:post:query',
  SysConfig: 'system:config:query',
  SysLog: 'system:log:query',
  SysLoginLog: 'system:loginlog:query',
  SysNotice: 'system:notice:query',
  SysTodo: 'system:todo:query'
}
for (const [name, permission] of Object.entries(systemQueryRoutes)) {
  const expected = new RegExp(`permission:\\s*'${permission}'`)
  assert.match(metaFor(routerSource, name), expected,
    `router entry ${name} must require ${permission}`)
  assert.match(metaFor(layoutSource, name), expected,
    `sidebar entry ${name} must require ${permission}`)
}

console.log(`route permission contract OK (${protectedRoutes.length + Object.keys(systemQueryRoutes).length} protected routes)`)
