// Guards the Web performance structure: the initial shell must not pull in the
// whole Element Plus install/icon/CSS bundle, ECharts must stay route-local,
// and the Form Studio draft snapshot must reuse one serialization per change.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const vueRoot = dirname(dirname(fileURLToPath(import.meta.url)))
const read = path => readFileSync(join(vueRoot, path), 'utf8')

const main = read('src/main.js')
assert.ok(!/\bimport\s+ElementPlus\b/.test(main), 'main.js must not install the full Element Plus plugin')
assert.ok(!main.includes('element-plus/dist/index.css'), 'main.js must not import all Element Plus CSS')
assert.ok(main.includes("import { elementPlusIcons } from './plugins/elementPlusIcons'"),
  'main.js must install the explicit icon registry')
for (const style of ['loading', 'message', 'message-box', 'notification']) {
  assert.ok(main.includes(`element-plus/es/components/${style}/style/css`),
    `imperative Element Plus service ${style} must keep its per-component style`)
}

const icons = read('src/plugins/elementPlusIcons.js')
assert.ok(!icons.includes('import * as'), 'icon registry must not use a wildcard import')
const iconNames = new Set([...icons.matchAll(/^\s{2}([A-Z][A-Za-z0-9]+),$/gm)].map(match => match[1]))
assert.equal(iconNames.size, 95, 'explicit icon registry must stay a small, fixed subset')

assert.ok(read('src/App.vue').includes('<el-config-provider :locale="zhCn">'),
  'App.vue must provide the Chinese Element Plus locale after removing app.use(ElementPlus)')

const echarts = read('src/utils/echarts.js')
assert.ok(!/\bfrom ['"]echarts['"]/.test(echarts), 'charts must use the tree-shaken echarts/core entry')
for (const path of ['src/views/dashboard/index.vue', 'src/views/system/workflow/stats.vue',
  'src/views/system/workflow/stats/index.vue']) {
  const source = read(path)
  assert.ok(!/\bfrom ['"]echarts['"]/.test(source), `${path} must not import the full ECharts build`)
  assert.ok(source.includes('@/utils/echarts'), `${path} must use the shared tree-shaken ECharts entry`)
}
const dashboard = read('src/views/dashboard/index.vue')
assert.ok(dashboard.includes("import('@/utils/echarts')"),
  'dashboard charts must remain dynamically imported after first paint')
assert.ok(dashboard.includes('Promise.allSettled(['), 'dashboard statistics requests must run in parallel')

const vite = read('vite.config.js')
assert.ok(!vite.includes("'vendor-element'") && !vite.includes("'vendor-echarts'") && !vite.includes("'vendor-bpmn'"),
  'manualChunks must not force unused Element Plus/ECharts/BPMN libraries into the initial preload')
assert.ok(vite.includes("target: 'es2020'") && vite.includes('cssCodeSplit: true'),
  'build target and CSS code splitting must stay enabled')

const permission = read('src/utils/permission.js')
assert.ok(permission.includes('permissionsCacheRaw') && permission.includes('rolesCacheRaw'),
  'permission lookups must cache parsed localStorage arrays until their raw value changes')
const builder = read('src/views/tool/build/index.vue')
assert.ok(builder.includes('draftSnapshotRevision') && builder.includes('draftSnapshotCache'),
  'Form Studio must reuse its draft snapshot between autosave and history scheduling')
assert.ok((builder.match(/draftRevision \+= 1/g) || []).length >= 2,
  'both autosave and history scheduling must invalidate the cached draft snapshot')
const layout = read('src/layout/index.vue')
assert.ok(!layout.includes('transition: opacity 0.3s cubic-bezier(0.4, 0, 0.2, 1), transform 0.3s'),
  'route out-in transition must not add a 300ms fade before the destination mounts')
assert.ok(layout.includes('@media (prefers-reduced-motion: reduce)'),
  'route transitions must respect prefers-reduced-motion')
for (const config of ['../deploy/k8s/nginx.conf', '../deploy/nginx/micro-platform.conf']) {
  const nginx = readFileSync(join(vueRoot, config), 'utf8')
  assert.ok(nginx.includes('gzip on;') && nginx.includes('gzip_vary on;'),
    `${config} must gzip production JS/CSS`)
  assert.ok(nginx.includes('application/javascript') && nginx.includes('text/css'),
    `${config} must include JS and CSS in gzip_types`)
  assert.ok(nginx.includes('location /assets/') && nginx.includes('expires 1y;'),
    `${config} must cache content-hashed assets for a year`)
  assert.ok(nginx.includes('add_header Cache-Control "public, immutable" always;'),
    `${config} must mark content-hashed assets immutable`)
}

console.log('web performance contract OK (on-demand UI, lazy charts, draft snapshot cache)')
