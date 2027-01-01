# 自动质量提升计划

更新时间：2026-12-31
状态：持续迭代中

## 第 196 轮（布局图标操作变成可聚焦、有声明的原生按钮）

- 审计发现水平/侧边布局的 10 个 `.action-btn` 操作和侧边栏折叠
  `.collapse-btn` 都是带 `@click` 的 `<div>`：鼠标能点，键盘 Tab 不可达，
  也没有可访问名字（ElTooltip 的提示不被读屏当按钮名）。
- 将水平 5 个、侧边栏 6 个改为 `<button type="button">`；补
  `aria-label`（切换布局/深色/刷新/全屏/通知、展开/收起侧边栏），折叠按钮
  另加 `aria-expanded` 与 `aria-controls="site-sidebar"`（`aside id`）。
  `.action-btn/.collapse-btn` 去掉原生按钮边框背景；`:focus-visible` 2px
  `#0a84ff` 焦点环。`toggleLayoutMode` 改 async：`await nextTick()` 后
  聚焦新布局里同名切换按钮（`aria-label` 变体），切换不丢焦点。
- 契约：`test-workflow-form-schema.mjs` 断言无 clickable div、10 个按钮、
  aria-label、折叠/展开 aria-expanded、toggle 后 focus；`test:workflow-forms`、
  route19、web-performance、build5.10s（`assets/index.CFtSTB0U.js`）通过。
- host 3001 Chrome 9366：top 5 个按钮全为 `<button>`+非空名字
  （切换到侧边栏模式/切换深色模式/刷新页面/全屏/消息通知）；焦点环
  3px solid（Chrome 放大后）可见；click 切换布局后 active 仍在
  “切换到顶部菜单模式”，侧边栏 5 按钮 + collapse-btn 全名（收起侧边栏/
  aria-expanded=true/aria-controls=site-sidebar）；折叠后 label 变
  “展开侧边栏”、expanded=false；切回水平后焦点回“切换到侧边栏模式”；
  theme click 后 dark=true 且 label 变“切换浅色模式”，再点恢复；
  axe（button-name, aria-allowed-attr）violations[]，EXC[] HTTP[]。
  截图：`screenshots/form-studio-196-header-button-focus.png`。
  注：CDP 合成 Enter 未触发按钮 native click（headless 无文本 hit-test），随后用
  `document.activeElement.click()` 验证 click 与焦点；DOM 语义已确认为真 button。
- 已 ci-local 通过、重建镜像并 rollout（pod `micro-frontend-679ff4b4d4-fq5rj`，
  18080 入口 `assets/index.CFtSTB0U.js`）；18080 复验 5 个 top buttons 均
  BUTTON+aria-label，focus outline solid 3px；click 切换后焦点落 sidebar 的
  “切换到顶部菜单模式”，collapse-btn 的 aria-label/expanded/controls 正确，
  axe(button-name/aria-allowed-attr) violations[]；最后切回水平并确认 active
  回到“切换到侧边栏模式”。`EXC[]`、`HTTP[]`。截图带 `-k8s`。

## 第 195 轮（主导航当前项可被屏幕阅读器识别）

- 验收后发现：`/tool/build` 时顶层「系统工具」虽有 `.is-active` 和
  `role="menuitem"`、tabindex=0，但没有 `aria-current`；axe 不报错，但屏幕
  阅读器无法从菜单项本身得知当前所在页面。
- 在 `mp-vue/src/layout/index.vue` 的 `syncTopMenuA11y` 中，遍历可见顶层
  菜单：`.is-active` 时 `setAttribute('aria-current', 'page')`，否则
  `removeAttribute('aria-current')`。现有 MutationObserver（class 变化）会
  在路由切换时重新同步。`test-workflow-form-schema.mjs` 加 3 条源码断言。
- host Chrome 9365 实测：`/tool/build` 时 top-nav 中 `系统工具` 是唯一
  `[aria-current]` 且值为 page；点击「首页」到 /dashboard 后仅「首页」
  aria-current=page、系统工具旧值清除；回 /tool/build 后恢复系统工具。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-195-aria-current.png`。
- 另复验 axe 剩余 aria-valid-attr-value 4 为 incomplete（不是 violation），
  `document.getElementById` 对4个 aria-controls 目标都存在——是 axe 对未渲染
  popper 的不确定性，不作为缺陷修改。`test:workflow-forms`、route19、
  test:web-performance、build 5.17s（入口 `assets/index.CI2s4wfP.js`）通过。
- 已 ci-local 通过、重建镜像并 rollout（pod `micro-frontend-7fd8c587cc-rf2rw`，
  18080 入口同上）；kind 上复验 `/tool/build` 唯一 `系统工具` aria-current=page，
  点击「首页」后仅「首页」为 page，回 Form Studio 后恢复系统工具；
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-195-aria-current-k8s.png`。

## 第 194 轮（Tab 离开主导航弹出子菜单时关闭并去相邻顶层菜单）

- 193 轮遗留：从 `.el-menu--popup` 里的项按 Tab，Chromium 的默认顺序先回到
  opener 且 `aria-expanded` 仍为 true，再按一次才到下一顶层菜单。键盘用户的
  菜单状态和焦点位置不一致。
- 在 `mp-vue/src/layout/index.vue` 的 `handleTopNavKeydown` 弹出分支新增
  `Tab` 分支：找到当前 `aria-expanded=true` 的 opener，`preventDefault()` 后
  click 标题关闭子菜单，按 `event.shiftKey ? -1 : 1` 选择相邻顶层菜单并
  `await nextTick(); next?.focus()`。`scripts/test-workflow-form-schema.mjs`
  新增 `topNavPopupSource` 源码断言。
- host Chrome 9364 实测：聚焦「系统管理」按 Enter → 用户管理(inPopup)；
  Tab → 系统监控, 系统管理 aria-expanded=false，可见 popup 项 0；
  Shift+Tab 回系统管理；再 Enter → 子菜单，Shift+Tab → 首页，expanded=false。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-194-topnav-tab-out.png`。
- `test:workflow-forms`、route 19、test:web-performance、build 5.34s
  （入口 `assets/index.arGQIIrr.js`）通过。已 ci-local 通过、重建镜像并
  rollout（pod `micro-frontend-7b548ffd46-b9l9l`，18080 入口同上）；kind
  复验 Enter→子菜单、Tab→系统监控且 expanded=false、Shift+Tab 回系统管理、
  再次 Enter/Shift+Tab→首页；`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-194-topnav-tab-out-k8s.png`。

## 第 193 轮（主导航子菜单修正 Element Plus 误生成的 ariahaspopup）

- DOM 审计发现主导航两个 `.el-sub-menu` 的 `<li role="menuitem">` 上实际挂着
  `ariahaspopup="true"`（少一个连字符），没有标准的 `aria-haspopup`。来源是
  `element-plus/es/components/menu/src/sub-menu.mjs` 用 `ariaHaspopup: true`
  渲染，HTML 会把它小写成无效属性；`aria-expanded` 则被 Vue 正常处理。
- 在 `mp-vue/src/layout/index.vue` 的 `syncTopMenuA11y` 中同时修正：遍历
  `.top-nav .el-sub-menu`，发现 `ariahaspopup` 时写入
  `aria-haspopup="menu"` 并删除旧属性。MutationObserver 会继续覆盖 Element Plus
  后续重渲染造成的回退。`mp-vue/scripts/test-workflow-form-schema.mjs` 加 3 条
  源码断言。
- 验证（host Chrome 9363）：`attrs` 现在为
  `[..., aria-expanded, tabindex, aria-haspopup]`，`aria-haspopup=menu`，
  `document.querySelectorAll('[ariahaspopup]').length === 0`；聚焦
  `.top-nav .el-sub-menu` 后 Enter 进入「用户管理」，`aria-expanded=true`；
  ArrowDown 留在子菜单，Escape 回到 opener 且 `aria-expanded=false`。
  `test:workflow-forms`、`test:route-permissions`(19)、
  `test:web-performance`、build 5.18s（入口 `assets/index.BMzqruae.js`）通过。
  截图：`screenshots/form-studio-193-aria-haspopup.png`。
- 尚未处理：从弹出子菜单项按 Tab，Chromium 会先回到 opener 并保持展开，
  第二次 Tab 才到下一个顶层菜单；这是以前轮次留下的 Element Plus 原生 Tab
  顺序行为，本轮只记录，不算作已修复。
- 已 ci-local 通过、重建镜像并 rollout（pod `micro-frontend-54b794fdc-h4glt`，
  18080 入口 `assets/index.BMzqruae.js`）；kind 上复验两个子菜单
  `aria-haspopup="menu"`、没有 `ariahaspopup`，Enter→用户管理、
  Escape→opener 且 expanded=false；`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-193-aria-haspopup-k8s.png`。

## 第 192 轮（Form Studio 自定义文本按钮/拖动柄达到 24px 最小可点击尺寸）

- 用 DOM 尺寸审计 `button,a[href],input,textarea,select,[role=button],[tabindex=0]`：
  自定义 `.text-button`（从表单库打开/示例/清空）实测高 21px；每张字段卡的
  `.drag-handle` 只有 20×24px，均小于 WCAG 2.2 SC 2.5.8 的 24px 目标。
- 修改 `mp-vue/src/views/tool/build/index.vue`：`.text-button` 改
  `display: inline-flex; align-items: center; min-height: 24px; padding: 2px 2px;`；
  `.drag-handle` 由 left:10/width:20 改为 left:8/width:24（中心位置不变），
  高度仍 24。`test-workflow-form-schema.mjs` 增加源码契约断言。
- `test:workflow-forms`、`test:route-permissions`(19)、
  `test:web-performance`、build 5.13s（入口 `assets/index.O2q1O1hd.js`）通过。
- host 3001 重新量测：3 个 `.text-button` 和 8 个 `.drag-handle` 从
  `<24px` 列表中消失，按钮至少 24px 高、拖动柄 24×24；截图
  `screenshots/form-studio-192-target-size.png`。仍存在 Element Plus 内部
  数字输入 spin 按钮（32×15）及内层 input（外层 wrapper 32px）的测量项，
  未在本轮改动。
- ci-local 通过、重建镜像并 rollout（pod `micro-frontend-9b777788d-fpmnv`，
  18080 入口 `assets/index.O2q1O1hd.js`）；18080 DOM-only 复测：
  `.text-button` 76/28/28 ×24，9 个 `.drag-handle` 24×24，
  `K8S_SMALL_TARGETS` 中已无它们；`exceptions=[]`、`httpFailures=[]`。
  截图 `screenshots/form-studio-192-target-size-k8s.png`。

## 第 191 轮（未过滤时在结果卡按 Esc 也回到搜索框）

- 延续 188/190 轮键盘审计：组件库没有输入查询时，唯一的 `.palette-card`
  仍然是 list 的 tab stop；但 `handlePaletteCardKeydown` 的 Escape 分支
  以 `paletteQuery.value` 为条件，按 Esc 没反应，焦点留在结果卡。
- 修改 `mp-vue/src/views/tool/build/index.vue`：结果卡上的 Escape 不再要求
  有查询值，先 preventDefault/stopPropagation，清空 `paletteQuery` 和
  `paletteActiveType`，nextTick 聚焦 `.palette-search input`。过滤时的行为
  不变，仍只清空筛选。
- `test-workflow-form-schema.mjs` 更新断言；`test:workflow-forms`、
  `test:route-permissions`(19)、`test:web-performance`、build 5.18s
  （入口 `assets/index.BuzpRJci.js`）通过。
- host Chrome 9361 基线：query='' 时聚焦 palette 结果卡（type=input）后按
  Esc，activeIsSearch=false、activeIsCard=true；修复后 activeIsSearch=true、
  query=''、tabbable=1。截图：
  `screenshots/form-studio-191-unfiltered-escape-after.png`。
- ci-local 通过、重建镜像并 rollout（pod `micro-frontend-865444c594-fhjrl`，
  18080 入口 `assets/index.BuzpRJci.js`）；kind 生产构建 DOM-only 复验：
  query='' 时聚焦 palette 结果卡按 Esc，焦点回到搜索框、query=''、cards=69；
  `exceptions=[]`、`httpFailures=[]`。截图带 `-k8s`。

## 第 190 轮（Tab 聚焦字段卡即选中，快捷键作用于当前字段）

- 键盘复审发现：`.field-card` 只有 click、Enter、Space 会调用
  `selectComponent(element)`，仅 Tab 聚焦卡时不会更新 `selectedId`。
  基线实测：当前选中「姓名」，用 Tab/聚焦方式到「到访部门」后
  activeElement=该卡但 `selectedId` 仍是「姓名」，按 Ctrl+D 复制出的也是
  姓名而不是当前聚焦的到访部门。
- 修复：给字段卡加 `@focus="selectComponent(element)"`，聚焦即在
  invalid tree JSON 的现有 guard 允许时同步 `selectedId`；之后
  Ctrl+D/Delete、检查器、上下移动都作用于当前聚焦字段。
- `test-workflow-form-schema.mjs` 加断言 `@focus="selectComponent(element)"`。
  `test:workflow-forms`、`test:route-permissions`(19)、`test:web-performance`、
  build 5.23s（入口 `assets/index.CGca_bwJ.js`）通过。
- host Chrome 9360 实测：聚焦「到访部门」后 selectedId 跟随、
  aria-label 含「已选中」且 activeIsSelected=true；Ctrl+D 后 labels 出现
  两个「到访部门」（原姓名仍 1 个），count 10。截图：
  `screenshots/form-studio-190-focus-selects.png`。
- kind 生产 18080（DOM-only，pod `micro-frontend-656947456-rf2rq`，入口
  `assets/index.CGca_bwJ.js`）同样验证：聚焦到访部门后 `.field-card.selected`
  同步，Ctrl+D 后 count=10，到访部门变 2 个而姓名仍 1 个；
  `exceptions=[]`、`httpFailures=[]`。截图带 `-k8s`。

## 第 189 轮（快捷键说明与搜索框提示同步 Esc 返回搜索）

- 第 188 轮让组件库过滤结果卡上的 Esc 可以清空过滤并回到搜索框，但搜索框
  title 仍写「Esc 清空」，快捷键帮助仍写「搜索框清空筛选」；本次将
  `mp-vue/src/views/tool/build/index.vue` 的搜索框 title 改为
  「搜索组件（Ctrl/⌘ + K 或 /，↓ 进入结果，Esc 返回搜索）」，快捷键
  面板对应行改为「清空组件搜索 / 在搜索框或结果卡按 Esc」，让新键盘路径
  在界面提示中可发现。
- `mp-vue/scripts/test-workflow-form-schema.mjs` 增加文案契约断言；
  `test:workflow-forms`、`test:route-permissions`(19)、
  `test:web-performance` 与 build 5.14s（入口 `assets/index.BTyNo3x5.js`）
  通过。
- host Chrome 9359 实测：搜索框 title 含「↓ 进入结果，Esc 返回搜索」；
  按 `?` 打开快捷键面板，8 行快捷键，含「清空组件搜索」及
  「在搜索框或结果卡按 Esc」。截图：
  `screenshots/form-studio-189-shortcut-help-copy.png`。
- ci-local 通过、重建镜像并 rollout（pod `micro-frontend-855d4c7b-rhdsg`，
  18080 入口 `assets/index.BTyNo3x5.js`）；kind 生产构建上同样验证
  搜索框 title、快捷键面板 8 行与「清空组件搜索」文案；
  `exceptions=[]`、`httpFailures=[]`。另存 `-k8s.png` 截图。

## 第 188 轮（过滤结果卡按 Esc 回到搜索框）

- 188 轮键盘流程审计：组件库过滤后，ArrowDown/Up/Home/End 能在结果卡间
  移动焦点，但 Escape 只在搜索输入框上处理；焦点在结果卡时按 Esc 不清空
  过滤、也不回搜索框。`handlePaletteCardKeydown(event, type)` 现在先处理
  `event.key === 'Escape' && paletteQuery.value`：preventDefault +
  stopPropagation，清空 `paletteQuery`、`paletteActiveType=null`，并
  `nextTick(() => paletteSearchInput.value?.focus())` 返回搜索框。
- `test-workflow-form-schema.mjs` 新增源码断言；`test:workflow-forms`、
  `test:route-permissions`(19)、`test:web-performance`、build 5.13s
  （入口 `assets/index.wq58dJ86.js`）通过。
- host 3001 Chrome 9357 实测（`/tmp/dsh-round188-palette-card-escape-smoke.mjs`）：
  输入 `日期` 后 cards=5，ArrowDown 后 activeElement=BUTTON
  `.palette-card` 且 data-palette-type=date、输入值仍为 日期；按 Esc 后
  query 为空、cards=69、activeElement 回到 `.palette-search input`。
  `exceptions=[]`、httpFailures=[]。截图：
  `screenshots/form-studio-188-card-focused.png`、
  `screenshots/form-studio-188-escape-back-to-search.png`。
- 已 ci-local 通过、重建镜像并 rollout（pod `micro-frontend-6489d7fc75-tww5b`，
  18080 入口 `assets/index.wq58dJ86.js`）；18080 生产构建上同样验证
  filtered cards=5 → ArrowDown active card(date) → Escape 后 query 为空、
  cards=69、焦点回搜索框。`exceptions=[]`、httpFailures=[]。截图带 `-k8s`。

## 第 187 轮（再次实测空闲预取仍不值；哈希资源加 immutable）

- 第 186 轮 shorten fade 后用户继续问“快 100 倍”，又验证了一次“dashboard
  空闲预热 Form Studio”的上限：router 加共享 `loadFormStudio` loader 与
  `router.afterEach` + `requestIdleCallback`，增加性能契约断言。等待
  FieldControl 等全部 chunk 加载完（afterDash 1608ms）后切表单页，
  fromStart 126ms，对比无预取的 143ms 只快约 12%；dashboard 冷启动
  resources 40→71、transfer 452,073B→714,731B（多 25 个 chunk）。
  后续切换中位 72–85ms 与无预取 72–81ms 基本一样。结论：**额外大范围
  下载不值**，回退 router/test（生产入口回到 `assets/index.sMdsG-Re.js`），
  重建并再次 rollout。
- 保留的改动：在 `deploy/k8s/nginx.conf` 与
  `deploy/nginx/micro-platform.conf` 的 `/assets/` 缓存在 `expires 1y`
  外增加 `add_header Cache-Control "public, immutable" always;`。
  `test:web-performance` 新增 immutable 断言；两个 server-block 配置经
  nginx:1.27-alpine `nginx -t`（包在 events/http wrapper）通过。
  `npm run test:web-performance` / route-permissions(19) /
  workflow-forms 通过，`ci-local --skip-build --release v0.15.0` 通过；
  rebuild 镜像 + kind rollout 后 18080 200。curl -I 返回
  `Cache-Control: max-age=31536000`、`Cache-Control: public, immutable`、
  `Vary: Accept-Encoding`、`Expires`。普通刷新 (非 ignoreCache) 反复测量：
  94→85ms、resources 41（36 from cache）、transfer 2189→2005B，变化微小。

## 第 186 轮（去掉路由切换的 300ms 空等）

- 接 185 轮的实测：Form Studio 首次从 dashboard 切换约 427ms，其中 CPU
  大部分 time 是 idle，但路由 `<transition name="fade" mode="out-in">`
  的 `.fade-enter-active/.fade-leave-active` 固定 `transition: ... 0.3s`，
  out-in 必须先等旧页淡出 0.3s，才挂载 Form Studio。`tabs-fade` 的 0.3s
  是标签页自身动画，未动。
- `mp-vue/src/layout/index.vue` 的路由 fade 改为
  `.fade-enter-active { transition: opacity 0.08s ease-out; }`、
  `.fade-leave-active { transition: opacity 0.05s ease-in; }`，去掉
  transform；新增 `@media (prefers-reduced-motion: reduce)` 下两段
  transition `none`。`mp-vue/scripts/test-web-performance.mjs` 增加
  “不能再出现 300ms 路由 transition、必须有 reduced-motion”断言。
- `npm run test:workflow-forms`、`test:route-permissions`（19）、
  `test:web-performance`、`npm run build`（5.17s，入口
  `assets/index.sMdsG-Re.js`，Form Studio 路由 chunk 为
  `assets/index.DRDLkFNS.js`）通过。host 3001 Chrome 9355 复跑同一
  `dsh-perf100-baseline.mjs` harness：首次 dashboard→Form Studio `158ms`
  （before 427ms，约 2.7x 快），同页连续 5 次：`77/82/83/72/74ms`
  （median 77ms）。仍不是 100x；这次砍掉的是此前隐藏在 out-in 过渡里的
  固定等待，根因证据与用户报告一致。
- 已重建镜像并 rollout 到 pod `micro-frontend-6f67fb94f-fb9wc`（18080
  入口 `assets/index.sMdsG-Re.js`）；同一生产 harness 实测首次切换
  `fromStart=143ms`（185 轮 427ms，约 3.0x 快），hard reload FCP 132ms
  （185轮 172ms）、transfer 516,396B 持平；页面连续 5 次切换
  `98/99/80/81/72ms`（median 81ms）。`npm run test:route-permissions`
  等契约与 `scripts/ci-local.sh --skip-build --release v0.15.0` 通过。

## 第 185 轮（生产前端传输压缩与静态资源缓存）

- 用户要求「让这个快100倍」。先在 18080 生产构建（Chrome 9354，清缓存）
  实测基线：硬刷新 Form Studio 63 个请求，transfer 1,643,950B、
  decoded 1,625,050B，FCP 144ms；从 dashboard 首次导航到 Form Studio 约
  427ms；dashboard 冷启动 40 个请求 transfer 1,366,928B、FCP 76ms。
- 发现 `deploy/k8s/nginx.conf` 与 `deploy/nginx/micro-platform.conf`
  都没开 gzip，也没有给带内容哈希的 `/assets/` 缓存头。两份配置均新增
  `gzip on/gzip_vary on/gzip_proxied any/gzip_comp_level 6/gzip_min_length 1024`
  及 JS/CSS/JSON/SVG gzip_types；`location /assets/ { expires 1y; }`
  让当前 hash 文件名产生 `Cache-Control: max-age=31536000`（没有覆盖
  server 级安全响应头）。`docker run --add-host micro-system:127.0.0.1
  ... nginx -t` 语法通过（首次因 docker 内不能解析 upstream 失败），
  `DOCKER_CONFIG=/tmp/dsh-docker-config SKIP_FRONTEND_BUILD=1
  bash deploy/k8s/build-images.sh` + kind rollout 后，curl 返回
  `Content-Encoding: gzip`、`Vary: Accept-Encoding`、`Cache-Control:
  max-age=31536000`、Expires。入口仍为 `assets/index.bkibnBeU.js`。
- 复测（同一生产脚本、缓存禁用）：硬刷新 transfer 516,334B（约为原来
  1/3.18）、decoded 1,625,050，63 个资源；dashboard 冷启动
  452,011B（约 1/3.02）。但端到端 FCP 172ms、SPA 416–427ms，**并未
  快 100 倍，甚至本地首屏时间基本持平**——主要变轻的是网络字节数；
  gzip 的解压/分片请求开销在 localhost 可见。
- 尝试过在 dashboard 空闲后 prefetch Form Studio 的 26 个 chunk：两处
  `router.afterEach/requestIdleCallback`，并改共享 lazy loader、加
  test:web-performance 断言。提前加载后 SPA 转场约 349ms（rAF 计时，
  基线 426ms，约快 18%），但有额外 26 个资源请求，且不达目标；**已
  全部回退**，最终部署是无 prefetch 的 gzip-only 版本。无证据证明
  100x 可达，不应宣称达成；若继续需优化 Studio 首次 mount（约 314ms
  MutationObserver，CPU profile 大多 idle，需更细 trace）或做缓存/
  pre-render 架构改造。
- 测试：`npm run test:web-performance`（新增断言：两份 nginx 有 gzip
  与 /assets/ expires）、`test:workflow-forms`、`test:route-permissions`、
  `npm run build`（5.46s 入口 `assets/index.bkibnBeU.js`）全部通过。
  nginx 配置检查和 18080 curl header 已验证，kind 200。待跑最终
  `scripts/ci-local.sh --skip-build --release v0.15.0`、清理 Chrome 9354
  (job bash-989190202fda4dbf，profile `/tmp/dsh-chrome-perf100`)，然后
  最终回复（诚实说明 3.18x 传输提升、100x 未达）。

## 第 184 轮（顶部主导航键盘可达，子菜单方向键与 Esc 可用）

- 390×844 审计发现顶部导航虽然已有名称，但 Element Plus 在 183 轮的溢出处理
  之后把主菜单项 `tabIndex` 设为 -1；菜单是 hover 触发，键盘 Enter 也无法
  展开子菜单。`syncTopMenuA11y()` 现在也把主菜单项设为 `tabIndex=0`，顶部
  `el-menu` 改用 `menu-trigger="click"`，并新增 `handleTopNavKeydown`：
  主菜单 ArrowLeft/Right、Home/End 移动；Enter/Space 激活；子菜单
  ArrowUp/Down、Home/End、Enter/Space、Esc 都有处理，Esc 关闭并把焦点还给
  展开它的顶级菜单项（绑定在 document 上，onBeforeUnmount 解绑）。
- 注意 Element Plus 的 horizontal 菜单自己会在 Escape 时只改变焦点、不收起
  popup，并在冒泡阶段提前 `preventDefault`；我们最初在冒泡阶段注册导致 handler
  被 defaultPrevented 短路。最终用 capture phase 监听，实测 Esc 后
  `.el-sub-menu[aria-expanded]` 从 true→false、1000ms 后可见 popup 从 1→0，
  焦点回到「系统管理」。
- 焦点环：Element Plus 的 `.el-menu--horizontal .el-menu-item:not(.is-disabled):focus`
  会 `outline:none` 覆盖普通规则；顶部 rule 加可见 outline，popup 的 teleported
  `.el-menu--popup .el-menu-item:focus-visible` 规则加 `!important`（并放在
  scoped 样式内用 `:global`，因为 popup 被 teleport 到 body 之外）。
- 契约测试锁定 capture listener、popup focus-visible 规则、menu-trigger、
  arrow/Enter keys；`test:workflow-forms`、19 条 route permission、web-performance
  通过；build 5.92 秒，入口 `assets/index.bkibnBeU.js`。
- host Chrome 9353（390×844）实测：3 个顶级菜单项 tabIndex=0；
  Tab 到「首页」有可见 outline；ArrowRight→「系统管理」；Enter 进入子菜单
  焦点到「用户管理」且子菜单可见；ArrowDown→角色管理、End→任务管理、
  Home→用户管理、ArrowRight→角色管理；Esc→焦点回系统管理、菜单关闭。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-184-topnav-keyboard-focus.png`、
  `screenshots/form-studio-184-topnav-keyboard-submenu.png`、
  `screenshots/form-studio-184-topnav-keyboard-escape-closed.png`。
- 已重建 kind 前端镜像并 rollout（pod `micro-frontend-74dd6bd685-lbbhl`，18080
  入口 `assets/index.bkibnBeU.js`）；18080 生产构建 390×844 独立复验：
  3 个顶级菜单 tabIndex=0，Tab 可到「首页」，ArrowRight→系统管理，
  Enter 子菜单可打开且焦点/焦点环落到「用户管理」，ArrowDown/End/Home
  正常，Esc 后 aria-expanded=false、可见 popup=0、焦点回系统管理。
  `exceptions=[]`、`httpFailures=[]`。K8s 截图：
  `screenshots/form-studio-184-topnav-keyboard-submenu-k8s.png`、
  `screenshots/form-studio-184-topnav-keyboard-escape-closed-k8s.png`。

## 第 183 轮（窄屏主导航换到第二行，补上溢出菜单名称）

- 390×844 移动端 axe（第 182 轮后首次）报出 2 个 violations：
  `aria-command-name`：Element Plus 横向菜单自动插入的 `.el-sub-menu__hide-arrow`
  `role=menuitem` 只有一个 MoreFilled 图标，没有无障碍名称；
  `scrollable-region-focusable`：`ul[role=menubar]` 被挤到 0 宽（`scrollWidth=64`），
  横向滚动区没有键盘入口。根因是 390 宽时 `.top-nav-left` 只剩 32px，
  `overflow:hidden` 把主导航裁没了；桌面 1440px 显示正常。
- 同时发现 `mp-vue/src/layout/index.vue` 的 `<style>` 在 `page-loading` 规则
  **之前** 就关闭，后续 `.page-loading`、`@keyframes spin` 长期是死 CSS；
  已把 `</style>` 移到真正 EOF，并恢复 `page-loading` 的遮罩与 spin 动画。
- `layout/index.vue` 增加 `@media (max-width: 1023px)`：`.top-nav` `flex-wrap: wrap`，
  `.top-nav-left` `order:2 / flex-basis:100%`，隐藏 logo，水平菜单占满 366px；
  菜单项/子菜单高度 44px，`.top-nav-right` 留第一行并 `margin-left:auto`。
  新增 `syncTopMenuA11y()` + `MutationObserver`（观察布局容器 childList/subtree 与
  class 变化）给自动生成的溢出菜单设置 `aria-label="更多导航菜单"`，并在
  `onBeforeUnmount` 断开；`@media` 与 `page-loading` 一起由契约测试锁定样式闭合位置。
- `test-workflow-forms` / route(19) / web-performance 通过；build 5.75s，入口
  `assets/index.B9aE7PXv.js`，编译 CSS 同时包含 `max-width:1023px` 和 `page-loading`。
- host Chrome 9352 390×844 实测：导航高 89，菜单 x=12→378 w=366，
  `menuSW=menuCW=366`，`hideArrow` aria-label=`更多导航菜单`；axe violations 2→0
  （incomplete aria-valid-attr-value4、color-contrast27）；`exceptions=[]`、
  `httpFailures=[]`。resize 1440 后菜单恢复 4 个完整子项、无 hide-arrow；
  再回 390 后 `更多导航菜单` 仍被重新设置。截图
  `screenshots/form-studio-183-mobile-main.png`、`form-studio-183-mobile-nav-regions.png`。
- 已重建并 rollout（入口 `assets/index.B9aE7PXv.js`，pod
  `micro-frontend-74dff4645-bl4n4`）；18080 生产构建在 390×844 独立复验：
  导航高 89、menu 366、`hideName=更多导航菜单`，axe violations=[]、
  `exceptions=[]`、`httpFailures=[]`。K8s 截图
  `screenshots/form-studio-183-mobile-main-k8s.png`（注：incomplete 的
  color-contrast 数因内容高度不同为 20，不是 violations）。

## 第 182 轮（Form Studio 五个弹窗适配 390px 手机窄屏）

- 问题：Element Plus `.el-dialog` 只有 `width: var(--el-dialog-width)`，没有
  `max-width`。在 390×844 视口打开 560px 快捷键对话框时，右侧溢出 170px，
  x=0 → right=560，只有关闭按钮位于 x512-560（屏幕外，无法点击）。
  `preview-data-dialog`、`preview-dialog`、`library-dialog` 与
  `library-list-dialog` 同样可能超出窄屏。
- 修复：`index.vue` 给表单库列表 dialog 新增 `library-list-dialog` 类，并添加
  `:global(.preview-dialog), :global(.preview-data-dialog),
  :global(.shortcut-help-dialog), :global(.library-dialog),
  :global(.library-list-dialog) { max-width: calc(100vw - 24px); }`；
  `.shortcut-row dt` 加 `flex: 0 0 auto; white-space: nowrap`，避免 390px
  下「重做」被拆成两行。契约测试锁定五类弹窗 max-width 与不换行规则。
- 复验：Chrome 9351 在 `Emulation.setDeviceMetricsOverride` 390×844
  `deviceScaleFactor:2` 下逐个打开五个 dialog，`getBoundingClientRect()`
  全部 x=12/width=366/right=378/vw=390/doc scrollWidth=390，关闭按钮均在屏内
  （closeIn=true），overflow=false；快捷键 8 个 `dt` 行高均 18px
  white-space=nowrap。`npm run test:workflow-forms`、route(19)、
  web-performance、`npm run build` 5.99s（入口 `assets/index.D15kz-d1.js`）
  通过。截图：`screenshots/form-studio-182-shortcut-mobile.png`、
  `form-studio-182-preview-mobile.png`、`form-studio-182-preview-data-mobile.png`、
  `form-studio-182-library-save-mobile.png`、`form-studio-182-library-list-mobile.png`；
  修复前：`form-studio-182-mobile-dialog-overflow.png`。
- 已构建前端镜像并 rollout（pod `micro-frontend-97f76585c-ckx82`，18080 入口
  `assets/index.D15kz-d1.js`）。18080 生产构建在 390×844 下真实操作 5 个
  dialog：快捷键/预览/数据预览（导入单字段、填写并提交）/存入表单库/从表单库
  打开均 x=12、width=366、right=378、docScrollWidth=390、关闭按钮在屏内；
  同时 axe violations=[]、exceptions=[]、httpFailures=[]。
  截图：`form-studio-182-*-mobile-k8s.png`。

## 第 181 轮（Form Studio 快捷键帮助：按 ? 或点「快捷键」随时查看）

- 新增 `<button class="shortcut-help-button" aria-label="查看键盘快捷键"
  aria-keyshortcuts="?">快捷键</button>` 与
  `<el-dialog class="shortcut-help-dialog" title="Form Studio 快捷键">`：
  8 行快捷键速查（搜索组件、撤销、重做、保存草稿、复制所选字段、删除所选
  字段、组件库 ↑↓/Enter、搜索框 Esc），并注明输入框内不抢按键。
  `handleStudioShortcut` 在既有 `isBlockingOverlayOpen()` guard 后增加
  `event.key === '?'` 分支（`isEditableTarget` 直接 return）；
  `openShortcutHelp()` / `restoreShortcutHelpFocus()` 记录并在关闭后恢复
  触发元素焦点（空时回退到 `focusFieldCard(selectedId)`），依赖既有
  `@closed` 触发。
- 合同：`test-workflow-form-schema.mjs` 增加 `?`/`aria-keyshortcuts`、
  `shortcut-list` 行、按钮、dialog、输入盒守卫、焦点恢复函数断言。
  `test:workflow-forms`、route(19)、`test:web-performance`、`npm run build`
  6.05s 通过（入口 `assets/index.31Q6p1eR.js`）。
- host Chrome 9350 实测：焦点字段卡按 `?` 打开，8 行、焦点在 dialog 内部、
  `axe.run` violations=[]；Esc 后 `shortcutHelpVisible=false`，焦点回字段卡；
  点击按钮打开再 Esc，焦点回按钮；在 `.form-title-input` 输入 `?` 不打开
  帮助（value 正常写入）。`exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-181-shortcut-help.png`。
- 重要测试法：Chrome headless 对 CDP `Input.dispatchKeyEvent` 的真实 `?`
  会打开 `chrome://settings/help` 新标签并让工具页 `visibilityState=hidden`，
  使 Element Plus dialog 的 leave transition/焦点恢复看似坏掉。验证
  window keydown handler 时改用页面内 `KeyboardEvent`（target=activeElement，
  bubbles:true）；对 dialog 等过渡 UI，等 fade 完（≥450ms）再做 axe，否则
  会得到过渡中的 `color-contrast` 假阳性。
- 已构建并 rollout 前端镜像（pod `micro-frontend-5f95cfc4-xsswz`）；18080
  入口为 `assets/index.31Q6p1eR.js`，3001/8082/18080 均 200。在 18080
  生产构建 DOM-only 复验：`?` 打开 8 行帮助、焦点在 dialog 内、axe
  violations=[]；Esc 后 dialog 消失且焦点回字段卡；点击按钮开/关后焦点
  回按钮；标题输入框内输入 `?` 不打开帮助。`exceptions=[]`、`httpFailures=[]`。
  截图 `screenshots/form-studio-181-shortcut-help-k8s.png`。

## 第 180 轮（表单库搜索按 Esc 清空筛选，再按 Esc 关闭弹窗）

- 承接第 179 轮组件库搜索的 Esc 清空体验：表单库「从表单库打开」弹窗的
  搜索框原来输入「回访」后按 Esc 会直接关闭整个弹窗，丢失当前搜索上下文，
  想清空筛选只能手动全选删除。
- 新增 `handleLibrarySearchKeydown(event)` 并绑到 `el-input @keydown`：
  仅在 `event.key === 'Escape' && librarySearch.value` 时
  `preventDefault()`/`stopPropagation()`、清空 `librarySearch`，`nextTick`
  后把焦点保留在 `librarySearchInput`；搜索为空时不拦截 Esc，Element Plus
  仍按原行为关闭弹窗。输入框新增 `title="搜索表单库（Esc 清空）"` 提示。
- 合同与测试：`test-workflow-form-schema.mjs` 新增源码断言（`@keydown`
  绑定、Escape 分支必须同时 preventDefault/stopPropagation、清空 query、
  重聚焦输入框、空 query 不拦截）；`npm run test:workflow-forms`、
  `test:route-permissions`(19)、`test:web-performance`、`npm run build`
  （入口 `assets/index.BO1gy7fh.js`）通过。
- host Chrome 9349 实测（临时插入两条 form_definition 数据）：打开
  「从表单库打开」列表 2 条；搜索「回访」→ 1/2 条；第 1 次 Esc →
  输入空、恢复 2/2 条、焦点仍在搜索框、弹窗保持打开；第 2 次 Esc →
  `libraryListVisible=false` 关闭。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-180-library-filtered.png`、
  `screenshots/form-studio-180-library-escape-clears.png`。
  该次 smoke 使用的 `qa_library_180_visit`、`qa_library_180_equip` 临时
  表单定义记录须在收尾时删除。
- 已重建并 rollout kind 前端（pod `micro-frontend-5857d6648-zgnst`，
  入口 `assets/index.BO1gy7fh.js`）。18080 生产构建复验：库内 2 条，
  搜「回访」剩 1 条；Esc 清空后回到 2/2、焦点仍在搜索框；第二次 Esc
  关闭弹窗（确认可见 dialog 消失）；`axe violations=[]`、`exceptions=[]`、
  `httpFailures=[]`。
  截图：`screenshots/form-studio-180-library-filtered-k8s.png`、
  `screenshots/form-studio-180-library-escape-clears-k8s.png`。
- 收尾：host 与 kind 的 4 条 `qa_library_180%` 临时表单定义记录已删除，
  两库该前缀计数均归零；host/kind 服务保持 200。

## 第 179 轮（组件库搜索按 Esc 清空筛选并保持焦点）

- 问题：组件库搜索框支持 `/` 或 Ctrl/⌘+K 打开，也支持方向键切换结果，
  但输入筛选词后按 Esc 没有反应；用户想恢复全部 69 个组件必须全选删除
  或点清除按钮，搜索的键盘闭环不完整。
- 修改：`handlePaletteSearchKeydown` 新增
  `event.key === 'Escape' && paletteQuery.value` 分支，
  `preventDefault()` 后清空 `paletteQuery`、重置 `paletteActiveType`，
  并在 `nextTick` 把焦点保持在搜索框。输入框 `title` 文案同步补充
  「Esc 清空」提示。
- 契约：`test-workflow-form-schema.mjs` 新增对 Escape 清空分支、重置筛选
  类型和输入框保持聚焦相关代码的断言；`npm run test:workflow-forms`、
  `test:route-permissions`(19)、`test:web-performance` 通过；
  `npm run build`（5.91s，入口 `assets/index.CX6itfmC.js`）通过。
- host Chrome 9348 实测（`/tmp/dsh-round179-escape-search-smoke.mjs`）：
  输入「日期」→ 5 个组件、`找到 5 个组件`、焦点在搜索输入；发送 Esc →
  搜索值清空、69 个组件全量恢复、焦点仍在搜索框，随后可继续用 ArrowDown
  等导航。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-179-search-filtered.png`、
  `screenshots/form-studio-179-escape-clears.png`。
- 已重建并 rollout kind 前端（pod `micro-frontend-7dcc5cb666-jlbxz`，
  入口 `assets/index.CX6itfmC.js`）。18080 生产构建复验：筛选 5 个组件后
  按 Esc，值清空、69 个组件恢复、焦点仍在搜索框；`axe violations=[]`、
  `exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-179-search-filtered-k8s.png`、
  `screenshots/form-studio-179-escape-clears-k8s.png`。

## 第 178 轮（空画布载入示例不再多弹确认）

- 问题：`loadSample()` 无论画布是否有内容都直接 `ElMessageBox.confirm`
  「将当前画布替换为示例表单」。刚通过「清空」确认把画布清空后，再点
  「示例」仍会再次弹确认——此时没有任何字段可丢失，多一步确认反而打断
  常见操作。JSON 导入和从表单库载入已复用 `confirmCanvasReplacement()`
  的“空画布直接执行”逻辑，示例入口没有复用。
- 修改：`mp-vue/src/views/tool/build/index.vue` 的 `loadSample()` 在
  `confirmFirst` 为真时调用
  `confirmCanvasReplacement('将当前画布替换为示例表单，确定吗？', '载入示例', '载入示例', apply)`。
  非空画布仍会确认；画布为空时直接载入示例；首次初始化
  `loadSample(false)` 的行为不变。
- 契约：`test-workflow-form-schema.mjs` 新增 `sampleSection` 使用共享
  helper 的断言；`customClass: 'form-studio-confirm'` 的静态匹配数从 4
  改为 3（loadSample 不再直接构造确认框；其它三处及
  `confirmCanvasReplacement` 内的一处仍用同一个 class/对比度样式）。
  `npm run test:workflow-forms`、route permission、web-performance 通过；
  `npm run build`（6.06s，入口 `assets/index.jWUauJlu.js`）通过。
- host Chrome 9347 实测（`/tmp/dsh-round178-empty-sample-smoke.mjs`）：
  真实点击「清空」并确认后字段 0；再点「示例」字段回到 9 且无可见
  `el-message-box`（不经确认）；画布非空时再点「示例」仍弹「载入示例」
  确认框，点取消保留 9 字段。`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-178-empty-to-sample.png`。
- 已重建并 rollout kind 前端（pod `micro-frontend-bb8b947d4-sdq6q`，
  入口 `assets/index.jWUauJlu.js`）；18080 生产构建同样完成
  清空→示例没有确认、非空→示例仍确认的 DOM smoke，
  `axe violations=[]`、`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-178-empty-to-sample-k8s.png`。

## 第 177 轮（确认对话框主按钮对比度：Form Studio 全量 4 处确认框）

- 继续上一轮把 axe 审计扩展到 Form Studio 的确认框：点击
  「清空」「示例」触发的 `ElMessageBox.confirm` 基线各报
  `color-contrast:1`，均为 `.el-button--primary > span`（清空/载入示例）
  #409eff 白底 2.78:1。其余确认入口由 `confirmCanvasReplacement`
  和 `deleteLibraryForm` 复用同一表单；库内「删除表单」确认框也属此列。
- 对全部 4 个 `ElMessageBox.confirm` 入口加
  `customClass: 'form-studio-confirm'`（载入示例、清空画布、画布替换确认、
  删除表单），并加 `:global(.form-studio-confirm) { --el-color-primary:
  #0071e3; }`（MessageBox append-to-body，需 :global）。这使确认按钮
  对比度从 2.78:1 方提升到 4.7:1，不和上一轮 library-dialog 作用域混用。
- `test-workflow-form-schema.mjs` 新增断言：4 个 `customClass:
  'form-studio-confirm'` 以及 global CSS rule 存在；
  `test:workflow-forms`、route 19、web-performance、build（6.12s，入口
  `assets/index.D-lKfnVH.js`）通过。
- host Chrome 9346 复验 `/tmp/dsh-round177-confirm-audit.mjs`：
  clear-confirm/sample-confirm axe violations 都从 1→0；
  `exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-177-clear-confirm.png`、
  `screenshots/form-studio-177-sample-confirm.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-85cccbfbdf-ln5lg`，入口
  `assets/index.D-lKfnVH.js`）；18080 生产构建同样跑过清空/示例确认框：
  axe violations `[]`/`[]`，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-177-clear-confirm-k8s.png`、
  `screenshots/form-studio-177-sample-confirm-k8s.png`。

## 第 176 轮（Form Studio 对话框 axe 审计与主色对比度修复）

- 新增两个对话框的 axe 审计：`存入表单库`、`从表单库打开`。基线：
  从表单库打开 violations=[]；存入表单库 dialog 有 `color-contrast:2`：
  选中的“普通表单”单选项标签与“存入表单库”主按钮 span 都是
  `#409eff` 对 `#fff`，对比度 **2.78:1**（4.5:1 要求）。
- 给 `<el-dialog v-model="libraryVisible">` 加 `class="library-dialog"`，
  并设定 `:global(.library-dialog) { --el-color-primary: #0071e3; }`
  （Element Plus dialog append-to-body，teleport 根节点没有 scoped data 属性，
  普通 scoped `.library-dialog` 规则不生效，必须 :global）。`#0071e3`
  对白色对比度 4.7:1，同时让选中单选文字与主按钮达到 AA。
- `test-workflow-form-schema.mjs` 新增 `class="library-dialog"` 与
  `:global(.library-dialog)` primary-color override 断言；
  `test:workflow-forms`、`test:route-permissions`（19 路由）、
  `test:web-performance`、`npm run build` 通过（入口
  `assets/index.BUZUbK55.js`）。
- host Chrome 9345 复验 `/tmp/dsh-round176-dialog-audit.mjs`：
  savelibrary `color-contrast` 2→0（`violations=[]`），librarylist
  `violations=[]`；`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-176-save-dialog.png`、
  `screenshots/form-studio-176-library-dialog.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-56b775dc98-q7rcf`，入口
  `assets/index.BUZUbK55.js`）；18080 生产构建同样跑完两个对话框：
  savelibrary/librarylist axe `violations=[]`，`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-176-save-dialog-k8s.png`、
  `screenshots/form-studio-176-library-dialog-k8s.png`。
  宿主机 3001/8082/18080 均 200。

## 第 175 轮（修正 aria-label 错挂：11 个 aria-prohibited-attr 归零）

- 第 174 轮后的 axe incomplete 中，`aria-prohibited-attr` 仍有 11 节点，均为
  `aria-label` 挂在没有合法 role 的 div 上：编辑历史 `.history-tools`、
  分页表格的 `.el-pagination`、`.el-transfer`、ElUpload 内层
  `.el-upload--text`、`.studio-tabs`、`.studio-steps`（后 5 类在画布与预览
  各一份）。
- 修复：`index.vue` 的 `.history-tools` 与 FieldControl 的 el-transfer、
  el-tabs、el-steps 补 `role="group"`；el-pagination 补 `role="group"`
  （先试过 `navigation`，因画布与预览同名导致 `landmark-unique:1`，
  已回退）；ElUpload 内层 `.el-upload--text` 在保留真实 `<button>` 名称的
  同时移除其从 attrs 继承来的 aria-label，外层 `.studio-upload[role=group]`
  仍有字段名。
- contract 新增：上述 5 处模板角色/移除内层 aria-label 的源码断言。
  `test:workflow-forms`、19 条路由权限、test:web-performance 通过，build
  成功（入口 `assets/index.Dm1fFvzl.js`）。
- host Chrome 9344 复验：71 字段全 required 全类型预览 axe violations=[]；
  incomplete 的 `aria-prohibited-attr` 11→0；余下 `aria-valid-attr-value`
  62、`color-contrast` 55、`th-has-data-cells` 12（大多是 Element Plus
  弹出层引用/空表或需人工复核的 incomplete，非 violation）。
- 已重建前端镜像并 rollout（pod `micro-frontend-9fb59b688-s9stf`，入口
  `assets/index.Dm1fFvzl.js`），18080 用 DOM-only 加载 71 字段全 required
  草稿复验 axe：violations=[]，`aria-prohibited-attr` 11→0，余
  `aria-valid-attr-value` 62、`color-contrast` 63、`th-has-data-cells` 12；
  10 个 tab/tabpanel id 全部唯一且 aria-controls/labelledby 都有目标；
  `exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-175-aria-roles-k8s.png`。
  宿主机 3001/8082/18080 均 200。

## 第 174 轮（多个页签字段不再重复使用 tab-0 / pane-0 的 ARIA id）

- 第 173 轮后的 71 字段全 required axe 审计 `violations=[]`，但
  `incomplete` 中有 `duplicate-id-aria` 4 个节点：FieldControl 把 `el-tab-pane`
  `:name` 设为 `String(index)`，而 Element Plus 直接用 paneName 生成
  `tab-${paneName}` / `pane-${paneName}`；同一字段 id 在画布和预览各渲染一次，
  于是两处都变成 `tab-0`、`pane-0`，预览中多个 tabs 字段也冲突。
- 首版仅将 field.id 加进 paneName；复测仍有 4 个重复节点，说明
  FieldControl 同字段在画布/预览两个组件实例必须各自唯一。改用 Vue 3.5
  `useId()` 生成实例级 `tabInstanceId`：
  ``tabPaneName(index) = `${tabInstanceId}-${props.field.id || 'tabs'}--${index}` ``。
  `activeTab` 初值和监听（field.id / tabs 长度变化）仍会落到有效 name，
  避免切换字段后没有选中页签。
- `test-workflow-form-schema.mjs` 锁定 instance- and field-id-qualified
  `tabPaneName` 契约；`test:workflow-forms`、19 条路由权限、
  `test:web-performance`、`npm run build`（5.21s，入口
  `assets/index.BhHF3xzv.js`）通过。
- host Chrome 9343 复验（`/tmp/dsh-round174-audit.mjs` 与
  `/tmp/dsh-round174-incomplete.mjs`）：71 字段全 required、全类型预览
  `violations=[]`；`duplicate-id-aria` 4→0。其它 `incomplete` 未在本轮
  扩大范围：`aria-prohibited-attr` 11、`aria-valid-attr-value` 62、
  `color-contrast` 55、`th-has-data-cells` 12（多为 element 内部或需人工
  复核的 axe incomplete）；没有新增 axe violations。`exceptions=[]`、
  `httpFailures=[]`。
- 已重新打前端镜像并 rollout（pod `micro-frontend-6b69496b96-p6knj`，
  18080 入口 `assets/index.BhHF3xzv.js`）。18080 DOM-only 复验：用组件库
  新增一个 tabs 字段后打开预览，10 个字段的多个 tabs 实例中
  `role=tab/tabpanel` 的 10 个 id 全部唯一，`aria-controls` / `aria-labelledby`
  均能解析，`duplicate-id-aria` incomplete 为 0，axe violations=[]。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-174-unique-tab-ids-k8s.png`。

## 第 173 轮（可横向滚动的表格主体成为真正的键盘滚动区域）

- axe 剩余 `scrollable-region-focusable` 的 4 个目标，是
  table / paged-table / summary-table / indexed-table 四个
  `.el-table__body-wrapper .el-scrollbar__wrap`；它们 `overflow-x:auto`
  但初始 `tabIndex=-1`，键盘用户无法进入滚动区域横向滚动。
- `FieldControl.vue` 新增 `syncTableScrollAriaState()`：只对
  `scrollWidth > clientWidth + 1` 的 wrapper 设置 `tabindex=0`、
  `role=group` 和 `<字段名>，表格横向滚动区域` 的 aria-label；无溢出时
  移除这些属性。`syncComplexControlAriaState()` 末尾会调用它，并补上
  `:focus-visible` 描边。
- 首测仍在 **序号表格** 上漏 1 个节点：el-table 在 FieldControl onMounted
  第一拍还没有把列宽写入布局，读取 overflow 过早。保留原
  `onMounted(syncComplexControlAriaState)` 不变，另加 onMounted 的
  `nextTick + requestAnimationFrame(syncTableScrollAriaState)` 与 `resize`
  监听，onBeforeUnmount 清理；首次测量改为可见溢出后再赋 tab stop。
- 契约：`test-workflow-form-schema.mjs` 锁定选择器、tabindex/role/aria-label
  set & remove 分支、`focus-visible` 样式与重建时机的 hook。
  `test:workflow-forms`、route(19)、web-performance 通过，build 5.23s
  （入口 `assets/index.B2Qa2VBz.js`）。
- host Chrome 9342 复验：71 个字段全 required、全类型预览
  `axe violations=[]`（`aria-command-name` 在上一轮后也已清零）。
  1440px 下布局恰好不溢出；把 `.preview-dialog` 临时收窄到 420px 后，
  resize 事件让四个表格 wrapper 得到 `tabindex=0`、`role=group`、含
  「表格横向滚动区域」的名字，`scrollWidth=620/692 > clientWidth=382`。
  聚焦后按 ArrowRight：`activeElement` 仍是该 wrapper、`scrollLeft 0→40`、
  computed outline=`solid`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-173-table-scroll-focus.png`。
- 已重建 kind 前端镜像并 rollout（pod `micro-frontend-7f74b4654-qn6jz`，
  18080 入口 `assets/index.B2Qa2VBz.js`，local / remote index.html sha256
  一致）。18080 DOM-only：在示例 9 字段上通过组件库点击加入 4 种表格
  （`table`/`paged-table`/`summary-table`/`indexed-table`，共 13 字段），
  toast `已导入 13 个字段`，axe violations=[]；`.preview-dialog` 收窄到 420px
  后四个 wrapper 均 `tabindex=0`/`role=group`/含字段名的「表格横向滚动区域」
  aria-label，`scrollLeft 0→40`，outline solid，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-173-table-scroll-focus-k8s.png`。

## 第 172 轮（Form Studio 文字对比度、头像 alt 与页面 landmark 收尾）

- 第 171 轮后 9 字段示例的 axe 违规剩 `color-contrast` 4（顶部激活菜单
  `系统工具` 3.33、`.tabs-count` 2.72、两处 `.field-help` 3.62）、
  `image-alt` 1（顶栏 eleme 头像）和 `region` 8（顶部导航、tab 容器等在
  landmark 之外）。本轮把激活菜单色改为 `#0b63ce`（对 `#e9f2ff` 5.04）、
  `.tabs-count` 改为 `#666666`（对 `#fafafa` 5.5）；把画布/预览的次级文字
  灰 `#86868b` 批量换成 `#636366`（对白 5.99），覆盖 `.field-help`、
  `.eyebrow`、`.preview-description`、`.divider-preview` 等 21 处；两份用户
  头像加 `alt=""`（装饰性，用户名已在旁边）。顶部导航改为带
  `aria-label="主导航"` 的 `navigation` landmark（`role=banner` 会与打开
  Dialog 内的 `<header>` 被 axe 判成两个 banner，已改掉），两个
  `.tabs-container` 设为 `aria-label="已打开页面"` 的 `region`。
- 全量 71 字段且全部必填的预览里，又把表格相关 `color-contrast` 修到
  0：`.el-table__empty-text` 从 #909399→#636366（3.07→5.99），
  `.studio-table-add` 从 Element Plus #409eff→#0b63ce；预览下拉占位文字
  用 `:global(.preview-dialog .el-select__placeholder.is-transparent)`
  设 `#6b7280` 并加 `background-color:#fff`（否则 axe 把它合成到
  `rgba(0,0,0,.5)` 遮罩上算成 1.14）。`.studio-steps` 的
  process/success/wait 标题和说明也补了 AA 级颜色。
- 契约：`test-workflow-form-schema.mjs` 锁定 `role="navigation"` +
  `主导航`、两个已命名 region、两个头像 `alt=""`、`#0b63ce` 菜单、
  `#666666` tabs count、`#636366` 次级文字、空表/添加一行和预览 select
  placeholder 的对比度规则。`test:workflow-forms`、route(19)、
  `test:web-performance`、`npm run build` 5.30s（入口
  `assets/index.LwXCzdWq.js`）通过。
- 复验：2 次刷新后 9 字段示例 `axe.run(document)` violations `[]`（原来是
  13 条，含 4 contrast、1 image-alt、8 region）；incomplete 仍 66 color-contrast。
  host Chromium 9341，`exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-172-contrast-fixed.png`。
- 全量 71 字段全必填复测：color-contrast 10→0（修完 placeholder/空表/
  添加一行后），仍 remaining `aria-command-name:1`（el-menu 省略号
  hide-arrow submenu，在窄宽/溢出时出现）与 `scrollable-region-focusable:4`
  （Element Plus 表格横向滚动 wrapper 无键盘焦点），以及 incomplete 的
  aria-prohibited-attr11、aria-valid-attr-value62、color-contrast4、duplicate-id-aria4、
  th-has-data-cells12。未把他们当成本轮完成项。
- 已重建镜像并 rollout（pod `micro-frontend-798c959fb4-xdqd4`，18080 入口
  `assets/index.LwXCzdWq.js`）。在 18080 生产构建上复验：9 字段 axe
  violations `[]`（incomplete 同 host：aria-prohibited1、aria-valid-attr-value4、
  color-contrast66；passes 43）；DOM 证实 nav=role navigation/主导航、
  tabs-container=region/已打开页面、头像内 img 有 alt=""、9 个 field-card；
  `exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-172-contrast-fixed-k8s.png`。

## 第 171 轮（Form Studio 不再嵌套 main，三块面板变为有名字的 region）

- 用 axe-core 4.10.3 重新审计当前 9 字段示例的整页：还剩
  `landmark-main-is-top-level` 1（`.workspace` 的 `<main>` 嵌在布局
  `.el-main` 的 `<main>` 里）、`landmark-no-duplicate-main` 1、
  `landmark-unique` 1、`landmark-complementary-is-top-level` 2
  （组件库和检查器的 `<aside>` 嵌在 main 里），另有 color-contrast4、
  image-alt1、region8。
- 修复 `mp-vue/src/views/tool/build/index.vue`：把画布 `<main class="workspace">`
  改为带名字的 `<section class="workspace" aria-label="表单画布">`，把
  组件库 / 属性检查器的 `<aside>` 分别改为
  `<section class="glass-panel palette-panel" aria-label="组件库">`、
  `<section class="glass-panel inspector-panel" aria-label="属性检查器">`；
  关闭标签同步调整，CSS 仍使用原有 class。`test-workflow-form-schema.mjs`
  增加契约，要求这三个命名 region 存在、不再有嵌套 `<main>` 或相关 `<aside>`。
- 验证：`test:workflow-forms`、route(19)、web-performance、`npm run build`
  （5.80s，入口 `assets/index.BXPoFRtp.js`）通过；重载 host 后 full axe
  landmark 三类违规（含 5 个节点）全部为 0，只剩 color-contrast4、
  image-alt1、region8；`main` 节点 1 个、没有 `main main`，
  sections 名称分别为 组件库/表单画布/属性检查器。`exceptions=[]`、
  `httpFailures=[]`。截图
  `screenshots/form-studio-171-landmark-regions.png`。
- `ci-local --skip-build --release v0.15.0` 通过；重新构建 kind 镜像并
  rollout（pod `micro-frontend-5d7b5cfdc6-fs2h9`，18080 入口
  `assets/index.BXPoFRtp.js`）。18080 生产构建 full axe 结果与 host 一致：
  landmark 违规 0，仍余 color-contrast4、image-alt1、region8；
  `mainCount=1`、无嵌套 main，三个命名 section 仍在，
  `exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-171-landmark-regions-k8s.png`。

## 第 170 轮（清理空或悬空的 aria-activedescendant）

- 用 axe-core 复验第 169 轮后剩余违规：`aria-valid-attr-value` 2 节点。
  根因是 Element Plus：`el-select` 在无高亮项时输出
  `aria-activedescendant=""`；`el-autocomplete` 初始化时输出
  `...-item--1`，DOM 中不存在。二者都不符合 ARIA 规范。基线在 9 个示例
  字段中再加 1 个自动完成字段即可复现（两个 attr 的
  `document.getElementById(...)` 都是 null）。
- `FieldControl.vue` 新增 `clearInvalidActiveDescendants(root)`，在已同步
  ARIA 的无障碍控件根内查找 `[aria-activedescendant]`，若值空或
  `document.getElementById(activeId)` 不存在则移除该属性；在
  `syncComplexControlAriaState()` 每轮结尾调用（mount/updated 都会触发）。
  四个 `el-select` 分支（select/multiselect/select-v2/tags）加
  `@visible-change="handleSelectVisibilityChange"`，事件后用 `nextTick`
  再清一次关闭下拉后留下的空值。
- `test-workflow-form-schema.mjs` 补源契约：helper、空值判断和四个
  visible-change 绑定必须存在。`test:workflow-forms`、route(19)、
  `test:web-performance`、`npm run build`（5.10s，入口
  `assets/index.CZbbFWEp.js`）通过。
- host Chrome 9339 回归：挂载预览后 `aria-activedescendant` 非法节点 0；
  `axe.run` 限定 `aria-valid-attr-value/aria-allowed-attr/`
  `aria-progressbar-name/nested-interactive` 返回空。打开并 Escape 关闭
  下拉后仍无空值；在 autocomplete 输入「选项」后仍无空值；ArrowDown
  高亮第一项时恢复为指向存在项的 `...-item-0`。`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-170-aria-activedescendant-fixed.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7f56949bfb-8qz94`，入口
  `assets/index.CZbbFWEp.js`）。18080 用 kind Redis 取验证码登录后导入
  select/autocomplete 两字段 fixture 复验（生产构建不能读 Vue
  `__vueParentComponent.setupState`）：挂载后无 `[aria-activedescendant]`
  空/悬空节点，打开并 Escape 后也无，输入「选项」后仍无；ArrowDown 高亮
  时 `...-item-0` 的 `getElementById` 存在；限定四项 axe 规则为空，
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-170-aria-activedescendant-fixed-k8s.png`。

## 第 169 轮（把 axe 发现的 aria-required 错挂、进度条无名和上传嵌套交互修掉）

- 用 axe-core 4.10.3 审计 Form Studio 主画布与 71 个字段（8 个示例 +
  全部 69 类模板、全部开启必填）的预览。基线命中：
  `aria-allowed-attr` 66 节点（`.el-select`、`el-tree-select` 根、
  `el-color-picker`、`el-upload` 内层 wrapper 等把 `aria-required` 放在
  不支持它的 role/无 role 容器上）；`aria-progressbar-name` 2、
  `nested-interactive` 2、`aria-valid-attr-value` 2、`scrollable-region-focusable` 1
  及若干全局 landmark/contrast。另发现去掉 `controlAttrs` 后
  `syncComplexControlAriaState()` 仍会把 `aria-required` 写回
  ElUpload 内层 role=button 和 ElColorPicker 的 role=button。
- 修改 `FieldControl.vue`：
  1) `ariaRequiredUnsupportedTypes` 集合（含 tree/tree-multi 共32类）
     控制 `controlAttrs` 是否输出 `aria-required`；
  2) 新增 `ariaRequiredRoles` 与 `supportsAriaRequired(target)`，
     `applyAriaState()` 只在 role/原生类型支持 aria-required 时设置，
     否则移除（ElColorPicker/Upload 的 role=button、file input 不再挂）；
  3) `syncComplexControlAriaState()` 把 ElUpload 内层
     `.el-upload--text` 的 role=button 去掉并 `tabIndex=-1`，保留其真实的
     `<button>` 选择文件按钮，消除 nested-interactive；外层另设 role=group；
  4) progress 的 `<el-progress>` 增加 `:aria-label="`${accessibleLabel}，完成进度`"`，
     补上之前只有 aria-valuenow、没有无障碍名字的进度条。
- 契约：`test-workflow-form-schema.mjs` 锁定 32 类无 role 支持清单、
  受支持 role/input 白名单、ElColorPicker/Upload 清除路径和 progress 名称。
  `npm run test:workflow-forms`、route(19)、web-performance、build 5.31s
  （入口 `assets/index.BNoUYSEF.js`）均通过。
- 复验：重载后 71字段全 required，`axe.run(document)`：
  `aria-allowed-attr` 66→0，`aria-progressbar-name` 2→0，
  `nested-interactive` 2→0；`aria-valid-attr-value`（ElAutocomplete
  aria-activedescendant 指向不存在项）2、`scrollable-region-focusable`1、
  color-contrast10 等未在本轮范围处理。DOM 计数：71 个支持角色控件仍有
  aria-required；upload 内层 role null / tabIndex -1；progress aria-label
  存在。`exceptions=[]`、`httpFailures=[]`。截图
  `screenshots/form-studio-169-axe-required-fixed.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-65bf56db97-8gj6k`，18080
  入口仍为 `assets/index.BNoUYSEF.js`）；在 18080 用 kind Redis 验证码登录、
  恢复同一 71 必填字段草稿后复验 axe：`aria-allowed-attr` /
  `aria-progressbar-name` / `nested-interactive` 仍均为 0，
  `exceptions=[]`、`httpFailures=[]`；截图
  `screenshots/form-studio-169-axe-required-fixed-k8s.png`。

## 第 168 轮（拖拽式选项/列上下移动后键盘焦点跟随）

- 问题：选项/列行的 `v-for` 以 `optionIndex` 为 key；`moveOption(index, direction)`
  只 `splice` 重排数组，没有像添加/删除那样恢复焦点。host 基线（Chrome 9337）：
  选中「到访部门」的选项 `["产品设计","研发中心","运营团队"]`，聚焦并点击
  「上移选项 2」后选项变为 `["研发中心","产品设计","运营团队"]`，但 active
  仍是原 DOM 按钮（`sameNode=true`），aria-label 仍为「上移选项 2」，即焦点
  留在旧索引行（现在是「产品设计」），不是被移动的「研发中心」。
- `moveOption` 重排后新增
  `focusRepeatableEditorRow('.inspector-panel .option-row', target)`，把焦点和
  视口带到移动后的目标行首个输入框。该函数同时服务表格列（同为 option-row）、
  select 等普通选项；`test-workflow-form-schema.mjs` 加源码契约断言。
- 验证：`test:workflow-forms`、19 条 route permission、`test:web-performance`、
  `npm run build`（5.15 秒，入口 `assets/index.hbsM82RY.js`）通过。host 9337
  DOM smoke：上移后 active=`INPUT|选项 1 显示名称|研发中心`（`sameNode=false`），
  下移后 active=`INPUT|选项 2 显示名称|研发中心`；截图
  `screenshots/form-studio-168-option-move-focus-after.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-68f9d57467-2xlc9`，18080 入口
  `assets/index.hbsM82RY.js`）；18080 DOM-only 复验：点击「上移选项 2」后
  焦点在「选项 1 显示名称」输入框、值「研发中心」，下移后焦点在「选项 2
  显示名称」输入框、值「研发中心」。`exceptions=[]`、`httpFailures=[]`；
  截图 `screenshots/form-studio-168-option-move-focus-after-k8s.png`。

## 第 167 轮（表格行增删、复制、移动后恢复键盘焦点）

- 问题：预览中的可重复表格行（table/paged-table/summary-table/indexed-table）
  与其它重复编辑器不同，按钮操作后没有把焦点交回新行。host 基线实测：
  表格为空时点击「添加一行」，`activeElement` 仍停在预览对话框；
  聚焦第 1 行输入框后点击「删除」，焦点直接掉到 `BODY`。
- `FieldControl.vue` 的表格容器加 `tableFieldRef`，新增
  `focusTableRowInput(rowIndex)`：`nextTick` 后从
  `.el-table__body-wrapper tbody tr` 取目标行（按 `tableRowOffset` 换算页码），
  聚焦该行首个 `input` 并 `scrollIntoView({ block: 'nearest' })`；表格已空时
  回退聚焦 `.studio-table-add`「添加一行」。`addTableRow`、
  `duplicateTableRow`、`moveTableRow`、`removeTableRow` 在更新数据后分别
  聚焦新增行、副本行、移动后的目标行、删除后的相邻行。
- `test-workflow-form-schema.mjs` 新增源码契约，锁定表格 ref、选择器、
  四个调用点与空表回退按钮；`test:workflow-forms`、19 条 route permission、
  `test:web-performance`、`npm run build`（5.15 秒，入口
  `assets/index.VIQ66sDe.js`）通过。
- host Chrome 9336 白盒回归 `/tmp/dsh-round167-table-focus-smoke.mjs`：
  添加后 active 输入框 aria-label 为「表格输入，项目，第 1 行」；
  输入 `A` 后复制，active 变为「第 2 行」且值为 `A`；改成 `B` 后上移到第 1 行，
  active 为「第 1 行」且模型第一项为 `B`；删第 1 行后 active 为「第 1 行」
  且模型剩 `A`；再删最后一行后 active 为「添加一行」按钮。
  `exceptions=[]`、`httpFailures=[]`；
  截图 `screenshots/form-studio-167-table-focus-after.png`。
- kind 镜像已重建并 rollout（pod `micro-frontend-6df885755c-vtg5k`，18080 入口
  `assets/index.VIQ66sDe.js`）。18080 DOM-only 实测同样通过：添加后焦点在第 1
  行「项目」输入框，复制后在第 2 行且值为 `A`，上移后在同一行的第 1 行且值为
  `B`，删除后焦点在相邻行且值为 `A`，删空后回到「表格输入，添加一行」按钮。
  `K8S exceptions=[]`、`HTTP=[]`；截图
  `screenshots/form-studio-167-table-focus-after-k8s.png`。

## 第 166 轮（导出 JSON 的文件名做安全归一化）

- 问题：`exportJson()` 只用 `formName.value || 'form'` 选取默认名，并把 `/\:*?"<>|`
  换为 `_`。表单标题只输入空格时仍为真值，浏览器会下载名为 `"   .json"`
  的文件（macOS 会变成隐藏文件，Windows 也可能拒绝）；标题 `...hidden`
  也会得到 `....json`。空标题、首尾空白属于常见编辑状态，不应生成隐藏/非法文件名。
- 新增 `buildExportFileName()`：对 `formName.value` 先 `trim()`，把
  `[\\/:*?"<>|]` 换成 `_`，再去掉开头点号并 `trim()`，空串回退 `form`，
  返回 `${base || 'form'}.json`。导出的 `link.download` 改用它。
- 同时把临时 `<a>` 追加到 `document.body` 再点击并移除，并在
  `setTimeout(..., 0)` 后 `URL.revokeObjectURL(url)`，避免点击当同步撤销
  Blob URL 时部分浏览器取不到文件；Chrome 实际下载验证未受影响。
- `test-workflow-form-schema.mjs` 新增导出文件名 source contract。
  `test:workflow-forms`、19 条 route permission、`test:web-performance`、
  `npm run build`（5.13 秒，入口 `assets/index.DC5ziWFP.js`）通过。
- host Chrome 9334 回归：直接调用真实导出按钮并捕获 `<a download>`：
  `"   "` → `form.json`；`"  导出 测试/表单  "` → `导出 测试_表单.json`；
  `"...hidden"` → `hidden.json`。实际下载的 `.json` 能解析、9 字段内容正确。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-166-export-filename.png`（单一成功 toast）。
  顺带在 390px 视口复测 `scrollWidth===innerWidth===390`，无横向溢出；
  390 宽截图 `screenshots/form-studio-166-mobile.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6746c75c5d-zq5h6`，18080 入口
  `assets/index.DC5ziWFP.js`）；18080 生产构建 DOM-only 实测真实下载文件名：
  `"   "` → `form.json`、`"  导出 测试/表单  "` → `导出 测试_表单.json`、
  `"...hidden"` → `hidden.json`；文件均可解析且 9 字段内容正确。
  `K8S_EXCEPTIONS=[]`、`HTTP=[]`。截图：
  `screenshots/form-studio-166-export-filename-k8s.png`。

## 第 165 轮（表单数据对话框按 Esc/X 只关闭顶层）

- 问题：预览表单合法后打开「表单数据预览」再按 Esc，修复前 `data:false` 且
  `preview:false` —— 顶层数据对话框的 `@closed="previewVisible = false"`
  把整个表单预览也一起关掉了；用户只想回到刚填好的预览时需重新打开。
- 新增 `closePreviewAfterData` 标记。数据对话框 `@closed` 改走
  `handlePreviewDataClosed()`，仅当 `closePreviewAfterData` 为 true 才把
  `previewVisible` 设为 false；「完成」按钮改调用 `completePreviewData()`
  设置该标记并关闭数据对话框。Esc、右上角 X、点遮罩只关数据对话框，主预览
  保持打开并自动回到「提交预览」按钮；再按一次 Esc 才关闭主预览并回到「预览」。
- `mp-vue/scripts/test-workflow-form-schema.mjs` 的 data dialog source 契约
  更新为检查 `handlePreviewDataClosed` / `completePreviewData` / 标记复位，
  并禁用旧的 `@closed="previewVisible = false"` 写法。
  `npm run test:workflow-forms`、19 条路由权限、`npm run test:web-performance`、
  `npm run build`（5.15 秒，入口 `assets/index.CVr7Jd5D.js`）通过。
- host Chrome 9333 回归：数据对话框打开 (`data:true preview:true`)；Esc 一次后
  `data:false preview:true`，焦点为「提交预览」；Esc 第二次 `preview:false`，
  焦点回「预览」；「完成」后两者都关闭；点数据对话框 X 后 `data:false preview:true`，
  焦点仍在「提交预览」。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-165-escape-keeps-preview.png`、
  `screenshots/form-studio-165-x-keeps-preview.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5f86dc4786-6ccxq`，18080 入口
  `assets/index.CVr7Jd5D.js`）；在 18080 生产构建 DOM-only 复验：Esc 一次
  `data:false preview:true`、焦点「提交预览」；Esc 第二次焦点回「预览」；
  「完成」关闭两层；点 X 只关数据对话框。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-165-escape-keeps-preview-k8s.png`、
  `screenshots/form-studio-165-x-keeps-preview-k8s.png`。

## 第 164 轮（重复编辑行增删后键盘焦点留在编辑器）

- 问题：选中「到访部门」后用键盘删除最后一个选项，`removeOption()` 把选中行移出 DOM，
  焦点掉到 BODY（修复前实测 `after {"tag":"BODY","options":2}`），键盘用户必须
  重新 Tab 整个检查器。组件库新增/删除选项或列、页签、步骤都有相同的重复行问题。
- 新增 `focusRepeatableEditorRow(selector, index, fallbackSelector)`：在 `nextTick`
  内取 `.inspector-panel` 中的下一行（含输入/文本域），`focus({ preventScroll: true })`
  并 `scrollIntoView({ block: 'nearest' })`。`addOption` / `addTab` / `addStep`
  添加后聚焦新行首个输入；`removeOption` 聚焦 `Math.min(index, length - 1)` 行的
  输入（全删空时聚焦「添加选项/列」按钮，重新添加后聚焦新选项输入）；
  `removeTab` / `removeStep` 同上聚焦相邻行。焦点目标的 `.option-row` 与
  `.tab-editor-row` 均限定在 `.inspector-panel`。
- `mp-vue/scripts/test-workflow-form-schema.mjs` 新增契约：helper 的存在和
  `input, textarea`/`scrollIntoView`、四个 add/remove 函数的调用和 option 空列表
  fallback 都在源码里。`npm run test:workflow-forms`、19 条路由权限、
  `npm run test:web-performance`、`npm run build`（5.67 秒，入口
  `assets/index.Drp7wsyJ.js`）通过。
- host Chrome 9332 回归：删除选项3→活动元素是 INPUT「选项 2 显示名称」；
  添加选项→INPUT「选项 3 显示名称」；连续删完 3 个选项→活动元素 BUTTON
  「添加选项」→点击添加→INPUT「选项 1 显示名称」。3 个页签时添加→聚焦
  「页签 4 标题」、删除最后一个→「页签 3 标题」；3 个步骤时同样聚焦「步骤 4
  标题」/「步骤 3 标题」。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-164-option-focus-after-remove.png`、
  `screenshots/form-studio-164-option-focus-after-add.png`、
  `screenshots/form-studio-164-tab-focus-after-add.png`、
  `screenshots/form-studio-164-step-focus-after-add.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-79b646ddbc-kg7nk`，入口
  `assets/index.Drp7wsyJ.js`）；18080 生产构建 DOM-only 复验同样通过：
  删除选项3→INPUT「选项 2 显示名称」；添加页签→INPUT「页签 4 标题」；
  删除页签→INPUT「页签 3 标题」；添加步骤→INPUT「步骤 4 标题」；
  删除步骤→INPUT「步骤 3 标题」。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-164-option-focus-after-remove-k8s.png`、
  `screenshots/form-studio-164-tab-focus-after-add-k8s.png`、
  `screenshots/form-studio-164-step-focus-after-add-k8s.png`。

## 第 163 轮（再次按搜索快捷键会选中旧查询，便于直接输入新搜索）

- 问题：组件库搜索的 Ctrl/⌘+K 与 `/` 只会 `focus()` 输入框，焦点虽然
  回来，但已有查询只是插入点；再次键入会把新关键字接在旧查询后面。
  对已经筛选到 5 项的“日期”查询，按 Ctrl+K 时 `selectionStart =
  selectionEnd = 2`，要继续找“数字”得先手动全选或删空。
- 新增 `focusPaletteSearch()`：`focus()` 后在 `nextTick` 调用
  ElInput 暴露的 `select()`；全局 Ctrl/⌘+K 和 `/` 都走这个入口。
  如果焦点本来就在搜索输入框里，再按 Ctrl/⌘+K 也改为选中已有查询
  （`event.target === paletteSearchInput.value?.input`）；而普通 `/`
  在输入框里仍按正常字符输入，不抢按键。
- `test-workflow-form-schema.mjs` 增加 `focusPaletteSearch()` 契约和
  “再次 Ctrl/⌘+K 选中当前查询”的分支断言；`test:workflow-forms`、
  19 条 route permission、`test:web-performance` 与 `npm run build`
  （5.69 秒，入口 `assets/index.B9XbcNg9.js`）通过。
- host Chrome 9331：输入“日期”（5 项）后点击字段卡让搜索失焦，按
  Ctrl+K 后 `active=true, value=日期, selection=0..2`；直接输入“数字”
  查询变为“数字”（2 项）而不是“日期数字”。用 `/` 从页面空白处聚焦
  同样全选 0..2；搜索框内再按 Ctrl+K 仍是 0..2。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-163-repeat-shortcut-select.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7d84db97fb-6mn96`，
  18080 入口 `assets/index.B9XbcNg9.js`）；在 production build DOM
  复验 Ctrl+K 选中旧查询、输入“数字”替换为 2 项结果，以及 `/` 与
  搜索框内再次 Ctrl+K 均选择 0..2。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-163-repeat-shortcut-select-k8s.png`。

## 第 162 轮（组件库卡片收敛为一个 Tab 停靠点并支持方向键选择）

- 基线：69 张组件库卡片全部是独立 tabindex=0 的按钮，从搜索框按 Tab
  只能到第一张卡片，之后要用 Tab 经过全部 69 项；搜索后也没有直接
  进入结果、在结果间移动的键盘方式。用 Chrome CDP 检查确认了初始
  `tabbable=69`、`tabIndex` 全部为0。
- 新增 `filteredPaletteItems` 扁平结果与 `paletteActiveType`；每个
  `.palette-card` 用 `:tabindex="paletteActiveType === item.type ? 0 : -1"`
  形成 roving tabindex，只有当前卡片可 Tab 到；`@focus` 更新当前 type。
  查询变化/无结果时 watcher 自动把 active type 设为第一项或清空。
- 搜索框 `@keydown="handlePaletteSearchKeydown"`：ArrowDown 聚焦首个结果，
  ArrowUp 聚焦最后一个结果并 preventDefault。卡片上
  `handlePaletteCardKeydown` 支持 ArrowUp/ArrowDown 循环、Home/End 跳首尾，
  统一通过 `focusPaletteItemAt` 更新 active type 并在 nextTick 聚焦卡片。
  搜索框增加 `aria-controls="palette-list"` 指向列表容器，
  `aria-describedby="palette-tip"` 指向更新后的
  「点击添加或拖到画布；↑↓ 选择，Enter 添加」。
- `test-workflow-form-schema.mjs` 增加 roving tabindex、两个 handler、
  Arrow/Home/End、aria-controls 与 list id 的契约；`test:workflow-forms`、
  19条 route permission、`test:web-performance`、`npm run build`
  （6.08秒，入口 `assets/index.B1rR450I.js`）通过。
- host Chrome 9330：初始69张卡片只有1个tab停靠点(type=input)；
  搜索「日期」→5张、仅1个tab停靠点(date)、输入框 focus 保持；
  ArrowDown 从搜索聚焦 date；ArrowDown→datetime；ArrowUp→date；
  date ArrowUp→dates（循环）；Home→date；End→dates；
  dates ArrowDown→date；Enter 触发原按钮 click 增加第10个字段并聚焦新
  字段卡；Tab 从搜索进入第一个结果 date。`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-162-palette-roving.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6d6bff7764-d4ks5`，入口
  `assets/index.B1rR450I.js`）；18080 生产构建复验：初始69张卡只有1个
  Tab 停靠点(input)，搜索「日期」后为5张且仅 date 可 Tab 到；
  ArrowDown 从搜索进入 date，ArrowDown→datetime，End→dates，Home→date，
  Enter 后字段9→10且焦点在新字段卡，Tab 从搜索回到首结果 date。
  `exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-162-palette-roving-k8s.png`。

## 第 161 轮（组件库搜索支持键盘快捷聚焦）

- 基线：组件库已有 69 个组件与实时计数，但搜索框只能鼠标点击聚焦；
  `handleStudioShortcut` 只处理 S/Z/Y/D/Delete，键盘用户要从工具栏 Tab
  很多次才到搜索框。增加 Ctrl/⌘ + K（无修饰的 `/` 也支持）在全局
  `handleStudioShortcut` 中聚焦组件库搜索，不抢文本输入区域里的按键。
- `.palette-search` 的 el-input 增加 `ref="paletteSearchInput"`、
  `placeholder="搜索组件（按 /）"`、`title` 提示和
  `aria-keyshortcuts="Control+K Meta+K /"`，保持原 `aria-label="搜索组件"`。
  `handleStudioShortcut` 在 Ctrl+D 分支后处理搜索快捷键：先调用
  `isEditableTarget(event.target)` 让输入框中的 / 与 Ctrl+K 保持原义，
  否则 `preventDefault()` 并 `paletteSearchInput.value?.focus()`。
- 合同测试新增上述 ref、placeholder、aria-keyshortcuts 和两个按键分支的
  源码契约；`test:workflow-forms`、19 条 route permission、
  `test:web-performance` 与 production build（5.57 秒，入口
  `assets/index.C01A_4BM.js`）通过。
- host Chrome 9329 实测：初始搜索无焦点；Ctrl+K 合成键盘事件
  `defaultPrevented=true`，焦点到 INPUT，aria-label 为「搜索组件」；
  `/` 同样聚焦并阻止输入字符；焦点在字段标签输入框时 Ctrl+K、`/`
  均不 preventDefault、焦点与输入均保持。真实 CDP `Input.dispatchKeyEvent`
  Ctrl+K 也聚焦搜索框。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-161-search-shortcut.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7d7fd574d5-dxz9b`，入口
  `assets/index.C01A_4BM.js`）；18080 生产构建复验：placeholder 与
  aria-keyshortcuts/aria-label 正确，Ctrl+K、`/` 均能聚焦搜索框并
  preventDefault；字段标签输入框中两种按键都不被拦截；真实 CDP
  Ctrl+K 也聚焦了搜索框。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-161-search-shortcut-k8s.png`。

## 第 160 轮（组件库搜索结果数量实时播报）

- 基线 host Chrome 9328：在组件库搜索「日期」后只剩 5 个组件，但
  `.palette-panel` 里没有任何 `role="status"` / `aria-live` 元素，页面
  没有告诉读屏用户匹配数量；空结果仍只有视觉文本。应用已有的表单库搜索
  已用 `role="status" aria-live="polite"` 播报 `显示 n / m 个`，组件库
  搜索缺少对等反馈。
- 增加 `filteredPaletteCount` computed（按 69 项组件目录过滤后累加），
  在搜索框下增加 `v-if="paletteQuery.trim()"` 的
  `<div class="palette-search-count" role="status" aria-live="polite"
  aria-atomic="true">找到 {{ filteredPaletteCount }} 个组件</div>`，
  并补紧凑的 `.palette-search-count` 样式。搜索 0 项时文案为
  「找到 0 个组件」，并保留原有「没有匹配“…”的组件」空态。
- `test-workflow-form-schema.mjs` 新增源契约（computed、role、aria-live、
  aria-atomic、文案、样式），并随 `test:workflow-forms`、19 条
  `test:route-permissions`、`test:web-performance`、production build
  （5.12 秒，入口 `assets/index.BQTVGa3O.js`）通过。
- host Chrome 9328（重新加载清除 HMR 后截图）
  `/tmp/dsh-round160-palette-search-after.mjs`：输入「日期」→ 5 张卡片、
  `count="找到 5 个组件"`、role=status/live=polite/atomic=true；Chrome
  Accessibility full tree 中有 live=polite 的 status 节点及
  StaticText「找到 5 个组件」；输入 `zzz-no-match` → cards0、
  `count="找到 0 个组件"`、空态「没有匹配“zzz-no-match”的组件」；清空搜索
  恢复 69 张卡片、计数节点移除。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-160-palette-search-count.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-69df4b7dcc-7bfrx`，入口
  `assets/index.BQTVGa3O.js`）；18080 生产构建 DOM-only 复验通过：
  搜索「日期」→ 5 张卡片 +「找到 5 个组件」status/live=polite/atomic；
  `zzz-no-match` → 0 张 +「找到 0 个组件」+ 空态；清空 → 69 张且计数移除；
  Chrome full AX 树有 live=polite 的 status 节点和「找到 5 个组件」文本。
  `exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-160-palette-search-count-k8s.png`。

## 第 159 轮（预览对话框用真实标题作为可访问名称）

- 检查 Element Plus 对话框无障碍名称时发现：预览对话框用了自定义 `#header`
  slot，但没有把组件提供的 `titleId` 接到可见标题上，因此
  `role="dialog"` 的 `aria-labelledby="el-id-…"` 指向一个不存在的元素
  （修复前 `document.getElementById(ariaLabelledby) === null`），对话框
  在无障碍树里没有名称。`aria-label` 也没有设置（使用自定义 header 的
  对话框不会自动取 `title`）。
- 将预览对话框 header 改为 `<template #header="{ titleId }">`，把
  `.preview-dialog-title` 从 `div` 改为带 `:id="titleId"` 的语义
  `<h2>`，并给该 class 设置 `margin: 3px 0 0` 保持原视觉间距。现在
  `aria-labelledby` 指向标题「访客信息登记」，Chrome Accessibility
  full tree 中 dialog 的 accessible name 也是该标题。
- `test-workflow-form-schema.mjs` 新增 header/titleId/h2/aria 名称契约；
  `test:workflow-forms`、19条 `test:route-permissions`、
  `test:web-performance`、`npm run build`（5.34 秒，入口
  `assets/index.xJXy_u0r.js`）通过。
- host Chrome 9327 `/tmp/dsh-round159-dialog-name-smoke.mjs`：打开预览后
  `aria-labelledby` 解析到 `H2`「访客信息登记」，
  `Accessibility.getFullAXTree` 的 dialog 节点 `name="访客信息登记"`，
  且 `aria-label` 仍为空（由 labelledby 提供名称）；关闭按钮
  `aria-label="关闭此对话框"`。`exceptions=[]`。
  修复后截图：`screenshots/form-studio-159-preview-dialog-name-after.png`。
- 已重建镜像并 rollout（pod `micro-frontend-78795dfd7-v8qw7`，18080 入口
  `assets/index.xJXy_u0r.js`）；DOM-only K8s 复验 `aria-labelledby` 解析到
  `H2`「访客信息登记」，`Accessibility.getFullAXTree` 中 dialog 的 name
  也为「访客信息登记」，关闭按钮 aria-label 为「关闭此对话框」，
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-159-preview-dialog-name-after-k8s.png`。

## 第 158 轮（表单标题/说明输入保留明显键盘焦点环）

- 延续表单构建器的键盘可访问性。`.form-title-input, .form-desc-input` 为了
  融入画布外观设置了 `border:0; outline:0`，但未提供任何替代焦点样式。
  host Chrome 9326 基线（`/tmp/dsh-round158-title-focus-baseline.mjs`）：
  聚焦标题后 `outline:none 0px`、`boxShadow:none`、`border:none 0px`，
  说明输入同样如此；截图 `form-studio-158-title-focus-before.png`。
- 给这两条 CSS 增加 `:focus-visible { outline: 2px solid #0a84ff;
  outline-offset: 2px; border-radius: 4px; }`，不改原有 borderless 外观，
  鼠标交互不会常驻焦点环。
- `test-workflow-form-schema.mjs` 新增源契约，断言两条 focus-visible
  规则存在并有可见 outline；`test:workflow-forms`、19条
  `test:route-permissions`、`npm run build`（5.23 秒，入口
  `assets/index.P6vC5ZrA.js`）通过。
- host Chrome 9326 `/tmp/dsh-round158-title-focus-after2.mjs` 用实际
  CDP `Input.dispatchKeyEvent` 发送 Tab / Shift+Tab：说明输入与标题输入
  都 `matches(':focus-visible')=true`，`outline=solid 2px`、
  offset 2px、颜色 `rgb(10,132,255)`；`exceptions=[]`、
  `httpFailures=[]`。截图：`form-studio-158-title-focus-after.png`、
  `form-studio-158-description-focus-after.png`。
- 已重建镜像并 rollout（pod `micro-frontend-7bd855f9b8-5wqhl`，18080 入口
  `assets/index.P6vC5ZrA.js`）；DOM-only K8s 复验先聚焦标题，再发真实 Tab
  到说明输入：两者 `matches(':focus-visible')=true`、`outline=solid 2px`、
  offset 2px、aria 为「表单名称」/「表单说明」；`exceptions=[]`、
  `httpFailures=[]`。截图：
  `form-studio-158-title-focus-after-k8s.png`、
  `form-studio-158-description-focus-after-k8s.png`。

## 第 157 轮（载入示例/导入 JSON/从表单库载入后焦点跟到首个字段）

- 延续第 156 轮的焦点一致性。基线 Chrome 9325：点击“示例”→确认“载入示例”后
  画布 9 字段仍正确，`selectedId` 是首个可编辑字段，但 `activeElement` 是
  BODY，键盘/读屏用户会失去“下一步该在哪里操作”的提示。
- `loadSample()` 的 `apply()`、`importJsonText()` 的 `applyImport()`、
  `loadFromLibrary()` 的 `applyLibraryForm()` 在 `resetHistory()`（或关闭弹窗）后
  调用第156轮已有的 `focusFieldCard(selectedId.value)`；复用
  `focus({preventScroll:true})` + `scrollIntoView({block:'nearest'})`。
  不改变示例、导入、表单库原有的替换确认、历史重置和选中规则。
- `test-workflow-form-schema.mjs` 给已存在的 sample/import/library slice 各加
  `focusFieldCard(selectedId.value)` 断言；`test:workflow-forms`、
  `test:route-permissions`（19）、`test:web-performance` 与 production build
  （5.17 秒，入口 `assets/index.B3733hgo.js`）通过。
- host Chrome 9325 `/tmp/dsh-round157-load-focus-smoke.mjs`：示例确认后
  9字段，selectedId=activeId=首字段“姓名”；导入2字段后 selectedId=activeId
  =“第一个”；从表单库载入1字段后 selectedId=activeId=“库字段”；三者的
  aria-label 均含“已选中”。`exceptions=[]`、`httpFailures=[]`，清 draft 回
  9字段。修复前 `form-studio-157-load-sample-focus-before.png`；修复后
  `form-studio-157-load-sample-focus-after.png`、
  `form-studio-157-after-import-focus.png`、
  `form-studio-157-after-library-focus.png`。
- 已重建镜像并 rollout（pod `micro-frontend-67d54f4c7-ht6hm`，18080 入口
  `assets/index.B3733hgo.js`）；DOM-only K8s 复验示例、导入 JSON、真实打开
  表单库弹窗载入三路径，载入后 selectedCardId=activeId 且 aria-label 含
  “已选中”，无异常/请求失败。截图：
  `form-studio-157-load-sample-focus-after-k8s.png`、
  `form-studio-157-after-import-focus-k8s.png`、
  `form-studio-157-after-library-focus-k8s.png`。

## 第 156 轮（复制或新增字段后焦点跟到新选中字段）

- 问题：聚焦字段卡按 Ctrl+D（或点字段工具栏“复制”）后，`duplicateComponent`
  把 `selectedId` 设为新副本，但键盘焦点仍留在原字段卡；从组件库点击添加
  字段后也有同样的选中态/焦点分离。修复前 `AFTER_CTRL_D`：
  `selectedId=新副本, activeId=原字段；原字段 aria-label 含“已选中”？不`，
  导致后续 Delete/Ctrl+D 等快捷键与屏幕阅读器当前元素不一致。
- 新增 `focusFieldCard(fieldId)`：`nextTick` 后找对应 `.field-card`，
  `focus({ preventScroll: true })` 并 `scrollIntoView({ block: 'nearest' })`。
  `addComponent(type)` 在 `selectedId.value = field.id` 后调用它，
  `duplicateComponent(index)` 在 `selectedId.value = copy.id` 后调用它；
  字段工具栏复制、Ctrl+D、组件库新增、空状态 Enter 新增都统一焦点。
- `test-workflow-form-schema.mjs` 新增源契约：`addComponent` / `duplicateComponent`
  都调用 `focusFieldCard`；`test:workflow-forms`、19条 route permission、
  `test:web-performance`、`npm run build`（5.25 秒，入口
  `assets/index.ChP9SGOk.js`）通过。
- host Chrome 9323 白盒回归 `/tmp/dsh-round156-duplicate-focus-smoke.mjs`：
  Ctrl+D 后 count10，selectedId=activeId=新副本（不是原字段）且 aria-label
  含“已选中”；Ctrl+Z 后 count9，焦点跟随恢复的原字段；点击组件库新增后
  count10，selectedId=activeId=新字段。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-156-duplicate-focus-after.png`、
  `screenshots/form-studio-156-add-focus-after.png`；
  修复前截图：`screenshots/form-studio-156-duplicate-focus-before.png`。
- 已重建镜像并 rollout（pod `micro-frontend-5f4ff47cf4-b8trl`，18080 入口
  `assets/index.ChP9SGOk.js`）；DOM-only K8s 复验 Ctrl+D/撤销/组件库新增
  后的 selectedId 与 activeElement 相同且 aria-label 含“已选中”。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-156-duplicate-focus-after-k8s.png`、
  `screenshots/form-studio-156-add-focus-after-k8s.png`。

## 第 155 轮（撤销/重做后键盘焦点跟随恢复的选中字段）

- 问题：删除已选中的“姓名”字段后，第 154 轮会把选中态和键盘焦点都
  移到相邻的“到访部门”。但按 Ctrl+Z 撤销删除时，`restoreHistory`
  只恢复了 `selectedId`（姓名），焦点仍停在旧的相邻字段“到访部门”上；
  选中态与 `activeElement` 不一致，继续按 Delete 可能删错字段。
  修复前实测 `AFTER_UNDO {selectedId: field-…-2(姓名), activeId:
  field-…-3(到访部门)}`，重做后才重新一致。
- `restoreHistory(index)` 在恢复模型并 `nextTick` 后，按恢复后的
  `selectedId` 找 `.field-card[data-field-id]` 并
  `focus({ preventScroll: true })` + `scrollIntoView({ block: 'nearest' })`。
  恢复后没有选中字段且画布为空时则聚焦 `.empty-state`，其余情况不抢焦点。
- `test-workflow-form-schema.mjs` 新增源码契约：`restoreHistory` 找到恢复所选卡、
  调用 `focus({ preventScroll: true })`，空画布时聚焦空状态。`test:workflow-forms`、
  `test:route-permissions`（19条）、`test:web-performance`、`npm run build`
  （5.16 秒，入口 `assets/index.L-TK2gEQ.js`）全部通过。
- host Chrome 9322 白盒回归 `/tmp/dsh-round155-undo-focus-smoke.mjs`：
  中段删除后 `selectedId/activeId` 同为相邻字段；Ctrl+Z 后 `count=9`，
  `selectedId/activeId` 同为恢复的“姓名”，canRedo=true；等待 450ms 后
  canRedo 仍 true；Ctrl+Shift+Z 后两者同为“到访部门”；再撤销/重做一致。
  `exceptions=[]`、`httpFailures=[]`，测试后已清 draft 回到9字段示例。
  截图：`screenshots/form-studio-155-undo-focus-after.png`。
  修复前截图：`screenshots/form-studio-155-undo-no-focus-before.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-54c76777f-jlb78`，18080 入口
  `assets/index.L-TK2gEQ.js`）；在 18080 生产构建 DOM-only 复验：
  删除后选中/焦点都在“到访部门”；Ctrl+Z 后两者都回到恢复的“姓名”，
  其后 Ctrl+Shift+Z 又都回到“到访部门”。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-155-undo-focus-after-k8s.png`。

## 第 154 轮（删除字段后的焦点恢复与空画布键盘入口）

- 问题：在 Form Studio 中选中字段后按 Delete/Backspace，字段被移除但
  `selectedId` 变为 null、`document.activeElement` 回退为 `BODY`；工具栏
  删除按钮同样会失去焦点，键盘用户不得不从页面开头重新 Tab。清空画布后，
  “从一个字段开始”的提示只是一个可点击的 `<div>`（`tabIndex=-1`、无
  role），AX 树里只有标题/静态文本，无法通过键盘激活。
- `removeComponent()` 删除后选择相邻字段（优先后面的字段，否则前面的字段），
  等 DOM 更新后聚焦相邻 `.field-card` 并滚动到可见区域；删除最后一个字段
  则把焦点移到空画布提示。`clearCanvas()` 确认后同样聚焦空画布提示。
  空状态提示新增 `role="button"`、`tabindex="0"`、`aria-label="添加第一个字段"`
  以及 Enter/Space 键激活，按 Enter 会添加一个默认单行文本字段并选中。
- `test-workflow-form-schema.mjs` 新增断言覆盖相邻字段选择/聚焦、空状态
  role/tabindex/键盘事件与清空后的焦点恢复。`test:workflow-forms`、
  `test:route-permissions`（19条）、`test:web-performance`、`npm run build`
  （5.75 秒，入口 `assets/index.Btn2JNsn.js`）四套契约/构建全部通过。
- host Chrome 9321 回归（`/tmp/dsh-round154-focus-recovery-smoke.mjs`）：
  删除选中的“姓名”→ `count=8, selectedId=nextId, activeId=nextId,
  activeTag=ARTICLE`；删除最后一个字段→焦点回退到前一个字段；工具栏
  “清空”确认后→ `count=0, selectedId=null, activeRole=button,
  activeLabel=添加第一个字段`；在空状态按 Enter→ `count=1,type=input,
  selected=true`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-154-delete-focus-after.png`、
  `screenshots/form-studio-154-empty-state-focus-after.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-74bf57c66c-2cd7s`，18080 入口
  `assets/index.Btn2JNsn.js`）；在 18080 生产构建 DOM-only 复验：删除选中的
  姓名字段后 `selectedId/activeId` 都为下一个字段且 `activeTag=ARTICLE`；
  清空后 `activeRole=button`、`ariaLabel=添加第一个字段`，按 Enter 新增并
  选中一个字段。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-154-delete-focus-after-k8s.png`、
  `screenshots/form-studio-154-empty-state-focus-after-k8s.png`。

## 第 153 轮（替换文档后从干净撤销历史开始）

- 问题：载入示例、导入 JSON、清空画布或从表单库载入之后，
  `history` 仍保存替换前文档的快照。此时按 Ctrl+Z 会把旧画布恢复回来，
  而界面已经表明现在编辑的是另一份文档。
- `loadSample`、`clearCanvas`、`importJsonText` 的替换回调以及
  `loadFromLibrary` 完成后都会调用 `resetHistory()`，把新文档作为唯一的
  历史基线（`historyIndex = 0`、`canUndo = false`）。
- 初次修复在主机浏览器回归中发现：`resetHistory()` 虽然清空了数组，但
  `snapshotDraft()` 命中旧缓存（`draftRevision === draftSnapshotRevision`），
  新补的 watcher 随后又把新文档推成第二条记录（替换示例后
  `history=2,index=1,canUndo=true`）。现在 `resetHistory()` 在捕获基线前
  执行 `draftRevision += 1`，确保缓存失效，再写入唯一的当前文档快照。
- `test-workflow-form-schema.mjs` 新增断言：四个替换入口包含
  `resetHistory()`，且 `resetHistory` 在 `snapshotDraft()` 前刷新
  `draftRevision`。`test:workflow-forms`、`test:route-permissions`（19 条）、
  `test:web-performance`、`npm run build`（入口
  `assets/index.DRZUlm5S.js`，5.89 秒）通过。
- host Chrome 9320 白盒回归：先加一个字段得到 `{fields:10,history:2,index:1}`
  → `loadSample(false)` 后 `{fields:9,history:1,index:0,canUndo:false}`，
  调用 `undo()` 仍为 9 字段；替换 JSON 后 1 字段、history 1，undo 仍为导入
  的字段；清空画布后 0 字段、history 1，undo 不恢复旧字段。`exceptions=[]`、
  `httpFailures=[]`。截图：`screenshots/form-studio-153-history-reset.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-64dcc9f97c-qcxsh`，18080
  入口 `assets/index.DRZUlm5S.js`）。在 18080 production build 上用 DOM
  验证：初始 `1/1`、撤销禁用；清空后 0 字段，仍为 `1/1` 且撤销禁用；
  载入示例回到 9 字段仍 `1/1`；添加字段正常变成 `2/2` 并可撤销到示例的
  9 字段（`1/2`）。`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-153-k8s-clear-history.png`。

## 第 152 轮（纯空白值统一视为未填写）

- 第 149 轮只修正了文本字段的纯空白值；`number`、`slider`、`select`、
  `date`、`checkbox` 与范围控件仍可能被空白绕过。例如 `"   "` 经
  `Number()` 变为 0 反而通过必填，`["   ", "   "]` 因长度是 2 被视为
  完整范围。
- `workflowFormSchema.mjs` 新增 `isBlankWorkflowFieldValue`，
  `isEmptyWorkflowFieldValue` 对字符串和数组元素复用该判断，范围分支的
  `hasEndpoint` / `complete` 也改用同一语义。全空白标量/数组直接判空，
  一端有值、一端空白的范围继续提示「请完整填写范围」；正常 0 值与非空
  对象不受影响。
- `test-workflow-form-schema.mjs` 新增 required/optional 数字、滑块、选择、
  日期、复选数组、全空白/半空白范围的断言；`test:workflow-forms`、
  `test:route-permissions`、`test:web-performance` 与 `npm run build`
  （入口 `assets/index.CpkXqW2h.js`）通过。
- host Chrome：导入 6 个必填字段后，用状态注入纯空白值时提交被拦截，
  `previewErrors` 六个字段均为「请填写此项」且数据对话框不出现；让
  `daterange` / `number-range` 仅一端为空白时两个字段都提示「请完整填写
  范围」；填入合法值后数据对话框正常显示完整对象，无浏览器异常或失败
  请求。截图：`screenshots/form-studio-152-whitespace-required-blocked.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-85d465bf5c-smmbq`）；18080
  的入口 `assets/index.CpkXqW2h.js` 与本地构建文件 SHA-256 一致
  （`b9ec1ef8…a5a1cb92`，269,131 字节）。K8s DOM-only 复验：导入 6 个必填
  字段后，正常空值提交仍拦截并显示 5 条「请填写此项」，不出现数据预览；
  恢复干净示例后回到 9 个字段。`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-152-k8s-required-errors.png`。生产构建中无法像
  host 那样注入 setupState，纯空白边界主要由前端契约与 host 白盒回归覆盖。

## 第 151 轮（通用图片上传校验文件类型、大小与过期读取）

- 问题：图片字段的 `handleImageChange` 对任意选中文件都直接 `FileReader`
  生成 data URL，没有 MIME/大小限制，也没有像手写签名那样的异步版本保护。
  选择文本文件或超限图片也会被当成头像数据带进表单值。
- 修复：`FieldControl.vue` 的图片上传拒绝非 `image/*` 文件并提示
  「仅支持图片文件」，拒绝大于 2MB 的文件并提示「图片不能超过 2MB」；
  新增 `imageUploadVersion`，`clearImage()` 或再次选择时递增版本，过期
  `FileReader` 的结果忽略，禁用字段也不再写入；读取结果限定为
  `data:image/`，读取失败给出提示，并在完成后清空 input，允许重选同一文件。
- `test-workflow-forms` 新增源码契约断言；`test:route-permissions`（19 条）、
  `test:web-performance`、`npm run build`（入口 `assets/index.DeoXad1O.js`）
  通过。
- host Chrome 复验：注入 `text/plain` 文本文件被拦截、无预览；2MB+1 的
  `image/png` 被拦截；有效 1×1 PNG 正常显示，同一 tick 里先选 1MB 图片再选
  小图时旧读取不会覆盖新图；清除图片后 input 已归零，重选同一 PNG 成功；
  提交预览显示 `avatar: "[PNG 图片数据已折叠，68 B]"`。`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-151-invalid-image-rejected.png`、
  `screenshots/form-studio-151-image-too-large.png`、
  `screenshots/form-studio-151-valid-image.png`。
- 已重建镜像并 rollout（pod `micro-frontend-774645c895-d4nf2`，18080 入口
  `assets/index.DeoXad1O.js`）。在 18080 的 DOM-only smoke 复验：文本文件
  被拦截并显示「仅支持图片文件」，2MB+1 被拦截并显示「图片不能超过
  2MB」；有效 PNG 正常显示且提交数据预览为
  `avatar: "[PNG 图片数据已折叠，68 B]"`。`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-151-invalid-image-rejected-k8s.png`、
  `screenshots/form-studio-151-valid-image-k8s.png`、
  `screenshots/form-studio-151-preview-folded-k8s.png`。

## 第 150 轮（校验成功后清掉上一次的警告消息）

- 问题：预览校验失败时的 `ElMessage.warning('请先修正表单中的校验错误')`
  默认停留数秒。用户立刻修正字段并重新提交后，成功打开的表单数据预览
  上方仍同时显示上一次的警告，容易让人误以为本次提交仍失败。
- 修复：`submitPreview()` 校验通过、打开数据对话框之前调用
  `ElMessage.closeAll()`，清掉上一条校验警告（以及仍残留的导入等消息）。
  失败分支保持原样，仍会提示并把焦点移到第一个错误字段。
- 契约测试新增「成功提交前调用 closeAll」的源码断言；
  `test:workflow-forms`、`test:route-permissions`（19 条）、
  `test:web-performance` 与 `npm run build`（入口 `assets/index.OWTT1vkc.js`）通过。
- host Chrome：导入 1 个必填单行文本，空值时提交出现警告与「请填写此项」；
  立即填 `张三` 后再次提交，数据预览显示 `{"visitor": "张三"}`，此时
  `.el-message` 数量为 0，旧警告已消失。随后清空字段再提交，警告仍会
  重新出现，失败路径没有被破坏。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-150-stale-validation-warning.png`、
  `screenshots/form-studio-150-stale-warning-cleared.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-84d67886bf-gl6dn`，18080
  入口 `assets/index.OWTT1vkc.js`）。在 18080 的 DOM-only smoke 复验：
  正确填写后数据预览显示 `{"visitor": "张三"}` 且 `.el-message` 为 0，
  清空后重新提交仍会显示「请先修正表单中的校验错误」，`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-150-stale-warning-cleared-k8s.png`。

## 第 149 轮（可选文本字段的纯空白视为未填写）

- 问题：`workflowFieldValidationMessage` 对可选文本字段只在 `required`
  时检查 `trim()`。可选邮箱/网址/身份证等字段留一个空格时，必填检查虽已
  放行，却仍会继续执行格式、正则或长度校验；同一个空白值在普通 `input`
  中被允许，在 `email` 中却被判「请输入有效的邮箱地址」，语义不一致。
- 修复：文本校验分支先把纯空白值归一为空值：必填仍返回「请填写此项」，
  可选直接返回 `''`，不再执行 pattern、min/maxLength、email、url 等
  格式规则。普通空白文本草稿仍保留用户原始输入。
- 契约测试新增可选 email、url 和带正则的 input 的纯空白用例；
  `test:workflow-forms`、`test:route-permissions`（19 条）、
  `test:web-performance` 与 `npm run build`（5.57s，入口
  `assets/index.CxJNaLMM.js`）通过。
- host Chrome：导入 3 个可选字段（邮箱、网址、带 `^\d+$` 的工号）。
  邮箱填 `not-an-email` 仍显示「请输入有效的邮箱地址」；三个字段都改填
  纯空白后提交通过并显示数据预览：邮箱/网址被 Element Plus 归一为 `""`，
  未带格式的工号保留 `"   "`，校验错误为空、`exceptions=[]`、
  `httpFailures=[]`。截图：`screenshots/form-studio-149-real-invalid-email.png`、
  `screenshots/form-studio-149-optional-whitespace-valid.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5b58d6d865-x4lg8`，18080
  入口 `assets/index.CxJNaLMM.js`）。在 18080 用 DOM-only smoke 复验同样的
  三个可选字段：真实坏邮箱仍提示「请输入有效的邮箱地址」，三个字段纯空白
  后预览通过，`contactEmail/homepage` 为 `""`、`employeeCode` 保留
  `"   "`，`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-149-real-invalid-email-k8s.png`、
  `screenshots/form-studio-149-optional-whitespace-valid-k8s.png`。

## 第 148 轮（表单数据预览折叠图片数据）

- 图片/手写签名字段的值是 data URL；以前「提交预览」直接把完整 JSON 放进
  `ElMessageBox.alert` 的 `<pre>`。两张 168.3 KB 图片会让弹窗正文变成
  459,675 个字符，用户要滚过整段 base64 才能看到其它字段或「完成」按钮。
- `workflowFormSchema.mjs` 新增 `formatWorkflowPreviewData(data)`：递归保留
  普通值，把 `data:image/…;base64,…` 折成 `[PNG 图片数据已折叠，168.3 KB]`，
  返回纯文本与 `foldedCount`，不修改原始数据。Form Studio 改为受高度限制的
  自定义 Element Plus 对话框显示折叠文本，提示折叠数量；提供
  「复制完整 JSON」按钮，通过已有 `copyTextToClipboard` 复制原始未折叠数据。
  对话框关闭时同步收起外层表单预览。
- host Chrome：三个字段（访客姓名、手写签名、图片）填入 168.3 KB 的 PNG
  data URL 后提交，预览正文 99 字符、对话框高 297px（viewport 857）、
  `foldedCount=2`，不含 `data:image`，提示已折叠 2 个图片数据；
  复制到剪贴板的 JSON 长 459,675 字符且仍含 `data:image/png;base64,`；
  关闭数据预览后 `previewVisible=false`、`previewDataVisible=false`。
  无图片的「李四」数据 `foldedCount=0`、不显示折叠提示、文本正常。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-148-preview-data-folded.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）与
  `npm run build` 通过（5.92s，入口 `assets/index.DU-C2LMv.js`）。契约测试新增
  `formatWorkflowPreviewData`、对话框开关/文案/滚动区、复制原始 JSON 断言。
- 已重建前端镜像并 rollout（pod `micro-frontend-694bbc4b4c-jtx44`，18080
  入口 `assets/index.DU-C2LMv.js`）。在 18080 用 DOM-only smoke 经文件输入上传
  同一张 PNG 作为签名和图片：数据预览正文 97 字符、对话框高 297px，
  剪贴板原始 JSON 459,673 字符且含完整 data URL；关闭后两层预览对话框均不可见。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-148-preview-data-folded-k8s.png`。

## 第 147 轮（自动完成、树形复选与穿梭框补齐可访问名称）

- 对 69 个组件全量预览运行 Chrome `Accessibility.getFullAXTree`：修复前有
  22 个未忽略的交互节点没有可访问名称——2 个 `el-autocomplete` 外层
  `role=combobox`、16 个 tree-check 复选框（画布与预览各 8 个）、4 个
  transfer 左右箭头按钮（画布与预览各 2 个）。其内部文本框已有「自动完成」
  名称，但外层 combobox 为空；checkbox 的 label 不含节点文本；
  transfer 两个按钮只有 SVG，无法区分方向。
- `FieldControl.vue`：为 `el-autocomplete` 补 `ref="ariaControlRef"`，纳入
  现有 ARIA 同步；新增 `syncTreeCheckAccessibleNames()`，按树节点 DOM 及祖先
  路径设置 `aria-label`（如「树形复选，华东大区 / 杭州」）并同步
  invalid/required/describedby；新增 `syncTransferAccessibleNames()`，按 DOM
  顺序将两按钮命名为「穿梭框，移至左侧 / 移至右侧」；
  `syncComplexControlAriaState()` 末尾调用两者。契约测试增加模板 ref 与名称
  函数的断言。
- host 69 组件全量预览 AX 审核：修复前 22 个空名称/未忽略交互节点，
  修复后 `AX_BLANK=[]`（671 个 AX 交互节点），样例名称包括
  「树形复选，华东大区 / 杭州」「穿梭框，移至右侧」「自动完成」。
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-147-accessible-names.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）与
  `npm run build` 通过（5.60s，入口 `assets/index.D0cXF3-C.js`）。
- 重建并 rollout kind 前端镜像（pod `micro-frontend-6cf95ffc79-pnhn8`，18080
  入口 `assets/index.D0cXF3-C.js`）；18080 生产构建的 DOM-only AX 复验为
  `blank=0`，可读到「自动完成」「树形复选，根 A / 子 A」「穿梭框，移至右侧」。
  截图：`screenshots/form-studio-147-accessible-names-k8s.png`。

## 第 146 轮（必填开关必须处于开启状态）

- 修复开关字段勾选「必填项」后不校验的问题：`workflowFieldValidationMessage()`
  现在对 `type === 'switch'` 且 `required` 的值要求严格为 `true`，否则返回
  「请填写此项」。此前因 `false` 不等于空值，必填开关保持关闭也能通过预览和
  流程表单规则。可选开关仍接受 `false`，禁用字段仍跳过校验；同步更新了把旧
  行为写成断言的契约测试。
- 无头 Chrome 实测：导入 required 的「同意条款」开关，预览直接提交被拦截并
  显示「请填写此项」、数据预览对话框不出现；真实点击打开开关后再次提交，
  数据预览出现 `{"agree": true}`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-146-switch-required-error.png`、
  `screenshots/form-studio-146-switch-required-valid.png`。
- 工作流契约、19 条路由权限与 `npm run build`（入口
  `assets/index.C0Pq_XVn.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-654f5cc4fc-jfc26`，入口
  `assets/index.C0Pq_XVn.js`）；在 18080 生产构建 DOM-only 复验：required
  开关为关闭时提交被拦截并显示「请填写此项」，打开后数据预览显示
  `{"agree": true}`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-146-switch-required-error-k8s.png`、
  `screenshots/form-studio-146-switch-required-valid-k8s.png`。

## 第 145 轮（导入 JSON 时自动字段 Key 不再与显式 Key 冲突）

- 修复 `normalizeFields()` 逐条生成缺失字段 Key 时只看当前自增序号的问题：若同一
  批导入里后面的字段显式占用 `field_N+1`，前面缺 prop 的字段仍会生成
  `field_N+1`，造成重复 Key、字段阻塞且共用 `canvasModel` 值。现在先收集本批
  所有显式 prop，缺 Key 字段用 `nextProp()` 循环跳到未占用值，并在使用后登记；
  显式 Key 原样保留。预览 JSON 使用新唯一 Key 正常通过。
- 验证：在 Form Studio 初始 `propSerial=7` 时导入 `[{type:'input',label:'自动键字段'},
  {type:'input',label:'显式一',prop:'field_8'},
  {type:'input',label:'显式二',prop:'field_9'}]`，得到 `field_10/field_8/field_9`，
  `fieldKeyErrors={}`，预览弹出三字段数据（field_10/field_8/field_9）；
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-145-import-key-collision-after.png`、
  `screenshots/form-studio-145-import-key-collision-preview.png`。
- 工作流契约（新增“自动 Key 要跳过同批显式 Key”断言）、19 条路由权限和
  `npm run build`（5.07s，入口 `assets/index.Dab19uQX.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-666b78bdb5-zzgnj`，入口
  `assets/index.Dab19uQX.js`）；在 18080 生产构建中用 DOM-only 方式复验，
  导入后草稿为 `field_10 / field_8 / field_9`，无重复 Key 标记，预览数据
  对话框正好显示这三个 Key。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-145-import-key-collision-after-k8s.png`、
  `screenshots/form-studio-145-import-key-collision-preview-k8s.png`。

## 第 144 轮（非法树节点 JSON 不再在切换字段时静默丢失）

- 修复 Form Studio 中字段卡点击直接写 `selectedId`、绕过选择入口的问题：树形
  字段的非法「树节点数据 JSON」草稿失焦后报错，但继续点击另一张字段卡会把
  当前选择重置并把草稿静默换回旧 options。现在字段卡点击统一走
  `selectComponent(element)`；存在 `treeJsonError` 时，`selectComponent()`、
  `addComponent()` 和 `duplicateComponent()` 都会阻止切换并提示
  「当前树节点 JSON 不合法，请先修正或恢复 JSON 再切换字段」，保留非法文本
  与错误提示。修正 JSON 后错误消失，正常切换字段。
- 验证：无头浏览器导入含树的 2 字段表单，输入 `{"bad": true` → 错误显示；
  点击「其他字段」后 `selectedId` 仍是树字段、textarea 保持非法文本、错误仍在、
  toast 提示正确；修复为合法 JSON（含新节点 `c`）后点击其他字段成功，选择与
  数据正确。`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-144-invalid-tree-json-switch-blocked.png`、
  `screenshots/form-studio-144-invalid-tree-json-repaired.png`。
- `npm run test:workflow-forms`（新增选择保护契约断言）、
  `npm run test:route-permissions`（19 条）、`npm run build`（5.09s，入口
  `assets/index.D2VfyQPX.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-654d759fdf-ffprp`，入口
  `assets/index.D2VfyQPX.js`）；在 18080 生产构建 DOM-only 复验：非法 JSON
  时点击另字段仍保持树字段选中、textarea 原文与错误可见、toast 说明原因；
  修复后成功切换，再回到树字段时 JSON 含新增的 `新根 C`。
  截图：`screenshots/form-studio-144-invalid-tree-json-switch-blocked-k8s.png`、
  `screenshots/form-studio-144-invalid-tree-json-repaired-k8s.png`。

## 第 143 轮（任务表单/启动表单加载失败不再伪装为空表单）

- 修复完成任务与发起流程两条路径的加载失败处理：此前任务表单 GET 请求失败时
  `formContent` 仍为空，页面只显示“该任务没有配置表单”，确定按钮可用，用户
  可能把空表单提交出去；启动流程的 GET 失败也同样落入“无需填写表单”的空态。
  现在任务表单加载时有骨架屏并禁用“确定”，失败显示“任务表单加载失败，请
  重试”和重试动作；启动流程加载时行按钮 loading + disabled，失败后显示
  “启动表单加载失败，请重试”且“确认启动”禁用；404 仍表示确实没有表单。
- 两条路径都用递增的 `formRequestId` 防止过期请求晚到后覆盖新请求；关闭对话框
  会使在途响应失效。重试会清空错误并重新获取表单；任务表单的错误态不再与
  流程变量混淆，成功加载后仍会沿用共享必填校验。
- 宿主无头 Chrome 通过 CDP Fetch 拦截 GET 模拟 500：任务加载时骨架屏/按钮
  禁用，失败提示+重试，重试成功后显示“测试必填”并触发“请填写此项”；
  启动流程加载时 dialog 尚未显示且行按钮 loading/disabled，失败提示+重试，
  重试成功后显示“请填写启动表单”及“启动测试”。浏览器异常 0，页面失败请求
  只有注入的两个 500。截图：`screenshots/form-studio-142-task-form-error.png`、
  `screenshots/form-studio-142-task-form-retry-loaded.png`、
  `screenshots/form-studio-142-start-form-error.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.00s，入口 `assets/index.pHJxgRRt.js`）通过。
- 已重建前后端镜像并 rollout（pod `micro-frontend-7bb8c5bbb4-8s8fs`，入口
  `assets/index.pHJxgRRt.js`）；在 18080 上用公开 API 在 kind 数据库建立同一
  `maintWorkOrder` fixture 并分配给 admin，CDP Fetch 注入 500 后复验：任务
  骨架屏/按钮禁用→显示“任务表单加载失败，请重试”→重试后加载“测试必填”
  并校验必填；启动表单行 loading+disabled→错误+重试→已加载“启动测试”。
  仅注入两个 500，`EXCEPTIONS []`。截图带 `-k8s` 后缀。

## 第 141 轮（待迁移字段 Key 的旧键被占用）

- 修复字段 Key 冲突未解除时，另一字段占用「待迁移旧 Key」会覆盖数据的问题：
  例如 `到访部门` 从 `field_2` 改成正在冲突的 `field_3` 后，`姓名` 再把
  `field_1` 改成现在没人使用的 `field_2`。此前后者能通过 `fieldKeyErrors`，
  立即把 `A_VALUE` 迁到 `field_2` 并覆盖 `B_VALUE`；随后 `到访日期` 改 Key
  解除冲突时，`到访部门` 的待迁移记录又根据当前 `field_2` 的值迁移，
  最终 `field_2`、`field_3` 都不是原值。
- `fieldKeyErrors` 现将待迁移记录中的 `edit.lastProp` 作为保留键，其他字段
  申请该 Key 时提示「字段 Key “…” 仍被待迁移字段占用，请先修正其他冲突」。
  `fieldPropEdits` 改为 reactive Map，保证保留状态随编辑失效；`reconcileFieldPropEdits`
  循环重算，冲突清除后先迁移 `到访部门` 与 `到访日期`，再在同一轮迁移
  `姓名`，不会让其他字段占用待迁移的旧 Key。
- 无头 Chrome 回归：`姓名/到访部门/到访日期` 分别为 A_VALUE/B_VALUE/C_VALUE；
  `到访部门`→`field_3` 冲突后，`姓名`→`field_2` 被保留键提示拦截，三个值不动；
  `到访日期`→`field_141c` 解除冲突后 errors 为空，并得到
  `field_2=A_VALUE`、`field_3=B_VALUE`、`field_141c=C_VALUE`。
  修复前同一流程会出现 `field_3=A_VALUE` 且 `field_2` 回落默认值。
  截图：`screenshots/form-studio-141-pending-key-reservation-after.png`。
- `test:workflow-forms`、`test:route-permissions`（19 条）与
  `npm run build`（4.97s，入口 `assets/index.ClHJiGFn.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-68d75fc64c-trggf`，入口
  `assets/index.ClHJiGFn.js`）；在 18080 用真实 DOM 输入复验：把
  `到访部门` Key 改成 `field_3` 后，`姓名` Key 改成 `field_2` 被
  「字段 Key “field_2” 仍被待迁移字段占用」阻止，等待自动保存后三个字段值
  仍为 A_VALUE/B_VALUE/C_VALUE；再把 `到访日期` 的 Key 改成 `field_141c`
  解除冲突，所有 Key 错误消失，`field_2=A_VALUE`、`field_3=B_VALUE`、
  `field_141c=C_VALUE`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-141-pending-key-reservation-k8s.png`。

## 第 140 轮（树 JSON 草稿输入在自动保存/Ctrl+S 前提交）

- 修复 Form Studio 树节点 JSON 输入未失焦时自动保存和快捷键保存丢编辑的问题：
  `treeJsonDraft` 原来只在 `@change` 才应用到 `field.options`，而输入会先触发
  600ms 自动保存和 260ms 历史快照，导致草稿仍是旧 options。现在 textarea
  监听 `@input` 并安排自动保存/历史；新增 `flushPendingTreeJsonDraft()`，在
  `snapshotDraft()` 与 `validateFieldConfig()` 开头先比较并应用待处理文本。
  合法 JSON 会立即进入选项；非法 JSON 保留原有 options 并显示错误。
- 对 `tree`、`cascader`、`tree-multi`、`cascader-multi`、`tree-check`
  统一生效；`flushPendingOptionValueEdits()` 仍在其后执行。
  `test-workflow-form-schema.mjs` 增加字段 template/helper/调用顺序断言。
- 验证：无头 Chrome 设置选中 tree-check 的 JSON，未失焦等待倒计时：
  options 变为 `a,b,c` 并自动保存在 `mp-form-studio-draft-v1:1`；追加
  CtrlS 根值并立即触发 Ctrl+S 后草稿包含 `cs`；输入 `{bad json` 后显示
  `树节点 JSON 不合法…`，上次有效 options 未丢；刷新后仍为
  `a,b,c,cs`，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-140-tree-json-autosave.png`、
  `screenshots/form-studio-140-tree-json-invalid.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.10s，入口 `assets/index.Dq3FEfSu.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-7bfc6b5fb7-wmvbz`，入口
  `assets/index.Dq3FEfSu.js`）；在 18080 以 DOM-only 方式复验同一流程：
  未失焦等待时 options 变为 `a,b,c`，Ctrl+S 后续为 `a,b,c,cs`，
  非法 JSON 提示且保留旧有效选项，刷新仍保留 `cs`；`exceptions=[]`、
  `httpFailures=[]`。
  截图：`screenshots/form-studio-140-tree-json-autosave-k8s.png`、
  `screenshots/form-studio-140-tree-json-invalid-k8s.png`。

## 第 139 轮（选项/列 Key 编辑等待原子提交）

- 修复选项/列 Key 输入过程中的草稿与历史快照不一致：此前
  `v-model="option.value"` 每击键立即改 `components`，但 `canvasModel`
  的旧 Key→新 Key 迁移只在 `@change` 的 `onOptionValueChange()` 中执行；
  watcher 已经安排 600ms 自动保存与 260ms 历史快照，停顿、Ctrl+S 或
  pagehide 可能保存「options 已是新 Key、canvasModel 仍是旧 Key」的状态，
  导致表格行值或选中选项在刷新/撤销后不可见甚至被视为空值。
- 现在 Key 输入显示层使用 `optionValueInput(option)` 的本地草稿
  `optionValueDrafts`（reactive Map），`@input` 只改草稿并安排自动保存；
  `@blur`/`@change` 才调用 `commitOptionValueDraft()` 做重复检查、唯一迁移和
  `renameWorkflowFieldOptionValue()`。重复值直接丢弃草稿并提示，不改
  `option.value` 也不迁移值。`removeOption()` 会删除对应草稿；保存、历史快照
  和 `flushPendingAutoSave()` 会先 `flushPendingOptionValueEdits()`，因此
  输入停顿超时后的自动保存和 Ctrl+S/pagehide 也能得到一致快照。
- 验证：无头 Chrome 在「明细表」中键入列 Key `a`→`title` 后不失焦，等待
  自动保存；`options` 与 `canvasModel` 同时迁移为 `title`、`{"title":"ALPHA"}`，
  草稿一致；历史 4 个快照没有孤立键。撤销回 `a`+`ALPHA`、重做回
  `title`+`ALPHA`；第二次列 Key `b`→`renamed` 后未失焦按 Ctrl+S，立即迁移
  并保存；把第一列改为重复的 `renamed` 会回退并提示「列 Key“renamed”已存在，
  请使用唯一的值」；刷新后列 Key 保持 `title`/`renamed`，预览得到
  `ALPHA`、`BETA`，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-139-option-key-draft-persisted.png`、
  `screenshots/form-studio-139-option-key-draft-reloaded-preview.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.08s，入口 `assets/index.BYcX0Aw-.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-7b6dd898b7-c6r6w`，入口
  `assets/index.BYcX0Aw-.js`）；在 18080 生产构建中用 DOM-only 方式复验：
  输入列 Key 后不失焦，等待自动保存后平台草稿已是
  `{title: 'ALPHA', b: 'BETA'}`；第二列改 Key 后立即 Ctrl+S 也原子迁移；
  第一列输入重复的 `renamed` 会回退并提示；刷新后草稿仍保持 title/renamed，
  预览表格可见 ALPHA、BETA。
  截图：`screenshots/form-studio-139-option-key-draft-k8s.png`、
  `screenshots/form-studio-139-option-key-draft-preview-k8s.png`。

## 第 142 轮（树/级联节点被删除后清除过期选择）

- 修复在「树节点数据」中删除已选节点后，`canvasModel` 仍保留指向已删除节点
  的旧值的问题：此前树/级联控件的值只在选项被改名时迁移，删除节点/路径后
  不清理，必填校验仍可通过、预览也可能显示孤立数据。新增共享纯函数
  `pruneRemovedWorkflowTreeValue()`：`tree` 的已不存在值清为 `''`，
  `cascader` 路径不存在清为 `[]`，`tree-multi`/`tree-check` 过滤掉不存在的
  节点值，`cascader-multi` 只保留仍存在的叶子节点；无变化时返回原数组。
- `applyTreeJsonDraft()` 在成功解析并写回 `field.options` 后调用
  `pruneRemovedWorkflowTreeValue(field, canvasModel[field.prop])` 并写回
  清理结果。新增共享函数测试覆盖删除节点、保留现存节点、路径过滤、无变化
  引用与不相关字段；契约断言要求 `index.vue` 在应用树节点 JSON 时调用该函数。
- 宿主 Chrome 烟测显示：旧值 `treeOne='a1'`、`cityOne=['a','a1']` 等在
  从树 JSON 中删掉对应节点后，tree/various 的孤立项被清理，重复提交预览时
  只有被完全清空的两个必填字段报「请填写此项」；重新选择有效节点/路径后
  `PREVIEW_OK` 数据为 `treeOne: a2`、`treeMany: ['a2','b']`、
  `treeCheck: ['a2']`、`cityOne: ['a','a2']`、`cityMany: ['a2']`。
  截图：`screenshots/form-studio-142-tree-pruned-required.png`、
  `screenshots/form-studio-142-tree-pruned-valid-preview.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.11s，入口 `assets/index.DthjXqVc.js`）通过；浏览器
  `EXCEPTIONS=[]`、`HTTP_FAILURES=[]`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6c68bf4875-sgqs9`，入口
  `assets/index.DthjXqVc.js`），在 18080 上向草稿注入 5 种树的过期值后加载：
  初始 `treeOne='a1'`、`treeMany=['a1','b']`、`treeCheck=['a1','a2']`、
  `cityOne=['a','a1']`、`cityMany=['a1','a2']`；逐一在检查器点击
  「应用 JSON」后自动保存结果变成 `treeOne=''`、`treeMany=['b']`、
  `treeCheck=['a2']`、`cityOne=[]`、`cityMany=['a2']`。打开预览并提交，
  页面只出现 2 条「请填写此项」，`K8S EXCEPTIONS [] HTTP_FAILURES []`。
  截图：`screenshots/form-studio-142-tree-pruned-k8s.png`。

## 第 141 轮（重复选项 / 列 Key 在迁移数据前即回退）

- 修复把下拉选项或表格列的值改成另一项正在使用的 Key 时会悄悄覆盖数据的问题：
  `onOptionValueChange()` 原来先调用 `renameWorkflowFieldOptionValue()`，即使
  结果产生重复 Key，也会先把当前值迁移到重复 Key；等 `ensureCanvasModel()`
  给真正拥有该 Key 的字段补默认值后，另一列/另一选项的值已经丢失。现在在
  迁移前比较 trim 后的新值；命中重复时把 `option.value` 还原为 `previous`
  并提示「列 Key / 选项值 “x” 已存在，请使用唯一的值」，画布值与行数据
  完全不变。导入时已有的重复配置仍由共享校验拦截，不会被此回退掩盖。
- `test-workflow-form-schema.mjs` 新增契约断言，要求存在 `duplicateValue`
  判断、`option.value = previous` 回退与重复提示，确保以后不会再次先迁移后
  报错。真实 DOM 验证（Chrome 9303）：表格 `{a:'A_VALUE',b:'B_VALUE'}` 将
  列 1 的 Key 从 a 改为 b，行数据、选项值、错误保持不变且输入回到 a；
  接着把列 2 改为唯一的 c，得到 `{a:'A_VALUE',c:'B_VALUE'}`，未丢值。
  截图：`screenshots/form-studio-137-column-key-conflict.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.07s，入口 `assets/index.CQaix-5z.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-6b897b9bfc-hc2rg`，入口
  `assets/index.CQaix-5z.js`）。在 18080 上用真实 focus/输入事件复验：表格
  两列 a/b、行值 A_VALUE/B_VALUE 时把列 1 Key 改为 b，出现重复提示后输入
  回到 a、两列与两格值保持原样；再把列 2 Key 改为 c，值迁移为
  `{a:'A_VALUE', c:'B_VALUE'}`。`EXCEPTIONS=[]`、`HTTP_FAILURES=[]`。
  截图：`screenshots/form-studio-141-duplicate-key-guard-k8s.png`。

## 第 140 轮（显式空选项保真，禁用字段的无效配置也要报错）

- 修复 `normalizeFields()` 把“明确保存的空选项列表”误当成缺省数组：此前用
  `options.length` 判断是否回退模板，导致 `tags` / `autocomplete` 删除全部
  建议后重新打开草稿、JSON 或表单库，又悄悄变回“选项 A / 选项 B”。现在通过
  新的共享 helper `hasAuthoredWorkflowFormOptions(raw)` 区分“raw 没有 options”
  与“raw 明确提供了 options（包括 `[]`）”；只有前者才回退模板默认值。
- 修复禁用字段仍绕开配置校验的问题：`workflowFieldOptionError()` 与
  `workflowFieldConstraintError()` 不再因 `field.disabled` 直接返回空字符串，
  因此禁用状态下保留的空选项、重复选项、非法正则、非法步长也会在检查器、
  预览和存入表单库前被拦截；运行时校验仍由
  `workflowFieldValidationMessage()` 与 `buildWorkflowFormRules()` 跳过禁用字段，
  不会让禁用字段阻断提交。
- 调整 `mp-vue/scripts/test-workflow-form-schema.mjs`：更新两条禁用字段的
  选项错误断言、禁用字段非法正则断言，并新增
  `hasAuthoredWorkflowFormOptions()` 与 `normalizeFields` 的显式空选项契约断言。
  验证：`test:workflow-forms`、`test:route-permissions`（19 条）、
  `npm run build`（5.37s，入口 `assets/index.Bt3qCoRk.js`）通过。
- 浏览器实测（Chrome 9302，真实导入事件）：导入 `tags`、禁用 `select`
  空选项和禁用 `input` 非法正则后，`tags.options` 保持 `[]`，禁用 select 得到
  “至少添加一个选项”、禁用 input 得到“校验正则表达式无效”，预览被拦截且
  不渲染字段；修复配置后错误清空，预览正常显示 3 个字段，无异常、无失败请求。
  截图：`screenshots/form-studio-140-disabled-config-blocked.png`、
  `screenshots/form-studio-140-disabled-config-repaired.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5976b86f6-xmwzz`，入口
  `assets/index.Bt3qCoRk.js`）；在 18080 上以 DOM-only CDP 复验：导入 3 个
  禁用配置字段后，等待自动保存再读草稿，tags 的 `options` 仍为空数组，禁用
  select 与禁用 input 的字段卡分别显示“选项有误”“约束有误”，点击预览后
  `.preview-field` 为 0。修复选项和正则后自动保存的 select 有 1 个选项、
  pattern 为 `^a$`，预览正常显示 3 个字段；`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-140-disabled-config-blocked-k8s.png`、
  `screenshots/form-studio-140-disabled-config-repaired-k8s.png`。

## 第 139 轮（字段重排后的撤销不再丢失重做）

- 修复历史快照的 `canvasModel` 键序依赖：`resetCanvasModel()` 会按字段顺序
  删除并重建 canvas key，因此字段重排后撤销会把同样的值恢复成不同 JSON 字符串。
  `snapshotDraft()` 现在先对 `Object.keys(canvasModel).sort()` 再序列化，
  恢复后的状态与历史对应快照保持同一表示，自动历史提交不会再误判为新状态。
- 实际浏览器复现（host，Chrome 9301）：初始 9 字段，把「到访部门」上移一位、
  再把「姓名」标签改为「姓名调整后」，撤销后立即 `historyIndex=1, canRedo=true`；
  等待 450ms 后修复前 `historyIndex` 变为 2、`canRedo=false`，重做丢失。
  修复后 450ms 后仍为 1 且 `canRedo=true`，执行 `redo()` 后标签恢复为
  「姓名调整后」。测试截图：
  `screenshots/form-studio-139-undo-redo-before-fix.png`、
  `screenshots/form-studio-139-undo-redo-after-fix.png`。
- `mp-vue/scripts/test-workflow-form-schema.mjs` 的两处 snapshot 契约断言改为
  要求 canonical key 排序；`npm run test:workflow-forms`、19 条
  `test:route-permissions` 与 `npm run build`（5.87s，入口
  `assets/index.Cdqyx5fh.js`）均通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-74894b4db6-qkwqt`，入口
  `assets/index.Cdqyx5fh.js`）；18080 的 DOM-only 复验中，字段上移、改标签、
  撤销后等待 450ms 仍显示 `2/3` 且重做按钮可用；点击重做恢复
  「姓名调整后」（`3/3`）。`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-139-undo-redo-after-k8s.png`。

## 第 138 轮（时间选择字段的无效时间窗口和步长配置进入约束校验）

- 修复 `time-select` / `time-select-range` 的 `start` / `end` / `step` 配置从未
  被入口校验的问题：Element Plus 在 `start > end` 或 `step` 非法时会得到空选项
  列表（或回退默认步长），用户永远无法完成必填时间，但 Form Studio 仍允许
  预览/保存。`workflowFieldConstraintError()` 现在分别校验开始、结束时间需为
  有效 HH:mm，步长需为有效的 HH:mm 时间且大于 0，并拒绝开始时间晚于结束时间。
  空配置按控件的回退值 `08:00` / `20:00` / `00:30` 校验；小时允许一位数。
- 新增四类约束测试及允许缺省/unpadded 合法时间的回归断言。host 无头 Chrome
  导入两个非法字段后被拦截：`开始时间不能晚于结束时间`、`步长需为有效的 HH:mm 时间`，
  两字段均显示“约束有误”，提交预览被主题拦截；将字段改为 `08:00`–`20:00` /
  `00:30` 后错误清空，预览成功打开，下拉共 25 个时间选项 `08:00`…`20:00`。
  `exceptions=[]`、`httpFailure=[]`。截图：
  `screenshots/form-studio-138-time-select-invalid.png`、
  `screenshots/form-studio-138-time-select-valid.png`。
- 已重建镜像并 rollout（pod `micro-frontend-bf46b8f87-94kcp`，入口
  `assets/index.BtqEsKN-.js`）；在 18080 的 DOM-only 复验中，非法配置的两个
  字段都出现“约束有误”，切换选中后分别看到“开始时间不能晚于结束时间”和
  “步长需为有效的 HH:mm 时间”，预览被拦截；修复配置后预览打开，时间下拉
  共 25 项（`08:00`…`20:00`），`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-138-time-select-invalid-k8s.png`、
  `screenshots/form-studio-138-time-select-valid-k8s.png`。
- `npm run test:workflow-forms`、`test:route-permissions`（19 条）和
  `npm run build`（5.86s，入口 `assets/index.BtqEsKN-.js`）通过。

## 第 136 轮（表单库身份配置随本地草稿自动保存）

- 修复 `libraryForm` 的 `formCode` / `formType` / `publish` 改动只触发撤销历史、
  不触发本地自动保存的问题。用户修改表单编码、类型或发布开关后刷新，恢复到
  旧值：编码变空或回到上次状态，导致再次保存时可能新建重复表单或更新错误记录。
- `watch(libraryForm)` 现在与表单名称、描述、组件同样调用 `scheduleAutoSave()`
  和 `scheduleHistory()`；本地草稿快照已包含这 3 个字段，因此无需改 schema。
  合同测试新增“libraryForm watcher 同时自动保存并生成历史快照”断言。
- 浏览器复验：把 `formCode=identity_auto_137`、`formType=2`、`publish=false`
  后等待自动保存，草稿中出现了这三个值；`Page.reload()` 后仍是
  `code=identity_auto_137, type=2, publish=false`，名称与画布字段也保持。
  修复前同样操作后草稿仍是 `formCode="", formType=1, publish=true`。
  `browserErrors=[]`、`badRequests=[]`。截图：
  `screenshots/form-studio-137-library-identity-after.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-75bcd6ddc5-55vrq`，入口
  `assets/index.cwqIOLlG.js`）。在 18080 通过 DOM-only 操作真实表单库对话框：
  输入编码 `identity_auto_137_k8s`、选择流程表单、关闭立即发布，等待自动保存
  后草稿为 `{formCode:'identity_auto_137_k8s', formType:2, publish:false}`；
  刷新后重新打开对话框，编码、流程表单选中态和发布开关均恢复。`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-137-library-identity-after-k8s.png`。
- `npm run test:workflow-forms`、`test:route-permissions`（19 条）、
  `npm run build`（5.93s，入口 `assets/index.cwqIOLlG.js`）通过。

## 第 135 轮（禁用的树形复选不再响应键盘和辅助技术操作）

- 修复 `FieldControl` 的 `tree-check` 禁用态只依赖 `pointer-events: none`：
  Element Plus 的复选框原生 input 仍可聚焦，按空格会把整棵树勾上并写回
  `previewModel`。现在新增 `treeCheckData` 递归为禁用字段的所有节点设置
  `disabled`，并在 `el-tree` 的 `props` 中声明 `disabled: 'disabled'`；
  `onTreeCheck()` 同时加入 `props.field.disabled` 早退保护。
- 全量浏览器复验：禁用 `tree-check` 的 3 个原生 checkbox 均为
  `disabled=true`、`tabindex=-1`，强制 focus 后按空格模型保持 `[]`；
  将禁用状态改回 false 后 checkbox 恢复可聚焦，空格可以正常勾选
  root/a/b，且没有例外或失败请求。`npm run test:workflow-forms`、
  `npm run test:route-permissions`（19 条）、`npm run build`（5.89s，
  入口 `assets/index.DPnoBf7O.js`）通过。
- 截图：`screenshots/form-studio-136-disabled-tree-keyboard-after.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6c664b67fc-ffr6h`，入口
  `assets/index.DPnoBf7O.js`）。在 18080 的 DOM-only 复验中，禁用 tree-check
  的 3 个原生 checkbox 同样全部 `disabled=true`、`tabindex=-1`，强制 focus
  失败，按空格后 checked 状态保持全 false、视觉勾选数为 0；`exceptions=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-136-disabled-tree-keyboard-k8s.png`。

## 第 134 轮（下拉选项与表格列标题的可见名称重复校验）

- 修复 `workflowFieldOptionError()` 只校验重复 `value`、不校验可见名称的问题：
  select、多选、单选/复选组、树形复选、表格列等配置中，两个不同取值用了同一
  显示标签时，界面上无法区分。现在按字段类型返回
  `列标题“X”重复` 或 `选项显示名称“X”重复`（标签 trim 后按原文比较）。
- 字段卡片会显示“选项有误”，检查器给出重复名称提示；点击预览/保存会被
  阻断并定位到首个无效字段。将重复的「红色」改为「深红」、表格列「名称」
  改为「物资名称」后错误消失，预览正常显示且能显示修改后的列名。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.88s，入口 `assets/index.DOofv9V2.js`）
  通过；无头 Chrome 实测 `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-135-duplicate-labels-rejected.png`、
  `screenshots/form-studio-135-duplicate-labels-fixed-preview.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7c848fbcc8-rf267`，入口
  `assets/index.DOofv9V2.js`）；在 18080 的生产构建上用 DOM-only CDP 复验：
  导入重复的 select 选项标签与 table 列标题后，两个字段卡片都显示“选项有误”，
  点击预览依次被「选项显示名称“红色”重复」「列标题“名称”重复」阻断；用真实
  DOM `input` 事件把标签改成「深红」「物资名称」后错误清零，预览打开并显示
  修改后的列名，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-135-duplicate-labels-rejected-k8s.png`、
  `screenshots/form-studio-135-duplicate-labels-fixed-preview-k8s.png`。

## 第 133 轮（合计表格数字列重排后仍能正确合计）

- 修复 `summary-table` 的合计行：`getTableSummary` 过去无条件让第 1 列显示
  “合计”，而列顺序可拖拽重排。把“数量”等数字列放到第 1 列后，数字列不会
  求和，预览底部只剩“合计”和空白。抽出共享纯函数
  `summarizeWorkflowTable(columns, data, dataColumnCount)`：只对配置的数据列
  做数值求和、空值不计、非数字列不冒充实数；“合计”写在第一个非数字列。
  若全部数据列都是数字，则写到操作列；无操作列（禁用）时给首个合计加
  “合计 ” 前缀以保留金额；没有数字列时仍只在首列显示“合计”。
- `test-workflow-form-schema.mjs` 增加 4 组纯函数断言：数字第一列、文字第一列、
  全数字+操作列、禁用无操作列。原来检查 `if (index === 0) return '合计'`
  的源码断言改为检查共享 helper 与导入。
- 无头 Chrome 实测：导入列顺序为 数量/项目/备注 的合计表格，填两行
  quantity 10/20.5；修复前 footer 单元格是 `["合计","","",""]`，修复后
  `["30.5","合计","",""]`，无控制台异常/失败请求。截图：
  `screenshots/form-studio-131-summary-numeric-first-before.png`、
  `screenshots/form-studio-131-summary-numeric-first-after.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.13s，入口 `assets/index.Bc92ST1y.js`）通过；
  `git diff --check` 对本次文件无报告。
- 已重建前端镜像并 rollout（pod `micro-frontend-54cbc9b965-g8bln`，入口
  `assets/index.Bc92ST1y.js`）；在 18080 的新构建上通过 DOM 添加两行
  （数量 10 / 20.5，项目苹果/香蕉），预览 footer 单元格为
  `["30.5","合计","",""]`。`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-131-summary-numeric-first-k8s.png`。

## 第 132 轮（数值字段拒绝非数字运行值）

- 共享校验器 `workflowFieldValidationMessage()` 原先只在
  `Number.isFinite(Number(value))` 时检查边界，导致 required 数字输入收到
  `'abc'`、`NaN` 时直接返回通过；`number-range` / `sliderrange` 的端点为
  非数字时也会因 `Number.isFinite` 守卫跳过比较。现在六类单值数值字段
  （number/amount/percent/slider/progress/rate）先校验数值有效性，区间字段
  则要求两端都是有限数字，否则提示「请输入有效数字」。
- `test-workflow-form-schema.mjs` 补上六类字段 `'abc'`/`NaN` 和两种区间的
  断言，以及 `buildWorkflowFormRules()` 经动态规则 `validator` 的验证；
  `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）和
  `npm run build`（5.62s，入口 `assets/index.C2l4jRYo.js`）均通过。
- 无头 Chrome 在预览中注入 `num='abc'`、`numRange=['abc',5]`：点击提交被拦截，
  两个错误分别为「请输入有效数字」；把值改为 `10`、`[3,5]` 后正常出现
  「表单数据预览」，`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-133-nonnumeric-values-blocked.png`、
  `screenshots/form-studio-133-nonnumeric-values-valid-preview.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-c78b6886f-tm9xc`，入口
  `assets/index.C2l4jRYo.js`）；在 18080 上加载 Form Studio 后动态导入新的
  `assets/workflowFormSchema.CD_ZHg3S.js`，生产 chunk 对
  `number('abc')`、`number-range(['abc',5])` 均返回「请输入有效数字」，
  数值 `10` 返回通过。`exceptions=[]`、`httpFailures=[]`。

## 第 131 轮（Web 首屏按需加载与运行开销）

- 按用户“还有哪些提速空间 / 所有的做完，你再去验证”的要求，先把首屏资源
  按需化：`main.js` 不再引入完整 Element Plus 插件与全量样式，改为
  `element-plus/es/components/*/style/css` 的服务组件样式加 95 个显式图标
  注册表（`src/plugins/elementPlusIcons.js`）；`App.vue` 用
  `el-config-provider` 保持中文 locale。`vite.config.js` 只保留
  `vendor-vue`/`vendor-utils` 手工 chunk，移除 `vendor-element`、
  `vendor-echarts`、`vendor-bpmn` 这种会把未使用库拖进首屏的厂商 chunk，
  target 升至 `es2020`。
- 图表层改用 `src/utils/echarts.js` 的 `echarts/core` + 按需组件，Dashboard
  首屏绘制后再 `import('@/utils/echarts')`，并在卸载/刷新时 dispose；统计请求
  用 `Promise.allSettled` 并行。权限守卫的 localStorage 解析加入原始值缓存；
  Form Studio 的草稿自动保存与历史调度共用一个 draft 快照缓存。
- 首屏 JS+CSS 从 1,625,155 B（gzip 459,698 B）降到 562,147 B
  （gzip 179,386 B），原始体积约 −65.4%、gzip 约 −61.0%。ECharts chunk
  从 1,036,056 B（gzip 342,887 B）降到 548,495 B（gzip 184,446 B），
  Dashboard 首屏不再加载 1.6 MB 的 Form Studio builder chunk；该大 chunk 仍有
  Vite 体积提示，但不在启动/登录链路上。
- `npm run test:web-performance`（新增）、`test:workflow-forms`、
  `test:route-permissions`（19 条）与 `npm run build` 通过。浏览器在 Vite
  开发服务和本地生产构建（带 API/WS 代理，未动 kind）上均清扫 43 条路由：
  0 exceptions、0 console errors、0 HTTP failures、0 missing component；修复
  原 workflow-designer 中不存在的 `Class`/`Operator` 图标标签为实际的
  `Files`/`Operation`。验证截图：
  `screenshots/form-studio-132-on-demand-css.png`。

## 第 130 轮（树形复选预览重开时同步清空旧勾选）

- 修复 `tree-check` 的外部值同步缺口：Element Plus `el-tree` 的
  `default-checked-keys` 只在挂载时生效，预览对话框复用节点时，重开或撤销后
  `previewModel` 已清空，树上仍显示旧勾选，甚至会在模型为空时提交并被
  required 拦截。现在给树增加 `ref="treeCheckRef"`，在 `() => props.modelValue`
  的 deep watcher 中与 `getCheckedKeys(false)` 比较，只在数组不同时调用
  `setCheckedKeys([...keys])`，既清除残留勾选又不形成循环。
- 契约测试新增 `treeCheckRef`、watcher 和 `setCheckedKeys` 的源码断言；
  `npm run test:workflow-forms` 通过。
- 无头 Chrome 实测：勾选子A后模型为 `["a"]`、树显示勾选；关闭再打开预览后
  模型与 DOM 勾选都为空，`submitPreview` 正确提示「请填写此项」且不会弹出数据
  预览；再次勾选后错误清除，提交的数据预览显示
  `treePick: ["a"]`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-130-tree-check-reopened.png`、
  `screenshots/form-studio-130-tree-check-reopened-required.png`、
  `screenshots/form-studio-130-tree-check-valid.png`。
- `npm run test:route-permissions`（19 条）、`npm run build`（5.55s，入口
  `assets/index.D9zgyXl4.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-6b5bf6f458-6xc2r`，入口
  `assets/index.D9zgyXl4.js`）；在 18080 上用 DOM-only CDP 复验同一路径：
  勾选「子A」→ 关闭并重开预览后 `K8S AFTER_REOPEN []`，提交仍提示
  「请填写此项」；再次勾选后错误清除，数据预览显示
  `treePick: ["a"]`。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-130-tree-check-reopened-k8s.png`、
  `screenshots/form-studio-130-tree-check-valid-k8s.png`。

## 第 129 轮（没有笔画的签名点击不再生成空白 PNG）

- 修复签名画布的一次 pointerdown/pointerup（没有 pointermove）就会执行
  `canvas.toDataURL('image/png')` 的问题：720×180 的全透明空白画布被编码成
  4466 字符的 PNG，必填校验随之通过、数据预览里也出现 `signature` 字段。
  现在用 `signatureHasStroke` 记录是否真正执行过 `lineTo`/`stroke`：
  `beginSignature`、`clearSignature`、`loadSignatureImage` 会清空该标记，
  `moveSignature` 只有画线后才设 true，`finishSignature` 只在有笔画时写值。
  上传签名图片、已有签名上的无笔画点击,以及 pointercancel/pointerleave 也保持
  原有值。
- 契约测试新增了对该状态的源码断言；无头 Chrome 复验：修复前单次点击后
  value 长度 4466、画布非透明像素 0、提交没有“请填写此项”且弹出数据预览；
  修复后单次点击 value 长度 0、非透明像素 0、提交仍报“请填写此项”；
  再画 8 个 pointermove 点后 value 长度 8910、非透明像素 822，提交预览成功。
  之后再点一次不移动，已有签名不会被空白图覆盖。原上传签名图片回归也通过，
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-129-blank-signature-click.png`（修复前）、
  `screenshots/form-studio-129-signature-click-still-required.png`、
  `screenshots/form-studio-129-signature-stroke-valid.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.73s，入口 `assets/index.Be4V2ofg.js`）通过。
- 已重建前端镜像并 rollout（pod `micro-frontend-74bfdbf647-2ls5r`，入口
  `assets/index.Be4V2ofg.js`）；在 18080 生产构建上 DOM-only 复验：单次无位移
  点击后画布非透明像素为 0、仍显示“请在框内手写签名，或上传签名图片”、
  提交仍报“请填写此项”且不弹数据预览；画 8 个 pointermove 点后显示“已签名”
  且非透明像素 822，提交的数据预览含 `signature`；已有签名上的无位移点击
  不会覆盖，`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-129-signature-click-still-required-k8s.png`、
  `screenshots/form-studio-129-signature-stroke-valid-k8s.png`。

## 第 128 轮（删除冲突字段后回放挂起的字段 Key 值迁移）

- 修复删除重复 Key 的“对方字段”后仍有待迁移编辑记录但没有回放、导致幸存字段
  的值被删除字段旧值覆盖的问题。复现：A(field_901)=A_VALUE、B(field_902)=B_VALUE；
  A 的 Key 改成 field_902 触发重复错误并挂起 A→field_902 的迁移；删除 B 后
  Key 重复消失，但 `removeComponent()` 只清理被删字段，没有 `reconcileFieldPropEdits()`。
  `ensureCanvasModel()` 看到 field_902 已存在，保留 B_VALUE 给 A，原 A_VALUE
  留在孤立 field_901，之后失焦还会清掉 pending 编辑记录。
- `removeComponent()` 在清理被删字段的 pending 记录和孤立 canvas 值后，执行
  `reconcileFieldPropEdits()`，再 `ensureCanvasModel()`。批处理先记录所有待迁移值、
  统一删除旧 Key，再把 A_VALUE 写回 field_902，因此冲突解除后幸存字段保留自己的
  输入；字段 Key 交换、删除普通字段等原有行为不变。`test-workflow-form-schema.mjs`
  增加顺序契约断言（删除孤立值 → reconcile → ensure）。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.05s，入口 `assets/index.-7x_ZoXK.js`）通过。无头 Chrome
  实测修复前删除 B 后 A 的值变成 B_VALUE；修复后为 A_VALUE、field_901 已清理、
  Key 错误为空，预览输入也显示 A_VALUE。截图：
  `screenshots/form-studio-128-delete-reconcile-preview.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-9ccc5cdc-rtm74`，入口
  `assets/index.-7x_ZoXK.js`）。在 18080 上用真实 DOM 输入复验：姓名
  `K8S_A_VALUE` 的 Key 改成手机号的 field_4 后两张卡片都报重复错误、手机号
  显示 K8S_B_VALUE；点手机号卡片上的删除按钮后剩 8 个字段、错误退场，姓名
  输入恢复为 K8S_A_VALUE（不是被删手机号的 B_VALUE），预览中的姓名输入也是
  K8S_A_VALUE；`exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-128-delete-reconcile-k8s.png`、
  `screenshots/form-studio-128-delete-reconcile-preview-k8s.png`。

## 第 127 轮（空分页表格的校验错误能被键盘聚焦）

- 修复“预览提交后自动聚焦首个无效字段”在空 `paged-table` 上失效的问题：
  `focusPreviewField()` 的 `.querySelector()` 原来先命中禁用状态的“上一页”
  按钮，`focus()` 无效，焦点留在上一个字段。现在优先查找带
  `data-preview-focus="true"` 且未禁用的控件，并在通用选择器中排除全部
  `:disabled` 元素；空表格的“添加一行”按钮带该标记，聚焦后读屏会朗读
  “分页表格（必填），添加一行”。没有标记的其他字段仍按输入框、文本域、
  下拉、按钮、非负 tabindex 元素的顺序取第一个可用控件。
- 全量 69 类型预览实测：构造 57 个 required 错误，逐一调用
  `focusPreviewField()`，57/57 焦点都在对应 `.preview-field` 内；此前唯一失败
  的 paged-table 现在聚焦自身“添加一行”按钮，`FOCUS_FAILURES=[]`。
  截图：`screenshots/form-studio-127-paged-table-focus.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.20s，入口 `assets/index.BbEzMxTm.js`）通过；
  `git diff --check` 对本次改动无报告。
- 已重建前端镜像并 rollout（pod `micro-frontend-8995b69f-s84xj`，入口
  `assets/index.BbEzMxTm.js`）。在 18080 用 DOM-only 方式导入全部 69 个字段：
  预览出现 69 个 `.preview-field`，提交后 57 个 required 错误生效；
  只导入空 `paged-table`（`required: true`）并提交后，焦点在启用中的
  “添加一行”按钮（`aria-label="分页表格（必填），添加一行"`），该按钮位于
  同一 `.preview-field` 且错误文案可见。无 JS 异常、无失败请求。截图：
  `screenshots/form-studio-127-paged-table-focus-k8s.png`。

## 第 126 轮（隐式数值边界进入共享校验与夹取）

- 修复 `amount`、`percent`、`slider`、`sliderrange`、`progress` 的隐式默认
  边界只在渲染控件中生效、共享校验和画布夹取却不生效的问题。例如清空或旧
  数据没有 `max` 的 `percent`，画布值 150 原先能通过 `workflowFieldValidationMessage`
  并原样进入预览/流程，而控件实际只允许 0–100。
  `workflowFormSchema.mjs` 新增 `effectiveNumericLimit(field, bound)`：
  `amount` 缺省最小 0，`percent`/`slider`/`sliderrange`/`progress` 缺省 0–100，
  `rate` 缺省最大 5；显式边界覆盖，非法显式值不会回落到隐式默认值。
  `clampWorkflowFieldValue()` 与 `workflowFieldValidationMessage()` 的
  单值与区间分支统一使用该 helper。
- 契约测试补充上述类型的缺省 clamp、校验提示、显式覆盖和非法显式边界不回退
  断言。`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.03s，入口 `assets/index.BxJ0YZF7.js`）通过。
- 无头 Chrome（1440×857）实测：导入 `percent` 后清除 min/max，控件仍为
  0–100；将画布值设为 150 并打开预览，同步 `previewErrors` 为
  `{ pct: '不能大于 100' }`，下一拍被夹取到 100、错误清空；
  `sliderrange` 清空边界后设 `[-1,150]`，同步得到 `{ band: '不能小于 0' }`，
  下一拍夹取回 `[0,100]`，均无控制台异常和失败请求。
  截图：`screenshots/form-studio-126-percent-implicit-max.png`、
  `screenshots/form-studio-126-sliderrange-implicit-bounds.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7f9bb95475-w9n6z`，入口
  `assets/index.BxJ0YZF7.js`，校验 chunk
  `assets/workflowFormSchema.C7C2B2SI.js`）；在 18080 上通过检查器真实输入
  清空 percent 与 sliderrange 的 min/max 后，DOM 仍保留隐式 0–100；生产
  构建导出的共享校验函数对 percent 150、slider −1、amount −1、progress 101、
  sliderrange [−1,150] 均给出正确提示，clamp 分别得到 100、0、0、100、
  [0,100]，显式 max=120 时 150 得到 120。`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-126-percent-implicit-max-k8s.png`、
  `screenshots/form-studio-126-sliderrange-implicit-bounds-k8s.png`。

## 第 125 轮（时间范围的校验状态同步到两个原生 combobox）

- 修复 `time-select-range` 的两个 `el-time-select` 只带可访问名称、却收不到
  `aria-invalid` / `aria-required` / `aria-describedby` 的问题：此前复杂控件
  ARIA 同步只处理单个 `ariaControlRef`，时间范围没有 ref，因而必填或提交
  出错后读屏器仍听不到错误的关联。现在增加 `timeRangeStartRef` /
  `timeRangeEndRef`，并在 `syncComplexControlAriaState()` 中统一遍历主控件
  与两个时间范围控件，沿用 `applyAriaState()` 的同一套属性同步逻辑。
- 契约测试补充两个 ref 和同步数组的断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（6.22s，入口 `assets/index.CpVYxaHn.js`）通过。
  修复前无头 Chrome 实测两个范围 combobox 的 invalid/required/describedby
  全为 null（同时的单值时间控件为 true/true/有描述）；修复后初始为
  false/true/null，必填提交后两个都为 true/true 且共享同一个
  `preview-error-field-…` 描述；填入 `09:00`–`10:00` 后 `previewErrors={}`，
  数据预览正常打开，`exceptions=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-125-time-range-aria-before.png`、
  `screenshots/form-studio-125-time-range-aria-after.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5df947c5c-v2b7d`，入口
  `assets/index.CpVYxaHn.js`）；在 18080 的生产构建上用 DOM-only CDP 复验：
  初始两个范围 combobox 为 `invalid=false`、`required=true`、无 describedby；
  必填提交后 start/end 都变为 `invalid=true`、`required=true`，并共同指向
  同一个 `preview-error-field-…` 描述节点，单值时间控件也正常；
  `exceptions=[]`、`httpFailures=[]`。截图：
  `screenshots/form-studio-125-time-range-aria-after-k8s.png`。

## 第 124 轮（手写签名提供键盘可达的图片上传替选）

- 修复手写签名只能通过指针书写的问题：签名画布此前是 `role="img"`、
  `tabindex` 为空，且没有文件输入或其它键盘替选，键盘用户无法满足必填
  签名要求。签名操作区现在增加“上传签名图片”按钮与隐藏文件输入，按钮
  可通过 Tab 聚焦，并带“签名（必填），上传签名图片”的可访问名称。
- 上传仅接受 PNG、JPEG、WebP，限制 2MB；通过 `FileReader` 转为 data URL
  写回同一签名值，因此预览、校验、导出与既有手写签名的流程一致。清空
  签名会同时重置文件输入，方便只使用键盘重新选择同一文件；非法类型、
  超大文件和读取失败都有明确提示。
- 契约测试补充“上传按钮 + 文件输入 + 类型/大小限制 + data URL 回填 +
  清空重试”的断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（6.27s，入口 `assets/index.Do-5fHyH.js`）
  通过。无头 Chrome 对必填签名先提交得到“请填写此项”，再验证非法类型
  与 2MB+ 文件均被拒绝且字段值仍为空；上传合法 PNG 后得到 2202 字符的
  data URL，画布像素非空，校验错误自动清除，提交预览的数据框包含
  `signature`；点击“清除签名”后值为空且文件输入已重置。`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-124-signature-before.png`、
  `screenshots/form-studio-124-signature-upload.png`、
  `screenshots/form-studio-124-signature-submitted.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-78c767c9f7-t4p9t`，入口
  `assets/index.Do-5fHyH.js`）；在 18080 的生产构建上用 DOM-only CDP 复验：
  “上传签名图片”按钮 tabIndex 为 0、可访问名称为“签名（必填），上传签名图片”，
  隐藏文件输入存在；必填空值报“请填写此项”，错误类型与 2MB+ 文件被拒绝且
  输入清空；合法 PNG 上传后画布有像素、错误消失、数据预览框包含 `signature`；
  清除后画布像素全透明且文件输入已重置，未出现控制台异常或失败请求。
  截图：`screenshots/form-studio-124-signature-upload-k8s.png`。

## 第 123 轮（结构字段保存到表单库及启动/任务表单运行时保留）

- 修复结构字段在表单库保存后丢失：`buildLibrarySchema()` 原先把 `heading`、
  `divider`、`tabs`、`alert`、`steps` 从 `formSchema.fields` 中过滤掉，而
  `normalizeWorkflowFormFields()` 会优先使用 `fields`，于是保存的表单重新打开
  后结构字段消失。现在 schema 的 fields 会保留这些结构字段的显示内容，并导出
  tabs / tone / steps / activeStep。
- 启动流程与任务办理表单新增结构字段渲染分支，不再把结构字段包进 `el-form-item`：
  标题、分割线、标签页、提示说明和步骤条按拆分步骤状态渲染；结构字段的辅助
  说明在运行时显示，提示说明的使用 aria-describedby 与其它字段保持一致。
- 契约测试已覆盖结构字段经过 `normalizeWorkflowFormFields()` 和
  `buildLibrarySchema()` 后仍存在、tabs/steps/tone/activeStep 保留，以及
  start-process / task 模板的结构分支。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.49s，入口 `assets/index.U2n_Af3d.js`）通过。无头 Chrome
  导入 5 种结构字段加 1 个文本输入后保存到表单库，API 读回 `fields` 的 6 个
  类型、tabs、tone、steps、activeStep 和 help 全部保留；插入临时启动表单
  绑定并打开 `/#/system/start-process`，对话框渲染了 5 个结构字段和 1 个
  表单项，标题、分割线、页签、提示说明、步骤条和各自的辅助说明均可见。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-123-structural-runtime.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-579794d74d-mnzxw`，入口
  `assets/index.U2n_Af3d.js`）。在 18080 的生产构建里通过真实的「存入表单库」
  对话框保存同一组 6 个字段，从 API 读回的 fields 仍含 5 个结构字段和 1 个
  输入字段；经 `kubectl exec` 在 kind MySQL 插入临时绑定后，`/system/start-process`
  的启动对话框渲染 5 个结构字段、1 个表单项，标题/分割线/页签/提示说明/步骤条
  及其辅助说明均可见，`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-123-structural-runtime-k8s.png`。

## 第 122 轮（进度条字段接入数值约束、步长与无障碍状态）

- 修复进度条字段在数值约束链路上的例外：`defaultWorkflowFieldValue` 本就把它
  当数值字段，但 `workflowFieldValidationMessage`、`workflowFieldConstraintError`
  和 `clampWorkflowFieldValue` 的数值类型列表漏了 `progress`，导致导入的
  progress 配置绕过 min/max/step 校验，值也不会按配置边界夹取；现在三处统一
  纳入 `progress`，并沿用其它数值字段的「不能小于/不能大于」「步长需为大于 0
  的数字」提示。
- `index.vue` 的检查器数值范围面板与表单库 schema 导出都覆盖 `progress`，进度条
  调色板默认带 `min: 0 / max: 100 / step: 1`。`FieldControl.vue` 的进度条内层
  `el-input-number` 不再硬编码 0..100：绑定 `field.min ?? 0`、`field.max ?? 100`、
  `field.step || 1`，并加上 `ref="numberInputRef"` 与 `v-bind="controlAttrs"`，
  使 aria-valuemin/aria-valuemax 在编辑后同步，invalid/required/describedby 与
  其它字段一致。
- 契约测试新增 progress 的 clamp / validation / constraint 断言、source 断言
  以及 progress 模板的 ARIA 与范围/步长绑定检查。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（7.15s，入口 `assets/index.BQwkM4tF.js`）通过。无头 Chrome
  导入 progress（min=20、max=80、step=5）后：画布值 20，input 与 ARIA 的
  min/max 为 20/80、step=5，检查器为 20/80/5，aria-invalid/required 均为 false；
  在检查器把最大值改为 60 后，画布 input 与 aria-valuemax 同步为 60，设置 150
  的值会在 watcher 夹取到 60。打开预览后，把 previewModel 改为 150 并立即
  提交预览，同步得到 `previewErrors.progressRate = '不能大于 60'`，
  `getPreviewValidationMessage` 返回相同提示；改回 50 后打开表单数据预览，
  显示 `{"progressRate":50}`。`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-122-progress-field.png`、
  `screenshots/form-studio-122-progress-valid.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-6dd79669d-b22k2`，入口
  `assets/index.BQwkM4tF.js`）。18080 上以 DOM-only smoke 复验同一进展字段：
  导入后画布值 20，input/ARIA 的 min、max、step 为 20/80/5；检查器把最大值
  改为 60 后 input 与 aria-valuemax 均更新，输入 150 被夹到 60；预览中的
  progress input 为 60、min/max 为 20/60，提交预览显示
  `{ "progressRate": 60 }`。`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-122-progress-field-k8s.png`、
  `screenshots/form-studio-122-progress-valid-k8s.png`。

## 第 121 轮（分割线、页签、步骤条的辅助说明在画布与预览中显示）

- 修复结构字段“辅助说明”的配置被静默忽略：分割线、页签、步骤条在检查器里
  有辅助说明输入，保存到 schema 后工作流运行时也会显示，但 Form Studio 的
  画布和预览直接跳过 `field.help`。现在分割线在分割线预览下显示辅助说明；
  页签和步骤条在 `FieldControl` 下显示辅助说明，提示框（alert）仍只显示
  提示内容，不会重复。
- 辅助说明节点使用稳定的 `canvas-help-${element.id}` / `preview-help-${element.id}`，
  并通过 `described-by` 关联到页签、步骤条的可访问控件；普通字段和分组标题
  的既有显示与关联保持不变。
- 契约测试新增断言：画布与预览都保留 tabs/steps 的独立分支，并存在分割线
  辅助说明节点及对应的 `FieldControl` described-by。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）
  与 `npm run build`（6.54s，入口 `assets/index.BWXxr2M4.js`）通过。无头 Chrome
  导入 4 个结构字段（分割线/页签/步骤条/提示框）后：修复前画布和预览的
  `.field-help` 数量都是 0；修复后两侧均精确显示 3 条辅助说明，
  页签和步骤条的 `aria-describedby` 分别指向 `canvas-help-*` /
  `preview-help-*`，提示框内容仅显示一次。`browserErrors=[]`、
  `badResponses=[]`。截图：
  `screenshots/form-studio-121-structural-help-before.png`、
  `screenshots/form-studio-121-structural-help-after.png`、
  `screenshots/form-studio-121-structural-help-preview.png`。
- 已重建 kind 镜像并 rollout 前端（pod `micro-frontend-779c6df55d-htsdx`，18080
  入口 `assets/index.BWXxr2M4.js`）；在 18080 用同一 4 字段场景复验，画布
  和预览各显示 3 条辅助说明，tabs/steps 的 `aria-describedby` 均正确指向，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-121-structural-help-after-k8s.png`、
  `screenshots/form-studio-121-structural-help-preview-k8s.png`。

## 第 120 轮（检查器可编辑数值步长，补齐坏 step 的修复入口）

- 第 119 轮开始拦截非法 `step`，但检查器原先没有“步长”输入，导入带坏
  `step` 的字段后用户只能在提示中看到错误，却无处修正。现在
  number、slider、sliderrange、amount、percent、number-range 六类数值
  字段的检查器数值范围下方新增「步长」`el-input-number`，并给出
  “数值输入每次增减的步长，需大于 0”的提示；该控件可被读屏定位，并
  通过 `:aria-invalid` 与 `:aria-describedby` 关联约束错误。
- 新控件复用 `inspectorNumberValue(selectedComponent.step)` /
  `setInspectorNumber('step', $event)`：导入的非数字/空 step 不会被
  input-number 归一成 null，仍显示错误；合法编辑会直接更新
  `selectedComponent.step` 并随预览下发到控件 `step` 属性。
- `test-workflow-form-schema.mjs` 新增构建器源码契约：要求步长绑定、
  更新处理、`aria-label="步长"` 和说明文案同时存在。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.66s，入口 `assets/index.C-gjv2Gl.js`）通过。
  宿主无头 Chrome 导入 `step: 0.5` 的数值字段后，检查器步长输入显示
  0.5；实际改为 0.25 后 state 的 step 为 0.25，预览数字输入的 `step`
  属性也为 0.25。再把检查器步长改为 0，界面显示「步长需为大于 0 的
  数字」，`aria-invalid=true`，`aria-describedby` 指向该约束错误，
  预览被拦并显示对应 warning；改回 0.25 后提交预览得到
  `{"stepCount":0}`。`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-120-step-editor.png`、
  `screenshots/form-studio-120-step-editor-preview.png`、
  `screenshots/form-studio-120-step-editor-error.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-5df56cc559-g6xwd`，
  `18080` 入口 `assets/index.C-gjv2Gl.js`）。在 18080 生产构建用 DOM-only
  烟测复验：导入 `step:0.5` 后检查器步长输入显示 0.5；改为 0 后出现
  「步长需为大于 0 的数字」且检查器输入 `aria-invalid=true`，预览被拦；
  改为 0.25 后预览数字输入 `step=0.25`，提交预览得到 `{"stepCount":0}`。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-120-step-editor-error-k8s.png`、
  `screenshots/form-studio-120-step-editor-preview-k8s.png`。

## 第 119 轮（数值字段的 step 配置不再允许非法值）

- 修复 `workflowFieldConstraintError()` 漏检数值字段 `step` 的问题：此前
  number、slider、sliderrange、amount、percent、number-range 只校验 min/max，
  导入的 `step: 0`、负数、`NaN` 或非数字字符串都会被当作有效配置。现在只要
  设置了 step，就要求它是大于 0 的有限数字（数字字符串也接受），否则提示
  「步长需为大于 0 的数字」；未设置 step 时仍使用控件默认步长。
- `workflowFieldValidationMessage` 和组件预览/流程规则共用同一约束入口，
  不需要重复实现；在检查器保存/预览和 Form Studio 组件库保存前，
  `validateFieldConfig()` 都会检查这条约束。
- `test-workflow-form-schema.mjs` 的六类数值字段约束测试新增 step 0、-1、
  `'oops'`、`Infinity` 的错误断言，以及 '0.5'、空值通过断言；动态规则测试
  也补充了 step 非法时的错误消息。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）
  通过；`npm run build` 成功（5.53 秒，入口 `assets/index.DxsCJJWf.js`）。
  无头 Chrome 导入单字段 `step: 0` 后立即显示「步长需为大于 0 的数字」，
  点击预览时被校验拦截、不打开预览页；导入 `step: 0.5` 后错误清空，预览
  正常打开并可提交，预览数据包含 `{"field_9":0}`。`browserErrors=[]`、
  `badResponses=[]`。截图：
  `screenshots/form-studio-119-step-invalid.png`、
  `screenshots/form-studio-119-step-valid.png`。
- 已重建并 rollout kind 前端：pod `micro-frontend-5fcb889c88-nk7dt`，
  18080 提供入口 `assets/index.DxsCJJWf.js`。在 kind 生产构建上以 DOM-only
  smoke 复验：导入 `step: 0` 后立即显示「步长需为大于 0 的数字」，预览被
  校验拦截且不显示数据框；改为 `step: 0.5` 后预览及提交成功，数据为
  `{"field_9":0}`，`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-119-step-invalid-k8s.png`、
  `screenshots/form-studio-119-step-valid-k8s.png`。

## 第 118 轮（可选范围字段不再放行半填值）

- `workflowFieldValidationMessage()` 对八类范围字段统一完整性语义：全空值
  （`[]` 或 `['', '']`）对可选字段仍合法，必填时提示「请填写此项」；只要
  填了任意一端，就必须同时填写另外一端，否则提示「请完整填写范围」。
  此前非必填范围填了一端也会被放行，和必填范围的行为不一致。
- 这类半填值可通过界面操作产生：`FieldControl.vue` 的 `setPairValueAt`
  会给数值/时间范围补空端点，例如只输入最小值后得到 `[3, '']`。共享
  预览校验及由它生成的流程表单规则现已使用同一完整性判断。
- 契约测试补充可选 number-range、time-select-range、sliderrange 及五类
  日期时间范围的半填提示，并断言可选全空仍为 `''`、必填全空提示
  「请填写此项」。
- 验证：`npm run test:workflow-forms`、route permissions 19 条、`npm run build`
  （5.55 秒，入口 `assets/index.CRAmAV4C.js`）通过。无头 Chrome 在真实 DOM
  导入两个可选范围字段后，只填「数量范围」最小值 3：预览模型为
  `[3, ""]`，提交后出现「请完整填写范围」，可选的「时间范围」未报错；
  补齐最大值为 5 后错误消失，预览 JSON 为
  `{"moneyRange":[3,5],"window":[]}`。`browserErrors=[]`、
  `httpFailures=[]`。截图：
  `screenshots/form-studio-118-optional-range-incomplete.png`、
  `screenshots/form-studio-118-optional-range-valid.png`。
- 已重建并 rollout kind 前端：pod `micro-frontend-59dc9bf959-ms6cq`，
  18080 提供入口 `assets/index.CRAmAV4C.js`。在 kind 的生产构建上导入同样的
  两个可选范围字段，以 DOM 断言复验：只填最小值 3 后出现「请完整填写范围」
  内联提示，补齐最大值 5 后提示消失，提交预览得到
  `{"moneyRange":[3,5],"window":[]}`；`browserErrors=[]`、`httpFailures=[]`。
  截图：`screenshots/form-studio-118-optional-range-incomplete-k8s.png`、
  `screenshots/form-studio-118-optional-range-valid-k8s.png`。

## 第 124 轮（日期/时间范围完整性校验对齐）

- `workflowFieldValidationMessage()` 的“必须有两个非空端点”检查原来只覆盖
  `number-range`、`time-select-range`、`sliderrange`，`daterange`、`timerange`、
  `datetimerange`、`monthrange`、`yearrange` 的半填或越界值会通过。现在五类日期/
  时间范围也要求完整两端，并按类型提示「结束时间不能早于开始时间」或
  「结束日期不能早于开始日期」；可选字段的半填行为与既有范围字段保持一致。
- `test-workflow-form-schema.mjs` 新增五类范围的空值、半填、反向顺序和正常值断言；
  `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）通过。
- 无头 Chrome 在页面内动态导入 `workflowFormSchema.mjs` 复验五类范围的半填与
  反向提示；刷新后正常导入必填 `daterange`，空值提交显示「请填写此项」，
  填入 `2025-01-01`～`2025-01-03` 后预览数据为两条日期，`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-117-daterange-valid.png`。
- 已重建 kind 前端镜像并 rollout，pod `micro-frontend-595b8668db-fk6lc`，
  18080 入口 `assets/index.a2u43cZh.js`。在 18080 的生产构建中以 DOM-only 方式
  导入必填 `daterange` 并提交空值，预览显示「请填写此项」，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-117-daterange-error-k8s.png`。

## 第 123 轮（复杂控件的 ARIA 校验语义镜像到交互节点）

- 修复 Element Plus 复杂控件只把 validation attrs 挂在组件根 element 的问题：
  `select` / `select-v2` / `tree-select` 内层 `input[role=combobox]` 只有
  `aria-label`，日期、时间、级联的内层输入甚至没有 `aria-invalid` /
  `aria-required` / `aria-describedby`，滑块和开关的真实交互节点也缺少这些
  状态，上传按钮和文件 input 同样只在外层 wrapper 上有语义。现在给
  `FieldControl.vue` 的 30 个复杂输入分支挂 `ariaControlRef`，新增
  `applyAriaState` 与 `syncComplexControlAriaState`，在挂载和每次更新后把
  invalid / required / describedby / 缺省 label 同步到真实交互节点。
- `el-date-picker` 与 `el-cascader` 对外暴露的 `$el` 是 Fragment text 锚点，
  没有 `querySelectorAll`；改用 `$.subTree.el.parentElement` 找到控件所在
  容器，再从容器内收集 `input`、combobox、slider、switch、button 节点。同步
  修改 `test-workflow-form-schema.mjs` 的契约断言覆盖 ref 数量、selector、
  状态写入和 fragment 回退路径。
- 无头 Chrome 导入 16 种必填复杂控件并提交预览：select 三类、日期、日期时间、
  时间、树选择、级联的 combobox 内层 input 现均有 `aria-invalid="true"`、
  `aria-required="true"` 且 `aria-describedby` 指向错误提示，级联内层 input
  也补上了缺失的 aria-label；上传按钮/文件 input 同样带齐状态。14 个错误字段
  的 `browserErrors=[]`、`badResponses=[]`。另在真实预览中强制 slider 与
  switch 的 `previewErrors` 并清空，验证两者的 `aria-invalid` 会跟随 true/false，
  `aria-required` 保持 true，错误清除后 `aria-describedby` 被移除。截图：
  `screenshots/form-studio-116-complex-aria-errors.png`。
- `npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.61s，入口 `assets/index.B1j85-yX.js`）通过。
- 已重建 kind 镜像并 rollout（frontend pod `micro-frontend-6dbd47d7d6-d9tnm`，
  18080 入口 `assets/index.B1j85-yX.js`）。在 18080 DOM-only 复验 16 个必填
  复杂控件：14 个错误字段的 select / 日期等的内部 input、级联输入、上传控件
  都有 invalid/required/describedby，评分与组级控件状态正确，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-116-complex-aria-errors-k8s.png`。

## 第 122 轮（数值控件的内部 ARIA 错误状态）

- 修复 `el-input-number` 只把 `aria-label` 透传到内部真实 `input[role="spinbutton"]`
  的问题：`aria-invalid`、`aria-required`、`aria-describedby` 原先留在 wrapper，
  预览校验失败或纠错后，读屏读到的数字、金额、百分比、数值区间控件都不报告
  其无效/必填/错误说明状态。`FieldControl.vue` 的 `syncNumberInputAriaState`
  现在同时同步 aria-validity 和描述，并在挂载及每次更新后刷新；清空错误后
  会移除过期的 `aria-describedby`/`aria-invalid`。
- 检查器中的 `el-input-number`（数值边界、长度、最高分、分页大小等）也有
  同样的 attrs 落在外层 wrapper 的问题。新增 `syncInspectorNumberAria()`，
  在挂载和更新后把外层 `aria-invalid`/`aria-describedby` 复制到内部 spinbutton；
  评分「最高分」输入补上原本缺失的 `aria-invalid`/`aria-describedby`。
- `test-workflow-form-schema.mjs` 增加内部 ARIA 同步、清空描述、onMounted/
  onUpdated、检查器同步和最高分描述的契约断言；更新 `onUpdated` 引入后的
  精确 import 断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19）
  通过，`npm run build` 5.47s（入口 `assets/index.BwAtNpDz.js`）。host 无头
  Chrome 经真实表单交互确认：提交空必填值后三个数值 spinbutton 都是
  `aria-invalid="true"`/`aria-required="true"`，`aria-describedby` 能关联到
  「请填写此项」；改值后 invalid=false 且 describedby 被移除，预览提交为
  `{"txt":"hello","num":5,"range":[1,4]}`。检查器 min='oops' 的输入为
  invalid=true 并描述「最小值需为数字」，评分 max='oops' 描述「最高分需为
  1 到 10 的整数」；`browserErrors=[] badResponses=[]`。截图：
  `screenshots/form-studio-115-number-aria-after.png`、
  `screenshots/form-studio-115-inspector-aria.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-b77864466-rkrrv`，18080 入口
  `assets/index.BwAtNpDz.js`）。在 18080 的生产构建通过真实 DOM 输入事件复验：
  数字与数值区间必填错误时三个内部 spinbutton 均 invalid/required/描述齐全，
  填入 5、hello 与 1/4 后备抵清除且提交值正确；检查器非法最小值与评分最高分
  的内部输入同样会报告 invalid 与对应错误描述；`browserErrors=[] badResponses=[]`。
  截图：`screenshots/form-studio-115-number-aria-after-k8s.png`、
  `screenshots/form-studio-115-inspector-aria-k8s.png`。

## 第 121 轮（选中的非法数字配置不再被输入组件归一化）

- 修复导入/恢复的表单里，首个可编辑字段若带非法数字配置并因此自动选中，
  `el-input-number` 的 `v-model` 会在挂载时把 `min: 'oops'` 静默写成
  `null`，导致刚补上的「最小值需为数字」检查随即消失。检查器六个数字输入
  （文本 `minLength`/`maxLength`、分页表格 `pageSize`、数值范围 `min`/`max`、
  评分 `max`）现在使用 `:model-value="inspectorNumberValue(...)"` 加
  `@change="setInspectorNumber(key, $event)"`：非法值只显示为空、字段配置
  保持原值并继续提示；用户改为合法数字后才写回。
- 新增 `inspectorNumberValue()`（仅有限数字返回 Number，否则 undefined）与
  `setInspectorNumber()`；共享约束校验补上文本长度的有限非负整数要求：
  提示「最小长度需为非负整数」「最大长度需为非负整数」，数字字符串和空值
  仍按原语义处理。`test-workflow-form-schema.mjs` 增加长度边界断言与
  受控输入绑定的契约断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.49s，入口 `assets/index.VdOvjVRX.js`）通过。无头 Chrome
  导入唯一字段 number(min:'oops',max:20) 后等待 800ms，该字段仍自动选中、
  `min` 仍为 `'oops'`、错误为「最小值需为数字」；检查器最小值显示空、
  字段卡有「约束有误」。点预览被警告阻止；把最小值改为 10 后错误清除、
  画布值同步钳到 10，预览显示 `{"badCount":10}`。另以
  `input(minLength:'oops',maxLength:20)` 复验成功，改 `minLength:2` 后预览打开。
  两次均 `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-114-invalid-config-selected.png`、
  `screenshots/form-studio-114-invalid-config-resolved.png`、
  `screenshots/form-studio-114-invalid-length-selected.png`。
- 已重建 kind 镜像并 rollout（frontend pod `micro-frontend-844c6d77d5-8zr92`，
  18080 entry `assets/index.VdOvjVRX.js`）。在 18080 DOM-only 复验：
  auto-selected number 的非法 min 仍显示「最小值需为数字」并阻预览，改 10 后
  提示消失、预览消息含 `badCount: 10`；`input.minLength:'oops'` 同样显示
  「最小长度需为非负整数」并阻预览，改 2 后预览打开，`browserErrors=[]`、
  `badResponses=[]`。截图：`form-studio-114-invalid-config-selected-k8s.png`、
  `form-studio-114-invalid-config-resolved-k8s.png`、
  `form-studio-114-invalid-length-selected-k8s.png`。

## 第 120 轮（非法数字边界配置不再被静默忽略）

- 修复 `workflowFieldConstraintError()` 对非法 min/max 配置漏检的问题：此前
  数字、滑块、金额、百分比、数值区间只在“两端都是有限数字且 min>max”时
  报错；像 `min: 'oops'` 这样的非数字配置返回空字符串，导入的表单定义会被
  当作可保存/可预览。现在六类数值字段的 min、max 分别要求为有限数字，不满足
  时分别提示「最小值需为数字」「最大值需为数字」；数字字符串 `"20"`、空值
  仍按原行为接受，`min > max` 的既有提示保留。
- `test-workflow-form-schema.mjs` 新增六类字段的非法 min、非法 max、数字字符串
  与空边界断言，并断言动态 `buildWorkflowFormRules` 的 validator 对
  `min: 'oops'` 返回同一提示。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.43s，entry `assets/index.cAY3qsI4.js`）通过。无头 Chrome
  用真实导入流程载入两个字段：[正常字段, 坏边界(number, min:'oops', max:20)]；
  检查器未选中的坏边界字段卡片出现「约束有误」，`fieldConstraintErrors` 为
  「最小值需为数字」，点击预览弹出同文案警告且预览不打开。把最小值改为 10 后
  约束消失，预览打开并提交出 `{"okField":"","badCount":10}`；
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-113-invalid-numeric-config.png`、
  `screenshots/form-studio-113-invalid-numeric-resolved.png`。
- 说明：若非法字段是导入后自动选中的第一个字段，只读的测试表明
  `el-input-number` 挂载时会把 `'oops'` 归一成 `null`（相当于未设置），该单字段
  场景不会停在错误态；本次实测覆盖的是未被立刻归一化的字段，并由预览校验
  自动定位选中它后才触发检查器挂载。
- 已重建并 rollout kind 镜像（pod `micro-frontend-86b5cfcc74-8g8r8`，18080 entry
  `assets/index.cAY3qsI4.js`）；在 18080 生产构建用真实导入流程复验：坏边界
  字段显示「约束有误」，点击预览被同文案警告拦截；最小值改为 10 后可打开并
  提交预览，JSON 中 `badCount` 为 10；`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-113-invalid-numeric-config-k8s.png`、
  `screenshots/form-studio-113-invalid-numeric-resolved-k8s.png`。

## 第 119 轮（检查器收紧数值范围时画布值即时夹紧）

- 修复一个“画布值与实际范围不一致”的状态：percent 的检查器把范围从
  0..100 收紧到 20..80 后，画布输入仍显示旧值 0，直到打开预览才被
  Element Plus 控件静默替换为 20。现在共享模块新增
  `clampWorkflowFieldValue(field, value)`，并接入 `ensureCanvasModel()`；
  范围变更触发的现有 deep watch 会立刻把画布当前值夹到配置边界内，保存草稿
  和撤销历史也会拿到同一个值。支持 number、slider、amount、percent、rate
  以及 sliderrange、number-range；rate 未配置 max 时按默认 5 星上限处理。
  空值、非有限值、空区间端点保持原样；min > max 的非法范围不夹取值，仍交给
  约束校验提示。区间值只在任一端越界时创建新数组，避免无意义的引用变化。
- `test-workflow-form-schema.mjs` 新增单值、区间、字符串表示、空端点、隐式
  评分上限、反转范围保持不动等 clamp 断言，并新增 builder 必须在
  `ensureCanvasModel()` 中调用并写回 helper 结果的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.53s，入口 `assets/index.DTlui6xw.js`）通过。
  无头 Chrome 真实 DOM 输入复验：percent 默认值 0，最小值 20、最大值 80
  修改后画布值立刻变为 20，ARIA `aria-valuenow=20` / CDP `valuetext="20"`、
  `invalid=false`；把 number-range 当前值设为 30/60 再把最大值改为 25，值
  立刻夹到 25/25，再把最大值恢复 80、最小值改为 30，值变为 30/30。
  `browserErrors=[]`、`badResponses=[]`。对比截图：
  `screenshots/form-studio-112-before-clamp.png`、
  `screenshots/form-studio-112-clamp-after.png`。
- 已重建并 rollout kind 前端镜像（pod `micro-frontend-bb56f5646-2sm5v`，
  18080 入口 `assets/index.DTlui6xw.js`）。在 18080 生产构建用真实 DOM
  复验：percent 改 min20/max80 后值由 0 变 20、ARIA 读数同步；先通过数值
  输入把 number-range 写成 30/60，再将最大值改 25 得 25/25，恢复 80 后把
  最小值改 30 得 30/30；`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-112-clamp-after-k8s.png`。

## 第 118 轮（数字输入动态边界同步无障碍范围）

- 修复 Element Plus `el-input-number` 在检查器修改 `min`/`max` 后不刷新
  `aria-valuemin`/`aria-valuemax` 的无障碍范围错误：组件只在 `onMounted` 写入
  一次 ARIA 边界，之后 `onUpdated` 只更新 `aria-valuenow`，导致读屏仍报告
  旧的取值区间。现在 number、amount、percent 的输入与 number-range 的两端
  输入都绑定 ref；`FieldControl.vue` 在 `onUpdated` 调用
  `syncNumberInputAriaBounds()`，用根 `input[role="spinbutton"]` 的最新
  `min`/`max` 同步 `aria-valuemin`/`aria-valuemax`，不重新挂载控件、不打断焦点。
- `test-workflow-form-schema.mjs` 新增源码契约，要求存在
  `syncNumberInputAriaBounds`、`onUpdated` 同步调用、ARIA 属性生成和三个
  number-input ref，防止回退为只在挂载时写 ARIA 边界。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.55s，入口 `assets/index.Bq2tZDUg.js`）通过。
  无头 Chrome 通过检查器真实输入把 percent 的范围从默认 0..100 改为 20/80，
  input 的 `min`/`max` 与 `aria-valuemin`/`aria-valuemax` 同步变为 20/80；
  CDP 无障碍树返回 `valuemin=20`、`valuemax=80`；number-range 的两个输入
  默认 0/100 也同步更新到 20/80，`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-111-aria-bounds.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-7db6cd4fd7-d8bqp`，
  18080 入口 `assets/index.Bq2tZDUg.js`）；在 kind 生产构建用真实 DOM
  输入事件与 CDP 无障碍树复验：percent 配置范围后 `min/max` 与
  `aria-valuemin/aria-valuemax` 同为 20/80，无障碍树同样返回
  `valuemin=20`、`valuemax=80`；number-range 两个输入也同步更新。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-111-aria-bounds-k8s.png`。

## 第 117 轮（百分比控件遵循配置的数值范围）

- 修复 `FieldControl.vue` 的百分比控件忽略配置的 `min`/`max`：此前
  `el-input-number` 固定 `0..100`，但检查器允许为 percent 配置数值范围，
  共享校验也会使用 `field.min`/`field.max`。设置最小值 20、最大值 80 后，
  控件仍显示 0，预览提交随即报「不能小于 20」，形成无法在控件内纠正的
  矛盾。现在 percent 绑定 `field.min ?? 0`、`field.max ?? 100`，与 amount、
  滑块等数值控件保持一致，保留缺省 0..100。
- `test-workflow-form-schema.mjs` 新增 percent 控件源码契约，要求同时包含
  `:min="field.min ?? 0"` 与 `:max="field.max ?? 100"`，防止回调成硬编码。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.76s，入口 `assets/index.CGnO-cXh.js`）通过。
  无头 Chrome 在修改前基线：配置 min20/max80 后控件 `min=0 max=100`，
  预览值 0 并报「不能小于 20」；修正后控件 `min=20 max=80`，打开预览时
  值按最小值夹为 20，提交预览保持打开且 `previewErrors={}`。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-110-percent-before.png`、
  `screenshots/form-studio-110-percent-after.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-5f75bb7449-8bqx7`，18080
  入口 `assets/index.CGnO-cXh.js`）；在 kind 生产构建用真实 DOM 输入事件
  复验：百分比默认 `min=0 max=100`，通过检查器把最小/最大值改为 20/80 后，
  预览值自动夹为 20 且无错误；提交预览出现包含 `"field_8": 20` 的
  「表单数据预览」窗口。截图：
  `screenshots/form-studio-110-percent-k8s.png`、
  `screenshots/form-studio-110-percent-submitted-k8s.png`。

## 第 116 轮（评分的最高分配置与默认上限收紧）

- `workflowFieldConstraintError` 增加评分最高分配置检查：提供 `max` 时必须为
  1 到 10 的整数，否则返回「最高分需为 1 到 10 的整数」；未设置 `max` 时保留
  五颗星的隐式默认值。`workflowFieldValidationMessage` 对未设置 `max` 的
  `rate` 也按 5 星默认上限校验，避免旧表单或持久化/接口值绕过 Element Plus 的
  渲染上限。
- `test-workflow-form-schema.mjs` 新增 0、11、5.5、非法字符串最高分配置断言，
  1/10/缺省最高分的合法断言，缺省最高分时 5.5 分的越界断言，以及
  `buildWorkflowFormRules` 对非法评分配置生成「最高分需为 1 到 10 的整数」规则
  的断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.42s，入口 `assets/index.BlmGcY3Z.js`）通过。无头 Chrome
  导入 max=21 的评分 JSON 后 Element Plus 会将检查器夹回 10；同步把
  `fieldConstraintErrors` 的 max 设为 21 时立即得到配置错误，随后恢复 10 并清除。
  改为 7 后预览显示 7 颗星；把预览值同步设为 7.5 调用 `submitPreview()` 返回
  「不能大于 7」。`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-109-rate-max-valid.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-5648cc5cdb-gdd29`，18080 入口
  `assets/index.BlmGcY3Z.js`）。在 18080 的实际生产 chunk 上复验：共享配置校验
  对 max=21 返回错误，默认 max 时 5.5 分返回「不能大于 5」，
  `buildWorkflowFormRules` 的校验器同样拒绝 max=21；导入该评分后检查器提示夹到
  10，改为 7 后预览 7 颗星且无控制台或 HTTP 错误。截图：
  `screenshots/form-studio-109-rate-max-k8s.png`。

## 第 115 轮（滑块、区间滑块与评分的数值边界校验）

- 让共享表单校验 `workflowFieldValidationMessage` 与各控件的 `min` / `max`
  配置一致：数值边界此前只覆盖 `number`、`amount`、`percent`，现在同时覆盖
  `slider`、`rate`；`sliderrange` 也纳入双端完整性、起点/终点顺序和越界检查，
  与 `number-range` 使用相同的“请完整填写范围”“起始值不能大于结束值”
  “不能小于 …”“不能大于 …”提示。预览与流程 start/task 共用
  `buildWorkflowFormRules`，因此三处按同一规则拦截越界值。
- 验证：`test-workflow-form-schema.mjs` 新增滑块低于/高于边界、区间滑块越界与
  顺序、区间未填完整、评分高于最高分的断言，并直接调用
  `buildWorkflowFormRules` 的 validator 验证 `slider`、`rate`、`sliderrange`
  会返回对应错误。`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build`（5.48s，入口 `assets/index.CUvKccXQ.js`）通过。
- 浏览器复验：添加“滑块”→通过检查器把最大值从 100 改为 20 时，Element Plus
  会把已填的 30 自动夹回 20（正常 UI 无法留下越界值，因此本次属于对持久化/
  接口传入值的一致性加固）。在实时预览状态中同步构造 `previewModel=30` 并调用
  `submitPreview()`，`previewErrors` 返回“不能大于 20”；下一拍组件把 20 夹回并
  清掉错误。`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-108-slider-clamped-preview.png`。
- 已重建 kind 前端镜像并 rollout（pod `micro-frontend-7fc5898d8c-9jndw`，
  18080 入口 `assets/index.CUvKccXQ.js`）；在 18080 用 DOM-only 冒烟添加滑块、
  将最大值设为 20、打开预览并确认 10 个预览字段与滑块在列，`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-108-slider-k8s.png`。

## 第 114 轮（必填评分字段的零值未选状态）

- 修复必填「评分」字段初始 0 星时也能通过校验：Element Plus 的 `el-rate`
  用 `0` 表示没有选星，但共享校验把 `0` 当成普通数值，导致必填字段在预览中
  未选择任何星级也不报错。`workflowFieldValidationMessage` 现在对
  `field.type === 'rate' && Number(value) === 0` 的必填字段返回
  「请填写此项」，可选评分仍允许保持 0 星；设计器预览、工作流规则和运行时
  共用这一入口，避免两处行为漂移。
- `test-workflow-form-schema.mjs` 新增断言：必填 rate 的 0 被拒绝、0.5 星
  合法、可选 rate 的 0 合法。`npm run test:workflow-forms` 通过。
- 浏览器用真实控件复验：添加「评分」、打开必填、点「预览」→「提交预览」，
  5 个必填字段的 `previewErrors` 均出现，评分对应的 5 颗空星下显示
  「请填写此项」。用 CDP 在第四颗星的右半部完成真实鼠标移动、按下、释放后，
  评分值变为 `4`、对应错误清除，其他未填项错误仍在。`browserErrors=[]`、
  `badResponses=[]`。截图：
  `screenshots/form-studio-107-required-rate.png`、
  `screenshots/form-studio-107-required-rate-selected.png`。
- `npm run test:route-permissions`（19 条）和 `npm run build`（6.12s，入口
  `assets/index.Dwwdd1EK.js`）通过；未改后端。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-7fb976f7c4-9kjvr`，入口
  `assets/index.Dwwdd1EK.js`）；在 18080 生产构建用 DOM-only 的真实交互复验：
  添加并设必填「评分」后提交预览出现 5 个必填错误，评分的 5 颗空星下显示
  「请填写此项」；在第四颗星右半部真实鼠标选星后，`aria-valuenow=4`、4 颗星
  active、评分错误消失且其余 4 个错误保留。截图：
  `screenshots/form-studio-107-required-rate-k8s.png`、
  `screenshots/form-studio-107-required-rate-selected-k8s.png`。

## 第 113 轮（Form Studio 字段 Key 冲突解除后画布值丢失修复）

- 修复字段 Key 冲突解除后另一个字段的旧值丢失：字段 A 的 Key 改成已被 B
  使用的值时，`fieldPropEdits` 会保留 A 的待迁移记录但不迁值；B 改为唯一
  Key 后 A 的 Key 变合法，却不会重放迁移，`ensureCanvasModel()` 于是为新的
  合法 Key 补默认值。现在 `renameFieldProp()` 在改完 prop 后调用新的
  `reconcileFieldPropEdits()`，对本次编辑存在待迁移记录且所有 `fieldKeyErrors`
  已清除的字段，一次批量完成迁移。
- 迁移使用快照而不是逐字段 `moveWorkflowFieldValue`：先记录所有待迁移
  `(lastProp → prop, hasValue, value)`，再统一删除全部旧 Key，最后写入新
  Key 并更新 `edit.lastProp`/`edit.value`。这同时修复字段 Key 互换时
  A→B、B→A 被按顺序覆盖的问题（例如 field_1/field_4 互换后原值仍保留在各自
  新 Key）。`index.vue` 不再直接导入单值 `moveWorkflowFieldValue`，共享纯函数
  及其测试保留。
- `test-workflow-form-schema.mjs` 的字段 Key 契约断言更新：要求批量快照
  reconcile 及其调用，移除已过时的 builder 单字段 move 断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.03s，入口 `assets/index.CZ4QNoow.js`）通过。无头 Chrome
  经真实 DOM 输入事件复验：把「姓名」Key 改成「手机号」正在使用的 field_4，
  两字段都显示 Key 重复，手机号值仍是 UI_BBB；把手机号的 Key 改成
  renamed_after_ui 后错误消失，姓名/手机号值分别为 UI_AAA、UI_BBB。随后重新
  加载，将姓名 Key 写 field_4、手机号 Key 写 field_1 完成互换，姓名与手机号的
  值分别保留在 field_4 与 field_1（SWAP_AAA/SWAP_BBB），无错误。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-106-ui-key-conflict.png`、
  `screenshots/form-studio-106-ui-key-reconcile.png`。
- 已重建 kind 镜像并 rollout（pod `micro-frontend-598948768f-gh26c`，entry
  `assets/index.CZ4QNoow.js`）；在 18080 生产构建用真实 DOM 输入事件复验
  同一冲突→解除、以及 field_1/field_4 互换场景，检查器错误、两字段旧值保留、
  互换后的输入值与 Key 均正确，`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-106-ui-key-conflict-k8s.png`、
  `screenshots/form-studio-106-ui-key-reconcile-k8s.png`。

## 第 112 轮（Form Studio 数值字段默认值与流程表单统一）

- `workflowFormSchema.mjs` 的 `defaultWorkflowFieldValue()` 现在也覆盖
  `number` 类型：先 `Number(field.min)`，有限值作为默认，否则回退 0；
  `rate/slider/progress/amount/percent` 也统一先做有限性检查，不再把空字符串
  或非法字符串 `min` 原样带进默认值。
- Form Studio `defaultValue(type, field)` 的数值类型默认值从固定 0 改为读取
  `field.min`（`Number.isFinite` 回退 0），与预览/流程开始表单的默认值一致；
  修复了 required 数字字段在预览中输入 0 能通过、到实际流程表单却提示
  「请填写此项」，以及 min>0 时预览初始 0 先触发「不能小于 N」的契约偏差。
- `test-workflow-form-schema.mjs` 新增 number 默认 0、number min=5 → 5、
  slider min=10 → 10、空/非法 `min` 回退 0 的断言，以及 Form Studio 数值
  默认值读取 `field.min` 的源码契约断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.97s）通过；无头 Chrome 直接调用 defaultValue 得到
  `{plain:0,min25:25,empty:0,slider:10,amount:7}`，导入 required number
  (min 25)、amount (min 7)、slider (min 10) 三个字段后 canvasModel 与 previewModel
  均为 25/7/10，预览没有错误文案；`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-105-numeric-defaults.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-64b99d74d7-fjwv6`，entry
  `assets/index.CbKLlGuU.js`）；在 18080 生产构建里用表单库 fixture 验证
  canvas 草稿默认值 25/7/10、预览数字输入显示 25 和 7 且无必填/范围错误，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-105-numeric-defaults-k8s.png`。

## 第 111 轮（Form Studio 空字段名称阻止预览/存库）

- `fieldLabelErrors` 计算非结构字段中显示名称为空或仅含空白的情况；
  `validateFieldConfig()` 在字段 Key/约束/选项校验前优先拦截，把提示写为
  `字段“<key>”：字段名称不能为空`，并选中、聚焦、滚动到对应字段卡片。
  预览、存入表单库（`validateLibraryFields` 复用）都会阻止继续。
- 检查器「字段名称」输入补上 `aria-invalid` 与 `aria-describedby="field-label-hint"`，
  错误提示使用 `role="alert"`，让用户能看到为空的具体原因并定位到该字段；
  画布上原本仅显示 `未命名字段` 的占位问题也不会再进入可提交状态。
- `test-workflow-form-schema.mjs` 增加 fieldLabelErrors、validateFieldConfig 拦截、
  aria-invalid/aria-describedby 契约断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.01s）通过；无头 Chrome 把「姓名」的 label 设为空白后，
  检查器显示错误、`aria-invalid=true`、toast 提示字段 Key，预览点击被阻止；
  再选「到访部门」清空 label，点击「存入表单库」同样被阻止且没有打开弹窗；
 恢复名称后检查器错误消失，最终 9 字段干净示例恢复。
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-104-empty-field-name.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-69f5d496f4-5gk2z`，entry
  `assets/index.BhNr31rY.js`）；在 18080 生产构建上复验字段名称为空白时
  检查器错误、`aria-invalid`、预览/存入表单库双向阻止及错误 toast，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-104-empty-field-name-k8s.png`。

## 第 110 轮（Form Studio 剪贴板回退复制后恢复焦点）

- `copyTextToClipboard()` 走 textarea 回退前记录 `document.activeElement`，在
  `finally` 中移除临时 textarea 并把焦点还给该元素（`preventScroll`），避免
  权限受限或旧浏览器用户复制后焦点落到 `body`、需要重新 Tab 才能继续操作；
  `document.execCommand('copy')` 抛错时同样走恢复路径。
- `test-workflow-form-schema.mjs` 增加 previousFocus、`finally` 与
  `isConnected` 判断的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.99s）通过。无头 Chrome 把 `navigator.clipboard.writeText`
  覆盖为拒绝后，点击「复制 JSON」会走 textarea 回退：`document.activeElement`
  仍是「复制 JSON」按钮、读回剪贴板为 2779 字符的 9 字段 JSON、显示成功提示；
  再把 `document.execCommand` 覆盖为返回 `false` 走失败路径，显示「复制失败，
  请使用导出 JSON」后焦点仍在同一按钮。`browserErrors=[]`、`badResponses=[]`。
  截图（成功回退后的焦点环）：`screenshots/form-studio-103-copy-focus-restore.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5665c58f77-gtl92`，entry
  `assets/index.BPBdcwx-.js`）；在 18080 生产构建上复验 textarea 回退成功与
  `execCommand=false` 失败路径，两种情况下焦点都回到「复制 JSON」按钮，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-103-copy-focus-restore-k8s.png`。

## 第 109 轮（Form Studio 从剪贴板粘贴导入 JSON）

- 工具栏在「导入」旁新增「粘贴导入」按钮（`aria-label="从剪贴板导入 JSON"`），
  调用 `navigator.clipboard.readText()`，空剪贴板提示「剪贴板为空，请先复制表单
  JSON」，读取失败/无权限提示「无法读取剪贴板，请使用导入选择 JSON 文件」。
- 将文件导入的解析与替换流程抽为共享 `importJsonText(rawText)`：剪贴板导入与
  `handleImportFile` 复用同一份 `JSON.parse → normalizeFields → 校验非空` 流程，
  输入仍会走现有的覆盖确认（显示当前字段数），取消不发请求、确认后重置文档
  身份与画布值并选择首个可编辑字段；非法 JSON 只提示「导入失败：…」，保留画布。
- `test-workflow-form-schema.mjs` 的新增断言覆盖按钮/aria/click、clipboard
  API 读取、空与权限错误提示，以及文件与剪贴板共用 `importJsonText` 的源码
  契约；同时把导入相关 section 的起点更新到新的共享函数。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.26s）通过；无头 Chrome 批准剪贴板权限后，从剪贴板导入
  `剪贴板导入测试` 的 JSON，覆盖确认文案带当前 9 个字段，点取消仍为 9 字段；
  再确认后变成 1 个 `剪贴板字段`，`libraryForm.formCode` 清空；空文本、非法 JSON
  均显示对应提示且不破坏当前画布，最后恢复 9 字段样例。`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-102-clipboard-import-confirm.png`、
  `screenshots/form-studio-102-clipboard-import.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-575976d79d-ltvt5`，entry
  `assets/index.B2J-37WP.js`）；在 18080 生产构建上复验剪贴板导入：确认框带
  当前 9 字段、取消保留画布、确认后转为 1 个 `K8S 剪贴板字段`、空剪贴板与
  非法 JSON 均提示且保留画布，最后恢复 9 字段样例；`browserErrors=[]`、
  `badResponses=[]`。截图：
  `screenshots/form-studio-102-clipboard-import-confirm-k8s.png`、
  `screenshots/form-studio-102-clipboard-import-k8s.png`。

## 第 108 轮（Form Studio 复制 JSON 到剪贴板）

- 工具栏「导出 JSON」旁新增「复制 JSON」按钮（带 `aria-label`），让用户无需先
  下载文件也能把当前表单定义粘贴到消息或工单中。
- 抽取 `buildJsonExport()` 同时供下载和复制使用，保证两者导出完全一致的
  `{ version, name, description, components }` 载荷。新增 `copyJson()` 调用
  `copyTextToClipboard()`：优先使用 `navigator.clipboard.writeText`，被权限或
  非安全上下文拒绝时回退到只读临时 textarea + `document.execCommand('copy')`；
  成功提示「JSON 已复制」，失败提示「复制失败，请使用导出 JSON」，空画布仍提示
  「请先添加至少一个字段」。
- `test-workflow-form-schema.mjs` 增加共享载荷、按钮 aria/click、剪贴板
  API 与 textarea 回退、成功/失败提示和空画布保护的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.37s）通过；无头 Chrome 通过 CDP 授予剪贴板权限并完成
  `Page.bringToFront`，点击复制后解析读到的 2779 字符 JSON，名称/描述/字段
  数量与当前状态一致；将表单名改为「复制快照 101」后再次复制读到新名称；
  清空组件后复制显示「请先添加至少一个字段」；恢复加载 9 字段样例，
  `browserErrors=[]`、`badResponses=[]`。截图：`screenshots/form-studio-101-copy-json.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-c5dc6b8cc-9b2lj`，
  entry asset `assets/index.HKl85aMV.js`）；在 18080 生产构建上用同一份
  JSON 读取验证载荷与表单名一致、改名后再次复制读到新名称、空画布提示与
  9 字段样例恢复均通过，`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-101-copy-json-k8s.png`。

## 第 107 轮（Form Studio 表单库删除确认与列表刷新）

- 表单库每条可由管理员删除的记录新增权限受控的「删除」操作（需要
  `system:workflow:delete`，缺失权限时不渲染）；列表项改为外层行容器，
  避免按钮嵌套按钮，并让打开与删除是两个独立可聚焦控件。
- 新增 `deleteLibraryForm(form)`：使用 `ElMessageBox.confirm` 显示会带入表单名的不可恢复
  确认文案，取消不发请求；确认后调用 `DELETE /system/form-definition/{id}`，成功提示
  「已删除表单」并重新调用 `loadLibraryList()` 让列表和计数刷新；请求失败由
  拦截器提示，`libraryDeletingId` 在 finally 中复位，删除期间重复点击被阻止。
- `test-workflow-form-schema.mjs` 新增权限判断、删除按钮可访问名、确认文案、
  DELETE 路径、列表刷新与状态复位的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、
  `npm run build`（5.94s）通过；无头 Chrome 临时创建「待删除表单」「保留表单」
  两条记录，确认删除确认框文案与取消保留列表；再次确认删除后列表从 2 条变 1 条、
  计数 `显示 1 / 1 个`、只保留「保留表单」，「已删除表单」提示出现，API 复核被删
  ID 不存在；临时数据清理完成，`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-100-library-delete-confirm.png`、
  `screenshots/form-studio-100-library-delete-result.png`。
- 已重建前端镜像并 rollout 至 kind（pod `micro-frontend-d7f6d75b9-9bzbr`，
  entry asset `assets/index.B0N5K9n6.js`）；18080 生产构建复验取消/确认删除、
  列表刷新、计数和「已删除表单」提示均通过，`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-100-library-delete-confirm-k8s.png`、
  `screenshots/form-studio-100-library-delete-result-k8s.png`。

## 第 106 轮（Form Studio 表单库加载失败错误态与重试）

- 表单库弹窗不再把请求失败伪装成「还没有保存过表单定义」的空库：新增
  `libraryListError`，`loadLibraryList()` 在异常时展示 `role=alert` 的
  「表单库加载失败，请重试」错误态与「重试」按钮，重试前清空错误、重新请求；
  `openLibraryList()` 仅负责打开弹窗并重置搜索词，随后调用统一加载函数。
- 错误态显示时不再同时渲染空库/无匹配提示；搜索框仍保留并聚焦，重试成功后
  恢复列表、计数和搜索输入焦点。`test-workflow-form-schema.mjs` 增加错误态
  文案、`role=alert`、重试按钮和加载函数契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、
  `npm run build`（6.08s）通过；无头 Chrome 用 CDP 的
  `Network.setBlockedURLs` 阻断 `/system/form-definition/list`，确认出现
  「表单库加载失败，请重试」+ 重试按钮、没有「还没有保存过表单定义」空态、
  搜索框仍聚焦；解除阻断点击「重试」后 1 条测试表单正常出现、计数 `显示 1 / 1 个`、
  错误态消失且搜索框重新聚焦，临时表单清理完成，`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-99-library-load-error.png`。
- 已重建前端镜像并 rollout 至 kind（pod `micro-frontend-7b5bbd8b7d-k5mdn`，
  entry asset `assets/index.Bxa2PAMh.js`）；在 18080 生产构建复验阻断 -> 错误态
  与重试 -> 恢复正常，`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-99-library-load-error-k8s.png`。

## 第 105 轮（Form Studio 表单库搜索与实时结果计数）

- 在「从表单库打开」弹窗顶部新增搜索框，支持按表单名称、表单编码、备注
  忽略大小写查找（`filterWorkflowLibraryForms` 统一纯函数实现）；弹窗打开时
  重置关键词并把焦点移入搜索框，关闭时清理关键词。
- 结果区显示 `显示 n / 总数 个` 的 `role=status` 实时计数；无结果时提示
  「没有匹配“…”的表单」，不再误用“还没有保存过表单定义”的空库文案。
  搜索仍使用现有的 `libraryList` 数据，不额外请求后端。
- `test-workflow-form-schema.mjs` 增加纯函数与源码契约：名称/编码/备注匹配、
  空白归零、无匹配、空输入；模板输入焦点、过滤后 `v-for`、空态和计数文案。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、
  `npm run build`（6.16s）通过；无头 Chrome 用 3 条临时表单复验：打开后搜索框
  自动聚焦，计数 `显示 3 / 3 个`；按名称「回访」、大写编码 `QA_SEARCH_98_EQUIP`、
  备注「市场」均得到预期唯一结果；无匹配显示 0/3 与对应提示；清空后恢复 3 条。
  截图：`screenshots/form-studio-98-library-search.png`。
- 已重建前端镜像并 rollout 至 kind：pod `micro-frontend-54cbf494b-jzskr`，
  entry asset `assets/index.JxNDrFwD.js`；在 18080 生产构建用独立 3 条临时表单
  复验搜索框自动聚焦、按名称/大写编码/备注过滤、0 结果提示与清空恢复，均通过，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-98-library-search-k8s.png`。

## 第 104 轮（Form Studio 预览校验失败自动聚焦首个无效字段）

- `submitPreview()` 现在记录首个校验失败的字段 `firstInvalid`，在显示
  「请先修正表单中的校验错误」后调用 `focusPreviewField(firstInvalid)`：
  从 `.preview-field` 的稳定 `data-preview-field-id` 定位包装元素，优先聚焦
  真实控件（排除 Element Plus `tabindex="-1"` 的输入包装层），再用
  `scrollIntoView({ block: 'center', behavior: 'smooth' })` 将其带入视口。
- 预览字段 wrapper 增加 `:data-preview-field-id="element.id"`；聚焦输入后
  `aria-invalid`、`aria-describedby` 与错误文本仍是原有共享规则生成。表单
  仍然不会带无效数据提交，只把焦点从提交按钮移回首个问题控件。
- `test-workflow-form-schema.mjs` 新增契约：预览字段的 data 属性、定位函数、
  首次无效记录（`let firstInvalid = null` / `if (!firstInvalid) firstInvalid = field`）
  以及聚焦调用必须发生在成功弹窗之前；同时要求 selector 跳过 tabindex=-1 包装层。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、`npm run build`
  （6.16s）通过；无头 Chrome 打开示例、直接点「预览」再「提交预览」，焦点落到
  `.preview-field`「姓名」的真实 input，`aria-label=姓名（必填）`、
  `aria-invalid=true`、`aria-describedby=preview-error-*`，错误文本为
  「请填写此项」；浏览器无 exception/HTTP 错误。截图：
  `screenshots/form-studio-104-preview-invalid-focus.png`。
- 已重建前端镜像并 rollout 至 kind：pod `micro-frontend-5856c4df54-cvxlg`，
  entry asset `assets/index.Csldfe8U.js`；在 18080 生产构建复验同一预览校验
  焦点路径通过，焦点为 `.preview-field`「姓名」的 input（非 tabindex=-1 包装层），
  aria-label=`姓名（必填）`、aria-invalid=true、aria-describedby 含
  `preview-error-*`，错误文本「请填写此项」，
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-104-preview-invalid-focus-k8s.png`。

## 第 103 轮（Form Studio 本机草稿保存失败提示与恢复）

- `saveDraft` 的 localStorage 写入失败（例如配额满或隐私模式禁用存储）不再
  静默吞掉：新增 `draftSaveError` 状态，顶部保存状态切换为红色并显示
  「草稿保存失败：本机存储不可用，请先导出 JSON」，保留 `role="status"` /
  `aria-live="polite"`，用户不必等到刷新后才发现草稿没有落盘。
- 写回成功后清空错误并恢复“草稿已保存 HH:MM”与绿色圆点；`restoreFromLocal`
  读取/解析失败时也设置本地草稿不可用提示，避免加载示例后仍显示成功状态。
  新增 `test-workflow-form-schema.mjs` 契约断言（错误状态、提示文案、恢复清空、
  is-error class）。
- 验证：契约测试、路由权限契约（19 条）与 `npm run build`（6.19s）通过；
  无头 Chrome 用 `Storage.prototype.setItem` 抛 `QuotaExceededError` 模拟配额
  满时输入标题，状态立即显示红色「草稿保存失败…」、role=status/aria-live=polite
  且 localStorage 里仍是旧草稿；恢复写入后显示「草稿已保存」并真正写入新标题
  「恢复正常」，`browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-103-save-error.png`。
- 已重建前端镜像并 rollout 至 kind：pod `micro-frontend-67d498c55-8k8dh`，
  entry asset `assets/index.BdgJ1J7u.js`；在 18080 用同一 localStorage 写入失败
  场景复验成功（错误态 role=status、红色提示、恢复写入后回到绿色保存状态），
  `browserErrors=[]`、`badResponses=[]`。截图：
  `screenshots/form-studio-103-save-error-k8s.png`。

## 第 102 轮（Form Studio 选项值/列 Key 改名同步迁移画布值）

- 修改 `option.value`（下拉/多选/表格列 Key）后，`canvasModel` 仍保存旧值的问题：
  新增 `renameWorkflowFieldOptionValue(field, value, previousValue, nextValue)`。
  单选值等于旧值→同步新值；多选数组映射替换；表格行复制并用新 Key 替换旧 Key；
  tags / autocomplete / mention 等自由输入值与其他未匹配值保持原引用。
- 检查器给选项值输入框补上 `@focus="rememberOptionValue(option)"` 与
  `@change="onOptionValueChange(option)"`，用 `WeakMap` 记住 focus 前旧值，
  在值改变后只对有真实变化的字段执行迁移。输入列 Key 同样生效。
  `test-workflow-form-schema.mjs` 增加单项/多选/表格迁移与不修改原数组的纯函数
  断言及源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.87s）通过；无头 Chrome 实测选中 option_a 后改名为 alpha，
  画布值同步变为 alpha；多选数组同步为 `['alpha','option_b']`；表格把第一列
  item 改名为 title 后，所有行对象同步使用 `title`；`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-96-renamed-option-value.png`。
- K8s 生产构建复验：重建并 rollout（pod `micro-frontend-6cbcc79458-jw45t`，
  asset `assets/index.CytybMZb.js`）后，在 18080 用真实指针点击选项值输入框并
  改名，确认单选择值、多选数组、表格行属性均同步迁移；`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-96-renamed-option-value-k8s.png`。

## 第 101 轮（Form Studio 删除选项/表格列同步清理画布值）

- `removeOption()` 不再只 `splice` 配置：从 `selectedComponent` 删除第 `i` 个选项/
  列后，调用新纯函数 `clearRemovedWorkflowFieldOptionValue(field, value, removedValue)`
  清理 `canvasModel[field.prop]`。单选项值等于被删 value 时恢复为空，多选数组
  过滤掉该 value；表格行对象各删除对应列 Key（返回新行对象，不修改原数组）。
  tags / autocomplete / mention 属自由输入建议，不清用户键入内容。
- 该清理让预览不再显示选项已删但仍残留的选中值，构建/提交的 `canvasModel`
  也不会再带出旧属性。新增共享纯函数覆盖 select/select-v2/radio/radio-button/
  segmented/radio-card/radio-table、multiselect/checkbox(-button/-card/-table)/
  transfer 与四类表格；并有源码契约确认 `removeOption` 引用了该清理。
- 验证：test:workflow-forms、test:route-permissions（19 条）通过，build 6.07s；
  无头 Chrome 实测先选 `option_a` 再删选项 1 → 值为空且选项剩 `option_b`；
  多选原 `[option_a,option_b]` 删后剩 `[option_b]`；表格行为
  `[{item,quantity,note},…]` 删列 1 后变为 `[{quantity:1,note:'n1'},…]`；
  `browserErrors=[]`、`badResponses=[]`。截图 `screenshots/form-studio-95-removed-option-value.png`。
- K8s 生产构建复验：重建镜像并 rollout（pod `micro-frontend-5d8f99fc59-4ww7t`，
  asset `assets/index.BJm6-lMZ.js`），在 18080 用真实表单交互 + draft 检查确认
  删除单项已选选项后值清空、多选值被过滤、表格列被删后行对象无旧 Key；
  `browserErrors=[]`、`badResponses=[]`。截图
  `screenshots/form-studio-95-removed-option-value-k8s.png`。

## 第 100 轮（Form Studio 删除选项后再次添加的自动名称去重）

- 新增纯函数 `nextWorkflowFieldOption(field)`：从当前 options 中同时收集已用
  value 与 label，以 `length + 1` 为起点跳过冲突项，返回下一个唯一的
  `{ label, value }`。`addOption()` 改为 `field.options.push(nextWorkflowFieldOption(field))`，
  修复删除中间选项或表格列后再添加时 `option_4` / `col_5` 立刻重复并被
  选项校验拦住的问题。
- `test-workflow-form-schema.mjs` 增加空洞数组返回 `选项 5`/`列 5`、空数组
  返回 `选项 1`、label 冲突跳过、表格列跳过 `col_4`、以及生成后选项校验
  为空的断言；并新增 `addOption` 不再使用 `field.options.length + 1` 的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.49s）通过；无头 Chrome 实测添加下拉后追加两次
  （option_3/4）→删除第 3 项→再次添加得到唯一的 `option_5` 且无错误；
  添加表格后追加两次（col_4/5）→删除第 4 列→再次添加得到 `col_6`；
  `browserErrors=[]`、`badResponses=[]`。截图：`screenshots/form-studio-94-option-unique-after-delete.png`。
- K8s 生产构建复验：重建镜像并 rollout（pod `micro-frontend-8498f58767-8cttc`，
  asset `assets/index.ClSXleZu.js`），在 18080 再次验证删除后的选项/列再次
  添加得到 `option_5`/`col_6` 且无错误，`browserErrors=[]`、`badResponses=[]`。
  截图：`screenshots/form-studio-94-option-unique-after-delete-k8s.png`。

## 第 99 轮（Form Studio 字段卡操作的可访问名称与键盘排序）

- 新增 `fieldLabelName(field)`，字段卡上的拖动、上移、下移、复制、删除按钮
  现在都带上下文可访问名称（例如「拖动排序：姓名，第 2 项」「上移：姓名，
  第 2 项」），9 个字段卡上 45 个工具按钮的名称互不重复，替换了此前重复的
  「上移 / 下移 / 复制 / 删除 / 拖动排序」。
- 拖动排序按钮补齐键盘操作：`aria-keyshortcuts="ArrowUp ArrowDown"` 与
  ArrowUp/ArrowDown 键处理：`moveFieldWithKeyboard(index, ±1)` 调整顺序后
  `await nextTick()` 重新聚焦该字段的拖动柄（避免 Vue 重排 DOM 后焦点丢失）。
  实测焦点在上下键移动后都保留在拖动柄上，可连续按方向键调整顺序；上移按钮
  仍可点击。
- `test-workflow-form-schema.mjs` 增加 `fieldLabelName`、五个工具按钮的
  上下文 `aria-label`、方向键处理器与 `aria-keyshortcuts` 的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（最终 6.47s）通过；无头 Chrome 实测 9 个字段、69 个 palette，
  45 个工具名称唯一；聚焦「姓名」拖动柄按 ArrowDown 后顺序变为「访客登记、
  到访部门、姓名……」，焦点仍在「拖动排序：姓名，第 3 项」，ArrowUp 恢复
  原顺序；点击「下移：姓名，第 2 项」同样可排序；`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-93-keyboard-field-order.png`。
- K8s 生产构建复验：重建镜像并 rollout（pod `micro-frontend-655f9d7459-7snbw`，
  asset `assets/index.Uid4AvK6.js`），在 18080 复验 45 个工具名称唯一、
  ArrowDown/ArrowUp 双向焦点保留与鼠标下移/上移，`browserErrors=[]`、
  `badResponses=[]`。截图：`screenshots/form-studio-93-keyboard-field-order-k8s.png`。

## 第 98 轮（Form Studio 表格列 Key 格式与保留字校验）

- `workflowFieldOptionError` 对表格类组件的列 Key 应用与字段 Key 相同的规则：
  需以字母或下划线开头、只能包含字母数字下划线，不允许首尾空格，并拒绝
  `__proto__` 等原型链保留名。错误以「第 N 列 Key …」定位到具体列；常规
  选项值（可含空格/连字符）的校验规则保持不变。
- 修复了此前先 `trim()` 再校验导致 `' item '` 被当成合法的归一化不一致；
  `normalizeWorkflowFormOptions` 不改写列 Key，非法首尾空格不再静默通过。
  `test-workflow-form-schema.mjs` 新增 `bad-key`、带首尾空格、`__proto__` 和
  合法 `normal_1` 的列 Key 断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.75s）通过；无头 Chrome 添加表格后把第 1 列 Key 改为
  `bad-key`，画布卡片显示「选项有误」、检查器显示列级错误且预览被阻止，toast
  为「字段“表格输入”：第 1 列 Key 需以字母或下划线开头，只能包含字母、数字和
  下划线」；依次验证首尾空格与 `__proto__` 错误后改回 `valid_key`，错误消失并
  可打开预览；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-92-column-key.png`。
- 已重建前端镜像（manifest `sha256:e4b2aaa2…`）并 rollout 到
  `micro-frontend-5c7f7df467-7m6lt` / `assets/index.BZIJFSdC.js`；K8s 生产构建
  复验通过：`bad-key` 触发列级错误与 toast 并阻止预览 dialog，首尾空格和
  `__proto__` 同样被拒绝，改回 `valid_key` 后错误清除且可打开预览；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-92-column-key-k8s.png`。

## 第 97 轮（Form Studio 表格行上移 / 下移）

- 普通表格、分页表格、合计表格、序号表格与单选/多选表格的每一行操作列新增
  「上移 / 下移」按钮，插入在复制、删除之前；首行禁用上移、末行禁用下移，
  并带有 `表格输入，上移第 N 行` / `下移第 N 行` 的可访问名称。操作列宽度
  由 128 扩到 260，确保四个按钮保持在同一行，不挤压表格内容。
- 新增 `moveTableRow(rowIndex, direction)`：边界校验后从原位置移除并插入目标
  位置，只重排原行对象，不丢弃列值或重建行；分页表格会把 `tablePage` 设置为
  目标行所在页，使跨页上移/下移后目标行立即可见，并避免删除/移动后页面越界。
- `test-workflow-form-schema.mjs` 增加 `moveTableRow`、双向 @click、边界禁用、
  可访问名称和分页 `tablePage` 更新公式的源码断言。`npm run test:workflow-forms`、
  `npm run test:route-permissions`（19 条）、`npm run build`（6.50s）通过。
- 无头 Chrome 实测：表格 A/B/C 三行，下移第 1 行得到 B/A/C、再上移第 2 行
  恢复 A/B/C，canvasModel 与页面输入同步；分页表格 4 行、每页 3 行时在第 2 页
  上移第 4 行，行顺序变成 R1/R2/R4/R3、自动回到第 1 页且可见 R1/R2/R4；
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-91-row-move.png`。
- 已重建镜像并 rollout（pod `micro-frontend-ddb466d7b-k2p6j`，入口 chunk
  `assets/index.DQVMMSUm.js`），在 18080 生产构建上复验：表格 3 行、首行上移
  与末行下移按钮禁用；下移第 1 行按 DOM 顺序得到 B/A/C，再上移第 2 行恢复
  A/B/C；`browserErrors=0`、`badResponses=0`。截图：
  `screenshots/form-studio-91-row-move-k8s.png`。

## 第 96 轮（Form Studio 选项与表格列上移/下移排序）

- Form Studio 的选项行（下拉、单选、多选、树、分段、自动完成、上传、标签、
  穿梭框、四类选择型表格选项）与表格列新增「上移 / 下移」按钮；首项上移、
  末项下移禁用，按钮带「上移选项 / 下移选项」或「上移列 / 下移列」+ 序号
  的 `aria-label`，改变顺序时不会丢失当前选中值或表格行数据。
- 新增 `moveOption(index, direction)`：边界检查后用 splice 移除并插入目标位置，
  不新增/删除选项对象，保持每列的 `value` 作为数据 Key；选项行网格由 3 列扩为
  5 列并补 `.icon-button:disabled` 视觉状态。`test-workflow-form-schema.mjs`
  新增排序函数、成对 @click、可访问名称与网格布局的源码契约断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、
  `npm run build`（6.71s）通过；无头 Chrome 在 69 类 palette 下验证下拉选项
  下移/上移后顺序变化但 `canvasModel` 的 `option_a` 值保留；表格 `下移列 1`
  后列顺序为数量、项目、备注，表头与行输入 aria-label 同步，已有表格行
  `{item:'A',quantity:'8',note:'x'}` 不变，上移后恢复项目、数量、备注；
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-90-column-reorder.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7d7965fcf7-rhk7g`），在 18080
  生产构建上复验：首尾（上移/下移）按钮初始禁用状态正确；下拉选值「选项 A」
  后 `下移选项 1`，显示值保持选项 A，菜单顺序变为选项 B/选项 A；表格
  `下移列 1` 后表头变为数量、项目、备注，行输入 aria-label 与列 Key 对齐，
  按列取值 数量=8、项目=A、备注=x 不丢；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-90-column-reorder-k8s.png`。

## 第 95 轮（Form Studio 分页表格加行自动翻页与复制行）

- `FieldControl.vue` 的分页表格新增「复制」行操作（操作列 86→128），插入在
  源行之后并保留全部列值；按钮有「分页表格，复制第 N 行」可访问名称。
  分页表格第 1 页添加一行时，若新行落在末页，自动更新 `tablePage` 到新行
  所在页，避免新增行被分页隐藏；复制跨页的最后一行也会跳到复制行所在页。
- 复制行按 `duplicateTableRow(rowIndex)` 构造深拷贝对象插入，不破坏相邻行索引；
  删除后续行仍按全局行索引更新。契约测试新增复制按钮、复制标题 aria-label、
  `duplicateTableRow` 与 `tablePage` 跳页公式的源码断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（7.26s）通过；无头 Chrome 在 69 个 palette、9 字段 → 添加
  分页表格（pageSize=3）→ 5 行时 page1 点击「添加一行」自动跳 page2（6 行，
  新行空白）→ page1 复制第 2 行后 7 行并仍留 page1，副本值 R2/2/n2 → page2
  复制第 6 行（R5）自动跳 page3，8 行 → 删除第 7 行后回有效 page3/7 行；
  `browserErrors=0`、`badResponses=0`，清理恢复 9 字段；
  截图：`screenshots/form-studio-89-table-paging-duplicate.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-867ff888f9-5gflf`，18080 当前
  asset `assets/index.CNrKm4E7.js`）；生产构建 DOM smoke 复验：69 palette →
  添加分页表格 → 第 4 次添加自动跳 page2/共 4 条 → 回 page1 填 R1/R2/R3 →
  复制第 2 行保持 page1，共 5 条且三行值为 R1/R2/R2 → 清理恢复 9 字段；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-89-table-paging-duplicate-k8s.png`。

## 第 94 轮（Form Studio 组件库扩展至 69 类：四个表格变体与四类格式文本）

- 新增 4 个表格变体：`radio-table` 单选表格、`checkbox-table` 多选表格、
  `summary-table` 合计表格、`indexed-table` 序号表格；新增 4 个格式输入：
  `id-card` 身份证号、`bank-card` 银行卡号、`vehicle-plate` 车牌号、
  `postal-code` 邮政编码。全部接入 typeIcons/typeNames/palette/templates/
  defaultValue/normalizeFields/ensureCanvasModel/buildLibrarySchema。
- `workflowFormSchema.mjs` 增加 18 位身份证校验码、银行卡 Luhn 校验、
  车牌规则及 6 位邮编校验；radio/checkbox table 复用选项校验，column table
  复用列校验与 required 表格校验；`summary-table`/`indexed-table` 补齐
  ARRAY_TYPES 默认数组；`FieldControl.vue` 增加序号列、合计行（仅全部非空
  值均可转数字时求和，最多两位小数）、单选/复选表格的双向模型回写与
  `getTableSummary`、`toggleTableChoice` 等辅助函数。
- 契约测试新增新类型默认值、正反例校验、列表覆盖与表格变体源码断言。
  验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 实测 69 个 palette 项、8 个新组件全部可加
  → 17 字段→身份证/银行卡/车牌/邮编正反例→单选表格点击存 option_b→多选表格
  勾选 option_a/option_b→合计表格数值列合计 30.5、非数值清空→序号表格显示
  1/2/3→清理恢复 9 字段；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-94-widgets69.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-64c6768597-f99bt`，18080 当前
  asset `assets/index.C90cSfWQ.js`）；生产构建上 K8s smoke 再次验证 69 palette→
  添加 8 类→身份证非法值在预览中显示 `请输入有效的 18 位身份证号`→草稿恢复
  合计表格合计 30.5→序号列 1/2→清理恢复 9 字段，`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-94-widgets69-k8s.png`。

## 第 93 轮（Form Studio 新增分页表格组件）

- 新增第 61 类组件「分页表格」：与普通表格共享列配置和行编辑，新增每页行数
  检查器（1–20，默认 3）与 `el-pagination` 分页条，支持总数、上一页/下一页
  和页码跳转；分页只切片显示，加载、编辑、删除始终作用于完整模型数组。
- `workflowFormSchema.mjs` 新增 `normalizeWorkflowTablePageSize`，将非法或缺失
  的 pageSize 归一化为 3；`paged-table` 纳入 ARRAY_TYPES、选项校验、必填
  `table-like` 校验及 `pageSize` 1–20 整数约束。Form Studio 接入 palette、
  templates、defaultValue、normalizeFields、ensureCanvasModel 与
  buildLibrarySchema，检查器显示每页行数并绑定共享约束错误提示。
- `FieldControl.vue` 分页分支使用 `tablePageSize`/`tableRowOffset`/
  `visibleTableRows`；页内编辑与删除会按偏移回写全局行索引，长度/页大小
  变化时自动收敛页码范围；普通 `table` 不渲染分页条。测试补充 pageSize
  归一化、约束、数组默认值，以及 61 类模板/FieldControl/分页源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 实测 61 类 palette→添加分页表格→默认列、
  每页 3→2→插入 5 行→第 1 页 2 行→下一页显示第 3/4 行→编辑第 3 行只更新
  模型索引 2→删除第 3 行后余下 R1/R2/R4/R5→连续删除触发页码自动回到第 1
  页；pageSize=0/25 被 UI 夹到 1/20；必填空表格错误 `请填写此项` 仍生效；
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-93-paged-table.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-569985df69-pzpgg`，入口
  `assets/index.QLEDP4KB.js`）。在 18080 生产构建上复验：61 类 palette、
  添加分页表格、默认每页 3 行、改为 2 行后 5 条数据第 1 页只渲染 2 行、
  下一页编辑第 3 行并写入草稿、删除触发页码自动收敛、pageSize 0/25 夹到
  1/20、清理回 9 字段；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-93-paged-table-k8s.png`。

## 第 92 轮（Form Studio 表格输入组件与数组 watcher 保护）

- 新增第 60 类组件「表格输入」：`workflowFormSchema.mjs` 把 table 纳入数组默认值、
  选项类型与必填选项类型；列配置校验要求至少一列，并校验列标题、列 Key 与重复值；
  必填表格只有至少一行包含非空单元格才算通过。
- Form Studio 的 typeIcons/typeNames/palette/componentTemplates/defaultValue/
  normalizeFields/ensureCanvasModel/buildLibrarySchema 与检查器列编辑已接入 table；
  FieldControl 用 `el-table` 按列配置渲染可编辑输入，新增“添加一行”、单元格更新、
  删除行和空态文字，并沿用共享无障碍标签。检查器列文案与删除按钮均显示“列”。
- 修复 table 实测暴露的全局缺陷：上传文件名 watcher 对任意数组字段都执行
  `UploadNames(... map(name => String(name)))` 并 emit，`[ { ... } ]` 被变成
  `["[object Object]"]`。两个去抖 watcher 现在都限定 `props.field.type === 'upload'`，
  保护 table 行对象及 number-range/sliderrange 等数组值；测试补充该源码守卫。
- 同一轮还移除 table 误命中的「结束时间提示」检查器字段，并加源码契约防止回退。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（7.25s）通过。无头 Chrome 实测 60 类 palette→添加表格→默认列→
  添加空行→编辑为 `笔记本电脑 / 12 / 研发部`→必填空表格/纯空行阻断→填齐后允许预览→
  清空列标题报“第 1 列缺少列标题”并恢复→删除行归零→清理回 9 字段；`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-89-table.png`。
- 已重建 `micro-platform/frontend:k8s-local` 并 rollout（pod
  `micro-frontend-589cf959fd-rwrh8`，入口 `assets/index.UpGcjFDU.js`）。在 18080
  生产构建上做 DOM-only 复验：60 类 palette、添加表格、表头/空态、输入行并自动保存
  草稿、纯 DOM 填值、必填空表格阻断、填行后仅表字段错误消失、空白列标题阻断、
  `browserErrors=[]`、`badResponses=[]`；截图：`screenshots/form-studio-89-table-k8s.png`。

## 第 97 轮（Form Studio 外壳标签页操作按钮可访问命名）

- 第 87 轮的无障碍树扫描在 Form Studio 页面找到 1 个无名按钮：右上角
  `.extra-btn` 图标按钮（`MoreFilled`，可打开标签页操作菜单），没有可读
  文本或 `aria-label`，读屏只会播报“button”。
- 在桌面和移动两份模板的 `.extra-btn` 上补充 `role="button" tabindex="0"
  aria-label="标签页操作" title="标签页操作"`；Element Plus dropdown 原有的
  `aria-haspopup="menu"` / `aria-expanded` / `aria-controls` 保持有效。
- `test-workflow-form-schema.mjs` 加入源码契约：两处标签页操作触发器都具备
  上述角色、tab 顺序和可读名称。`npm run test:workflow-forms`、
  `npm run test:route-permissions`（19 条）、`npm run build`（5.77s）通过。
- 无头 Chrome `Accessibility.getFullAXTree` 复扫：无名交互控件 **1 → 0**；
  无障碍树中可见名为「标签页操作」的 button。Focus 后按 Enter 能打开菜单
  （刷新 / 关闭 / 关闭其他 / 关闭全部），`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-88-tab-actions-a11y.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-67d4884b8f-gwl5j`，
  18080 入口资产 `assets/index.CckrQ78c.js`）。K8s 生产构建复验同样的
  `role=button`、`aria-label=标签页操作`、AX 树可读名称和 Enter 打开菜单；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-88-tab-actions-a11y-k8s.png`。

## 第 96 轮（Form Studio 树节点 JSON 草稿随撤销/重做同步）

- 修复检查器草稿失同步：`treeJsonDraft` 之前只在选中字段的 id 变化时同步；
  对同一字段应用新 JSON 后撤销/重做，`selectedComponent.options` 虽由历史快照
  恢复，但 JSON 文本区仍显示上一次编辑的内容，容易再次误应用或误导用户。
- 将同步逻辑提取为 `syncTreeJsonDraft()`，并在保留按 id 同步的同时新增
  `watch(() => selectedComponent.value?.options, syncTreeJsonDraft, { deep: true })`；
  options 变化（含撤销/重做、删除子节点等）会刷新 JSON 文本并清除旧错误状态。
- `test-workflow-form-schema.mjs` 新增 watcher 源码契约；`npm run test:workflow-forms`、
  `npm run test:route-permissions`（19 条）、`npm run build`（5.87s）通过。
- 无头 Chrome 实测：添加树形选择后，将 JSON 改为 `新节点/另一个节点` 并应用；
  撤销后 JSON 输入区与 options 同步恢复为 `华东大区/华南大区` 原始树，重做后
  又同步回新节点；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-87-tree-json-undo.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-698765b6d6-r794z`，
  18080 资产 `assets/index.CsX5pSXa.js`）。K8s 的 DOM-only 实测通过：
  应用新树 JSON 后点击撤销，文本区精确恢复原始 JSON；点击重做恢复新 JSON，
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-87-tree-json-undo-k8s.png`。

## 第 95 轮（Form Studio 树形多选可搜索开关补齐）

- 修复检查器遗漏：`tree-multi` 默认启用 `filterable`、FieldControl 也已按
  `field.filterable !== false` 绑定，`buildLibrarySchema` 会写出该值，但检查器
  「可搜索」开关原先只在 `type === 'tree'` 时显示，导致树形多选一旦添加就
  无法关闭关键字过滤。
- 检查器现对 `tree` 与 `tree-multi` 同时显示可搜索开关，并按当前类型给出
  「在树形选择/树形多选中按关键字过滤」说明及对应的无障碍名称
  「树形选择可搜索」/「树形多选可搜索」；关闭后传向 FieldControl 的
  `filterable=false`，并进入表单 schema。
- `test-workflow-form-schema.mjs` 新增可搜索开关条件与双类型 aria 名称的源码
  契约，防止只给单类型显示开关的回归。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.97s）通过。无头 Chrome：59 类组件、9 字段示例；添加
  `tree-multi` 后开关可见且 aria checked=true，切换后 `filterable=false`、
  表单 schema 的 `filterable=false` 且 FieldControl 的 tree-select 子组件收到
  false；原有 `tree` 的开关仍在；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-86-tree-multi-search.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6b7cb6bbb8-4z2dg`，
  18080 资产 `assets/index.QDAeHIUE.js`），在生产构建复验：默认可搜索
  tree-select 的过滤 input 非只读；切换关闭后开关 aria-checked=false 且
  input 变为只读；`tree` 的可搜索开关仍存在，`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-86-tree-multi-search-k8s.png`。

## 第 94 轮（Form Studio 覆盖画布前的确认保护）

- 新增 `confirmCanvasReplacement(message, title, confirmButtonText, apply)`：
  空画布直接执行；已有字段时用 `ElMessageBox.confirm()` 显示将被替换的字段数，
  取消保留当前画布，确认后才应用，取消时不会产生未处理的 Promise 拒绝。
- `handleImportFile` 在解析并校验 JSON 之后通过 `applyImport` 闭包替换
  formName/formDescription/libraryForm/components；`loadFromLibrary` 通过
  `applyLibraryForm` 闭包应用库表单，确认框展示目标表单名与替换字段数；
  两个入口都保证确认之前不改动现有文档或表单身份。
- `test-workflow-form-schema.mjs` 新增 `confirmCanvasReplacement` 的源码契约、
  空列表跳过、确认按钮、取消/确认分支及 import/library 调用文案断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.97s）通过。无头 Chrome：9 字段画布导入时提示将替换 9 个
  字段，取消保持原画布，确认后替换为 1 个导入字段并重置 formCode；从表单库
  载入提示替换 1 个字段，取消保留导入文档，确认后载入库表单身份；两路均
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-85-replace-confirm.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-69fb69687-66r2h`，
  18080 资产 `assets/index.5EACnMlH.js`），在生产构建复验导入确认：9 字段
  画布取消后仍为 9 字段，确认后替换为 1 个「K8s 导入字段」；`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-85-replace-confirm-k8s.png`。

## 第 93 轮（Form Studio 字段 Key 重命名保留已填写值）

- 在 `workflowFormSchema.mjs` 新增 `moveWorkflowFieldValue(values, previousProp, nextProp)`，
  只把已存在的旧 Key 值搬到合法、不同且非保留的新 Key，并删除旧键；拒绝无效请求且不改动模型。
- `index.vue` 的字段 Key 检查器不再用 `v-model` 直接改 `prop`：改用显式 rename
  session（`beginFieldPropEdit`/`renameFieldProp`/`finishFieldPropEdit`），
  合法改名时迁移 `canvasModel` 的值并更新 `lastProp`；空 Key 保留最后有效值，
  重复/非法 Key 不迁值也不覆盖其它字段；失焦成功后才清 session，之后编辑取新的当前值。
  `resetCanvasModel` 和删除字段同步清理 rename session。
- 修复过程中浏览器 smoke 暴露出 `moveWorkflowFieldValue` 漏引入（`ReferenceError`）；
  已补齐 builder import，并增加源码契约断言防止再漏。`test-workflow-form-schema.mjs`
  新增 helper 数组值迁移、missing/same 不变、session 守卫、模板事件与清理断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.76s）通过；无头 Chrome 将「姓名」`field_1` 的原值设为
  ALICE → 改 Key `name` 后值迁到 `name`、旧键消失；清空 Key 时值保留且
  `aria-invalid=true`；恢复 `person_name` 值仍为 ALICE；失焦后把值改为 BOB
  再改名 `nickname` 保留 BOB；改成重复的 `field_2` 时显示重复错误、原值与
  `field_2` 的 OTHER 均不变；改到 `final_name` 后值 BOB 保留且 `nickname`
  已清理；自动保存草稿包含改名后的 Key 和值，reload 后 `final_name=BOB`
  原样显示；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-84-field-key-migration.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-875ddb8cf-bfpzq`，18080
  `assets/index.BZHemR-T.js`），生产构建 DOM-only 复验：输入 ALICE 后把
  `field_1` 改名 `name` 值仍为 ALICE 且旧键消失；空 Key 保留值并提示
  「字段 Key 不能为空」；恢复 `person_name` 再撞重复 `field_2` 显示重复错误
  且不覆盖另一字段，改到 `final_name` 后自动保存并刷新恢复
  `final_name=ALICE`。`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-84-field-key-migration-k8s.png`。

## 第 92 轮（Form Studio 校验失败时自动定位首个问题字段）

- 新增 `focusInvalidField(field)`：校验失败时先修改 `selectedId`，在 `nextTick`
  后按稳定 `data-field-id` 找到字段卡，调用 `focus({ preventScroll: true })` 并将
  它 `scrollIntoView({ block: 'center', behavior: 'smooth' })` 滚到视口中央。
- `validateFieldConfig()` 的树 JSON、字段 Key、约束、选项四类失败分支统一调用
  该函数；从此长表单预览或存入表单库被拦截时，检查器会直接切到首个问题字段，
  不再只弹 Toast 名称让用户手工查找。字段卡模板新增 `data-field-id`，并引入
  `nextTick`。
- `test-workflow-form-schema.mjs` 新增 focus helper 选择/聚焦/滚动契约，
  并断言四类校验分支都调用 `focusInvalidField`、字段卡暴露稳定 ID。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.78s）通过；无头 Chrome 将最后字段「备注」的 Key 清空后，
  点击预览：预览未打开，`selected` 与 `document.activeElement` 都切换到该字段，
  `aria-current=true`、卡片滚入视口，Toast `字段“备注”：字段 Key 不能为空`。
  修正后预览恢复；清空「到访部门」选项再点「存入表单库」后也自动选中该字段、
  显示选项警告并让弹窗不打开；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-83-invalid-field-focus.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5b894bf7cf-swgrg`，18080 资产
  `assets/index.B28FTiBN.js`），在 K8s 生产构建上用纯 DOM 操作复验：把最后
  字段「备注」的 Key 清空后点预览，字段卡成为 `activeElement`、`aria-current=true`、
  被滚入视口且预览被阻断；修正后预览恢复。`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-83-invalid-field-focus-k8s.png`。

## 第 91 轮（Form Studio 树节点 JSON 校验门禁）

- 发现并修复：树/级联控件的节点 JSON 输入不合法时，检查器已经显示
  `树节点 JSON 不合法`，但 `validateFieldConfig()` 没有检查 `treeJsonError`，
  点击预览/存入表单库仍会使用上一次有效的旧 `field.options` 静默通过。
- `validateFieldConfig()` 现在最先检查 `treeJsonError`，按
  `字段“<当前字段>”：<错误>` 弹出警告并返回 false；预览、提交校验及
  表单库入口（共用此校验）都会在未校正前被阻断。
- `test-workflow-form-schema.mjs` 增加该门禁的源码契约：校验入口检查
  `treeJsonError`、警告包含错误文本、返回 false；树节点 textarea 通过
  `@change="applyTreeJsonDraft"` 同步，错误在 `role="status"` 提示中可见。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 59 类 palette 中添加树形选择（9→10 字段），
  把节点 JSON 改为 `{"bad":true}` 后检查器提示 `树节点 JSON 不合法：节点数据必须是数组`；
  点击预览未打开，Toast 为 `字段“树形选择”：树节点 JSON 不合法：节点数据必须是数组`；
  改为含「节点甲/节点乙/子节点」的合法 JSON 后错误清零，`options` 更新，预览重新打开，
  选择 `a` 后渲染「节点甲」；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-91-tree-json-guard.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-6d58df897-kn5pp`，18080 引用
  `assets/index.Kb_C-qXj.js`），在生产构建复验非法 JSON 阻断预览、Toast 带字段名、
  修正 JSON 后草稿/选项更新并重新打开预览；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-91-tree-json-guard-k8s.png`。

## 第 90 轮（Form Studio 组件库扩展至 59 类）

- 按用户“还要更多组件，许愿式”再添 8 类高级控件：`mention` 提及输入、
  `number-range` 数值范围、`time-select-range` 时间选择范围、`radio-card`
  卡片单选、`checkbox-card` 卡片多选、`tree-check` 树形复选、`signature`
  手写签名、`image` 图片选择；palette 共 **59 类**。
- `workflowFormSchema.mjs`：数组类型加入 number-range/time-select-range/
  checkbox-card/tree-check，选项类型加入 mention/radio-card/checkbox-card，
  文本校验加入 mention，数值约束加入 number-range；范围控件校验成对完整性与
  顺序（数值 start≤end、时间 start≤end），并复用 min/max 边界校验。
- `FieldControl.vue` 新增 8 个分支与 57 个 `v-bind="controlAttrs"` 无障碍绑定：
  el-mention 选项、el-input-number 双输入、el-time-select 双输入、卡片单选/
  多选、el-tree 树形复选、pointer 事件 Canvas 手写签名与 data URL 图片本地
  预览；签名 setPointerCapture 有 try/catch，图片不会上传服务器。新增样式类
  studio-card-options / studio-tree-check / studio-number-range /
  studio-time-select-range / studio-signature / studio-image-field。
- `buildLibrarySchema` 补齐 time-select-range 的 start/end/step 与 image 的 accept。
  `test-workflow-form-schema.mjs` 更新为 59 类，新增 8 类默认值、选项/约束/
  完整性校验、DOM 分支和 controlAttrs≥57 源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（7.08s）通过；无头 Chrome 59 类 palette，点击 8 个新组件
  （9→17 字段），验证 @ 提及建议、范围双值、时间段 09:00-11:30、卡片单选/多选、
  两级树 2 个勾选、PointerEvent 手写签名 PNG（8238 字符）、本地图片 data URL
  预览（166 字符）与提交预览；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-90-widgets59.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-fd7c4b4c5-znzpd`），18080 加载
  `assets/index.DYjD5Rvb.js`；生产构建复验 59 类 palette、点击添加 8 个新组件、
  8 个 DOM 分支渲染与预览 15 个字段全部通过，`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-90-widgets59-k8s.png`。

## 第 89 轮（Form Studio 组件库扩展至 51 类）

- 按用户 “还要更多组件 / 最少50个” 追加 16 类：`email` 邮箱、`url` 网址、
  `tel` 电话、`search` 搜索、`radio-button` 按钮单选、`checkbox-button`
  按钮多选、`tree-multi` 树形多选、`cascader-multi` 级联多选、`input-tag`
  标签输入、`week` 周选择、`yearrange` 年份范围、`time-select` 时间选择、
  `amount` 金额、`percent` 百分比、`dates` 多日期、`select-v2` 虚拟化下拉。
  加上此前 35 类，palette 共 **51 类**。
- `workflowFormSchema.mjs` 的 ARRAY_TYPES/OPTION_TYPES/REQUIRED_OPTION_TYPES、
  文本输入校验（含 email/url/tel/search）、数值范围校验（含 amount/percent）
  同步扩展；数组默认值为 `[]`，amount/percent 默认 0。检查器的占位、选项、
  文本/数值约束、范围与结束占位条件一并覆盖新类型。
- `FieldControl.vue` 增加 16 个控件分支（email/url/tel/search 的语义
  input type、按钮单选/多选、tree-select 多选、cascader 多选、input-tag、
  week/yearrange/dates、time-select、amount/percent、select-v2）；共享
  aria 属性 `controlAttrs` 分支数达到 47。修复 cascader-multi：
  曾经错误地把 `multiple` 写在 el-cascader 顶层，现改为
  `:props="{ multiple: true, emitPath: false }"`，用叶子值数组存储，
  才能正确显示已选 tag 并随预览/提交往返。
- `test-workflow-form-schema.mjs` 扩至 51 类契约：16 类默认值/规范化、
  语义 input type、选项校验、boundary validation、47 个 controlAttrs、
  emitPath:false 源码断言，全部通过；`test:route-permissions` 19 条。
- 验证：`npm run build` 7.17s；无头 Chrome 实测 palette=51、点击添加
  16 个组件（9→25）、填值后语义输入类型/DOM/预览/提交数据（邮箱、电话、
  标签、周 `2026w51`、时间 `09:30`、金额 `123.45` 等）全部通过，
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-83-widgets51.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5cdbd976c9-tgm9l`，18080
  asset `index.XH_S7kSD.js`），K8s 生产构建复验 palette=51、点击添加 16 个
  组件（9→25）、16 类 DOM 分支与 23 个预览字段标签全部通过；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-83-widgets51-k8s.png`。

## 第 88 轮（Form Studio 组件库扩展至 35 类）

- 新增 6 类组件并接入类型图标/名称、三组 palette、模板、检查器、画布和预览：
  `password` 密码输入（type=password + show-password，autocomplete=new-password）、
  `multiselect` 多选下拉、`year` 年份选择、`monthrange` 月份范围、
  `segmented` 分段选择、`sliderrange` 区间滑块。
- `workflowFormSchema.mjs` 的数组默认值、选项校验、选项/文本/数值约束类型
  同步扩展；`defaultWorkflowFieldValue(field)` 对 sliderrange 从字段 min/max
  生成 `[min, max]` 数组，其余新数组类默认为 `[]`。Form Studio 的
  defaultValue/ensureCanvasModel/buildLibrarySchema/normalizeFields 与检查器
  的占位、选项、范围、字符校验条件同步支持新类型。
- `FieldControl.vue` 六类新分支共 31 个 `v-bind="controlAttrs"`；新增组件的
  aria-label/aria-required/aria-invalid/aria-describedby 继续由共享无障碍
  属性透传。`test-workflow-form-schema.mjs` 增加 6 类默认值、校验/选项错误、
  区间滑块 min>max 约束、分支与源码契约（35 组件注释、controlAttrs>=31）。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.70s）通过；无头 Chrome 35 类 palette、点击添加 6 个新组件
  （9→15 字段）、默认值、密码遮罩/切换、多选下拉、年份/月份范围双值、分段选择
  与双滑块按钮、预览展示与提交数据全部通过；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-82-widgets35.png`。

## 第 87 轮（Form Studio 导入字段 ID 规范化与唯一化）

- `workflowFormSchema.mjs` 新增 `assignUniqueWorkflowFieldIds(fields, createId)`：
  把字符串 ID 去首尾空白，数字 ID 转为字符串，空/空白/重复/非字符串 ID 通过
  `makeFieldId()` 重新生成；如果生成值又与已用 ID 冲突，会继续重试。
- Form Studio 的 `normalizeFields()` 不再直接信任 `raw.id || makeFieldId()`，
  在完成全部字段规范化后调用该 helper；`syncPropSerial()` 也先确认 ID 是字符串，
  避免导入数字 ID 时 `startsWith` 抛错。
- 这保证 vuedraggable 的 `item-key="id"`、选中态、字段错误映射和
  `canvas-help-*` / `preview-help-*` / `preview-error-*` ARIA ID 不再因为重复 ID
  而共用节点。
- 测试覆盖重复 ID、数字 ID、空白前后缀、空/缺失 ID 的规范化，以及生成值再次
  冲突时继续重试；源码契约断言 `normalizeFields()` 改用 helper、字段 serial
  扫描的类型保护以及 helper 导入。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.51s）通过；宿主机无头 Chrome 导入含 5 个字段的 JSON
  （重复 `dup`、数字 `42`、`'  padded  '`、空 ID）后，ID 全部成为唯一字符串，
  5 张字段卡/5 个标签正常渲染，辅助说明 ID 不重复；新增字段后 ID 仍唯一且预览
  的 6 个字段和辅助说明 ID 正常。`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-81-unique-field-id.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-7bb456cdc4-kvpc4`），在 18080
  生产构建纯 DOM 复验：导入同一份重复/数字/空白 ID 后，localStorage 草稿中的
  5 个字段 ID 都是唯一字符串（`dup`、`42`、`padded` 和两个生成的 `field-*`），
  5 张字段卡与 `canvas-help-*` 均不重名；新增字段后 6 个 ID 仍唯一，
  预览 6 个字段的 `preview-help-*` 也互不重复。`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-81-unique-field-id-k8s.png`。

## 第 86 轮（Form Studio 必填纯空白与空数值边界）

- `workflowFieldValidationMessage()` 对 required 的 `input` / `textarea` /
  `autocomplete` 新增 `trim()` 判断：只填空格、换行或制表符现在返回
  「请填写此项」，与必填标签的预期一致；非必填字段的纯空白值仍保持可选。
  预览与工作流开始/办理表单复用同一函数，行为自动一致。
- 数字字段的 `min` / `max` 为 `''` 时不再被 `Number('')` 当作 0；
  与 `workflowFieldConstraintError()` 一致，把空字符串视为未配置边界，
  同时忽略非有限数字，避免出现「不能小于 」这类空数值提示。
- `test-workflow-form-schema.mjs` 增加 required 空白 input、含换行 textarea、
  autocomplete 断言，以及可选空白仍通过的回归断言；增加空/非数字 min/max 忽略、
  合法 0 边界仍生效的断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（5.81s）通过；无头 Chrome 实测在预览对话框填写 3 个空格，
  提交后「姓名」出现 `请填写此项`、`aria-invalid=true` 且错误 ID 通过
  `aria-describedby` 关联；改为真实姓名后错误清除。另导入/配置空字符串数字边界，
  -2 不再产生空边界错误；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-80-whitespace-required.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-df6fd79c9-lzbmx`），在 18080
  生产构建用纯 DOM 复验：空格「姓名」提交后错误文本、`aria-invalid` 和描述关联正确，
  改为真实姓名后错误清除；导入 `min:'' / max:''` 的数字字段并在同一事件周期内提交 -2，
  不再出现空边界提示并进入「表单数据预览」；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-80-whitespace-required-k8s.png`。

## 第 85 轮（Form Studio 禁用字段不再被选项配置校验拦截）

- `workflowFieldOptionError()` 现在对 disabled 字段直接返回空字符串。此前一个
  已禁用但保留了空选项的下拉选择/单选/多选/穿梭框，仍会让字段卡显示「选项有误」，
  导致预览和存入表单库被拦截，与“禁用字段不参与必填和约束校验”的规则不一致。
- `normalizeFields()` 仍会规范化并保留选项；字段 Key 合法性仍检查，只有可填写的
  选项内容约束在禁用时跳过。重新启用该字段会立即恢复选项校验。
- `test-workflow-form-schema.mjs` 增加断言：禁用的空选项 select 与含空名称选项的
  radio 均不报选项配置错误，启用的同类字段仍返回「至少添加一个选项」。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build`（6.80s）通过。无头 Chrome 实测：添加下拉选择并删光选项，出现
  「选项有误」并阻止预览；切换「禁用字段」后错误徽标/错误文本消失，预览可以打开；
  重新启用后错误恢复、预览再次被阻止；再次禁用后「存入表单库」弹窗可打开；
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-79-disabled-option.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-5d4f8c568f-b2l68`），在 18080
  生产构建以纯 DOM 复验禁用/启用后的错误清除与恢复、预览阻断与开放、存入表单库
  弹窗开放；`browserErrors=0`、`badResponses=0`。截图：
  `screenshots/form-studio-79-disabled-option-k8s.png`。

## 第 84 轮（Form Studio 不可能满足的字段约束前置校验）

- `workflowFormSchema.mjs` 新增共享 `workflowFieldConstraintError(field)`：
  文本/多行文本/自动完成拒绝 `最小长度 > 最大长度` 与无法编译的正则；
  数字/滑块拒绝 `最小值 > 最大值`；禁用字段和结构组件不报错。
  `buildWorkflowFormRules` 的校验器优先返回约束配置错误，再检查选项配置与字段值。
- Form Studio 派生 `fieldConstraintErrors`：字段卡显示「约束有误」并进入
  `has-key-error` 状态；检查器的长度、正则和数值范围输入绑定 `aria-invalid`
  与 `aria-describedby`，错误文本带 `role="alert"`。
- `validateFieldConfig` 在关键字段 Key 之后、选项配置之前拦截约束错误；
  预览打开、预览提交和存入表单库都复用该检查。
- `test-workflow-form-schema.mjs` 增加长度倒挂、非法正则、数字/滑块范围倒挂、
  合法配置及禁用字段例外的单测，并断言动态表单规则和表单 Studio 的配置拦截。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过。无头 Chrome 实测：姓名最小长度 3、最大长度 2 时显示
  「约束有误」与 `role=alert` 错误文本、3 个相关输入 `aria-invalid=true`、
  预览被阻止；修正为 4/8 后错误消失且预览可打开。正则 `[` 提示
  「校验正则表达式无效」并拦截预览。新增数字字段并设置 10/5 时显示
  「最小值不能大于最大值」，2 个范围输入 `aria-invalid=true`、预览被阻止；
  修正为 5/10 后恢复。禁用字段的非法正则不产生错误。
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-78-constraint-validation.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-556bd547b5-czlls`），在 18080
  生产构建上用原生 DOM 输入复验长度倒挂、非法正则与数值范围倒挂的错误显示、
  ARIA 关联和预览拦截；修正后均可打开预览，`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-78-constraint-validation-k8s.png`。

## 第 83 轮（Form Studio 选项配置合法性校验）

- `workflowFormSchema.mjs` 新增共享 `workflowFieldOptionError(field)`：
  select/radio/checkbox/transfer 至少需要一个选项；所有带 choices 的布局
  （含 tags/autocomplete）拒绝空显示名称、空值及按 `trim()` 比较的重复值。
  tags/autocomplete 支持用户自行输入，因此允许空建议列表。
- Form Studio 派生 `fieldOptionErrors`：字段卡显示「选项有误」并进入
  `has-key-error` 状态；检查器的选项输入绑定 `aria-invalid` 与
  `aria-describedby`，错误文本带 `role="alert"`。
- 把原 `validateFieldKeys` 升级为 `validateFieldConfig`，预览打开、预览提交、
  存入表单库都会先拦截结构错误；`buildWorkflowFormRules` 的校验器也优先返回
  选项配置错误，避免动态表单进入无法填写的状态。
- `test-workflow-form-schema.mjs` 增加共享选项校验单测与源码契约：空选项、
  空 label/value、重复值及 tags/autocomplete 空列表例外；还断言预览/表单库
  路径都调用配置校验。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过。无头 Chrome 实测：新增下拉选择并删掉全部选项后，
  字段徽标与 `role=alert` 错误同时出现，预览被拦截；补选项后恢复；把两个选项值
  都设为 `dup` 后显示 `选项值“dup”重复`，四个选项输入 `aria-invalid=true` 且
  `aria-describedby` 指向错误文本；修正后 `aria-invalid=false` 且可打开预览；
  空显示名称、空值分别提示；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-77-option-validation.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-68c8547d7f-mzfm2`），在 18080
  生产构建复验：空选项阻断预览、重复值显示错误并绑定 `aria-invalid` 与
  `aria-describedby`、修正后恢复预览；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-77-option-validation-k8s.png`。

## 第 82 轮（Form Studio 选项容错规范化与继承键防护）

- `workflowFormSchema.mjs` 导出共享 `normalizeWorkflowFormOptions`：过滤
  null/undefined 选项，支持标量选项转成 label/value，并保留合法对象选项的
  原有值；`normalizeField` 与 Form Studio 导入复用同一实现。
- `normalizeFields()` 改用共享规范化：选项数组含 `null` 不再因读取
  `option.label` 抛异常并导致整份 JSON 导入失败；混合数组中的合法选项仍按
  字符串 label/value 保留，全部无效时回退组件模板的默认选项。
- 导入字段类型改为检查 `Object.prototype.hasOwnProperty.call(defaults, type)`：
  `constructor`、`hasOwnProperty` 等原型链名称不会再命中模板映射，而是被跳过。
- `test-workflow-form-schema.mjs` 新增共享选项规范化、混合 null 选项、继承键
  防护和 `normalizeFields` 复用共享实现的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 真实导入含 `null`、标量选项与
  `constructor`/`hasOwnProperty` 伪类型字段的 JSON 后得到 3 个有效字段，
  选项为「有效 A / 字符串选项 / 7 / 有效 B」，坏选项字段回退默认「选项 A/B」，
  提示「已导入 3 个字段」；刷新后草稿仍保留，`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-76-option-normalization.png`。
- 已重建前端镜像并 rollout 到 kind（pod `micro-frontend-7cf67b9766-d2czg`），
  18080 加载 `assets/index.CevMVbNa.js`（3001 仍为 Vite 最新源码）；在
  18080 生产构建用 DOM/草稿存储复验同一组 null/标量选项与伪类型 JSON，
  导入 3 字段、刷新后仍保留，`browserErrors=0`、`badResponses=0`；截图：
  `screenshots/form-studio-76-option-normalization-k8s.png`。

## 第 81 轮（Form Studio 控件无障碍名称与校验状态关联）

- `FieldControl` 新增共享 `accessibleLabel`/`controlAttrs`：按字段 label 生成
  可访问名称（必填字段追加「（必填）」），向所有 25 个控件分支传递
  `aria-label`、`aria-required`、`aria-invalid`，并在有描述时关联
  `aria-describedby`；上传按钮和进度输入再拼上字段名，避免同类控件重名。
- Form Studio 画布字段的辅助说明改为 `canvas-help-${element.id}` 并绑定给
  FieldControl；预览中辅助说明与校验错误分别使用 `preview-help-*` /
  `preview-error-*`，`previewDescribedBy()` 合并当前错误 ID，
  错误出现/输入后即时清除时同步 `aria-invalid` 与 `aria-describedby`。
- 检查器补全不能从视觉 label 自动关联的可访问名称：字段名称、字段 Key、
  占位提示、辅助说明、最小/最大长度、选项名称/值、页签/步骤标题与说明、
  删除选项/页签/步骤、提示类型、数值范围、最高分等；动态项带序号。
- `test-workflow-form-schema.mjs` 新增 `aria-label`/`aria-required`/`aria-invalid`、
  `aria-describedby`、25 分支绑定、检查器命名和帮助/错误 ID 的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`、`npm run build`
  通过；无头 Chrome 实测画布必填/非必填字段的可访问名称与 `aria-required`、
  辅助说明文本 ID 解析正确；预览提交空表单后 `来访事由` 控件的
  `aria-invalid=true`、描述同时包含 preview-help 与 preview-error，错误文本
  `请填写此项` 可从 ID 读取；输入合法值后 `aria-invalid=false` 且错误 ID 消失；
  `browserErrors=0`、`badResponses=0`。截图：`screenshots/form-studio-75-aria-validation.png`。
- 已重建前端镜像并 rollout（pod `micro-frontend-8566cf7d9b-n4sjl`），在 18080
  生产构建上复验以上画布/检查器/预览 ARIA 断言，全部通过，`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-75-aria-validation-k8s.png`。

## 第 80 轮（Form Studio 清空画布后的空草稿可刷新恢复）

- `restoreFromLocal()` 不再把空 `components` 当作“没有草稿”：只有
  `components` 不是数组，或非空数组全部无法归一化时才回退示例。
  用户主动清空并自动保存的 `components: []` 是合法草稿，刷新后保留
  0 字段、表单名称/描述和空画布引导，而不是重新出现 9 字段示例。
- 增加 `components` 数组校验，保留对旧草稿和损坏的非空草稿的防御；
  同时修正恢复路径中 `savedAt` 与 `resetCanvasModel` 的缩进。
- `test-workflow-form-schema.mjs` 增加空草稿契约：拒绝缺少数组的草稿、
  接受显式空数组、非空无效数据仍回退示例。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`
  （19 条）、`npm run build` 通过；无头 Chrome 实测清空并自动保存后刷新
  回到 0 字段、名称保留、空态引导可见；刷新后再点空态添加单行文本恢复
  1 字段并自动保存；注入无效非空草稿仍回退 9 字段示例；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-74-empty-draft-restored.png`。
- 已重建 kind 前端镜像并 rollout（pod `micro-frontend-59f9fb68cc-2fwpz`），
  在 18080 的生产构建上复验：清空草稿刷新后仍为 0 字段并显示空态；
  从空态点击新增单行文本恢复 1 字段并自动保存；无效非空草稿仍回退示例；
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-74-empty-draft-restored-k8s.png`。

## 第 79 轮（Form Studio 弹窗快捷键隔离与 pagehide 草稿刷写）

- `handleStudioShortcut` 入口新增 `isBlockingOverlayOpen()`：用
  `getClientRects().length > 0` 判断 Element Plus 的 `.el-overlay` 是否仍可见，
  避免关闭动画期间残留 overlay 节点的误判。预览/导入等弹窗打开时，全局的
  Undo/Redo、复制、删除、保存快捷键不会操作背后的画布，关闭弹窗后恢复。
- 新增同步 `flushPendingAutoSave()`：600ms 防抖保存尚未触发时，在
  `pagehide` 和组件卸载前清除计时器并立刻写入 localStorage，刷新或关闭标签页
  不再丢失最后一个输入值；卸载时移除 `pagehide` 监听器。计时器回调先清空
  `autoSaveTimer` 引用，保证 flush 与自动保存不会重复写入。
- `test-workflow-form-schema.mjs` 增加 overlay 可见性实现、快捷键守卫位置、
  pagehide 挂载/卸载与 flush 代码路径的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 实测：预览弹窗打开时按 Ctrl/⌘+Z 后
  `MODAL_BEFORE` 与历史 `2/2` 保持不变，关闭弹窗后撤销/重做恢复生效；
  `RELOAD_SAVED`（等待 450ms 保存）之后改为 `RELOAD_FLUSH` 并立刻 `location.reload()`，
  刷新后仍读到 `RELOAD_FLUSH`；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-73-shortcuts-draft-flush.png`。
- kind 生产构建复验：重建并 rollout
  `micro-platform/frontend:k8s-local`（pod `micro-frontend-7bc6b77dc9-vq75c`），
  经 18080 实测弹窗打开 Ctrl/⌘+Z 保持 `MODAL_BEFORE` / `2/2`、关闭后撤销重做
  正常、输入 `K8S_RELOAD_FLUSH` 后立即 reload 仍恢复该值；`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-73-shortcuts-draft-flush-k8s.png`。

## 第 78 轮（Form Studio 撤销/重做恢复画布输入值）

- `snapshotDraft()` 现在把 `canvasModel` 纳入历史快照，并为画布值的变化
  注册防抖的历史记录监听；撤销/重做不再只回滚字段与表单身份，也能恢复
  用户输入、选项值、日期范围等设计器值。
- `restoreHistory()` 恢复历史快照时改调 `resetCanvasModel(state.canvasModel)`，
  先清掉当前画布值再按快照字段重建，避免“字段回滚了，输入仍是新值”或
  新文档残留旧 Key。
- 删除带值字段时同步清理 `canvasModel[removed.prop]`，避免草稿/预览模型
  积累孤立 Key；撤销删除时会用历史快照把字段和值一并恢复。
- `test-workflow-form-schema.mjs` 增加历史快照包含画布值、恢复历史使用
  `resetCanvasModel`、画布值变化触发历史记录、删除字段清理孤立值的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 实测输入 BEFORE_UNDO → AFTER_CHANGE 后
  撤销恢复 BEFORE_UNDO、重做恢复 AFTER_CHANGE；删除「姓名」字段后
  `field_1` 的 canvasModel 键消失，撤销恢复 9 字段与该值，再次重做/撤销
  保持一致；`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-72-history-value.png`。
- 已重建镜像并 rollout `micro-frontend`，在 K8s 18080 的生产构建上复验同一链路：
  撤销恢复 BEFORE_UNDO、重做恢复 AFTER_CHANGE；删除「姓名」后 8 字段且
  localStorage 草稿不再包含 `field_1`；撤销后 9 字段、值 AFTER_CHANGE、历史
  3/4，并等草稿恢复到 9 字段；重做/再撤销一致，清理后回到 9 字段。
  `browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-72-history-value-k8s.png`。

## 第 77 轮（Form Studio 文档切换状态隔离、草稿值恢复与禁用字段校验）

- 新增 `resetCanvasModel(rawValues)`：先清空 `canvasModel`，按待载入文档的
  `prop` 恢复保存过的值，再用 `ensureCanvasModel()` 补齐新文档的默认值。
  `loadSample`、`handleImportFile`、`loadFromLibrary`、`clearCanvas` 统一调用，
  修复新文档继续使用旧文档 `field_1` 等相同 Key 时预览/草稿带出旧值的问题。
- 示例与 JSON 导入现在同时恢复默认表单名/描述，并把 `libraryForm` 重置为
  `formCode: '' / formType: 1 / publish: true`，避免在旧表单身份下保存时
  误覆盖表单库记录；从表单库载入仍使用被载入表单的身份。
- 草稿新增 `canvasModel` 持久化：`saveDraft` 写入当前画布值，`restoreFromLocal`
  将其恢复，`watch(canvasModel, scheduleAutoSave, { deep: true })` 让设计器
  中输入/选择的值也自动保存，刷新后不再退回默认值。
- 禁用字段不再能制造“必填但不可编辑”的死锁：共享
  `workflowFieldValidationMessage` 与 `buildWorkflowFormRules` 跳过 disabled
  字段，`normalizeField`/`normalizeFields` 清除 disabled 字段的 required；
  检查器的必填开关在禁用时不可操作并提示「禁用字段不参与必填校验」，切换
  禁用时 `onDisabledChange` 立即清除 required。
- `test-workflow-form-schema.mjs` 更新原 disabled 必填断言并新增 normalize
  清 required、disabled 不生成规则，以及 `resetCanvasModel`、草稿存取、
  `watch(canvasModel, ...)`、必填开关绑定与各文档切换路径的源码契约。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 实测将样例的 `field_1`/formCode 改脏后
  导入含同名 `field_1` 的 JSON，旧值、旧表单身份均被清空；输入值写入草稿并
  刷新恢复；点击禁用开关后 required 清除、必填开关禁用；强制 required=true
  的空值禁用字段仍可打开预览并提交，`browserErrors=0`、`badResponses=0`。
  截图：`screenshots/form-studio-71-document-reset.png`。
- kind 生产构建（18080）复验通过：导入文档后字段数、标题/说明与空值正确，
  写入 `DRAFT_TYPED_VALUE` 的草稿在刷新后恢复；禁用开关会清除 required 并
  禁用必填开关，空值禁用字段（包括导入的 `required: true, disabled: true`）
  仍可预览并提交；清理草稿后恢复 9 字段样例，`browserErrors=0`、
  `badResponses=0`。生产构建下不得读取 Vue 的 `__vueParentComponent`，表单名
  是 input 的 `value`，不能用 `innerText.includes` 断言。截图：
  `screenshots/form-studio-71-disabled-required.png`。

## 第 76 轮（Form Studio 组件库 23 → 29：自动完成、月份、时间范围、日期时间范围、进度条、步骤条）

- 组件库由 23 类扩展到 29 类：新增自动完成（`autocomplete`）、月份选择（`month`）、
  时间范围（`timerange`）、日期时间范围（`datetimerange`）、进度条（`progress`）、
  步骤条（`steps`）。组件库搜索、点击/拖入画布、检查器、复制、撤销/重做、
  草稿和导入导出均沿用现有机制。
- 自动完成复用了选项编辑器，输入时由 `fetch-suggestions` 按选项过滤并支持选中
  建议；月份使用 `YYYY-MM`，时间范围使用 `HH:mm:ss`、日期时间范围使用
  `YYYY-MM-DD HH:mm:ss`，范围值统一为数组并纳入默认值、画布模型和必需校验。
  进度条提供 0–100 的数值输入与进度显示；步骤条为结构字段，可增删步骤、编辑
  标题/说明并设置当前步骤。
- `FieldControl.vue` 的两套页面（设计器与预览/工作流）新增六个分支；
  `workflowFormSchema.mjs` 将 `steps` 标为结构字段、将两个范围类型标为数组，
  并让自动完成复用文本长度/正则校验。
- `test-workflow-form-schema.mjs` 扩展 29 类契约：新类型默认值、自动完成文本
  校验、范围必填、步骤条跳过规则与源码分支断言。
- 验证：`npm run test:workflow-forms`、`npm run test:route-permissions`（19 条）、
  `npm run build` 通过；无头 Chrome 从组件库逐个点击新增 6 类（9→15 字段），
  自动完成显示选项并实测建议列表 `选项 A`/`选项 B` 与选中 `选项 B`，月份、
  两个范围、进度条 42%、步骤条三步均正确渲染；预览与预览提交包含全部新值，
  `browserErrors=0`、`badResponses=0`。截图：
  `screenshots/form-studio-29-widgets.png`。
- kind 生产构建（18080）复验通过：29 个组件库项、9→15 字段、六类 DOM 分支、
  自动完成建议 `选项 A`/`选项 B` 及选中 `选项 B`、步骤条三个标题均正常；
  `browserErrors=0`、`badResponses=0`，结束后清理草稿恢复 9 字段。截图：
  `screenshots/form-studio-29-widgets-k8s.png`。生产 bundle 不暴露 Vue
  `__vueParentComponent`，因此 K8s 复验采用纯 DOM 断言，不依赖开发态内部对象。
- 修复 `.gitignore` 的 `build/` 规则误忽略 Form Studio 源码目录的问题，增加
  `!mp-vue/src/views/tool/build/` 例外，使新增的 `FieldControl.vue` 可被 Git
  追踪（构建产物 `dist/` 等仍正常忽略）。

## 第 75 轮（工作流动态表单补统一校验）

- `workflowFormSchema.mjs` 新增 `isEmptyWorkflowFieldValue`、
  `workflowFieldValidationMessage`、`buildWorkflowFormRules`，与 Form Studio
  预览共享必填、文本长度、正则、数字范围的中文提示；规则内自带 `required`，
  避免 Element Plus 追加英文默认提示。
- `start-process` 的统一规则对象由 `buildWorkflowFormRules(fields)` 初始化，
  移除每项重复的 `:rules`，保留已有的 `dynamicFormRef` 提交前校验。
- `task` 的完成任务弹窗新增 `completeFormRef` / `completeFormRules`，加载任务
  表单后生成规则，`submitComplete` 先 `validate` 再合并变量提交；修复弹窗
  `:model` 仍指向 `completeForm` 而非实际存值的 `completeForm.formValues`
  导致校验始终读取空值的问题。
- Form Studio 的 `getPreviewValidationMessage` 改为调用共享
  `workflowFieldValidationMessage`，设计器预览和工作流消费同一套规则。
- `test-workflow-form-schema.mjs` 增加必填、空数组、minLength/maxLength、正则、
  自定义格式提示、非法正则、数字 min/max、0 通过必填、switch false 非空、
  disabled 校验、结构字段跳过、rules 生成与 start/task 接线断言。
- 验证：`test:workflow-forms`、`test:route-permissions`（19 条）、`npm run build`
  通过；无头 Chrome 实测启动/任务表单的必填、minLength、pattern、maxLength
  提示依次正确出现，合法摘要能通过 `validate()` 并清除错误，`browserErrors=0`、
  `badResponses=0`；测试后删除临时表单定义/绑定并恢复任务原处理人。

## 第 74 轮（工作流启动/任务表单消费 Form Studio Schema）

- 新增共享契约模块 `mp-vue/src/utils/workflowFormSchema.mjs`：兼容后端
  `formContent` 信封、Form Studio 的 `{ fields }` 对象和旧版字段数组，统一
  `name/prop`、选项 JSON 字符串与默认值（勾选/标签/穿梭/上传/日期范围为 `[]`，
  开关为 `false`）。
- `start-process` 改读 `res.data.formContent ?? res.data.formSchema`，移除原先
  只支持 7 种字段的内联分支，改为渲染共享 `FieldControl`，因此 Form Studio 的
  23 类组件在启动表单中都能显示，且动态模型按字段初始化为默认值。
- `task` 修复任务表单绝对 URL（`${taskKey}` 前多余反斜杠导致请求字面量 key）、
  拒绝 `{fields}` 对象数组、忽略 `completeForm.formValues` 三个问题：现在统一
  走 `normalizeWorkflowFormFields`、`FieldControl`、按字段默认值初始化，并在
  `submitComplete` 把表单字段合并进流程变量；同时兼容 `/task/todo` 与
  `/task/done` 实际返回的 `List`（和旧页面的 `{records,total}`）两种 shape。
- 新增 `mp-vue/scripts/test-workflow-form-schema.mjs` 与
  `npm run test:workflow-forms`，并在 `scripts/ci-local.sh` 的前端门禁中执行；
  覆盖旧/新 schema、选项/默认值、start/task 均接入 FieldControl、任务 URL 与
  提交合并。
- 验证：`npm --prefix mp-vue run build`、`test:route-permissions`（19 条）、
  `test:workflow-forms` 通过；临时插入表单定义/启动+任务绑定并把既有任务临时
  指派给 admin，无头 Chrome 实测启动对话框与完成对话框均渲染 10 个字段（含
  switch、rate、color、upload、transfer、daterange 等控件），摘要输入能更新
  `dynamicFormData`/`completeForm.formValues`，`browserErrors=0`、
  `badResponses=0`；验证后删除临时绑定、恢复任务原处理人；未改后端测试基线。
- 说明：现有启动/任务页仍未对动态字段做必填/格式强制校验（只保留原有校验框架，
  动态规则为空），后续可补 `async-validator` 规则与提交前拦截。

## 第 73 轮（Form Studio 组件库再扩展：日期范围、颜色、标签、穿梭框、文件上传）

- 组件库由 18 类扩展到 23 类：新增日期范围（`daterange`）、颜色选择（`color`）、
  标签输入（`tags`）、穿梭框（`transfer`）和本地文件上传（`upload`）。新增组件
  都能从组件库搜索、点击或拖入画布，复制、撤销/重做、草稿自动保存。
- 日期范围支持开始/结束占位提示；颜色选择带透明度；标签输入支持 `allow-create`
  自由创建和建议选项；穿梭框复用选项编辑；文件上传支持单文件和 accept 扩展开关。
  所有新组件都接入 `defaultValue`、`ensureCanvasModel`、`normalizeFields`（导入
  JSON 恢复）、`buildLibrarySchema` 导出与预览提交。
- 验证：`npm --prefix mp-vue run build` 通过、路由权限契约 19 条通过；旧 18 组件
  冒烟更新到 23 个 palette 卡片后全部通过；新增五组件冒烟通过（样本 9 字段加 5 类后共 14
  字段、日期范围输入、颜色板、标签、穿梭框左右面板、上传 DataTransfer 文件同步、
  预览确认包含全部值），`browserErrors=0`、
  `badResponses=0`。
- 已重新打包并校验发布包；kind 前端镜像重建并 rollout 后，网关
  `http://127.0.0.1:18080` 加载 `assets/index.eesWZ9bJ.js`，DOM 级五组件冒烟
  （组件库点击新增、5 类组件渲染、预览出现全部字段）通过且无控制台错误；
  宿主机 3001、K8s 18080、API 健康均 200。
  截图：`screenshots/form-studio-23-widgets.png`（文件上传检查器与 14 字段画布）。

## 第 72 轮（Form Studio 保留字段 Key 防护）

- 字段 Key 校验新增保留名称拦截：`__proto__`、`constructor`、`hasOwnProperty`、
  `toString` 等 JavaScript 原型链名称不能再作为字段 Key。此前这些 Key 能通过
  格式校验，但会与预览模型 `previewModel[field.prop]`、错误对象
  `previewErrors[field.prop]` 的原型属性冲突，导致预览值不可枚举或错误状态异常。
- 保留名称走同一实时校验：检查器显示红色提示、字段卡片显示「Key 有误」徽标、
  `aria-invalid=true`，预览前被 `validateFieldKeys()` 拦截并给出明确消息。
- 验证：`npm --prefix mp-vue run build` 通过、路由权限契约 19 条通过；原有 11 项
  校验冒烟全部通过；新增无头浏览器保留 Key 冒烟（`__proto__`、`constructor`、
  `hasOwnProperty`、`toString` 全部实时报错并阻止预览，恢复合法 Key 后错误清除
  且预览恢复）通过；`browserErrors=0`、`badResponses=0`。
- 已重新打包并校验发布包；kind 前端镜像已重建并 rollout，宿主机 3001 与 K8s
  网关 18080 加载同一 `index.7fS4BYTt.js`，两处保留 Key 冒烟通过，API 健康均 200。

## 第 71 轮（Form Studio 文本/数字校验规则）

- 单行/多行文本字段新增最小长度、最大长度、正则表达式和格式提示配置；
  检查器增加「文本校验」区块，输入框覆盖原有占位/必填设置。
- 预览不再只检查必填：依次校验长度与正则，失败时显示字段级、`role="alert"`
  的可读错误信息，并在输入变化时立即清除该字段错误；非法正则不会抛异常，
  而是显示「校验正则表达式无效」。
- 数字字段增加范围校验兜底（数值组件本身已按 min/max 钳制输入）；存入表单库的
  schema 会保留 minLength/maxLength/pattern/patternMessage。
- 验证：`npm --prefix mp-vue run build` 通过、路由权限契约 19 条通过。新增
  无头浏览器校验冒烟共 11 项通过：文本长度上下限、自定义正则、非法正则、
  输入即清错、合法文本进入结果弹窗、数字输入钳制、越界断言及合法数字预览；
  `browserErrors=0`、`badResponses=0`。
- 复测修正点：ElInputNumber 会在 watcher 中把越界值钳回；越界自定义校验
  通过直接调用校验函数验证，避免与组件钳制竞态。
- 发布包已重新打包并校验通过；`micro-frontend` 镜像重建、kind rollout
  成功（`index.AJfLsyGe.js`），宿主机 3001 与 K8s 网关 18080 的校验冒烟
  均通过，`browserErrors=0`、`badResponses=0`，两处 API 健康均 200。
  生产构建不暴露 Vue 开发态 `__vueParentComponent`，故 K8s 冒烟只做
  用户可见 UI 流程；越界 state 的防御式校验在宿主机开发构建冒烟覆盖。

## 第 70 轮（Form Studio 组件库扩展：树、级联、滑块、评分、时间与页签）

- 组件库由 10 类扩展为 18 类：新增树形选择、级联选择、滑块、评分、时间选择、
  日期时间选择、标签页和提示说明；同步补齐调色板分组与图标。
- 树形/级联共用层级节点 JSON 配置，支持实时校验（空数组、非法 JSON 会提示
  并拒绝应用）与默认示例，树形支持筛选；标签页支持增删、标题与内容编辑，
  检查器保留至少一个页签；提示说明支持 info/success/warning 三种语气。
- 表单库 schema、默认值、校验和预览链路已接入新组件；页签在预览中可切换，
  树形选择支持筛选并正确显示选中值。
- 验证：`npm --prefix mp-vue run build` 通过；旧 Form Studio 冒烟（18 组件库、
  搜索、撤销重做、键盘可达性）通过；新增组件冒烟通过（8 类组件渲染、树 JSON
  校验/应用、标签页编辑和预览切换、提示说明渲染），`browserErrors=0`、
  `badResponses=0`。截图：`screenshots/form-studio-rich-library.png`。
- 路由权限契约仍为 19 条通过；`scripts/package.sh --skip-build v0.15.0` 与
  `scripts/verify-package.sh` 验证通过；kind 的 `micro-frontend` 镜像已重建并
  rollout，宿主机 3001 与 K8s 网关 18080 都返回 200，且加载相同的新
  `index.DXHIP0E5.js` bundle。

## 第 69 轮（Form Studio 字段 Key 实时校验与预览拦截）

- 字段 Key 增加实时校验：空值、非法格式（必须以字母或下划线开头）和重复 Key
  会在检查器内用红色提示，字段卡片显示「Key 有误」徽标和警示边框；检查器输入框
  同步设置 `aria-invalid` / `aria-describedby`，错误提示使用 `role="status"`。
- 打开预览前会统一调用 `validateFieldKeys()`；重复、空值或非法 Key 会阻止预览并
  给出明确提示，避免 `previewModel[element.prop]` 被重复 Key 覆盖。存入表单库复用
  同一个校验 helper，不再保留两套不一致的规则。
- 验证：`npm --prefix mp-vue run build` 通过、路由权限契约 19 条通过；原有
  Form Studio 冒烟与键盘可达性冒烟全部通过；新增字段 Key 校验冒烟（重复 Key 实时
  报错并阻止预览、空值/数字开头/连字符 Key 被拒绝、修复后预览恢复）通过，
  `browserErrors=0`、`badResponses=0`。

## 第 68 轮（Form Studio 键盘可达性与快捷键边界）

- 字段卡片现在可以按 Tab 聚焦，通过 `Enter` / `Space` 选择；补充字段类型、
  当前选中状态的 `aria-label` / `aria-current`，以及键盘聚焦时的 `focus-visible`
  高亮，键盘用户可以完整完成「选字段 → 编辑属性 → 上移/复制/删除」。
- 修复快捷键作用域：文本输入框内的 `Ctrl/⌘+Z`、`Ctrl/⌘+Y` 留给浏览器原生
  文本撤销，不再抢占；`Delete/Backspace` 仅在焦点不在输入框、按钮、链接时
  删除选中字段，避免点击工具栏后误删字段。
- 保存状态改为 `role="status" aria-live="polite"`，撤销/重做按钮补充
  `aria-keyshortcuts`，辅助技术可以读到保存状态与快捷键。
- 验证：`npm --prefix mp-vue run build` 通过、路由权限契约 19 条通过；原有
  Form Studio 无头浏览器冒烟（撤销/重做、搜索、复制、保存）全部通过；新增键盘
  可达性冒烟（聚焦、Enter/Space 选择、按钮聚焦时 Backspace 不删除、输入框内
  Ctrl+Z 不被拦截）通过，`browserErrors=0`、`badResponses=0`。

## 第 67 轮（Form Studio 编辑体验升级）

- 为 Form Studio 增加**撤销/重做历史**（最多保留 60 个快照，260ms 合并连续输入），
  工具栏按钮带当前历史位置，支持 `Ctrl/⌘+Z`、`Ctrl/⌘+Shift+Z`、`Ctrl+Y`；
  历史恢复会同步回填字段 Key 序列与 `canvasModel`，避免撤销后模型错位。
- 组件库新增实时搜索，匹配组件名称、提示与类型 key；无结果时显示明确空态，
  清空后恢复全部 10 个组件。
- 新增编辑快捷键：`Ctrl/⌘+D` 复制选中字段、`Delete/Backspace` 删除选中字段、
  `Ctrl/⌘+S` 保存草稿；在标题/输入框内编辑时不会误触删除，按钮保存和草稿
  自动保存原有行为不变。
- `npm --prefix mp-vue run build` 通过；无头 Chrome 实测 10 个组件卡、搜索、
  添加后撤销/重做（按钮及键盘）、复制、删除快捷键、输入框逃逸与 Ctrl+S 保存
  草稿全部通过，`browserErrors=0`、`badResponses=0`。
- 已完成宿主机 Vite 热更新与本地 kind Kubernetes 前端镜像重建/rollout；
  网关 `http://127.0.0.1:18080` 的同等浏览器冒烟也全部通过，前端
  `micro-frontend` Deployment ready，`k8s_health=200`；发布包重新打包并校验通过。
  截图：`screenshots/form-studio-history-search.png`。

## 第 66 轮（复核并纠正当前质量基线）

- `当前质量基线` 仍写 **172 tests**，落后于第 63 轮的全量结果；本轮核对
  `/tmp/dsh-round63-full-verify.log` 后改为 `mp-common-core` 15 tests +
  `mp-system` 163 tests，合计 **178 tests**，0 failures，0 errors，0 skipped。
- 同步更新最新验证状态：Flyway 仍为 V21，前端路由权限契约覆盖 19 个受保护页面，
  宿主机与本地 kind Kubernetes（`micro-system-6b8c845db5-ncnxp`）均 health=200。
- 未完成项保持不变：列级/字段级数据权限、其他业务查询的 menuId 绑定、规则变更
  缓存与审计策略，以及工作流业务角色的默认授权策略仍需后续推进。

## 第 65 轮（密码重置和账户状态变更彻底撤销刷新令牌）

- 第 64 轮只调用 `StpUtil.logout(userId)`，旧的 refresh token 仍留在 Redis；
  用户被重新启用后旧 refresh token 可以重新换取访问令牌，密码重置后也没有撤销
  已有会话和刷新令牌。
- `AuthService` 为每个用户维护 refresh token 索引 `auth:refresh:user:{userId}`，
  创建/轮换时同步；新增 `revokeUserSessions(userId)` 删除该用户全部 refresh token
  及索引并 `StpUtil.logout(userId)`。
- 管理员重置密码、批量重置密码、个人中心修改密码、验证码找回密码成功后均撤销
  该用户已有登录态和全部 refresh token；禁用、删除用户也从只 logout 改为调用
  同一撤销入口，重新启用不会复活旧 refresh token。
- 新增/扩展真实 MySQL+Redis 回归：`AuthServicePasswordResetTest` 的成功重置用例
  验证 Redis 索引清理与 `StpUtil.logout`；`AuthWorkOrderApiTest` 的禁用/删除用例
  补充恢复启用后旧 refresh 仍失效，新增重置密码、个人改密、批量重置密码后旧
  access 401 且旧 refresh 业务 401 的覆盖。
- 验证：`mvn -B verify -DtrimStackTrace=false` **178 tests**
  （`mp-common-core` 15 + `mp-system` 163），0 failures，0 errors，0 skipped；
  BUILD SUCCESS，03:01。日志：`/tmp/dsh-round63-full-verify.log`。
- 本地上线验证：`npm --prefix mp-vue run build`、`scripts/package.sh --skip-build v0.15.0`
  与 `scripts/verify-package.sh` 通过；加密 JAR SHA-256
  `947d173395f6a04b905c9b2caf1a8800f50a8f8bc9f3894274a435f6f9dbe6ef`。宿主机新 job
  `bash-f2d79d78ed3348df` health=200；`/tmp/dsh-round63-smoke.py` 验证管理员重置密码、
  个人中心改密、批量重置密码后旧 access token 均 HTTP 401、旧 refresh token 业务 401
  且索引清空，新密码可登录，清理残留 0。Kubernetes `build-images.sh` 重建镜像并 rollout
  restart 成功，新 Pod `micro-system-6b8c845db5-ncnxp` Running，容器内 JAR SHA 与发布包
  一致，18080 health=200、前端 200。

## 第 64 轮（禁用/删除用户立即撤销会话与刷新令牌）

- 审计发现仅关闭 `sys_user.status` 或逻辑删除用户并不能让现有会话失效：
  `AuthService.refreshToken` 从 Redis 取出 userId 后直接登录，未复用
  `requireActiveUser` 检查；`SysUserServiceImpl.updateStatus` 与用户删除接口
  未调用 `StpUtil.logout`；`sys_user` 状态也未参与权限查询。
- `AuthService.refreshToken` 现在在删除一次性 refresh token 前校验用户存在且启用。
  禁用用户（状态接口或普通更新接口）及单个/批量删除用户时，以
  `StpUtil.logout(userId)` 撤销该用户所有 Sa-Token 会话。
- `SysUserMapper.xml` 的权限、角色查询与 `SysRoleMapper.selectActiveRoleIdsByUserId`
  增加 `EXISTS (SELECT 1 FROM sys_user ... status=1 AND deleted=0)` 防御条件，
  防止禁用/删除用户的旧会话再次读取权限。
- 新增集成回归 `AuthWorkOrderApiTest.disablingOrDeletingUserRevokesExistingAccessAndRefreshTokens`：
  禁用后旧 access token 返回 HTTP 401，旧 refresh 返回业务 code 401 且提示已禁用；
  恢复后重新登录，逻辑删除用户后旧 access 同样 401、旧 refresh 提示用户不存在。
- 验证：`mvn -B verify -DtrimStackTrace=false` **176 tests**
  （`mp-common-core` 15 + `mp-system` 161），0 failures，0 errors，0 skipped；
  BUILD SUCCESS，02:45。日志：`/tmp/dsh-round62-full-verify.log`，
  定向日志：`/tmp/dsh-round62-token-revocation-test2.log`。
- 前端 `npm --prefix mp-vue run build` 通过；JAR SHA-256
  `84da6d5ff8e5706ec175bac4b0dc1ca6773d9854ad80457eb0e680e253e5fb76`，
  发布包校验通过。宿主机重启后（job `bash-a32a060ef2764ec8`）health=200；
  `/tmp/dsh-round62-token-revocation-smoke.py` 用临时用户 9981 验证禁用后旧
  access HTTP 401、旧 refresh code 401（已禁用），恢复重登、删除后旧 access 401、
  旧 refresh code 401（用户不存在），清理残留 0。Kubernetes `rollout restart`
  成功，新 Pod `micro-system-5cb6666b64-tqfb4` Running，容器内 JAR SHA 与上一致，
  18080 `/api/actuator/health=200`。

## 第 63 轮（首页与岗位统计补齐 sys_user 数据范围）

- 继续审查所有对 `sys_user` 的聚合查询，发现首页与岗位统计仍可直接读取全量用户数：
  `SysIndexServiceImpl.getStatistics`（`userCount` / `activeUserCount`）、
  `getUserDistribution`（性别、状态计数）、`getDeptUserDistribution`（逐部门用户数），
  以及 `SysPostServiceImpl.getPostStats` 的 `totalUserWithPost`，均未标注
  `@DataScope`。即使角色已受 `sys_user` 行级规则约束，首页和岗位统计仍能绕过。
- 为以上四个方法增加 `@DataScope(type = "sys_user", menuId = 6301L)`。注解位于
  Service 边界；`getUserDistribution` 内部调用 `getDeptUserDistribution` 时共享
  线程内条件，控制器直接调用的 `deptDistribution` 也单独带注解。
- 新增 `AuthWorkOrderApiTest.dashboardUserStatisticsRespectUserDataScope`：临时授予
  角色 11 菜单 63141（`system:index:query`）和 6306（`system:post:query`），创建
  部门 9603 与用户 9006（男/正常）/9007（女/禁用），规则前 dashboard、
  userDistribution 和 totalUserWithPost 均为全量；插入
  `sys_user` 行规则 `user_id = 9006` 后 `userCount=1`、`activeUserCount=1`，
  性别/状态/部门分布求和与 `deptDistribution` 都为 1，岗位
  `totalUserWithPost=1`；管理员不受限，删除规则后全部恢复，finally 清理临时数据。
- 验证：`mvn -B verify -DtrimStackTrace=false` **175 tests**
  （`mp-common-core` 15 + `mp-system` 160），0 failures，0 errors，0 skipped；
  BUILD SUCCESS，03:13。完整日志：`/tmp/dsh-round61-full-verify.log`；专项日志
  `/tmp/dsh-round61-index-test.log`。
- 构建与运行时验证：`scripts/package.sh --skip-build v0.15.0` 与发布包校验通过；
  `dist` 最终 JAR 的 SHA-256 为
  `f9e0237305f27e590cb431f3893589fb501e52045d1f9296b86f89770c8df19b`。
  第一次重启时误用了上一轮留在 `dist` 的旧 JAR（target 新 hash 未先复制），烟测
  显示规则后统计仍为 3、2 等旧值；核对 dist/target hash 后执行
  `cp mp-system/target/mp-system-0.15.0-encrypted.jar dist/` 重新打包，再重启
  job `bash-6ff76c873dbc413d`（8s health=200），烟测通过。
  `/tmp/dsh-round61-stat-scope-smoke.py` 用临时角色 9970（6301/63141/6306）、
  部门 9973、用户 9971（男/正常）/9972（女/禁用）、规则 `user_id = 9971`：
  规则前 userCount=3、activeUserCount=2，性别分布各 1、状态 2/1、部门分布 1 项
  且价值 2、岗位 `totalUserWithPost=2`（全库 3 用户、2 个有部门）；规则后
  userCount=1、active=1，三项分布求和均为 1，`deptDistribution` 仅 deptId=9973
  value=1，`totalUserWithPost=1`；管理员仍为全量 3；删除规则后恢复 3；
  finally 残留 0，日志 `/tmp/dsh-round61-smoke.log`。
- 本地 Kubernetes 已用 `deploy/k8s/build-images.sh` 重建镜像、rollout
  `deployment/micro-system`，Pod `micro-system-674b9b959-qlt95` Running；
  18080 `/api/actuator/health=200`，Pod 内 JAR SHA 与 f9e0237... 一致。
  发布包校验与 `ci-local` 门禁均通过；最终 tar 由 `scripts/package.sh` 生成并经
  `verify-package.sh` 验证，哈希以本地最终文件为准。

## 第 62 轮（部门用户统计补齐 sys_user 数据范围）

- 审查发现 `SysDeptServiceImpl.getDeptStats`、`getDeptUserCount`、
  `getDeptWithChildrenUserCount` 直接对 `sys_user` 做 `selectCount`；
  只有 `system:dept:query` 权限的角色通过 `/system/dept/stats`、
  `/system/dept/user/count`、`/system/dept/user/count/with-children` 可读取全部部门
  用户数，绕过本已配置的 `sys_user` 行级数据范围。
- 为三个方法增加 `@DataScope(type = "sys_user", menuId = 6301L)`。`getDeptStats`
  在无参数或指定 `deptId` 时都进入同一个数据权限上下文；其内部调用的
  `getDeptUserCount` / `getDeptWithChildrenUserCount` 共享该条件。部门、子部门树
  查询不受 `sys_user` 表条件影响；管理员无匹配规则时仍不受限。
- 新增 `AuthWorkOrderApiTest.departmentUserCountsRespectUserDataScope`：创建根部门
  9601、子部门 9602 和用户 9004/9005（分别归属根/子部门），临时授予角色 11 菜单
  6304（`system:dept:query`）；断言规则前根部门 direct count=1、with-children=2，
  stats 的 `userCount=1`、`userCountWithChildren=2`；规则 `user_id = 9004` 生效后
  direct count=1、子部门=0、with-children=1，stats 同步缩小，无参 stats 的
  `totalUserCount=1`；管理员仍不受限；删除规则后恢复并最终清理全部测试数据。
- 验证：`mvn -B verify -DtrimStackTrace=false` **174 tests**
  （`mp-common-core` 15 + `mp-system` 159），0 failures，0 errors，0 skipped；
  BUILD SUCCESS，02:47。完整日志：`/tmp/dsh-round60-full-verify.log`；专项日志
  `/tmp/dsh-round60-dept-count-test.log`。
- 构建与运行时验证：`scripts/package.sh --skip-build v0.15.0`、发布包校验均通过；
  host 用新 JAR 重启（job `bash-82e68d7a93114104`）约 8s 后 health=200。
  `/tmp/dsh-round60-dept-scope-smoke.py` 用临时角色 9960（仅授予 6304
  `system:dept:query`）、根部门 9961、子部门 9962、用户 9963/9964 和规则
  `user_id = 9963` 验证：规则前 direct 1/1、with-children 2、stats
  `userCount=1`/`userCountWithChildren=2`、无参 `totalUserCount=3`（等于现场用户
  数）；规则后 1/0/1、stats 1/1、无参 `totalUserCount=1`；管理员仍为 1/2；
  删除规则后 with-children 恢复 2；finally 残留 0。日志
  `/tmp/dsh-round60-smoke.log`。首次断言只是因为 Integer 被 JSON 序列化成字符串，
  把脚本中的 totalUserCount 转成 int 后即通过，未改产品代码。
- 本地 Kubernetes 已用 `deploy/k8s/build-images.sh` 重建镜像并
  `rollout restart deployment/micro-system`，Pod
  `micro-system-86bb8d99f5-bgp99` Running；18080 的 `/api/actuator/health=200`，
  容器内 `/app/app/mp-system.jar` 的 SHA-256
  `bea5363eda721eb8c624389f18ac150e17fa21ae7cfa4a8cb2ad808132fe8129` 与 host
  最终 JAR 一致。

## 第 61 轮（角色用户列表与统计补齐用户数据范围）

- 审查发现 `GET /system/role/users/{roleId}` 只有 `system:role:query` 权限，
  `SysRoleServiceImpl.getRoleUsers` 直接走 `sys_user` 与 `sys_user_role` 的联表查询，
  没有用户数据范围过滤；拥有角色查询权限的普通角色因此可以读取角色下全部用户的
  username、nickname、phone、email。`getRoleStats` / `selectRolePage` 复用
  `getRoleUserCount`，其 `countUsersByRoleId` 也只统计 `sys_user_role`，同样未经过
  `sys_user` 行级规则。
- 给 `getRoleUsers`、`getRoleStats`、`getRoleUserCount`、`selectRolePage` 增加
  `@DataScope(type = "sys_user", menuId = 6301L)`；将 `selectUsersByRoleId` 和
  `countUsersByRoleId` 改成以 `sys_user` 为外层表、用
  `user_id IN (SELECT user_id FROM sys_user_role WHERE role_id = ?)` 关联，避免在原联表
  `u.user_id = ur.user_id` 上注入未限定表名的数据范围条件时出现 `user_id` 歧义。
  管理员无匹配规则时保持不受限；普通角色无规则时保持原有行为。
- 新增 `AuthWorkOrderApiTest.roleUserListHonorsUserDataScope`：临时给角色 11 授予
  `system:role:query` 菜单 6302，新增同角色用户 9002；断言规则前 role-users 列表和
  userCount 包含两个用户；插入 `user_id = 9001` 的 `sys_user` 行级规则后，列表只剩
  9001、role stats 的 userCount 为 1，管理员仍不受限；删除规则后恢复；finally 清理
  规则、临时菜单授权和临时用户。
- 验证：`mvn -B verify -DtrimStackTrace=false` **173 tests**
  （`mp-common-core` 15 + `mp-system` 158），0 failures，0 errors，0 skipped；
  BUILD SUCCESS，02:43。完整日志：`/tmp/dsh-round59-full-verify.log`。
- 追加 role list 断言后复跑完整套件：`/tmp/dsh-round59-full-verify2.log`，仍是
  **173 tests**、0 failures，BUILD SUCCESS，02:37；专项日志
  `/tmp/dsh-round59-role-users-test.log`。前端构建、`scripts/package.sh --skip-build
  v0.15.0`、`scripts/verify-package.sh`（112M）和 `scripts/ci-local.sh --skip-build`
  （6/6 含 compose 配置校验）均通过；第二次完整验证后生成的最终 JAR SHA-256
  `47e42d8415ead00249dad446cb26708480b977b99bc434029b0a99106ce925d6`。
- 运行时验证：host 用新 JAR 重启后 6s health=200、frontend=200。现场脚本
  `/tmp/dsh-round59-role-scope-smoke.py` 临时创建角色 9951（授予 6301/6302）、用户
  9951 与 9952；规则前 `/system/role/users/9951` 返回 `[9951, 9952]`、role stats
  userCount=2；插入角色 9951、菜单 6301、`sys_user` 表、`user_id = 9951` 的行级
  规则后同一 token 只返回 `[9951]`、userCount=1；管理员仍返回两个、count=2；删除
  规则后恢复两个；finally 清理全部临时行，remaining=0。日志
  `/tmp/dsh-round59-smoke.log`。
- 最终部署：第二次完整验证后重新复制 `/tmp` 构建产物对应的 JAR 到 dist 并打包，host
  用最终 JAR 重启（job `bash-622357b71e3a4d17`）8s 后 health=200、frontend=200；
  再次运行 smoke 通过（`/tmp/dsh-round59-smoke2.log`）。`deploy/k8s/build-images.sh`
  重建并载入镜像后 `rollout restart deployment/micro-system`，Pod
  `micro-system-597776fbc8-wx5qx` 就绪，18080 的 `/api/actuator/health`=200；镜像内
  `/app/app/mp-system.jar` 的 SHA-256 与最终 JAR（47e42d...）一致。第一次 K8s 请求在
  Pod 启动期短暂 504，健康后恢复 200。

## 第 60 轮（任务附件统一使用 file.upload.path）

- 审查上传路径发现 `SysTaskAttachmentServiceImpl` 仍把
  `System.getProperty("user.home") + "/micro-platform/uploads/attachments/"` 硬编码为
  上传根目录；而 `install.sh` 设置 `FILE_UPLOAD_PATH=$PREFIX/data/uploads`，`backup.sh` /
  `restore.sh` 也只覆盖 `PREFIX/data/uploads`。结果是任务附件不会进入配置的上传目录，
  既不随安装迁移，也不在备份范围内。
- 将该服务改为读取 `@Value("${file.upload.path:./uploads}")`，统一以
  `<file.upload.path>/attachments` 为根，上传、下载、删除和路径边界校验共用该根；
  保留原有的 `attachments/yyyy/MM/dd` 目录结构与 `UploadFileUtils.resolveWithin`
  路径越界保护。
- 在 `AuthWorkOrderApiTest.taskAttachmentsRequireTodoAccess` 中新增物理文件断言：
  上传后从 `sys_task_attachment.attachment_path` 拼出的文件必须真实存在于配置根目录下，
  删除附件后对应物理文件必须消失。未修复前该断言会因文件写到了 `$HOME` 下而失败。
- 验证：`mvn -B verify` **172 tests**（`mp-common-core` 15 + `mp-system` 157），
  0 failures，0 errors，0 skipped；`npm --prefix mp-vue run build` 通过；
  `scripts/verify-package.sh` 通过。加密 JAR SHA-256
  `47d3196ac914b2aac58fcc89373f92740bfdff54edf027004ed73ed0fef0d435`；
  更新本文档并重新打包后，发布包由 `scripts/verify-package.sh` 校验通过，最终 SHA-256
  以 `dist/micro-platform-v0.15.0.tar.gz` 的 `sha256sum` 为准。
  本次只修正后续上传的落盘位置，历史遗留在 `~/micro-platform/uploads/attachments` 的
  文件如需保留，应由运维手工迁移到配置根目录下的 `attachments` 目录。
- 运行时验证：host 服务重启后健康检查 200；现场创建临时待办并上传附件，确认
  `sys_task_attachment.attachment_path` 指向 `uploads/attachments/...` 的真实文件，
  下载内容一致，删除后数据库记录与物理文件均消失。另用 `FILE_UPLOAD_PATH=/tmp/dsh-round58-uploads`
  启动临时实例复测，文件确实写入配置的临时根目录且不在旧 `user.home` 路径，验证后已清理。
  kind 集群也用新 JAR 重建镜像并 rollout，`/app/app/mp-system.jar` 的 SHA-256 为
  `47d3196ac914b2aac58fcc89373f92740bfdff54edf027004ed73ed0fef0d435`，`18080` 与
  `/api/actuator/health` 均为 200。

## 第 59 轮（修复升级后 release 保留策略）

- 审查 `upgrade.sh` 的旧版本清理：原逻辑直接遍历 `releases/*`（字典序），计数包含
  当前版本后才跳过，并且只按字符串比较 `CURRENT_REAL`；当目录路径经过 symlink（例如
  macOS 的 `/var` → `/private/var`）时甚至无法识别当前目录。结果可能超过“当前 + 最近
  两个”的约定、保留最旧版本而删掉较新的回滚版本。
- 抽成 `scripts/lib/common.sh` 的 `prune_releases <prefix> <keep>`：用
  `ls -1dt` 按目录实际 mtime 从新到旧排序，用 realpath 识别当前 release，固定保留当前
  加最近 `keep-1` 个其他版本，其余才逐目录删除；不再依赖字典序，也不再对旧 current
  做不受数量限制的特殊保留。
- 新增 `scripts/test-upgrade-retention.sh`（临时 prefix 构造 5 个发布目录且包含
  `0.4.0-20251231-replay` 与 symlink 路径）：验证当前 `0.4.0` 与较新 `0.3.0`、`0.2.0`
  被保留，较旧的 `0.1.0` 与 replay 目录被清理；已接入 `scripts/ci-local.sh`。
- 验证：`bash -n`、`test-upgrade-retention.sh`、`test-upgrade-lock.py` 均通过。
  `mvn -B verify` **172 tests**（`mp-common-core` 15 + `mp-system` 157），
  0 failures，0 errors，0 skipped；`bash scripts/ci-local.sh --skip-build` 退出码 0。
  加密 JAR SHA-256 `2953ebc8a2d15de765b7fbecad7d95a06fb74ceebb0c2b2e17d83fc9c51d1ed7`，
  发布包 SHA-256 `c919541748100d736af16c0166179d432767c681abdeb17cb6347fbc7b0561ce`。

## 第 58 轮（修复 process 模式服务继承升级锁）

- 审查交付脚本发现：`upgrade.sh` 在 FD 9 上通过 `flock` 持有升级目录锁，
  `service_start_process` 以 `nohup ... &` 启动长期运行的服务时未关闭 FD 9。子进程
  （实际为 `run-jar.sh` → Java）继承锁文件描述符后，升级脚本已经退出、锁仍被服务
  进程持有，后续升级会一直报“已有升级在执行”。用隔离的临时 prefix 与 stub 服务复现：
  服务启动后父进程关闭 FD 9，新的 `flock` 仍为 BUSY；`service_start_process` 已修复为
  启动子进程时显式 `9>&-`，父 shell 在升级过程中仍保有锁。
- 新增 `scripts/test-upgrade-lock.py`（通过 `fcntl.flock`，无需系统安装 `flock` 命令）：
  持有 FD 9 启动假服务，验证父脚本锁仍被持有、父进程关闭副本后锁可立即获取；并把该
  回归接入 `scripts/ci-local.sh` 静态检查阶段（无 python3 时只告警跳过）。修复前该
  检查可复现失败，修复后 PASS。
- 验证：`bash -n` 通过；`python3 scripts/test-upgrade-lock.py` 通过；
  `mvn -B verify` **172 tests**（`mp-common-core` 15 + `mp-system` 157），
  0 failures，0 errors，0 skipped；重新生成加密 JAR。
- `bash scripts/ci-local.sh --skip-build` 退出码 0（bash 语法、升级锁回归、Compose
  配置、打包校验均通过）；加密 JAR SHA-256
  `bce01588924ac24665224ec8f53fe977b373914343e23d21ee683b87802b774a`，
  发布包 `dist/micro-platform-v0.15.0.tar.gz` SHA-256
  `28e8e8901172de7ad4a7f395e52a5649499ecc6fd53163199b98b44f41e21397`。

## 第 57 轮（本地 kind Kubernetes 部署）

- 新增 `deploy/k8s/`：kind 本地集群配置（NodePort 30080/30082 → 本机 18080/18082）、
  namespace、MySQL 8.0 StatefulSet + PVC、Redis 7 Deployment、后端 Deployment + PVC、
  Nginx 前端 Deployment/Service、kustomization、前端 Nginx 反代配置、镜像构建/集群部署脚本
  与 README。后端沿用 prod profile，并通过 `micro-platform-secrets` 注入随机数据库与 Redis
  密码；页面、API、头像与 WebSocket 均经 Nginx 转发。
- 补齐本机 Docker 镜像只含 amd64 的坑：重新从可用镜像源拉取 arm64 的 MySQL 8.0、Redis 7
  Alpine、Nginx 1.27 Alpine，并把当前代码重新构建为本地 `micro-platform/system:k8s-local`
  与 `micro-platform/frontend:k8s-local`。kind v0.33.0 的 `load docker-image` 在这台 Docker
  Desktop 上会因 `content digest ... not found` 失败，`build-images.sh` 改为显式导入
  arm64 平台到 containerd。
- 修复前端镜像中 `favicon.svg` 从工作区继承 0600 权限引起的 Nginx 403： Dockerfile 统一
  `chmod -R a+rX /usr/share/nginx/html`。无头 Chrome 经 `http://127.0.0.1:18080` 验证登录页、
  dashboard 与用户列表正常渲染，`browserErrors=0`、`badResponses=0`。
- 验证：kind 集群 v1.37.0，Pod 均 Running（MySQL/Redis/后端/前端各 1），`/actuator/health`
  经 Nginx 与 NodePort 直接访问均 200，Flyway 运行 21 个迁移且最大版本 21 成功，系统
  初始化 1 个管理员、92 个菜单；登录验证码、admin 登录和 `/auth/me` 通过。后端代码与
  原有 172 个测试基线未改；此轮只补部署资产，没有破坏性或提交流程。

## 第 56 轮（补齐 20 个控制器权限种子，修复权限无法授予）

- 将控制器中实际引用的 `system:*` 权限与 `sys_menu.permission` 求差，发现仍有 20 个权限没有
  任何迁移定义：`system:audit-log:list/query/remove/clear`；`system:file:query/upload/remove`；
  `system:form-data:list/query/audit/remove`；`system:index:query`；
  `system:message:list/query/add/withdraw/remove`；`system:notification:send`；
  `system:ws:send/broadcast`。没有权限节点时，非管理员角色无法通过角色菜单树获得这些权限；
  admin 的通配权限 `*` 掩盖了该配置缺口。
- 新增 `V21__complete_controller_permission_seeds.sql`：为 20 个权限增加 type=3 权限叶子
  （menu_id 63130–63149，parent_id=6300），`INSERT IGNORE`、不默认授予任何角色、不改变接口
  的权限判断。审计日志、文件、表单数据、消息、通知发送、WebSocket 与首页统计可开始按角色
  配置；补充权限时未虚构前端页面。
- `FlywayMigrationTest` 改断言 V21：21 个迁移、上述 20 个权限、82 个有效 `system:*` 权限
  行数，以及新叶子默认授予数为 0。
- 验证：`mvn -B verify` **172 tests**（`mp-common-core` 15 + `mp-system` 157），
  0 failures，0 errors，0 skipped；定向 `FlywayMigrationTest` 1/1 通过。
- 发布验证：加密 JAR SHA-256
  `71ed9238db7c6e03c696d1f5c3b67d31de1ba9d3be896e632ac38d96981f60f6`，发布包校验通过；
  新后端 job `bash-562c8ca6f3994a0d` 健康检查 200，前端 `/login` 200，V21 迁移成功且 live
  数据库有 20 条新权限、82 条有效 `system:*` 权限。
- 在线冒烟：临时角色 9985 无授权访问 `/system/file/list` 为 403；授予菜单 63134
  （`system:file:query`）后同 token 为 200；停用菜单立即 403，恢复后 200；撤销角色菜单后
  403；清理后临时用户/角色/角色菜单/用户角色残留 0，菜单状态恢复 1。

## 第 55 轮（个人中心资料更新按字段白名单写入，修复批量赋值）

- 审查 `/system/user/profile`：`SysProfileController.updateProfile` 直接把请求体绑定成
  `SysUser`，只清空 username/password/status，其他非空字段会进入 `updateById`。普通登录
  用户因此可以在“修改个人信息”接口提交 phone/email（绕过短信、邮箱验证码）、deptId、
  deleted 等敏感字段，且请求中的 username 会被篡改（虽被清空但操作日志仍记录原值）。
- 先新增回归测试 `AuthWorkOrderApiTest.profileUpdateOnlyWritesEditableFields`，在未修复
  代码上复现失败：提交 phone=13900008888 后数据库中该字段被写入（`expected: <null>`）。
  修复后该字段不再变化。
- `SysProfileController.updateProfile` 改为构造全新 `SysUser` 更新对象，只设置当前用户
  userId、`nickname`、`gender` 两个可编辑字段；昵称 trim 后拒绝空值和超过 50 字符，性别只
  允许 0/1；phone/email 仍必须分别走独立的验证码接口，username/password/status/deptId/
  deleted 等不出现在可写白名单中。
- 验证：`mvn -B verify` **172 tests**（`mp-common-core` 15 + `mp-system` 157），
  0 failures，0 errors，0 skipped；定向回归 1/1 通过。
- 发布验证：加密 JAR SHA-256
  `72264e6b6c2c948894d6cb8256341d6415794dd8223d24bffec4b288de012e9e`，发布包校验通过；
  新后端 job `bash-0828584e7d9c4e23` 7 秒内健康检查 200，前端 `/login` 200。真实接口验证：
  普通用户提交 nickname/gender 与 phone/email/deptId/username/password/status/deleted
  混合请求后，仅 nickname/gender 落库，其余字段全部保持原值；清理后临时用户和登录日志
  残留 0，日志无应用 ERROR。

## 第 54 轮（服务层权限兜底改为实时查询）

- 第 53 轮遗留边界：`SecurityUtil.hasPermission` / `hasAnyPermission` 仍读取登录时
  `LoginUser.permissions` 与 `roleCodes.contains("admin")` 的权限快照；待办附件、评论、标签
  等接口没有 `@SaCheckPermission`，靠服务层 `SecurityUtil` 判断“本人或管理权限”。角色或
  菜单停用后，旧会话可能继续访问他人的待办附件/评论/标签。
- `SecurityUtil.hasPermission(String)` 改为调用 `StpUtil.hasPermission(permission)` 的实时
  权限查询；未登录或无请求上下文返回 false。`hasAnyPermission(String...)` 同时改为逐项调用
  hasPermission，不再读取登录权限快照，也不再按 `roleCodes.contains("admin")` 自行绕过；
  管理员通配权限由 `StpInterfaceImpl` + Sa-Token 正常处理。
- 新增 `AuthWorkOrderApiTest.todoPermissionFallbackUsesCurrentDatabasePermissions`：以角色 11
  临时持有菜单 6311（`system:todo:query`）访问 `todoId=880099`（owner 为管理员）的待办附件
  列表，验证无授权 403、授权后 200、停用菜单后同一 token 立即 403、恢复后立即 200、移除
  角色菜单授予后立即 403，最后清理授权、恢复菜单状态并删除测试待办。
- 验证：`mvn -B verify` **171 tests**（`mp-common-core` 15 + `mp-system` 156），
  0 failures，0 errors，0 skipped；定向权限兜底回归 1/1 通过。
- 发布验证：加密 JAR SHA-256
  `01255205d745280a5383b4837d6611c856f75d00083e1253549ff2f4193579bc`，发布包校验通过；
  `bash scripts/run-jar.sh` 新后端 job `bash-0e93ea9e8a4a4746` 10 秒内健康检查 200，前端
  `/login` 200。在线验证：未授权 temp 用户待办附件列表 403；授予菜单 6311 后 200；停用
  菜单同一 token 立即 403，恢复后 200；移除角色授权后 403。清理后残留 0，菜单 6311 状态
  恢复为 1；重启后日志无应用 ERROR（仅有预期 403 WARN）。

## 第 53 轮（数据权限实时启用角色，修复登录角色快照过期）

- 第 52 轮遗留边界：`DataScopeAspect` 使用 `LoginUser.roleIds` 登录快照。停用期间登录产生的
  空快照在角色恢复后仍会命中“无角色”403；旧快照也可能保留已经停用的角色（权限查询已实时
  过滤，但数据权限仍使用旧快照）。
- `IDataScopeService` 新增 `getActiveRoleIdsByUserId(Long)`；`DataScopeServiceImpl` 注入
  `SysRoleMapper`，通过现有的 `selectActiveRoleIdsByUserId` 查询 `status=1` 且
  `deleted=0` 的当前角色；`DataScopeAspect` 改为每次查询从数据库取当前启用角色，不再
  信任登录时的 `roleIds` 快照。
- `DataScopeAspectTest`（8）新增旧快照含角色 99、当前启用角色为 10 时只查询 10 的规则，
  以及旧快照非空但当前启用角色为空时必须 403 的用例；`DataScopeServiceTest` 覆盖当前
  角色查询和 `userId=null`；`AuthWorkOrderApiTest.disabledRoleOrMenuRevokesPermissionsOnExistingSession`
  调整断言：角色停用后 403、恢复后旧 token 及停用期间登录的 token 当场恢复 200，
  无需重新登录；菜单停用/恢复仍即时生效。
- 验证：`mvn -B verify` **170 tests**（`mp-common-core` 15 + `mp-system` 155），
  0 failures，0 errors，0 skipped；定向角色快照回归、数据权限单测均通过。
- 发布验证：`npm run build` 通过；加密 JAR SHA-256
  `90be4bca41f9f0a98194d2c7d8817b1e9e14e9a325d22ea44277a82ce4e38ade`，发布包校验通过
  （112M）；
  新后端 job `bash-b2584516ffe94418` 9 秒内 `/actuator/health` 为 UP，前端 `/login` 200。
- 在线验证：临时角色 9970、用户 9971 授予菜单 3000。角色停用后旧 token 立即 403；
  停用期间重新登录得到角色快照为空的 token，角色恢复后该 token 与停用前 token 均当场
  恢复 200，无需重新登录；全新登录 200；停用菜单 3000 后立即 403，恢复后 200。
  清理后临时用户/角色/授权/菜单关联残留均为 0，角色 11 和菜单 3000 状态恢复为 1；
  重启后日志仅有预期的 403 WARN，无应用 ERROR。

## 第 52 轮（禁用角色/菜单即时失权与无角色 403）

- `SysUserMapper.selectPermissionsByUserId` 只过滤了 `sys_menu.deleted`，没有检查角色和菜单的
  启用状态，导致角色或菜单被停用后，已登录 token 仍能获得权限，重新登录才失效。本轮补上
  `sys_role` 内连接及 `r.status = 1`、`r.deleted = 0`、`m.status = 1`，权限查询与
  `selectRoleCodesByUserId`/登录时角色查询保持一致。
- 发现无角色 `@DataScope` 注入 `1 = 0` 会被 Druid Wall 以
  `sql injection violation ... part alway false condition not allow` 拦截并返回 500。
  `DataScopeAspect` 现在对已登录但无角色的请求抛出 `BusinessException(403, "当前用户没有角色，无法访问数据")`，
  由全局异常处理器返回 `code=403` 的业务响应；删除 `DataScopeContext.DENY_ALL`/
  `pushDenyAll`，并同步更新数据权限文档中的旧执行语义。
- `AuthWorkOrderApiTest.disabledRoleOrMenuRevokesPermissionsOnExistingSession` 覆盖角色停用后
  旧 token 返回 403、恢复后重新登录可用、菜单停用 403、恢复 200；权限查询未过滤
  角色状态时旧 token 仍能访问。`DataScopeAspectTest` 覆盖无角色时抛 403 且上下文清理。
- 验证：`mvn -B verify` **167 tests**（`mp-common-core` 13 + `mp-system` 154），
  0 failures，0 errors，0 skipped；定向 `DataScopeAspectTest` 6/6、权限回归 1/1 通过。
- 发布验证：加密 JAR SHA-256
  `41f007970a752018b5c6949d89da403ffd20ed5c7fd735faf2f6bbc5be1871d9`，
  发布包校验通过（112M）；新后端 job `bash-170b9cb369964fbf` 7 秒内
  `/actuator/health` 为 UP，前端 `/login` 与经 3001 的验证码接口均 200。
- 在线验证：临时角色 9970、临时用户 9971 授予菜单 3000 后，登录可查工单列表；
  停用角色后旧 token 立即被拒（HTTP 403 “没有权限执行此操作”）；停用期间重新登录、
  恢复角色后，旧会话的角色快照为空，`/data-scope` 业务响应为 HTTP 200 + code 403
  “当前用户没有角色，无法访问数据”（不是 500）；再次登录后恢复 200；停用菜单 3000
  同样即时 403，恢复后 200。清理后临时用户/角色/关联记录均为 0，角色 11 与菜单 3000
  状态均恢复为 1；重启后的日志无应用 ERROR。
- 已知边界（第 53 轮已修复）：`LoginUser.roleIds`/`roleCodes` 在登录时写入 SaSession 快照，
  停用角色后旧会话即使角色恢复，权限查询虽恢复但仍可能因角色快照为空被数据权限拒绝，
  需要重新登录。第 53 轮起 `DataScopeAspect` 改为实时读取数据库当前启用角色。

## 第 51 轮（用户导出字段白名单与数据权限表名匹配）

- 多角色审查与复现确认：`/system/user/export` 的 `selectUserList` 没有复制列表查询的
  `deptId` 条件，导致导出会包含其他部门的用户；同时 `EasyExcel.write(os, SysUser.class)`
  直接序列化实体，`@JsonProperty(WRITE_ONLY)` 只约束 JSON，表头和数据中实际写出了
  `password` 的 BCrypt 哈希、登录 IP、密码更新时间等字段。
- 修复：新增 `SysUserExportDTO` 字段白名单，`exportUser` 只映射 userId、deptId、
  username、nickname、gender、email、phone、status、loginDate、createTime 十列；
  `selectUserList` 补上 `deptId` 等值条件。导入模板及个人资料读取不受影响。
- 修复 `DataScopeServiceImpl.generateSqlWhereCondition` 的表名匹配：先 trim 再忽略大小写，
  并与 `unknown_table` 判定保持一致；`@DataScope(type = "SYS_USER")` 和首尾空白不会再
  静默丢弃规则。新增单元测试覆盖首尾空白及大写表名。
- 回归测试：`AuthWorkOrderApiTest.userExportHonorsDeptFilterAndUsesSafeColumnWhitelist`
  插入两个不同部门用户，断言列表与导出均只含指定部门，解析 xlsx 的原始表头（含表头行）
  验证无 password/loginIp/passwordUpdateTime/roleIds 且不含 BCrypt 哈希。
- 验证：`mvn -B verify` **166 tests**（`mp-common-core` 13 + `mp-system` 153），
  0 failures，0 errors，0 skipped；`npm run build` 通过。
- 发布验证：加密 JAR SHA-256
  `f2f4dc76b252dd9f689afc3e7165db31eed72b0750fa959381ef284e0195a58f`，
  校验通过；新后端 job `bash-2568168b21c64e3e` 6 秒内 `/actuator/health` 为 UP，
  前端 `/login` 与经 3001 的验证码接口 200。
- 在线验证：创建临时用户 9960（部门 9960）和 9961（部门 9961），管理员
  `/system/user/list?deptId=9960` 只返回 9960；导出 xlsx 解析后为表头+1 行，只含
  export-user-a、不含 export-user-b，不含 password/loginIp/passwordUpdateTime/roleIds，
  也不含 BCrypt 哈希。临时角色授予菜单 6301 并直接写入 `table_name='SYS_USER'`
  的 `user_id=9960` 规则后，临时用户列表只返回 [9960]、`/system/user/1` 为 404，
  验证表名忽略大小写已生效。清理后 9960/9961 用户、角色、授权、规则残留均为 0；
  重启后的日志中没有真实 ERROR 事件。

## 第 50 轮（业务异常日志分级）

- 运行日志与 ExceptionHandler 复核发现：鉴权拒绝、校验失败、资源不存在等
  预期内的 4xx `BusinessException` 全部被 `GlobalExceptionHandler` 记为 ERROR，
  与真正的 5xx 故障混在一起，降低了错误日志的可观测性。
- 调整 `handleBusinessException`：业务码 `< 500` 改为 WARN，业务码为 null 或
  `>= 500` 仍为 ERROR；HTTP 200 + 业务码的响应格式保持不变。
- 新增 `GlobalExceptionHandlerTest`（Logback ListAppender）：验证 404 业务异常记录
  WARN 且无 ERROR，500 业务异常仍记录 ERROR，同时校验返回的业务码与消息。
- 验证：`mvn -B verify` **164 tests**（`mp-common-core` 13 + `mp-system` 151），
  0 failures，0 errors，0 skipped。
- 发布验证：加密 JAR SHA-256
  `427207e297cb3fb8088e62fad4ad4bd357053d5381a2c44b1ca03c7e3d7a61c1`，发布包校验通过；
  新后端 job `bash-1323ad93dba84bf5` 5 秒内 `/actuator/health` 为 UP、前端 `/login` 为 200。
  在线验证管理员访问不存在工单 `GET /system/workorder/999999999`：HTTP 200、业务码 404
  「工单不存在」，日志为 WARN，启动后的实际 ERROR 事件为 0。

## 第 49 轮（本地门禁补齐与前向路由权限契约）

- 复核本地 CI 发现：`scripts/ci-local.sh` 只执行 `npm run build`，没有执行已有的
  `npm run test:route-permissions`。路由权限契约虽已覆盖 19 个受保护页面，但不会随
  本地门禁运行，后续新增路由可能再次出现“侧栏隐藏了、直接 URL 仍可进”的回归。
- 将 `npm run test:route-permissions` 加入 `ci-local.sh` 的前端构建步骤，构建成功后
  立即执行 19 个受保护页面的 route/layout 元数据一致性断言。该脚本只读源码、不依赖
  浏览器或后端，加入门禁后无额外服务依赖。
- 同步刷新文档中的质量基线：`mvn -B verify` 162 tests（core 11 + system 151）、
  Flyway 最新 V19（V17 审计日志、V18 工作流菜单、V19 数据权限菜单）以及当前路由契约。
- 验证：`bash -n scripts/ci-local.sh`、`npm run test:route-permissions` 均通过；
  `scripts/ci-local.sh --skip-build --release v0.15.0` 完整跑过脚本静态检查 → 打包 →
  发布包校验 → compose 配置校验，退出 0。本轮未改业务代码或 JAR，无需重启后端；
  现有 `8082` 与 `3001` 继续健康。

## 第 48 轮（用户读接口数据权限补齐）

- 复核发现第 47 轮只给 `SysUserServiceImpl.selectUserPage` 加了行级范围，用户读接口
  `GET /system/user/{userId}`、`/system/user/detail/{userId}`、`/system/user/roles/{userId}`、
  `/system/user/stats` 和 `/system/user/export` 仍能绕过 `sys_user` 行级规则：知道
  `userId` 即可读详情，无参 stats 可读全表聚合，导出可拿到全部用户。确认这些接口
  都只要求 `system:user:query`，与列表是同一业务权限。
- 修复：`SysUserService` 新增 `getVisibleUser(userId)` 与
  `getVisibleUserDetail(userId)`，实现均标注
  `@DataScope(type = "sys_user", menuId = 6301L)`；`SysUserServiceImpl.exportUser`、
  `getUserStats`、`getUserRoles` 也加同一注解；`SysUserController.get` / `getDetail`
  改调受范围约束的 service 方法，超范围时返回业务 404「用户不存在」。
  公共的 `getUserDetail` 保持不加注解供 `SysProfileController` 的当前用户「个人中心」
  详情使用，避免把列表行级规则施加到用户查看本人资料上（`getVisibleUserDetail`
  仅给管理端 `/system/user/detail/{userId}` 使用）。
- 扩展 `AuthWorkOrderApiTest.userListEnforcesDataPermissionRulesAndRestoresThemWhenTheRuleIsRemoved`：
  技师获得菜单 6301 和 `user_id = 1` 规则后，除列表只返回 1 行外，还断言
  `/system/user/1` 可读、`/system/user/9001` 与 detail/roles/stats(userId=9001) 返回 404、
  无参 stats 的 `totalUserCount=1`、导出 xlsx 经 EasyExcel 解析只有 1 个数据行；
  `/system/user/detail` 的当前用户资料接口仍 200；管理员仍不受限；移除规则后恢复。
- 全量验证：`mvn -B verify` **162 tests**（`mp-common-core` 11 + `mp-system` 151），
  0 failures，0 errors，0 skipped；`npm run build` 通过。
- 发布验证：重新构建并部署加密 JAR（SHA-256
  `f063c64500d4b5785fc3a40bde8492f82b343969553d2cf531dd4fd0c809b7ca`），
  后端 job `bash-99b23411d9f544b8` 7 秒内 `/actuator/health` = UP，前端 `/login` = 200。
  真实接口冒烟使用临时用户 `qa-userscope-r47`（仅授予菜单 6301）和
  `user_id = 9950` 规则：列表 `/system/user/list` 仅返回 9950；`/system/user/9950`、
  `/detail/9950`、`/roles/9950`、`/stats?userId=9950` 均 200；访问用户 1 的对应
  `/system/user/1`、`detail/1`、`roles/1`、`stats?userId=1` 均业务 404；无参 stats 的
  `totalUserCount=1`；导出 xlsx 解析后只有 1 个数据行（admin 无规则仍 2 行）。
  当前用户的 `/system/user/detail` 和 `/system/user/profile` 仍 200。删除规则后
  `/system/user/1` 与列表恢复；临时用户、角色、授权和规则全部清理（残留 0 行）。
  日志仅出现上述预期 404 的业务异常记录，无未处理异常。

## 第 47 轮（用户列表数据权限绑定）

- 数据权限目前只在 `MaintWorkOrderServiceImpl` 的列表、详情、统计方法上生效。
  给 `SysUserServiceImpl.selectUserPage` 增加
  `@DataScope(type = "sys_user", menuId = 6301L)`，使 V20 已提供的
  `system:user:query` 页面权限可与用户表行级规则配合使用；仍需先通过
  `system:user:query` 鉴权，不会扩大权限。
- 在 `AuthWorkOrderApiTest` 新增真实 MySQL/Redis 集成测试：给技师角色临时授予菜单
  6301，插入 `(role_id=11, menu_id=6301, table_name='sys_user', user_id=1)` 行级规则
  后，用户分页只返回 `user_id=1` 的行；没有匹配 rule 的 admin 仍能看到全部行；
  删除规则并重新登录后列表恢复全部用户。测试同时断言临时授权为空时不具备查询权限。
- 全量验证：`mvn -B verify` **162 tests**（`mp-common-core` 11 + `mp-system` 151），
  0 failures，0 errors，0 skipped；`npm run build` 通过。
- 发布验证：重新构建并部署加密 JAR（SHA-256
  `d55241330cbf1997fafe0e93ac7943d5f6ac0ad784288cd997561e14a053861a`），
  后端 job `bash-545093cebf954284` 7 秒内 `/actuator/health` = UP，前端 `/login` = 200。
  真实接口冒烟用临时用户 `qa-userscope-r46`（仅授予菜单 6301）验证：
  规则创建前用户列表返回 admin 与临时用户 2 行；通过管理 API 创建
  `(role_id=9950, menu_id=6301, table_name='sys_user', permission_type=1,
  rule_expression='user_id = 9950')` 行级规则后只返回临时用户；
  无匹配规则的 admin 仍返回 2 行；删除规则后临时用户列表恢复 2 行。
  临时用户、角色、授权和规则全部清理（残留 0 行），服务端无错误日志。

## 第 46 轮（标准系统菜单权限 Flyway 种子）

- 审计发现 Flyway 基线 V1 只有 `sys_menu` 表结构，V2 只创建 admin 账号；
  在 V1–V19 后，只有工单、通知、工作流、数据权限的 29 条权限，标准系统管理
  菜单从未进入迁移。普通角色在“角色管理”中无法勾选用户、角色、菜单、部门、
  字典、岗位、参数、日志、登录日志、通知公告、待办、License 授权等页面权限；
  admin 的通配权限 `*` 掩盖了这个仅空库才出现的缺口。
- 新增 `V20__standard_system_menu_permissions.sql`：按当前前端路由和控制器实际
  使用的权限，补入“系统管理”目录、12 个权限页面的 `query` 权限，以及 30 个
  新增/修改/删除/重新加载操作权限，共 42 个权限、43 条菜单。未恢复旧 command、
  job、tenant 等已删除模块，不沿用旧 `*:list` 权限，也不默认授予任何普通角色。
- `FlywayMigrationTest` 将迁移版本断言更新到 V20，校验 42 个标准权限集合、12 个
  页面及目录存在，并断言初始没有角色菜单授权。`mvn -B verify`：**161 tests**
  （`mp-common-core` 11 + `mp-system` 150），0 failures，0 errors，0 skipped。
- 发布实测：后端启动日志显示 V20 成功迁移，`flyway_schema_history` 版本 20；
  `sys_menu` 中 6300–63121 共 43 行、42 个启用权限，初始 `sys_role_menu` 为 0。
  临时角色未授权访问 `/system/user/list` 返回 403；只插入 `sys_role_menu(role,m6301)`
  后同一账号返回 200，并且其仅有权查询：POST 新增用户返回 403、访问角色列表返回 403；
  admin 的菜单列表能读到“用户管理”和 `system:user:query`。冒烟后临时用户、角色和
  授权关联均已清理（残留 0 行）。
- 重新构建并部署：`npm run build` 通过，发布包校验通过（112M）；加密 JAR SHA-256
  `eeda5b27dc436d4ef29664c354924749d8b7991caa32dd3a3d68c8a52652387c`；
  发布包 SHA-256 `d51e361cd00777a741c95d4a165a3fdfd906cf1a475c575f169f255eb33fb0a7`。
  后端新 job `bash-b26c1ec8dbdc45a1` 启动后 6 秒 `/actuator/health` = UP。

## 第 45 轮（管理页路由权限与公告阅读统计权限补齐）

- 审计发现：侧栏已按权限过滤的 11 个后台管理页面（用户、角色、菜单、部门、字典、岗位、
  参数、操作日志、登录日志、通知公告、待办事项）在 `router/index.js` 的路由定义中缺少
  `meta.permission`，导致无权限用户直接输入 URL 不会被路由守卫重定向。补齐 11 条
  `system:*:query` 路由元数据，并用路由权限契约测试固定（19 条受保护路由）。
- `GET /system/notice/stats/{noticeId}` 此前只要求登录，而公告列表、详情和全局统计均
  要求 `system:notice:query`；任意登录用户因此可读取任意公告的已读/未读人数并探测公告
  ID。为接口补上 `@SaCheckPermission("system:notice:query")`。
- `AuthWorkOrderApiTest` 新增权限回归：无权限用户访问公告阅读统计返回 403，管理员返回
  200 和合法统计结构。
- `mvn -B verify`：**161 tests**（`mp-common-core` 11 + `mp-system` 150），
  0 failures，0 errors，0 skipped；`npm run build` 通过；路由权限契约测试输出
  `route permission contract OK (19 protected routes)`。

## 第 44 轮（消息中心批量发送与群发隔离）

- 审计发现 `SysMessageController.batchSend` 从 `@RequestBody Map` 直接强转
  `SysMessage`；Jackson 实际给出 `LinkedHashMap`，正常 JSON 批量发送会
  `ClassCastException` 500。更严重的是，服务只保存一条消息并写 `sys_message_receiver`，
  但列表查询不关联该表、按 `receiver_id = 0/null` 当成所有人：传给指定接收人的
  消息会被所有用户看到，一个用户标记已读还会修改这条共享记录的全局已读状态。
- 修复为每个接收人一条独立 `sys_message`：`batchSendMessage` 校验并去重
  receiverIds，逐人复制消息、写入 receiverId、重置已读/阅读时间，再沿用发送逻辑；
  `SysMessageController.batchSend` 改为强类型 `BatchSendRequest` record。
  `sendMessage` 的 `receiverId=0/null` 广播也改为向全部启用用户生成独立副本，
  不再共享已读状态；旧 `sys_message_receiver` 表保留兼容，不再写新记录。
- `NotificationCenterApiTest` 新增两条集成测试：真实 JSON 批量发送到两个临时用户，
  断言每人只有一条独立消息、非接收人不可见、A 已读不影响 B、重复 receiverIds 去重；
  广播 `receiverId=0` 断言按启用用户数生成副本且不存在 receiverId=0 行。
- `mvn -B verify`：**160 tests**（`mp-common-core` 11 + `mp-system` 149），
  0 failures，0 errors，0 skipped。
- 已重新构建并部署：加密 JAR SHA-256
  `92cc61b935f487081f82fd7b5081319d76dc4f300806015f2b848f6ebca636b9`；
  发布包 `dist/micro-platform-v0.15.0.tar.gz` 校验通过（112M）。
- 真实接口冒烟通过：JSON 批量发送到临时用户 9911/9912（重复 ID 自动去重）后恰好
  两条独立消息，非接收人不可见；9911 标记已读后 9912 仍为未读。`receiverId=0`
  广播为 3 个启用用户生成 3 条独立副本，无 `receiver_id=0` 残留。冒烟后已清理
  临时消息和用户；后端 `/actuator/health`、前端 3001 均返回 200。

## 第 43 轮（数据权限规则管理接口与配置页面）

- 审计发现：V16 已恢复 `sys_data_permission_rule` 表，`DataPermissionController`
  原有接口却只有读取、apply 与 evaluate，没有新增/修改/删除；V9 删除旧菜单后也
  没有补回 `system:data-permission:*` 权限。除 admin 的 `*` 通配外，普通角色既看不到
  也拿不到规则管理权限，前端也没有配置界面，规则维护只能手写 SQL。
- `SysDataPermissionRuleService` 增加分页、新增、更新、删除；管理接口只接受
  `permissionType=1` 的行级规则，使用 JSqlParser 完整解析并拒绝 SQL 注释/分隔符，
  校验证角色/菜单存在、表名与长度。尚未执行的列级/字段级字段不会被接受，避免制造
  “已配置但不生效”的假象。控制器新增 `/rules/page`、POST/PUT `/rules`、
  DELETE `/rules/{ruleId}`，并分别加 `system:data-permission:add/edit/remove`。
- 新增 `V19__data_permission_menu_permissions.sql`：以 `menu_id` 6200–6203 补
  `system:data-permission:query/add/edit/remove` 四个权限，不默认授予普通角色。
  `FlywayMigrationTest` 断言 V19 的四条权限；`AuthWorkOrderApiTest` 新增规则
  增删改查、越权 403、非法表达式、未支持类型、停用规则不被运行期解析器返回的回归。
- 前端新增 `mp-vue/src/views/system/data-permission/index.vue` 与 API 封装，支持
  条件筛选、分页、新增、编辑、删除；路由和侧栏补 `meta.permission:
  'system:data-permission:query'`，`test-route-permissions` 同步覆盖该页面。
- `mvn -B verify`：**158 tests**（`mp-common-core` 11 + `mp-system` 147），
  0 failures，0 errors，0 skipped；`npm run build` 与
  `npm run test:route-permissions` 通过。
- 真实接口冒烟：admin 创建、查询、修改停用、删除规则成功，停用规则不被运行时解析器
  返回；无数据权限的临时角色查询管理页返回 403，非法表达式和未支持类型返回业务 400。
  无头 Chrome 在「系统管理 → 数据权限」页面完成新增 → 停用 → 删除全过程，规则 ID
  为字符串无精度丢失；无权限直接访问被重定向到 dashboard；0 console 异常、0 个 HTTP ≥400。

## 第 42 轮（工作流页面入口与权限对齐）

- V18 补齐了 `system:workflow:*` 菜单权限定义，但 8 个需要
  `system:workflow:query` 的工作流页面在静态路由和侧栏菜单都没有 `meta.permission`：
  任意登录用户仍能看见入口并直接打开页面，只在 API 调用时收到 403。
  这不是后端越权，但会让无权限用户反复进入空白/报错页面。
- 为 `workflow/stats`、`workflow-designer`、`workflow-form`、
  `workflow-form-designer`、`workflow-definition`、`start-process`、
  `process-instance`、`form-definition` 八个路由及侧栏对应的 5 个入口补上
  `permission: 'system:workflow:query'`，由现有路由守卫与菜单过滤统一生效。
- `workflow-task`（我的待办）和 `task`（任务管理）刻意保持无权限元数据：
  它们调用按当前 userId 隔离的 `/system/workflow/todo|task` 接口，任务办理人
  即使没有普通查询权限也必须能进入。
- 新增 `mp-vue/scripts/test-route-permissions.mjs`（`npm run test:route-permissions`），
  守护 8 条受控路由、2 条自服务路由和侧栏副本的元数据契约。
- 无头 Chrome 实测：无权限时访问工作流统计被重定向到 dashboard、侧栏不显示入口，
  但“我的待办”仍可打开；有 `system:workflow:query` 时可正常加载；`*` 权限显示菜单；
  全程 0 console exception、0 个 HTTP >=400 响应；`npm run build` 通过。
- `mvn -B verify`：**157 tests**（`mp-common-core` 11 + `mp-system` 146），
  0 failures，0 errors，0 skipped（本轮后端未改）。

## 第 41 轮（补齐工作流权限菜单种子）

- 审计 `@SaCheckPermission` 与 `sys_menu` 后发现，代码实际使用的 10 个
  `system:workflow:*` 权限从未进入 V1–V17 Flyway；旧根目录
  `schema_workflow.sql` 只有 6 条，还缺少 delegate/transfer/save/deploy。
  管理员通配权限 `*` 掩盖了缺口，普通角色在角色管理里无法勾选任何工作流权限，
  角色权限配置因此不可用。
- 新增 `V18__workflow_menu_permissions.sql`：以 `menu_id` 6100–6109 增加一个
  “工作流管理”菜单和 9 个按钮，补齐 query/start/complete/delete/suspend/
  activate/save/deploy/delegate/transfer 十个权限。只补权限定义，不向任何普通
  角色默认授权，遵循最小权限。
- `FlywayMigrationTest` 断言 V18 后启用且未删除的 `system:workflow:*` 权限恰好是
  上述 10 个；测试将通过真实 MySQL/Flyway 执行迁移，而不是读取脚本文本。
- 同步修正 `docs/guide/advanced/data-permission.md` 的实现状态：维修工单列表、
  详情和统计均已接入行级过滤，避免仍只写“列表”。
- `mvn -B verify`：**157 tests**（`mp-common-core` 11 + `mp-system` 146），
  0 failures，0 errors，0 skipped。

## 第 40 轮（维修工单详情与统计对齐列表可见性）

- 复核维修工单的查询权限时发现，列表已经同时走 `@DataScope` 和
  `WorkOrderAccess.applyVisibility`，但主详情接口仍直接 `getById`，统计接口的
  `count()` / `countByStatus()` 也统计全表。仅有 `workorder:query` 的普通角色因此可以
  读取他人的工单详情，并看到全局工单总数和各状态总数。
- 新增 `MaintWorkOrderService.getVisibleWorkOrder`：标注与列表相同的
  `@DataScope(type = "maint_work_order", menuId = 3000L)`，再通过
  `access.assertCanView` 校验 reporter/assignee 或管理角色；主详情和协作详情
  （评论、附件）共用该入口，不存在返回 404，存在但不可见返回 403。
- 统计接口同样加 `@DataScope`，并把 total 与各状态计数改走带
  `access.applyVisibility` 的查询包装器，避免角色数据规则和“本人报修/被指派”
  两条可见性边界出现漏网。
- 扩展 `AuthWorkOrderApiTest`：数据规则隐藏工单时详情返回 404、统计 total 为 0；
  新增 `workOrderDetailAndStatsRespectTheSameVisibilityAsTheList`，覆盖越权详情 403、
  管理员详情 200、不存在 404，以及管理员/维修人的 total、pendingAssign、inProgress、
  pendingAccept、completed 与同条件列表 total 全部一致。
- 本轮联调还发现 `DataScopeAspect` 把目标方法用于可见性拒绝的 `BusinessException`
  也当作数据权限过滤失败，额外记录一整段 ERROR 堆栈。切面现对这类业务异常直接重抛，
  只有真正的规则读取/解析等基础设施异常才记 ERROR；`DataScopeAspectTest` 增加日志回归，
  确认 403 拒绝不会被写成数据权限故障。
- `mvn -B verify`：**157 tests**（`mp-common-core` 11 + `mp-system` 146），
  0 failures，0 errors，0 skipped。

## 第 39 轮（行级数据权限接入 MyBatis-Plus 查询）

- 此前数据权限只从 `sys_data_permission_rule` 读取规则并生成条件文本，`@DataScope`
  只把条件写入日志。本轮新增线程级 `DataScopeContext` 与 `DataPermissionSqlHandler`，
  在 `MybatisPlusConfig` 中把 `DataPermissionInterceptor` 放在分页插件之前，真正把
  当前用户的行级条件合并进 SELECT（含 count）。
- `@DataScope` 的 `type` 明确定义为真实 SQL 表名（如 `maint_work_order`），新增必填
  `menuId`（如 3000）；切面按“角色 + 菜单”读取规则，同一角色内多条规则按 AND，
  多角色结果按 OR 取并集。无登录上下文放行（内部调用）、已登录但无角色时第 52 轮改为
  抛 `BusinessException(403)`（原实现压入 `1 = 0`，会被 Druid Wall 拦截而 500）、
  没有任何可用规则时不追加行级条件；非法规则表达式用 JSqlParser 严格解析，
  解析失败直接中止查询，不降级为无过滤查询。
- 维修工单列表 `MaintWorkOrderServiceImpl.selectWorkOrderPage` 已标注
  `@DataScope(type = "maint_work_order", menuId = 3000L)`，与
  `WorkOrderAccess.applyVisibility` 叠加；移除 `DataPermissionController.applyDataScope`
  方法上的演示性注解，管理接口不再触发过滤。
- 新增/改写 `DataScopeAspectTest`（5）、`DataPermissionSqlHandlerTest`（5），并在
  `AuthWorkOrderApiTest` 增加真实 SQL 集成用例：为角色 11 添加规则后列表被过滤，移除
  规则后恢复；同时覆盖空角色拒绝、嵌套上下文清理和无效规则严格解析。
- `mvn -B verify`：**155 tests**（`mp-common-core` 10 + `mp-system` 145），
  0 failures，0 errors，0 skipped。

## 第 38 轮（不存在的资源返回业务 404，管理员 GET 路由巡检）

- 管理员身份下巡检 OpenAPI 的 114 个无路径参数 GET 接口，未发现 HTTP 5xx 或业务
  code=500（OIDC 回调按设计返回 302）；继续巡检 57 个带路径参数的 GET 接口，发现用户详情、用户角色、用户统计
  （可选 `userId`）和流程定义 BPMN 路径在不存在的 ID 上返回业务 500 而非 404。
- 上述 4 个位置改为 `BusinessException(404, ...)`，并在现有缺失资源审计回归中补充
  3 条路径和 1 条可选参数断言。
- 同时统一 `mp-system` 中其余 26 处“资源不存在”默认 500 异常为业务 404（共 30 处），
  保留原有错误提示；覆盖用户、角色、部门、岗位、通知、消息、待办、评论、附件和
  工作流等写接口的缺失资源场景。
- `mvn -B verify`：**146 tests**（`mp-common-core` 2 + `mp-system` 144），
  0 failures，0 errors，0 skipped。

## 第 37 轮（工作流日期参数返回业务 400，补齐已办时间筛选）

- 工作流统计接口收到非法 `startDate`/`endDate` 时 `LocalDate.parse` 抛出的
  `DateTimeParseException` 落入通用 500；`GlobalExceptionHandler` 现统一返回 HTTP 200 +
  `code=400`，提示“日期格式错误，请使用 yyyy-MM-dd 格式”。
- 待办任务原先捕获非法 `startTime`/`endTime` 后仅记录 warn 并静默忽略，现与统计接口一致
  按业务 400 处理；结束日期仍按次日零点作为开区间上界。
- 已办任务原先接受 `startTime`/`endTime` 却未使用，现通过 Flowable
  `taskCompletedAfter`/`taskCompletedBefore` 补齐完成时间筛选。
- 新增管理端集成回归：统计趋势、统计完成率、待办列表、已办列表非法日期均返回业务 400，
  合法趋势日期范围仍返回 2 天数据；另补待办/已办日期筛选边界单元测试。
- `mvn -B verify`：**146 tests**（`mp-common-core` 2 + `mp-system` 144），
  0 failures，0 errors，0 skipped；新加密 JAR 已部署，health UP。

## 故障修复：前端 GET 缓存导致页面“网络错误”

- 请求拦截器命中 GET 缓存时返回 `{data, config}` 被 Axios 当成请求配置，`config.method` 变成
  undefined 后在 `toUpperCase` 抛 TypeError；单页内再次请求已缓存接口即出“网络错误”。
- 移除请求拦截器的缓存短路及响应缓存写入（旧数据/旧权限缓存风险也一并消除）。
- 修复 WebSocket 演示页：`/system/user/current` 改用 `/auth/me`，SockJS `/ws-endpoint` 改
  `/ws`；Vite 增加 `/ws` WebSocket 代理及 `global: globalThis`。
- 修复登录页引用了不存在的 `Shield` 图标（改用 `Lock`）和缺失的 `/favicon.ico`（改 SVG）。
- 无头 Chrome 全路由巡检：修复前 22 个页面报错，修复后应用错误 0（仅剩浏览器 policy 提示）；
  `npm run build` 通过，`mvn -B verify` 仍为 132 tests。

## Form Studio — 苹果风表单构建器

- 重构 `/tool/build` 为 Form Studio：Apple 风玻璃面板、系统字体、柔和渐变背景、
  三栏工作区（组件库 / 画布 / 属性检查器）。
- 支持 10 类字段、拖拽和点击添加、上下移动、复制删除、半宽字段、实时属性编辑、
  JSON 导入导出、草稿自动保存、示例模板、交互预览与必填校验。
- 前端 `npm run build` 通过；无头 Chrome 实测添加字段、保存草稿和打开预览均成功，
  控制台无错误。
- Form Studio 接入表单库：新增“存入表单库”弹窗，支持表单编码、普通/流程类型、立即发布；
  生成 `formSchema.fields` + `builder.components`，按编码自动 POST/PUT，编码记入本地草稿。
- 新增“从表单库打开”：读取表单定义列表，展示名称/编码/类型/状态，点击解析
  `builder.components` 回填画布、描述、表单编码和发布状态；无 builder 数据时给出提示。
- 无头 Chrome 实测：新建带 builder 的表单定义 → 列表出现 → 点击载入 → 标题和字段
  画布正确回填，控制台无错误。
- 修复保存表单定义时 500：`form_definition.id` 不是 AUTO_INCREMENT，但实体为
  `IdType.AUTO`，导致所有新增表单定义都报 `Field 'id' doesn't have a default value`；
  改为 `IdType.ASSIGN_ID`。同项检查到 `WfFormBinding.id` 也有同样问题，一并修复。
- 新增表单定义创建/雪花 ID/form-render 字段读取集成测试；`mvn -B verify` 为 133 tests。

## 第 36 轮（数据权限条件生成的过滤收口与文档纠偏）

- `DataScopeServiceImpl.generateSqlWhereCondition` 此前接收了 `tableName` 却忽略它，且不区分
  `permissionType`，会把同一菜单下其他表的规则、列级规则一并拼成 WHERE 条件。
- 现在按真实 `tableName` 过滤规则并只接受行级规则（`permissionType=1`，缺省值兼容旧数据）；
  `unknown_table`/空表名时保留旧行为，避免破坏现有 aspect 日志。
- 补 `DataScopeServiceTest.generatedWhereConditionOnlyUsesRowRulesForRequestedTable`，
  数据权限文档顶部明确“当前仅生成条件文本、尚未把条件注入业务 SQL，不能作为安全边界”。
- `mvn -B verify`：**143 tests**（`mp-common-core` 2 + `mp-system` 141），
  0 failures，0 errors，0 skipped；新加密 JAR 已部署，health UP。

## 第 35 轮（缓存测试门禁去空壳）

- 原 `CachePerformanceTest` 的 3 个测试被 `RUN_PERF_TESTS` 条件跳过，且没有断言
  （缓存测试循环为空、对比数据为硬编码），不构成任何验证门禁。
- 删除该文件，新增 `CacheConfigContractTest`：断言 `CacheConfig` 带 `@EnableCaching`，
  5 个缓存名（onlineUsers/processDefinitions/formDefinitions/dictData/deptList）已注册且
  CacheManager 可取；原有的部门/流程缓存失效集成测试继续覆盖真实行为。
- 此外做非法数字路径参数巡检：35 个 integer path 参数用 `abc` 调用，全部返回 code=400。
- `mvn -B verify`：**142 tests**（`mp-common-core` 2 + `mp-system` 140），
  0 failures，0 errors，**0 skipped**；新加密 JAR 已部署，health UP、前端 200。

## 第 34 轮（SaToken Redis mapper 同样收紧）

- 发现 `SaTokenDaoRedisJackson.init` 内部自建 `GenericJackson2JsonRedisSerializer` 默认 typing，
  上轮对 `redisObjectMapper` 的白名单没有覆盖它；Redis 的 SaSession JSON 带 `@class`。
- 在 `SaTokenRedisConfig` init 后把其 `objectMapper` 重配为
  `DefaultTyping.NON_FINAL + @class`，白名单增加 `cn.dev33.satoken.` 并保留
  `java.lang/java.util/java.time/com.micro.platform` 与数组。
- 顺带让未生效的 system `RedisConfig` 使用安全的 `redisObjectMapper`，避免未来 bean 顺序变化
  重新引入宽松 serializer。
- 新增 AuthWorkOrderApiTest 用例：SaToken mapper 拒绝 `java.io.File`，`SaTokenDao.setObject/getObject`
  的 Map 往返成功（原有登录/session 测试全部通过）。
- `mvn -B verify`：**144 tests**（`mp-common-core` 2 + `mp-system` 142），
  0 failures，0 errors，3 skipped；部署后登录/me/dept/dict/refresh 均 200，旧 SaSession 可读。

## 第 33 轮（Redis 多态反序列化收紧）

- 先确认运行时 `redisTemplate` 实际来自 `mp-common-redis` 的 `RedisAutoConfiguration`，
  其 `redisObjectMapper` 使用 `LaissezFaireSubTypeValidator`，任意 `@class` 均可反序列化，
  属于 Jackson 多态反序列化利用面。
- 将 validator 收紧为 `BasicPolymorphicTypeValidator`：仅允许 `java.lang.`、`java.util.`、
  `java.time.`、`com.micro.platform.` 前缀与数组类型；仍使用 `DefaultTyping.NON_FINAL`。
- 新增 `RedisSerializationSecurityTest`：`java.io.File` 与 Spring Context 类被拒绝，
  Map/List/SysConfig 等正常缓存值可往返。
- `mvn -B verify`：**143 tests**（`mp-common-core` 2 + `mp-system` 141），
  0 failures，0 errors，3 skipped；部署后验证码登录、auth/me、refresh token、配置列表均 200。

## 第 32 轮（不存在的资源统一 404）

- 把上轮带路径参数 GET 巡检剩余的 8 个“不存在 → 业务 500”统一为 404：
  - 工作流任务 getTask/complete/delegate/transfer 的 `任务不存在`
  - `WorkflowServiceImpl.getProcessInstance` 的 `流程实例不存在`
  - 工单 collab `requireVisible` / require / access 的 `工单不存在` 与附件不存在
  - `FormRenderServiceImpl` 的 `表单不存在`
  - `SysMonitorController.getOnlineUser/forceLogout` 的 `在线会话不存在`
- 新增集成测试逐条覆盖原巡检的 8 个路径（工单 detail、附件下载、workflow task、
  workflow instance、form-render 渲染/schema/fields、monitor online），断言 code=404。
- `mvn -B verify`：**141 tests**（`mp-common-core` 2 + `mp-system` 139），
  0 failures，0 errors，3 skipped。
- 部署后带路径参数 GET 巡检：**剩余非预期结果 0**（40×200、11×业务404、3×Excel、3×HTTP404）。

## 第 31 轮（Mapper statement 完整性审计）

- 对所有 MyBatis Mapper XML 做 JOIN 列限定扫描，未再发现歧义；随后自动解析所有
  `@Mapper` 接口自定义方法，检查 XML id/注解 SQL，发现两个无调用且无绑定：
  `SysDeptMapper.selectDeptTree()` 与 `SysTodoMapper.getTodoStats(Long)`。
- 两个方法全仓无调用，删除死声明及无用 import，消除潜在 `Invalid bound statement`。
- 新增 `AuthWorkOrderApiTest` 扫描 `com.micro.platform.system.mapper` 下全部 `@Mapper`
  接口：对每个声明方法用 `SqlSessionFactory.getConfiguration().hasStatement()` 断言
  SQL statement 存在，防止再次遗漏。
- `mvn -B verify`：**140 tests**（`mp-common-core` 2 + `mp-system` 138），
  0 failures，0 errors，3 skipped；部署后 menu/role、todo/stats、dept/tree、auth/me 均 200。

## 第 30 轮（不存在资源的 404 语义）

- `WorkflowServiceImpl.getProcessVariables` 直接调用 Flowable，不存在的执行会抛
  `FlowableObjectNotFoundException` 并由通用 handler 变成 HTTP500 系统异常；
  已捕获并转为 `BusinessException(404, "流程实例不存在")`。
- `SysTaskAttachmentServiceImpl` 对不存在的附件抛 `BusinessException(String)` 默认 code=500，
  下载 controller 又按 e.getCode() 映射 HTTP 状态，导致“附件不存在”变成 HTTP500 纯文本；
  下载与删除路径均改为 `BusinessException(404, "附件不存在")`。
- 新增集成测试：不存在流程实例返回 code 404、不存在任务附件下载返回 HTTP 404。
- `mvn -B verify`：**139 tests**（`mp-common-core` 2 + `mp-system` 137），
  0 failures，0 errors，3 skipped。
- 部署后带路径参数 GET 巡检的剩余非预期结果从 10 降到 8（均为既有“不存在 ID → 业务 500”
  约定），本轮两处 500 已消失。

## 第 29 轮（工作流绑定 SQL 歧义与菜单 Mapper 缺 SQL）

- 带路径参数 GET 巡检（57 个接口）发现：`/system/workflow-form/start|task|process` 等
  因 `WorkflowFormBindingMapper.xml` 的 JOIN 未限定 `form_type` 报
  `Column 'form_type' in where clause is ambiguous`，且 `a.*` 与 `b.form_schema` 重复列；
  已全部使用 `a.` 前缀、显式列清单并 `COALESCE(b.form_schema, a.form_schema)`。
- `/system/menu/role/{roleId}`、`/system/menu/user`（非管理员）与 `SysMenuMapper` 的
  `selectMenusByUserId/selectMenuTree/selectMenusByRoleId` 没有任何 SQL 绑定；
  新增 `SysMenuMapper.xml` 补全三条查询（过滤 deleted/status、去重排序）。
- 新增集成测试：插入 binding+form_definition 覆盖 start/task/process/list 及 workflow
  service 四条查询，确认不再歧义且 schema 来自 form_definition；另验证三个菜单 mapper
  statement 已绑定。
- `mvn -B verify`：**138 tests**（`mp-common-core` 2 + `mp-system` 136），
  0 failures，0 errors，3 skipped。
- 部署后重跑带路径参数 GET：workflow-form 4 条与 menu/role 均恢复 200；剩余 10 项均为
  传入不存在 ID 的业务 500（约定），另有 workflow variables 的 Flowable 系统异常未处理。

## 第 28 轮（审计日志表 V17 与缺参 400）

- 用 OpenAPI 枚举并调用 114 个无路径参数 GET 接口，发现 10 个 500：`/system/audit-log/list`、
  `/system/audit-log/stats` 因 `sys_audit_log` 表不存在；另 8 个是缺必填 query 参数却被
  GlobalExceptionHandler 兜底成 500。
- 新增 Flyway `V17__audit_log_table.sql` 创建审计日志表（含索引与预留列），不再依赖未执行的
  根目录 `schema_audit_log.sql`；`FlywayMigrationTest` 更新为期望 17 个迁移并断言表存在。
- GlobalExceptionHandler 新增 `MissingServletRequestParameterException` 与
  `MethodArgumentTypeMismatchException` → `Result.error(400, ...)`，不再返回通用 500。
- 新增集成测试：审计日志 list/stats 返回 200，缺少 `todoId` 的评论列表返回 code 400。
- `mvn -B verify`：**136 tests**（`mp-common-core` 2 + `mp-system` 134），
  0 failures，0 errors，3 skipped。
- 运行时重跑同一 GET 巡检：**0 个 5xx**；91 个 200、8 个新 400、1 个 404、1 个既定 503
  （OIDC 未启用）、13 个非 JSON 资源响应。

## 第 27 轮（真正启用 Caffeine 缓存）

- 发现全仓没有 `@EnableCaching`，`CacheConfig` 的 Caffeine 缓存和所有 `@Cacheable/@CacheEvict`
  从未生效，已补 `@EnableCaching`。
- 修复部门过滤缓存 key 引用不存在属性 `dictType`（启用后会 SpEL 求值失败）：改为
  `deptName + status`；同时把 `@Cacheable` 从自调用的 `selectDeptList` 移到控制器直接调用的
  `selectDeptTree`，避免绕过 Spring 代理。
- 补部门 add/update/remove 与单条 status 修改的缓存失效（状态修改改为 allEntries），以及
  工作流 definition suspend/activate 的 processDefinitions 缓存失效，避免状态 stale 10 分钟。
- 新增真实容器集成测试：缓存 key 按过滤条件隔离、cache 中能读到结果、部门增改删立即失效；
  部署 BPMN → 挂起 → 列表缓存立即看到 suspended=true → 激活 → false。
- `mvn -B verify`：**135 tests**（`mp-common-core` 2 + `mp-system` 133），
  0 failures，0 errors，3 skipped。

## 第 26 轮（请求去重）

- 修复 `request.js` 的请求去重从未生效：`pendingRequests` 只有 `has/delete/clear`，从未 `set`；
  且原请求拦截器直接返回“响应 Promise”给 Axios 会把响应当 config，重演缓存那段
  `toUpperCase` 错误。
- 改为可调用的 request 包装器：只对相同 method+url+params/data 的并发 POST/PUT/DELETE
  共享同一 Promise，结束后 `finally` 清理；FormData 和 `_skipDedupe` 跳过；保留
  get/post/put/delete/defaults/interceptors 兼容。
- 无头 Chrome 实测：同 payload 并发 2 次只产生 1 个 POST、1 条 DB 记录、两个调用共享同一
  响应；不同 payload 两个请求都成功；完成后再次同 payload 调用会正常发送。
- 39 个路由巡检只有浏览器 unload policy 提示，无应用错误；`npm run build` 通过；
  本轮仅改前端，后端基线仍为 133 tests。

## 第 25 轮（最终清理）

- `StringUtils.randomString/randomNumeric` 与 `CryptoUtils.generateSalt` 由 `java.util.Random`
  改为静态 `SecureRandom`（虽当前无调用方，避免以后误用弱随机源）；新增反射+输出规则单测。
- 删除无调用且后端不存在的 `batchDeleteFormBindings` API 导出，路由扫描无失配项。
- 前端 `npm run build` 通过；`mvn -B verify`：**132 tests**（2 + 130），
  0 failures，0 errors，3 skipped。

## 第 24 轮

- 修复登录图形验证码可被重复尝试：`validateCaptcha` 在错误时不删除 captchaKey，4 字符验证码
  可被同一个 key 无限次猜测。现在失败一次即删除验证码，需重新获取；比较改为常量时间。
- 新增失败后删除 captcha key 的单元测试。
- `mvn -B verify`：**131 tests**（2 + 129），0 failures，0 errors，3 skipped。

## 第 23 轮

- 修复找回密码手机号枚举：未注册手机号不再返回“该手机号未注册”，而是与成功发送
  相同的成功响应（不生成验证码、不发送短信）。新增未注册手机号回归测试。
- 复核验证码链路：登录验证码成功后即删除、重置验证码保留尝试上限；剩余弱随机工具
  `randomString`/`randomNumeric`/`generateSalt` 无调用方，记录为待清理。
- `mvn -B verify`：**130 tests**（2 + 128），0 failures，0 errors，3 skipped。

## 第 22 轮

- 修复找回密码验证码安全问题：改用 `SecureRandom` 生成 6 位数字，代替可预测的
  `Math.random()`；验证码比较使用常量时间 `MessageDigest.isEqual`。
- 增加防暴力破解：错误验证码写入失败计数，首次失败设置 600 秒 TTL，达到 5 次后删除
  验证码与失败计数并返回 429；成功后同时清理两个 key。
- 增加 60 秒发送冷却（Redis setIfAbsent）；发送新验证码时重置失败计数。
- 短信服务未配置时不再把明文验证码写入日志；重置密码接口设置 `recordParams=false`，
  并扩展操作日志脱敏：纯 `code`、`captchaCode`、`smsCode` 等验证码字段打码，业务 `formCode` 保留。
- 进一步发现个人中心修改手机号/邮箱的验证码是可选参数，留空即可绕过；现改为必填、
  常量时间比较、5 次失败失效，发送验证码改用 SecureRandom 并加 60 秒冷却、失败计数清理。
- 清除阿里云/腾讯云/短信占位实现及个人中心日志中的明文验证码。
- 新增 4 个重置密码测试、1 个脱敏测试和个人中心免验证码绕过集成测试；
  `mvn -B verify`：**129 tests**（2 + 127），0 failures，0 errors，3 skipped。

## 第 21 轮

- 对象形式路由对比发现旧在线用户管理页调用不存在的 `/system/online-user/list`、
  `/system/online-user/kickout/{userId}`，并读取不存在的 userId/timeout/expireTime 字段。
- 改接真实接口：`GET /monitor/online/list`、`DELETE /monitor/online/{token}`；
  表格字段改为 userName/nickName/deptName/ipaddr/loginTime/onlineDuration/token；
  用本地 token 判断当前用户，并按真实字段在客户端按用户名过滤。
- 修复 `searchForm.username.value` 错误（username 是字符串，无 value 属性）。
- 前端 `npm run build` 通过；`mvn -B verify`：**123 tests**（2 + 121），
  0 failures，0 errors，3 skipped。
- 剩余未使用的 `batchDeleteFormBindings` API 仍指向缺失接口；页面未调用，留待清理。

## 第 20 轮

- 补齐缺失的表单定义导出接口 `GET /system/form-definition/export`（工作流查询权限），
  支持按 formName/formCode/status 过滤并返回 XLSX；设计器导出改指该真实路径。
- 修复表单定义管理页与 `/system/form-definition/list` 的契约失配：列表实际返回数组，
  页面改为数组 + 客户端分页；所有 `row.id` 改为实体的 `formId`。
- 修复不存在的 publish/disable 接口：改为通过现有 PUT 接口按 formId 更新 status；
  修复 formData 的 formId 判断与重置。
- 新增表单定义数组列表和 XLSX 导出的真实容器集成测试。
- 前端 `npm run build` 通过；`mvn -B verify`：**123 tests**
  （`mp-common-core` 2 + `mp-system` 121），0 failures，0 errors，3 skipped。

## 第 19 轮

- 路由对比发现工作流设计器“发起流程”调用不存在的 `/system/workflow/launch`；改为调用现有
  `/system/workflow/instance/start`（processDefinitionId/businessKey 走 query，formValues 作为变量）。
- 修正启动表单加载：`/form/start/{processKey}` 改用流程定义列表的 key，而非 definitionId；
  同时修复两处把请求返回再解构为 `data.code/data.data` 的错误层级判断。
- 新增集成测试：临时部署极简 BPMN，按设计器参数调用实例启动接口并断言返回 processInstanceId。
- 前端 `npm run build` 通过；`mvn -B verify`：**122 tests**
  （`mp-common-core` 2 + `mp-system` 120），0 failures，0 errors，3 skipped。
- 路由扫描还发现 `/system/workflow/form/designer/export` 缺失，留待下一轮处理。

## 第 18 轮

- 修复头像 URL 无法加载：上传返回 `/uploads/avatar/...`，但后端没有静态资源映射，
  Vite/Nginx 也未代理，浏览器只会拿到 SPA 的 index.html。
- 增加只读资源映射 `/uploads/avatar/**` -> 上传目录 `avatar/`；本地和 License 拦截器放行；
  Vite 与 Nginx 增加 `/uploads/avatar` 代理。头像路径只有随机 UUID 文件名和图片扩展名。
- 新增集成测试：上传头像后不带 token GET 返回的 URL，得到与上传一致的字节。
- 前端 `npm run build` 通过；`mvn -B verify`：**121 tests**
  （`mp-common-core` 2 + `mp-system` 119），0 failures，0 errors，3 skipped。

## 第 17 轮

- 修复工作流任务越权：`delegateTask`、`transferTask` 完全忽略传入的当前用户，拥有委派/转办
  权限的用户可操作任意任务；现统一校验 `task.assignee` 必须是当前用户，越权返回 403。
- 同步修复旧版 `/system/workflow/complete/{taskId}` 服务路径没有处理人校验的问题。
- 更新任务服务成功用例并新增非处理人委派/转办/旧版完成拒绝的单元测试。
- `mvn -B verify`：**120 tests**（`mp-common-core` 2 + `mp-system` 118），
  0 failures，0 errors，3 skipped。

## 第 16 轮

- 发现 WebSocket STOMP 通道完全未校验登录：`/ws/**` 被排除在 HTTP 登录拦截之外，CONNECT 的
  Authorization 头未被消费，任意匿名客户端可以订阅任意 `/queue/notification.{userId}`。
- 新增 `WebSocketAuthChannelInterceptor`：CONNECT 验证 Sa-Token 并设置用户 Principal；
  SUBSCRIBE 仅允许广播主题、用户队列和本人通知队列；SEND 仅允许 `/app/`，禁止客户端直接
  向 `/topic`、`/queue` 发布。
- 排查握手 500：`dynamic-datasource` 传递引入 Undertow WebSocket starter 与默认 Tomcat 冲突，
  导致 `ServerContainer` 缺失；从该依赖排除 `spring-boot-starter-undertow` 后握手恢复。
- 新增 6 个 STOMP 认证/订阅策略单测；`mvn -B verify`：**117 tests**
  （`mp-common-core` 2 + `mp-system` 115），0 failures，0 errors，3 skipped。
- 运行时验证：匿名 CONNECT 返回 STOMP ERROR；有效 token 连接显示 user-name=1；本人通知队列
  收到实时推送；订阅 `/queue/notification.2` 被拒绝。

## 第 15 轮

- 修复文件管理页“批量删除”：原调用不存在的 `/system/file/batch/{ids}` 路径，改为
  `DELETE /system/file/batch` 并使用 JSON 请求体，确认文案使用原始文件名。
- 给 `/system/message/stats` 增加 `system:message:query` 权限，避免任意登录用户读取全局
  消息总数/类型分布；新增普通用户 403、管理员 200 的集成测试。
- 前端 `npm run build` 通过；`mvn -B verify`：**111 tests**
  （`mp-common-core` 2 + `mp-system` 109），0 failures，0 errors，3 skipped。

## 第 14 轮

- 修复前端所有导出的 blob 配置错误：`request.get(url, { params, responseType: 'blob' })`
  把配置当成第二参数，封装将其丢弃，二进制响应会按普通文本处理。现已统一改为第三参数
  `config`，覆盖用户/角色/岗位/公告/菜单/日志/字典/部门/表单设计器导出以及通用模板下载。
- 为 `/system/user/downloadTemplate` 增加 `system:user:add` 权限；新增管理员模板为有效 xlsx、
  普通用户返回 403 的真实容器集成测试。
- 前端 `npm run build` 通过；`mvn -B verify`：**110 tests**
  （`mp-common-core` 2 + `mp-system` 108），0 failures，0 errors，3 skipped。

## 第 13 轮

- 用精确注解块审计重新检查控制器权限，补上 `/system/config/configKey/*` 和
  `/system/config/configValue/*` 的 `system:config:query` 权限。
- 修复待办标签跨用户读取：按标签 ID 查详情、按待办查标签时校验归属或
  `system:todo:query/edit`；标签修改/删除、待办绑定/解绑也加访问校验。
- 修复标签列表 XML 的 `OR/AND` 优先级，确保逻辑删除条件作用于所有标签；
  测试还发现批量关联插入未写 `relation_id`（表列无默认值，必然 500），补 ID 生成并写入 SQL。
- 新增标签越权和配置读取权限的真实容器集成测试。
- `mvn -B verify`：**109 tests**（`mp-common-core` 2 + `mp-system` 107），
  0 failures，0 errors，3 skipped。

## 第 12 轮

- 对全部 `@TableName` 实体字段和数据库列做一致性检查，发现 `FormData.submitType`
  映射了不存在的 `submit_type` 列。由于列表查询先 count，空表时不会触发检索；
  表中存在真实数据后列表接口会因 SQL 引用缺失列返回 500，已运行时复现。
- 将 `submitType` 标记为 `@TableField(exist = false)`，保留 API 字段兼容；
  增加“存在真实表单数据时列表仍可读取”的真实容器回归测试。
- `mvn -B verify`：**107 tests**（`mp-common-core` 2 + `mp-system` 105），
  0 failures，0 errors，3 skipped。

## 后续仍未完成

- 行级数据权限已接入 `@DataScope` 与 MyBatis-Plus 数据权限拦截器，已覆盖维修工单
  列表、详情与统计，用户管理读接口，以及角色用户列表与角色用户数量统计；第 43 轮
  已补齐规则管理接口和配置页面。列级/字段级过滤、其他业务查询的 menuId 绑定以及
  规则变更缓存与审计策略仍需扩展。
- V18 已补齐 `system:workflow:*` 的菜单权限定义（不默认授予普通角色）；工作流 8 个
  权限页面的路由/侧栏入口已按 `system:workflow:query` 收口。默认授予哪些业务角色
  仍由管理员决定，V18 没有擅自扩大普通角色权限。
- 不存在的资源已统一为业务 404；本次仅对 GET 路由做了动态巡检，新增写接口仍需遵守该约定。

## 第 11 轮

- 审查待办评论发现与附件相同的访问缺口：列表、数量只要求登录，任意登录用户可读他人评论。
  服务层增加待办归属校验（本人或 `system:todo:query/edit`），覆盖列表、数量、添加、修改、删除。
- 测试同时发现评论实体与数据库字段不一致：`comment_content`/`user_name` 列不存在，
  原新增评论会 500、评论内容无法回显。已用 `@TableField` 映射到 `content`/`create_by_name`，
  XML 查询补别名，移除不存在的 `like_count` 持久化映射；修改评论只更新内容字段。
- 新增真实容器集成测试覆盖越权列表/计数被拒、管理员新增和读取评论内容及用户名。
- `mvn -B verify`：**106 tests**（`mp-common-core` 2 + `mp-system` 104），
  0 failures，0 errors，3 skipped。

## 第 10 轮

- 审查任务附件接口发现：列表、计数、下载只要求登录，没有校验待办归属，任意登录用户可读取
  他人待办附件名称和内容。
- 在 `SysTaskAttachmentServiceImpl` 统一增加待办访问校验：本人可访问，非本人需
  `system:todo:query` 或 `system:todo:edit`；列表、计数、上传、下载、删除均覆盖。
- 下载控制器将业务异常映射为对应 HTTP 状态码（越权返回 403），不再全部降为 400。
- 新增真实 MySQL/Redis 集成测试，验证普通用户访问他人待办附件被拒、管理员正常下载。
- `mvn -B verify`：**105 tests**（`mp-common-core` 2 + `mp-system` 103），
  0 failures，0 errors，3 skipped。

## 第 9 轮

- 将文件名清洗、扩展名白名单和目录边界解析抽为共享 `UploadFileUtils`，用于文件和头像上传。
- 修复头像上传：原始文件名只取 basename，限制 JPG/PNG/GIF/WEBP/BMP 扩展名，写入路径必须
  位于上传根目录内。新增恶意文件名集成测试。
- 修复任务附件上传：清洗文件名与控制字符，保存前限制上传根目录；下载和删除时也拒绝
  越出附件根目录的历史路径。
- `mvn -B verify`：**104 tests**（`mp-common-core` 2 + `mp-system` 102），
  0 failures，0 errors，3 skipped。

## 第 8 轮

- 修复文件管理页的断裂调用链：上传从前端 `/common/upload` 改为受文件权限保护的
  `/system/file/upload`，下载改为按 `fileId` 调 `/system/file/{id}/download`，并正确传递
  `responseType: 'blob'`；页面显示和另存名使用原始文件名。
- 新增后端按 ID 下载接口（`system:file:query`），读取前校验上传根目录边界，返回文件字节
  和安全的 `Content-Disposition`；上传时清理原始文件名控制字符。
- 新增文件读取路径校验单测、上传后下载的 MySQL/Redis 集成测试；前端 `npm run build` 通过。
- `mvn -B verify`：**100 tests**（`mp-common-core` 2 + `mp-system` 98），
  0 failures，0 errors，3 skipped。

## 第 7 轮

- 审计剩余方法级权限：工作流待办/已办统计按当前用户过滤，个人资料与通知读取为本人范围；
  发现另一处可越出上传目录的风险：`SysFileServiceImpl.uploadFile` 直接使用原始文件名
  截取扩展名拼保存路径。
- 修复文件上传：使用文件名 basename 和白名单扩展名，解析后的目标路径必须位于上传根目录；
  删除物理文件时也校验路径，历史非法记录会跳过物理删除但移除数据库记录。
- 新增 2 个文件上传路径安全单元测试。`mvn -B verify` 合计 **97 tests**
  （`mp-common-core` 2 + `mp-system` 95），0 failures，0 errors，3 skipped。

## 第 6 轮

- 方法级权限审查发现待办完成、取消、批量完成接口只校验登录并按 ID 更新，普通用户可越权
  修改他人的待办。
- 修复：本人可操作自己的待办，非本人需要 `system:todo:edit`；不存在的 ID 返回 404；
  批量完成在任一待办无权/不存在时通过事务整体回滚。
- 在真实 MySQL/Redis 集成测试中验证本人完成、越权完成/取消、批量回滚和管理员代操作。
- `mvn -B verify`：**95 tests**（`mp-common-core` 2 + `mp-system` 93），
  0 failures，0 errors，3 skipped。

## 第 5 轮

- 收紧所有仍只校验登录的表单渲染与通用导入导出接口：
  `FormRenderController` 要求 `system:workflow:query`；`/common/import` 要求
  `system:file:upload`；`/common/export`、`/common/template/{type}` 要求
  `system:file:query`。
- 运行时发现管理员模板接口返回 500（`NoSuchFieldError: Factory`）：`testcontainers`
  带入的 `commons-compress 1.24.0` 覆盖了 POI 5.2.5 需要的 `1.25.0`；
  `easyexcel-core` 带入的旧 `poi-ooxml-schemas 4.1.2` 又与 POI 5.2.5 的
  `poi-ooxml-lite` 冲突。已显式固定 `commons-compress 1.25.0` 并排除旧 schema 包，
  新增模板生成、导出、导入往返和 EasyExcel 兼容性回归测试。
- 新增控制器权限与 Excel 回归测试，并完成 Docker 下完整 `mvn verify`。
- 合计 **94 tests**（`mp-common-core` 2 + `mp-system` 92），0 failures，0 errors，3 skipped。

## 第 4 轮

- 复核控制器权限矩阵发现 `/common/upload`、`/common/download/{filename}` 只要求登录，
  任意登录用户可直接上传或尝试下载临时目录文件。
- 上传接入 `system:file:upload`，下载接入 `system:file:query`；上传文件名由服务端随机生成，
  只保留白名单扩展名；下载拒绝路径分隔符、`..` 和越出临时目录的路径。
- 新增 4 个控制器单元测试并通过；`mvn -B verify`（Docker 可用）合计 **90 tests**，
  0 failures，0 errors，3 skipped。

## 第 3 轮

- 数据权限规则服务从 `mp-common-core` 的演示实现迁移到 `mp-system` 数据库实现：
  按当前角色与菜单查询 `sys_data_permission_rule`（启用且未删除）。
- 登录会话补齐角色 ID、角色编码和权限列表；集成测试断言会话中确实带有 `roleIds`。
- `DataScopeAspect` 改为聚合当前用户全部角色的规则；取消无实际过滤功能的旧
  `DataScopeInterceptor` Bean 注册，消除它与数据库规则服务的循环依赖。
- 通过临时规则验证：切面能从数据库读取规则并生成 `WHERE (dept_id = 10)`；验证规则已删除。
  日志措辞已明确为“只计算、尚未注入 SQL”，避免误认为过滤已强制执行。
- `mvn -B verify`：**86 tests**（`mp-common-core` 2 + `mp-system` 84），
  0 failures，0 errors，3 skipped。

## 第 2 轮

- 数据权限 SpEL 评估改为 `SimpleEvaluationContext` 只读上下文，禁止类型引用、构造器、
  Bean 引用和属性写入，阻断 `T(java.lang.Runtime)` 一类表达式执行任意代码的路径。
- 新增回归测试，确认合法上下文变量仍可比较、非法表达式返回拒绝、类型引用返回拒绝。
- `mvn -B verify` 完整通过（Docker 可用）；合计 **87 tests，0 failures，0 errors，3 skipped**。

## 第 1 轮

1. 运行 `mvn -B test` 建立基线；修复 `mp-common-core` 缺少测试依赖、占位 `@SpringBootTest`
   无启动配置、SpEL 测试表达式漏写 `#` 的问题。
2. 将数据权限相关占位测试替换为真实单元测试，并让 `DataScopeAspect` 在无登录角色时直接放行，
   避免空角色列表越界；同时改为构造器注入以支持单元测试。
3. 启动 Docker 后重新运行此前跳过的 Testcontainers 集成测试；修复 `FlywayMigrationTest`
   仍断言旧版 15 个迁移的问题，更新为 V16 并校验新的 `sys_data_permission_rule` 表。
4. 自动验证后端健康、登录、操作日志、工作流表单查询和数据权限接口，并重新生成加密 JAR
   与发布包。

## 当前质量基线

- `mvn -B verify`（Docker 可用）：`mp-common-core` 15 tests + `mp-system` 163 tests，
  合计 178 tests，0 failures，0 errors，0 skipped。
- `CachePerformanceTest` 已移除，缓存配置由 `CacheConfigContractTest` 守护，不再有默认跳过项。
- 前端 `npm run build` 通过；运行时 `/actuator/health` 为 `UP`，登录后的操作日志和表单查询正常。
- 本机宿主机后端与本地 kind Kubernetes 均运行本轮加密 JAR，health=200；
  `micro-system-6b8c845db5-ncnxp` Running，容器内 JAR SHA-256 与发布包一致。
- Flyway 最新版本为 V21：V17 新增 `sys_audit_log`，V18 补齐工作流菜单权限，V19 补齐
  数据权限菜单权限，V20 补齐标准系统菜单权限，V21 补齐 20 个遗漏的控制器权限叶子；
  当前使用独立临时 MySQL 验证，不触碰现有 3306 数据库。
- 前端路由权限契约 `npm run test:route-permissions` 覆盖 19 个受保护页面，并已纳入
  `scripts/ci-local.sh` 的构建门禁。

## 下一轮自动化优先级

1. **P1 数据权限覆盖扩展**：行级过滤已按真实菜单绑定接入维修工单列表；继续推进列级/字段级
   数据权限、规则配置界面、其余业务查询的 menuId 绑定，以及规则变更缓存与审计策略。
2. **P1 方法级权限核查**：待办 IDOR 和文件上传边界已修复；继续对通知配置、部门/菜单只读、
   本人资料等未标注方法形成明确的访问策略。另需确认工作流角色缺失
   `system:workflow:*` 菜单授权是否是产品配置问题。
3. **P2 性能验证**：旧的 `CachePerformanceTest` 已在第 35 轮移除，并由显式缓存配置契约测试
   替代；如需正式性能门禁，应另建隔离环境下的可重复基准。
4. **P2 自动化门禁**：`mvn verify`（含 Docker 集成测试）和加密包校验已通过；继续把前端
   构建与运行时 smoke 纳入同一脚本，失败时保留报告与下一轮修复计划。
5. **P2 安全与可观测性**：复核操作日志脱敏、License 到期拦截和后台任务跳过范围，补充告警
   与审计复核路径。
