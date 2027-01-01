# 更新日志

所有重要的项目变更都将记录在此文件中。

格式基于 [Keep a Changelog](https://keepachangelog.com/en/1.0.0/)，项目遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

---

## [未发布]

### 优化

- 布局顶部的切换、主题、刷新、全屏、通知和侧边栏折叠图标改为真正的
  原生按钮，补齐可访问名称与折叠状态，键盘 Tab 可到达、焦点环可见，
  切换布局后键盘焦点自动跟到另一布局的对应按钮。
- 主导航会给当前激活的顶层菜单项标记 `aria-current="page"`，路由切换后
  自动更新，屏幕阅读器也能分辨当前所在栏目。
- 主导航弹出子菜单里按 Tab 现在会关闭子菜单并移到下一个顶层菜单，
  Shift+Tab 移到上一个；不再出现菜单仍展开、焦点却回到 trigger 的状态。
- 修复主导航二级菜单把 aria-haspopup 错写成 ariahaspopup 的无障碍问题，
  键盘 Enter 打开菜单的体验更可靠；同时保留屏幕阅读器可识别的菜单语义。
- Form Studio 顶部的「从表单库打开 / 示例 / 清空」文本按钮和字段拖动排序柄
  的点击目标达到至少 24px，键盘/触控更易命中。
- Form Studio 组件库未过滤时，在结果卡上按 Esc 也会把焦点送回搜索框；
  不再只有过滤状态下才响应。
- Form Studio 用 Tab/键盘聚焦任意字段卡时会同步选中该字段，Ctrl+D 复制和
  Delete 删除等快捷键不再作用在上一个选中的字段上。
- Form Studio 搜索框提示与快捷键帮助同步说明：过滤结果卡上按 Esc 可清空
  搜索并返回搜索框。
- 组件库过滤后焦点在结果卡时，按 Esc 可清空过滤并回到搜索输入框，形成
  完整的过滤→方向键选择→Esc 返回键盘流程。
- 带内容哈希的 `/assets/` 响应补上 `Cache-Control: public, immutable`，
  进一步避免浏览器重新校验永远不变的静态资源（gzip 与一年 max-age 保留）。
- 路由页切换不再空等 300ms 淡出再挂载（out-in 过渡缩短为 50+80ms，减少
  位移效果并尊重 `prefers-reduced-motion`）；host 首次切换到 Form Studio
  由 427ms 降到 158ms，连续切换约 72–83ms。
- 生产 Nginx 为 JS/CSS/JSON/SVG 开启 gzip，并给带哈希的 `/assets/`
  加一年缓存；Form Studio 硬刷新资源传输量从 1.64MB 降至约 516KB。
- 窄屏顶部导航可通过 Tab 到达，方向键在顶级菜单间移动，Enter 展开子菜单并进入
  子项导航；Esc 收起子菜单并把焦点还给触发它的菜单项，两层菜单都有清晰焦点环。
- 窄屏下顶部主导航换到第二行，不再被用户区挤成 0 宽；Element Plus 自动生成的
  横向菜单溢出「⋯」入口获得「更多导航菜单」无障碍名称。修复了 layout 样式块
  提前闭合导致 page-loading 样式不生效的问题。
- Form Studio 的所有弹窗在窄屏下统一限宽 `calc(100vw - 24px)`：390px
  手机打开快捷键/预览/数据预览/存入表单库/从表单库打开时不再横向溢出，
  关闭按钮保持可点；快捷键标签也不再被拆成两行。
- Form Studio 新增快捷键速查：按 `?` 或点顶部「快捷键」打开面板，一次
  查看搜索组件、撤销/重做、保存草稿、复制/删除字段、组件库方向键添加
  及 Esc 清空搜索；Esc 关闭后焦点回到触发它的字段或按钮，输入文字时的
  问号不会误触。
- Form Studio 的表单库搜索框按 Esc 先清空「回访」等筛选并保留焦点，弹窗
  保持打开；搜索为空时再按 Esc 才关闭弹窗。
- Form Studio 组件库搜索按 Esc 即可清空筛选、恢复全部组件并把焦点留在
  搜索框，键盘筛选操作有了完整的退出路径。
- Form Studio 空画布直接载入示例：通过「清空」把画布清空后再点「示例」
  不再多余地弹出替换确认；画布有字段时仍保留确认，避免误丢内容。
- Form Studio 的「清空画布」「载入示例」「画布替换确认」「删除表单」
  确认对话框统一使用通过的品牌主色，确认按钮对比度达 AA。
- Form Studio 的「存入表单库」对话框使用对比度达标的品牌主色，选中的
  表单类型文字与主按钮配色通过 axe 审计；同时完成该对话框与「从表单库打开」
  的无障碍扫描。
- Form Studio 的编辑历史、分页、穿梭框、页签、步骤条、上传容器补上合法
  group 角色，上传内层重复的 aria-label 移除；axe 审计不再报告
  `aria-prohibited-attr`。
- Form Studio 多个页签字段在画布和预览中不再共用重复的 ARIA 页签/面板 id；
  改用 Vue 实例级 id 前缀，`tab` 与 `aria-controls` / `tabpanel` 关系唯一、
  可被屏幕阅读器正确关联。
- Form Studio 预览中横向溢出的表格主体现在是可用键盘聚焦的滚动区域：
  带 `role=group`、包含字段名的无障碍名称和清晰的 focus-visible 描边，
  方向键可实际横向滚动；随宽度变化动态增加或移除 tab stop。
- Form Studio 的可读性、landmark 和头像语义收尾：激活菜单、tab 计数、字段
  帮助和预览说明文字改为 AA 对比色；顶栏导航及已打开页面 tab 容器成为
  带名称的 landmark；顶部两份装饰头像标为空 alt；71 字段全量预览里的空表
  提示、表格添加一行按钮、下拉占位文字和步骤条状态也达到对比度要求。
- Form Studio 不再在应用布局的 `<main>` 内再嵌套 `<main>`：画布、组件库、
  属性检查器改成有明确 aria-label 的 `<section>` 区域，"表单画布"、"组件库"、
  "属性检查器" 可被屏幕阅读器 landmark 导航直接定位；重复 main 和嵌套
  complementary 的 axe 违规清零。
- Form Studio 预览会清理 Element Plus 留下的空或悬空
  `aria-activedescendant`：下拉关闭、自动完成输入和挂载时都不再有指向
  不存在选项的 ARIA 引用；用方向键高亮真实选项时仍保留有效引用。
- Form Studio 预览中的必填状态不再把 `aria-required` 错放到
  Select/TreeSelect/Checkbox/Table 等不支持该属性的容器上；色板与文件上传
  按钮也不再误报 aria-required，进度条补上有意义的无障碍名称，文件上传的
  嵌套可聚焦容器不再是 role=button。
- Form Studio 选项/表格列的「上移 / 下移」按钮现在会把键盘焦点移到移动后
  目标行的首个输入框，焦点和屏幕阅读器当前项都会跟随被移动的选项，不再
  停在原索引的行上。
- Form Studio 预览表格的「添加一行 / 复制 / 上移 / 下移 / 删除」现在会把
  键盘焦点移到对应的新行输入框；删掉最后一行后焦点回到「添加一行」按钮。
- Form Studio 导出 JSON 的文件名会去掉标题首尾空格与前导点，空标题回退为
  `form.json`，并安全替换文件名中不允许的字符，避免生成隐藏或非法文件。
- Form Studio 的「表单数据预览」按 Esc、点右上角 X（或遮罩）现在只关闭数据
  对话框，回到仍填好内容的表单预览；点「完成」才会关闭两层预览。
  关闭数据对话框后焦点回到「提交预览」按钮。
- Form Studio 添加/删除选项、表格列、页签或步骤后，键盘焦点会跟随到新的
  编辑行的首个输入框；删除最后一个选项/列后焦点落在「添加选项/列」按钮上，
  不再掉到页面 BODY。
- Form Studio 组件库搜索的 Ctrl/⌘+K 与 `/` 现在会选中已有查询：再次
  搜索时直接键入即可替换旧关键字，不会再一路追加；在搜索框内按
  Ctrl/⌘+K 同样生效，普通 `/` 输入不受影响。
- Form Studio 组件库的 69 张卡片现在使用 roving tabindex：整个列表只有
  一个 Tab 停靠点；↑/↓ 循环选择、Home/End 跳转、Enter 可直接添加字段，
  搜索框用 ↑/↓ 可进入过滤结果，并关联 `aria-controls` 与快捷键提示。
- Form Studio 组件库搜索支持 Ctrl/⌘ + K 或 `/` 快捷聚焦；在文本输入框、
  选项值和多行文本中按键不会被拦截，且搜索框显示快捷键提示与
  `aria-keyshortcuts`。
- Form Studio 组件库搜索现在会显示并实时播报「找到 N 个组件」，0 项时
  播报 0 并保留空结果提示，读屏用户可确认筛选结果数量。
- Form Studio 预览对话框把可见标题绑定到 `aria-labelledby`，修复使用
  自定义 header 后读屏软件对 dialog 没有可访问名称的问题。
- Form Studio 表单名称与说明输入在键盘聚焦时显示清晰的蓝色 focus-visible
  焦点环，修复 borderless 外观移除默认 outline 后看不到焦点位置的问题。
- Form Studio 载入示例、导入 JSON、从表单库载入表单后，键盘焦点会跟随到
  首个新选中的字段卡；确认弹窗关闭后不再丢失焦点到 BODY。
- Form Studio 复制字段（Ctrl+D/字段工具栏）或从组件库新增字段后，键盘焦点
  立即跟到新选中的字段卡，不会再停留在原字段上，屏幕阅读器的当前元素与
  实际选中项保持一致。
- Form Studio 撤销/重做后键盘焦点会跟随恢复出来的选中字段：删除字段后
  按 Ctrl+Z，焦点回到被恢复且已选中的字段，不再停留在旧相邻字段上；
  空画布撤销也不会把焦点丢回页面主体。
- Form Studio 删除已选字段后用键盘仍可继续：字段删除后自动选中并聚焦
  相邻字段，删除最后一个字段或清空画布后聚焦空画布提示；空状态提示
  现在是带可访问名称的键盘按钮（Enter/Space 可直接添加第一个字段）。
- Form Studio 替换文档后会重置撤销历史：载入示例、导入 JSON、清空画布
  或从表单库载入后，Ctrl+Z 不再把上一份文档的字段恢复回来；初次修复中
  发现的历史快照缓存时序问题也一并修正。
- Form Studio 的纯空白值判断已覆盖非文本控件：数字、滑块、下拉、日期、
  复选数组中的纯空白按空值处理，必填时提示「请填写此项」；日期/数字
  范围的一端为空白时提示「请完整填写范围」，不再因 `Number(' ') === 0`
  或数组长度而误通过。
- Form Studio 图片字段上传现在拒绝非图片与 2MB 以上文件，忽略被清除/再次
  选择后的过期 FileReader 结果，清空或读取完成后重置 input 以允许重选。
- Form Studio 预览校验成功后立即清掉上一次的校验警告，不再让旧警告停留
  在刚打开的表单数据预览上方；校验失败时的提示与聚焦仍保留。
- 可选文本字段的纯空白输入现在统一视为未填写，不再误触发邮箱/网址格式、
  正则或长度校验；必填字段仍提示「请填写此项」。
- Form Studio 提交预览新增受高度限制的数据对话框：图片/手写签名的
  base64 data URL 显示为「图片数据已折叠，大小」提示，避免数万字符的原始
  图片数据把弹窗撑到数千像素；「复制完整 JSON」按钮仍复制未折叠的完整数据，
  未含图片时继续显示普通 JSON 文本。
- Web 首屏按需加载：移除完整 Element Plus 插件/样式和固定厂商 chunk，
  改用按需组件样式、95 个显式图标注册表、tree-shaken ECharts 与 Dashboard
  并行统计请求；权限守卫和 Form Studio 草稿快照增加缓存。首屏 gzip 从
  459,698 B 降到 179,386 B，ECharts chunk 从 342,887 B 降到 184,446 B。

### 新增

- Form Studio 六类数值字段的检查器新增「步长」编辑控件：可修复导入的
  非法 step 配置，并继续沿用 min/max 与步长的实时一致性校验；步长控件
  带可访问名称和约束错误描述，预览仍按该步长增减。
- Form Studio 数值字段默认值现已与流程表单统一：`number` 等数值字段按
  `field.min` 初始化（非法/空值回退 0），修复 required 数字字段在预览中
  默认 0 可通过、流程开始表单却提示必填，以及 min>0 时预览初始 0 触发
  范围错误的不一致。
- Form Studio 现在阻止空字段名称进入预览或存入表单库：检查器会就地显示
  「字段名称不能为空」并通过 aria-invalid/aria-describedby 关联，校验时自动
  定位到该字段卡片。
- Form Studio 剪贴板复制在 Clipboard API 不可用而改用 textarea 回退时，
  复制完成或失败后都会把焦点还原给原按钮，键盘与辅助技术用户无需重新定位。
- Form Studio 工具栏新增「粘贴导入」：可从剪贴板读取 JSON 并复用文件导入的
  解析、校验与覆盖确认流程；空剪贴板、非法 JSON 和无权限均有明确提示。
- Form Studio 工具栏新增「复制 JSON」：与「导出 JSON」共享同一份表单定义载荷，
  可通过剪贴板 API 或兼容 textarea 回退直接复制，成功后提示「JSON 已复制」。
- Form Studio 表单库新增受权限控制的「删除」操作：带表单名的确认提示，取消
  不产生请求，确认后调用后端删除接口并即时刷新列表、数量，删除失败保留原列表。
- Form Studio「从表单库打开」新增即时搜索：支持按表单名称、编码或备注过滤，
  显示当前匹配数/总数，并提供无结果提示；打开时自动聚焦搜索框。
- Form Studio 选项/列 Key 改名时，画布已选值会同步迁移：单值替换、多选数组
  映射、表格行对象复制并重命名对应属性 Key；自由输入建议字段的键入值保持不变。
- Form Studio 删除选项或表格列时，现在会同步清理画布中相应的已选值 / 行对象
  属性，避免预览和提交时继续携带已删除选项的旧值。
- Form Studio 的「添加选项 / 添加列」现在会从已有项推导下一个不冲突的
  显示名称与值（如删除 `option_3` 后再添加会得到 `option_5`），避免自动生成的
  选项/列 Key 与既有项重复而立即触发校验错误。
- Form Studio 字段卡拖动/上移/下移/复制/删除按钮的可访问名称现包含字段名和
  第 N 项（不再重复「上移」等同名按钮），拖动柄支持 ArrowUp/ArrowDown
  键盘排序，并在移动后保留焦点。
- Form Studio 表格列 Key 现在按字段 Key 的规则校验：必须以字母或下划线开头、
  仅含字母数字下划线、拒绝首尾空格与 `__proto__` 等保留名，并定位到具体列。
- Form Studio 各类表格行新增上移/下移操作（首行禁用上移、末行禁用下移，带
  序号的可访问按钮名）；分页表格移行会自动跳到目标行所在页，行内列值随整行
  一起移动不丢失。
- Form Studio 的下拉、单选、多选、树选择、分段等选项列表及表格列新增上移/下移
  排序按钮，首尾自动禁用，并使用带序号的选项/列可访问名称；排序保持选中值
  与表格行数据按列 Key 对齐不丢失。
- Form Studio 分页表格新增「复制」行操作并修复添加行后翻页不可见的问题：
  第 1 页添加新行会自动跳到新行所在末页；复制行按源行下方插入全部列值；
  跨页复制或删除后页会自动定位到包含新行/仍有效的一页。
- Form Studio 组件库扩展至 69 类：新增单选表格、多选表格、合计表格、序号表格，
  以及身份证号、银行卡号、车牌号、邮政编码四类格式输入。合计表格对可转数字
  列自动求和，序号表格自动生成行序号；单选/多选表格将勾选值写回数组模型，
  四类格式输入提供身份证校验码、Luhn、车牌和邮编校验。
- Form Studio 组件库扩展至 61 类：新增「分页表格」，支持配置列、每页行数
  （1–20，默认 3）、页码/上一页/下一页、总数显示；分页只切片渲染，
  编辑/删除按全局行索引更新模型，删除导致页数减少时自动收敛到有效页。
- Form Studio 组件库达到 60 类：新增「表格输入」组件，支持配置列标题/列 Key、
  添加与删除行、单元格编辑、空行阻断必填校验和重复/空白列校验；同时修复上传
  文件名 watcher 对任意数组字段执行字符串化导致行对象变成 `[object Object]`
  的缺陷，数组值只在 upload 字段参与该归一化。
- Form Studio 外壳标签页操作按钮补齐 `role="button"`、`tabindex="0"`、
  `aria-label="标签页操作"` 与 title；桌面/移动模板同步，AX 扫描无名控件
  由 1 降为 0，键盘 Enter 可打开标签页操作菜单。
- Form Studio 树节点 JSON 编辑器随撤销/重做同步 options：新增对选中字段
  `options` 的深度监听，修复撤销后文本仍显示上次应用的新节点数据的问题，
  并在 options 变化时清掉旧 JSON 校验错误。
- Form Studio 树形多选检查器新增「可搜索」开关：与树形选择一致地按字段
  `filterable` 状态渲染，关闭后表单 schema 与 FieldControl 的 tree-select
  同步禁用关键字过滤；补充源码契约和无障碍名称。
- Form Studio 导入 JSON 与从表单库载入时，如果当前画布已有字段会先确认
  “将替换当前画布中的 N 个字段”；取消保留原文档，确认后才替换画布和表单身份，
  空画布导入仍直接执行。
- Form Studio 字段 Key 重命名会迁移画布已填写的值：新增
  `moveWorkflowFieldValue`，检查器改为显式 rename session；空 Key
  仍校验并保留最后值，重复/非法 Key 不覆盖其它字段，失焦后重新编辑取
  当前值，草稿自动保存和刷新恢复保持改名后的 Key 与值。
- Form Studio 组件库扩展至 **59 类**：新增提及输入、数值范围、时间选择范围、
  卡片单选、卡片多选、树形复选、手写签名与图片选择 8 类控件；支持范围完整性
  与顺序校验、@ 提及建议、卡片/树形选择、Canvas 手写签名及图片本地预览。
- Form Studio 组件库扩展至 **51 类**：新增邮箱/网址/电话/搜索语义输入、
  按钮单选/多选、树形多选、级联多选、标签输入、周选择、年份范围、时间选择、
  金额、百分比、多日期与虚拟化下拉 16 类组件；级联多选使用
  `emitPath:false` 的叶子值数组，支持校验、默认值、预览与提交往返。
- Form Studio 组件库扩展至 35 类：新增密码输入（可切换显示、禁用密码管理器
  自动填充）、多选下拉、年份选择、月份范围、分段选择与区间滑块 6 类组件；
  支持选项/数组默认值、范围与文本约束校验、无障碍属性透传及预览提交。
- Form Studio 组件库再扩展 6 类：自动完成、月份选择、时间范围、日期时间范围、
  进度条、步骤条；支持建议筛选、范围数组、进度数值、步骤编辑/当前步骤与
  预览提交，组件库现提供 29 类组件。
- Form Studio 组件库再扩展 5 类：日期范围、颜色选择、标签输入、穿梭框、文件上传；
  支持选项复用、导入导出 schema、预览提交和本地文件选择，组件库现提供 23 类组件。
- Form Studio 保留字段 Key 防护：禁止 `__proto__`、`constructor`、`toString`
  等 JS 原型链名称作为字段 Key，避免与预览模型/错误表的原型属性冲突；实时校验、
  字段徽标和预览拦截统一生效。
- Form Studio 文本校验：单行/多行文本字段可配置最小长度、最大长度、正则表达式
  与格式提示；预览显示字段级错误并在输入变化后即时清除，非法正则给出可读提示。
- Form Studio 数字字段范围校验兜底；存入表单库的 schema 保留文本校验配置。
- Form Studio 组件库扩展：新增树形选择、级联选择、滑块、评分、时间/日期时间
  选择、标签页和提示说明 8 类组件，支持层级 JSON 校验、页签编辑、提示语气
  切换与预览；组件库现提供 18 类组件。
- Form Studio 表单构建器升级：加入撤销/重做历史（按钮与键盘快捷键）、组件库
  实时搜索与空态、Ctrl/⌘+D 复制、Delete/Backspace 删除以及 Ctrl/⌘+S 保存草稿；
  字段输入框聚焦时不会误触删除快捷键。
- Form Studio 键盘可达性：字段卡片可按 Tab 聚焦并用 Enter/Space 选择，补充
  `aria-current`、`aria-keyshortcuts` 与保存状态 live region；修复输入框内原生
  Ctrl/⌘+Z 撤销被抢占，以及工具栏按钮聚焦时 Backspace 误删字段的问题。
- Form Studio 字段 Key 实时校验：空值、非法格式和重复 Key 在检查器与字段卡片上
  即时提示，并在预览前拦截；存入表单库复用同一校验，避免重复 Key 覆盖预览数据。

### 修复

- Form Studio 的自动完成、树形复选和穿梭框补齐可访问名称：外层
  combobox、每个树节点的 checkbox 及左右移动按钮不再依赖无语义图标或空
  label，屏幕阅读器可区分「树形复选，华东大区 / 杭州」「穿梭框，移至右侧」
  等控件。
- Form Studio 开关字段勾选「必填项」后现在确实要求开关处于开启状态；
  关闭状态下预览和流程表单校验都会提示「请填写此项」。
- Form Studio 导入 JSON 时，自动生成的 `field_N` 会避开同批显式占用的 Key，
  不再出现“已导入但立即 Key 重复”的新导入表单。
- Form Studio 非法树节点 JSON 草稿在点击其他字段时不再被静默丢弃：存在校验
  错误时阻止切换、添加或复制字段并显示提示，保留用户正在编辑的 JSON。
- 任务表单和启动表单加载失败时不再显示“没有配置表单”：会展示错误和重试，
  加载期间禁用提交，并用请求序号避免过期响应覆盖新表单。
- Form Studio 的待迁移字段 Key 现在会被保留：字段 Key 冲突未解除时另一字段
  不能再占用它的旧 Key，冲突解除后会循环重新对账并依次迁移所有字段的值，
  避免覆盖另一个字段及自身原始值。
- Form Studio 的树节点 JSON 在未失焦时改用 input 事件调度并先提交待处理
  文本：600ms 自动保存、Ctrl+S 和预览前都会校验并应用新 JSON；非法 JSON
  显示错误并保留上次有效选项，避免刷新后新节点配置丢失。
- Form Studio 的选项/列 Key 输入改为本地草稿，失焦、Ctrl+S、自动保存和
  pagehide 时才把新 Key 与 `canvasModel` 的旧值迁移原子提交；未失焦的编辑
  不再被 260ms 历史快照或 600ms 草稿保存复制成「新 Key + 旧数据」的孤立状态，
  重复 Key 也会回退并提示。
- Form Studio 在树/级联字段的「树节点数据」中删除已选节点后会清理对应
  `canvasModel` 旧值（含多选数组与级联路径），避免必填校验被过期选择绕过。
- Form Studio 把下拉选项/表格列的 Key 改成已存在的值时，会立即回退并提示
  重复，不再先迁移旧值造成另一列或被引用选项的数据丢失；唯一的新 Key 仍会
  正常同步迁移已有值。
- Form Studio 保留显式保存的空选项列表，不再把删除全部选项的 tags/autocomplete
  恢复成模板默认值；禁用字段的选项与约束配置错误也会在预览和存入表单库前提示。
- Form Studio 修复字段重排后撤销的丢失重做：历史快照对 `canvasModel` 的 key
  按排序后的规范化顺序序列化，避免恢复键序变化被误判为新状态而把重做条目覆盖。
- Form Studio 的时间选择器及时间选择范围现在会拦截无效配置：开始/结束时间须为
  HH:mm，步长须为正的 HH:mm 时长，开始时间不能晚于结束时间；不再允许带空选项
  列表的时间字段通过预览或保存。
- Form Studio 的表单编码、类型和“保存后立即发布”现在会随其他内容自动保存到
  本地草稿；刷新后会恢复这些表单库身份配置，不再悄悄回到旧值。
- Form Studio 禁用的树形复选现在会把 disabled 传给它内部的每个树节点，空格、
  屏幕阅读器等辅助技术操作不会再勾选并写回被禁用的字段。
- Form Studio 会阻止保存或预览带重复可见名称的下拉选项和表格列标题：现在提示
  「选项显示名称“X”重复」或「列标题“X”重复」，避免标签相同而无法辨认。
- Form Studio 的合计表格在数字列拖到第一列后不再漏算：合计行会按列配置给所有
  数字列求和，并把“合计”移到第一个非数字列或操作列。
- Form Studio 数值字段（number/amount/percent/slider/progress/rate）与数值区间
  在运行时收到非数字或 NaN 时现在立即提示「请输入有效数字」，不再通过必填
  校验并进入预览。
- Form Studio 的树形复选预览重新打开或值被外部重置后会同步清空旧的树勾选，
  不再显示已勾选却以空模型提交并报必填错误；重新勾选并提交的数据正确。
- Form Studio 的签名画布不再把一次没有笔画的点击当作签名：只有真正画线后
  才生成 PNG 并满足必填校验，空白画布或已有签名上的无笔画点击保持不变。
- Form Studio 删除与幸存字段重复 Key 的字段后，会回放此前被重复错误拦住的
  字段 Key 值迁移；幸存字段保留自己的输入，不再被删除字段的旧值覆盖。
- Form Studio 预览校验失败后能正确聚焦空分页表格：跳过禁用按钮并优先聚焦
  “添加一行”，避免 `focus()` 无效导致焦点留在上一字段。
- Form Studio 的金额、百分比、滑块、滑块范围和进度条在未填写显式边界时，
  预览校验和画布值夹取现在与控件一致：金额默认最小 0，百分比/滑块/滑块范围/
  进度条默认 0–100，评分默认最高 5；显式边界仍优先，非法显式配置不会被当作
  缺省值悄然回退。
- Form Studio 的时间选择范围在必填或校验失败时，起止两个时间选择器的原生
  combobox 现在都会同步 `aria-invalid`、`aria-required` 和
  `aria-describedby`，读屏器能关联到“请填写此项”或“请完整填写范围”错误。
- Form Studio 手写签名不再是纯指针控件：新增可用键盘聚焦的“上传签名图片”
  按钮，支持 PNG/JPEG/WebP（最大 2MB）并转成同一种 data URL 签名值；清空
  签名会重置文件输入，非法类型与读取失败都有提示，键盘用户也能满足必填签名。
- Form Studio 保存到表单库、启动流程和任务办理表单不再丢弃标题、分割线、
  标签页、提示说明和步骤条等结构字段：表单库 schema 保留结构内容，运行时
  表单也按字段类型渲染并展示辅助说明。
- Form Studio 的进度条字段现在沿用配置的 min/max/step：校验、边界夹取、
  检查器、表单库 schema 与 `FieldControl` 均按数值类型处理，并补齐
  aria-valuemin/aria-valuemax、invalid、required、describedby 的同步。
- Form Studio 的分割线、页签和步骤条现在会显示配置的「辅助说明」：此前检查器
  可以填写、schema 会保存、工作流运行时也会显示，但构建器画布与预览把它
  静默忽略了；现在两侧都显示，并为页签、步骤条关联 `aria-describedby`。
- Form Studio 的数值字段不再放行非法步长：导入的 `step: 0`、负数、非数字或
  `Infinity` 会显示「步长需为大于 0 的数字」并阻断预览，修正为合法数字后
  自动清错，数字字符串 `"0.5"` 与未设置 step 的字段仍可使用默认步长。
- Form Studio 的可选范围字段不再接受只填一端的半填值：一旦填了任意端，必须
  同时填写另一端，否则预览和流程表单规则都会提示「请完整填写范围」；真正为空
  的可选范围仍可省略，必填全空则提示「请填写此项」。
- Form Studio 的日期/时间范围字段（日期范围、时间范围、日期时间范围、月份范围、
  年份范围）在共享校验中补齐完整性检查与结束值早于起始值的顺序检查；半填或
  反向范围现在会在预览/流程表单校验时给出中文提示，而不是漏过。
- Form Studio 复杂控件（下拉、日期/时间、树选择、级联、滑块、开关、上传等）的
  校验状态现在会同步到屏幕阅读器实际聚焦的 input / combobox / slider /
  switch / button 节点，而不只留在外层 wrapper 上；同时处理 DatePicker 与
  Cascader 的 fragment 根节点，修复预览校验失败时内部控件缺少
  `aria-invalid`、`aria-required` 和错误描述关联的问题。
- Form Studio 数值控件（数字、金额、百分比、数值区间）的错误与必填状态现在会
  同步到屏幕阅读器实际聚焦的内部 spinbutton，预览校验失败、纠错后都能获得
  正确的 `aria-invalid` 与错误描述；检查器数字边界、长度、最高分和分页大小
  输入同样同步，修复了语义状态只停留在外层 wrapper 的问题。
- Form Studio 导入的非法数字配置不再在字段被自动选中时消失：检查器的数值
  `min`/`max`、文本长度、分页表格 `pageSize` 等输入改用受控绑定，保留原值并
  持续显示约束错误；用户输入合法数字后才写回，画布值会同步钳制。新增文本
  长度非法提示「最小长度需为非负整数」「最大长度需为非负整数」。
- Form Studio 不再静默忽略非数字的数值范围配置：数字、滑块、金额、百分比、
  数值区间的非法 min/max 现在提示「最小值需为数字」「最大值需为数字」，
  导入表单定义后可在卡片与预览前发现，不再被当成有效配置。
- Form Studio 调整数字、百分比、滑块、金额、评分或数值区间的 min/max 后，
  画布中已经填写但超出新范围的值会立即夹到边界并同步草稿与撤销历史，不再
  等到打开预览才被静默替换；非法的 min > max 配置不夹取值，继续显示校验提示。
- Form Studio 数字输入修改最小值/最大值后，读屏可获取到最新的数值范围：
  number、amount、percent 及 number-range 两端输入的
  `aria-valuemin`/`aria-valuemax` 会随 `min`/`max` 同步更新，不再停留于初始值。
- Form Studio 百分比输入现在遵循检查器中配置的数值范围（缺省仍为 0..100），
  修复设置 min20/max80 后预览初始值仍是 0、随即报「不能小于 20」的问题。
- Form Studio 评分的最高分配置新增共享校验：`max` 必须为 1 到 10 的整数，
  非法配置在预览与流程表单规则提示「最高分需为 1 到 10 的整数」；未设置
  `max` 时按默认 5 星执行越界检查。
- Form Studio 的共享校验补齐滑块、区间滑块、评分的数值边界：超出配置的
  `min` / `max` 时预览与流程表单会显示对应提示，区间滑块还会检查两端是否完整
  以及起点是否大于终点，避免持久化或接口传入值绕过控件自身的范围限制。
- Form Studio 修复必填评分字段初始 0 星也能通过校验：现在零值视为「未评分」，
  必填评分在预览与工作流提交时会提示「请填写此项」；选择星级后错误自动清除，
  可选评分仍可保持未选择。
- Form Studio 修复字段 Key 冲突解除后旧值丢失：现在解除重复 Key 后会在
  同一次更新中按快照批量迁移待处理字段的值，字段 Key 互换也不会再被顺序
  迁移覆盖；预览、导出和流程表单继续拿到原字段的值而不是默认值。
- Form Studio 表单库加载失败不再伪装成空库：弹窗显示「表单库加载失败，请重试」
  的警示与重试按钮，搜索框仍自动聚焦；解除故障后点击重试可恢复列表与计数。
- Form Studio 预览验证失败时，会把焦点移回并滚动到首个无效字段的真实输入控件，
  让键盘和读屏用户可以直接修正错误，而不是继续停在「提交预览」按钮上。
- Form Studio 本机草稿写入失败（如 localStorage 配额满或隐私模式禁用存储）
  不再静默：顶部保存状态会变红并提示「草稿保存失败：本机存储不可用，请先导出
  JSON」，恢复写入成功后自动清除错误状态；读取本地草稿失败也有提示。
- Form Studio 校验定位体验：字段 Key / 约束 / 选项 / 树 JSON 不合法而阻断
  预览或存入表单库时，自动选中首个问题字段、滚动到视口中央并把焦点移到字段卡；
  字段卡带稳定 `data-field-id`，错误 Toast 仍保留字段名。
- Form Studio 树节点 JSON 校验门禁：树形/级联控件输入非法 JSON 时，
  除了检查器提示外，现在还会阻断预览与存入表单库，不再静默沿用旧选项；
  警告会带出字段名称，改正 JSON 后错误自动清除并恢复预览。
- Form Studio 导入/恢复字段时规范化 ID：字符串 ID 去空白、数字转字符串，
  重复/空白/非字符串 ID 重新生成，生成值再冲突时继续重试，避免字段卡 key、
  错误映射和 ARIA ID 共用节点；字段 serial 扫描对非字符串 ID 类型安全。
- Form Studio 必填单行文本、多行文本和自动完成字段现在拒绝只含空格的输入；
  数字字段空的 `min` / `max` 字符串边界不再被当作 0 并产生「不能小于 」提示。
- 修复 Form Studio 禁用字段仍被选项配置校验拦截的问题：禁用的空选项下拉选择、
  单选、多选或穿梭框不再显示「选项有误」或阻止预览/存入表单库；重新启用后
  立即恢复校验，字段 Key 合法性不受影响。
- Form Studio 增加字段约束配置的前置校验：最小长度大于最大长度、非法正则表达式、
  数字/滑块最小值大于最大值都会在字段卡和检查器提示（含 ARIA 关联），并在
  预览或存入表单库前拦截；工作流动态表单规则也优先返回约束配置错误。
- Form Studio 增加选项配置合法性校验：下拉选择/单选/多选/穿梭框至少需要一个
  选项，拒绝空显示名称、空值和重复选项值；字段卡标记「选项有误」，检查器
  提示及 `aria-invalid`/`aria-describedby` 同步更新，并在预览/存入表单库前拦截；
  工作流动态表单规则同样优先返回无效选项配置错误。
- 修复 Form Studio 导入 JSON 时选项数组含 `null` 导致读取 `label` 抛错、整份
  表单导入失败的问题：复用 `normalizeWorkflowFormOptions` 过滤空值并规范化
  标量选项；字段类型仅接受组件模板的自有键，`constructor` 等继承名会被跳过。
- Form Studio 字段控件补全屏幕阅读器信息：共享 FieldControl 按字段名称生成
  `aria-label`，带 `aria-required`/`aria-invalid`，并把辅助说明与预览错误通过
  `aria-describedby` 关联；检查器动态选项/页签/步骤也补充了带序号的名称。
- 修复 Form Studio 清空画布并自动保存后刷新页面又被示例表单覆盖的问题：
  `restoreFromLocal` 将显式 `components: []` 视为合法草稿，刷新后保留
  空画布与表单名称；非空但全部无法归一化的旧/损坏草稿仍回退示例。
- Form Studio 在预览等 Element Plus 弹窗打开时不再误触全局快捷键（撤销/重做、
  复制、删除、保存等）；关闭弹窗后快捷键恢复。新增加 `pagehide` 与组件卸载前
  的同步草稿刷写，600ms 防抖内的最后编辑在刷新或关闭标签页时也不再丢失。
- 修复 Form Studio 撤销/重做只恢复字段结构却不恢复画布输入值的问题：
  `snapshotDraft` 纳入 `canvasModel` 并监听画布值变化记录历史，
  `restoreHistory` 用 `resetCanvasModel(state.canvasModel)` 恢复；删除字段时
  清理其孤立画布值，撤销删除可同时恢复字段与值。
- 修复 Form Studio 切换文档后沿用旧预览值的问题：导入 JSON、载入示例、从
  表单库载入或清空画布时统一重置 `canvasModel`；示例/导入也恢复默认名称与
  空表单身份，避免覆盖之前的表单库记录。本地草稿现在保存并恢复画布值。
- 修复禁用字段仍可设为必填导致无法提交：共享校验、工作流规则与 Schema
  规范化均跳过禁用字段，检查器禁用必填开关并提示原因，切换禁用时清除必填。
- 工作流启动/任务表单增加动态字段校验：共享 `workflowFieldValidationMessage`
  与 `buildWorkflowFormRules`，覆盖必填、文本长度、正则及数字范围；完成任务弹窗
  增加校验 ref/规则并在提交前强制校验，同时把弹窗表单 `:model` 改为
  `completeForm.formValues`，修复规则读取不到实际字段值的问题。
- 修复工作流启动/任务表单无法消费 Form Studio Schema：`start-process` 改读
  `formContent` 并接入共享 `FieldControl`；`task` 修复任务表单 URL 多余反斜杠、
  `{fields}` 对象解析、默认值初始化、提交时忽略 `formValues`，同时兼容
  `/task/todo` 的 List 响应；新增 schema 契约测试和本地 CI 门禁。
- 修复密码重置、个人改密、批量重置密码后已有会话和 refresh token 仍有效的问题：
  `AuthService` 增加按用户索引的 refresh token，新增 `revokeUserSessions` 统一
  删除该用户的全部 refresh token 并注销 Sa-Token 会话；禁用、删除用户也改用该
  入口，避免重新启用后旧 refresh token 复活。新增真实 MySQL/Redis 回归覆盖
  重置/改密/批量重置后的旧 access 与 refresh 失效。
- 修复禁用或删除用户后现有 access token 仍可使用、旧一次性 refresh token 仍可换取新
  token 的问题：`AuthService.refreshToken` 先校验用户存在且启用；禁用（含状态接口和
  普通编辑接口）及单个/批量删除用户时调用 `StpUtil.logout(userId)` 撤销全部会话；
  权限、角色查询增加 `sys_user` 启用且未删除的防御条件。新增真实 MySQL/Redis 集成
  回归，覆盖旧 access/refresh 失效、用户恢复后重新登录与删除路径。
- 修复首页与岗位用户统计绕过 `sys_user` 数据范围的问题：
  `SysIndexServiceImpl.getStatistics`、`getUserDistribution`、
  `getDeptUserDistribution` 和 `SysPostServiceImpl.getPostStats` 增加
  `@DataScope(type = "sys_user", menuId = 6301L)`；新增 dashboard 用户计数、
  性别/状态/部门分布与岗位统计的集成回归。
- 修复部门用户数量统计可绕过 `sys_user` 数据范围的问题：
  `SysDeptServiceImpl.getDeptStats`、`getDeptUserCount`、
  `getDeptWithChildrenUserCount` 增加 `@DataScope(type = "sys_user", menuId = 6301L)`；
  新增部门根/子部门计数、stats 与无参 totalUserCount 的集成回归。
- 修复角色用户列表与角色统计的用户数量绕过 `sys_user` 数据范围的问题：
  `SysRoleServiceImpl.getRoleUsers`、`getRoleStats`、`getRoleUserCount`、
  `selectRolePage` 应用 `@DataScope(type = "sys_user", menuId = 6301L)`；角色用户
  查询与用户数量 SQL 改为以 `sys_user` 为外层表的子查询，避免联表同名列歧义。
  新增真实容器集成回归，覆盖规则过滤、管理员不受限与移除规则后恢复。
- 修复任务附件存储路径脱离 `file.upload.path` 的问题：`SysTaskAttachmentServiceImpl`
  不再写死 `$HOME/micro-platform/uploads/attachments`，统一使用配置的上传根目录下的
  `attachments`；上传、下载、删除共用同一路径边界。补齐集成测试对物理文件位置和
  删除后文件消失的断言，避免附件再次落在备份与安装目录之外。
- 修复 `upgrade.sh` 的 release 清理策略：按目录实际 mtime 从新到旧排序，按 realpath
  识别并保留 `current`，固定保留当前 + 最近两个旧版本；新增
  `scripts/test-upgrade-retention.sh` 与 CI 门禁，避免删掉较新的回滚版本。
- 修复 process 模式服务启动时继承 `upgrade.sh` 的 FD 9 升级锁、导致服务运行期间
  后续升级一直提示“已有升级在执行”的问题；`service_start_process` 现在在启动
  `run-jar.sh` 子进程时显式关闭 FD 9，并新增 `scripts/test-upgrade-lock.py` 回归
  及 `ci-local.sh` 门禁。
- 补齐 20 个控制器已引用但缺失于 `sys_menu` 的权限种子（V21）：审计日志、文件、表单数据、
  消息、通知发送、WebSocket 与首页统计权限现在可以授予非管理员角色；权限以 `INSERT IGNORE`
  的 type=3 叶子补齐，不默认授予任何角色，不改变接口原有权限判断。
- 修复个人中心资料更新批量赋值：`/system/user/profile` 现在只应用 `nickname`、`gender`
  字段白名单，并校验昵称和性别；请求中的 phone/email 不能再绕过验证码接口，也无法修改
  username、password、status、deptId、deleted 等字段。
- 修复 `SecurityUtil` 权限兜底仍信任登录权限快照的问题：`hasPermission` /
  `hasAnyPermission` 改为调用 `StpUtil.hasPermission` 实时查询，不再使用
  `LoginUser.permissions` 或 `roleCodes.contains("admin")`；修复角色/菜单停用后旧 token
  仍可访问他人待办附件、评论、标签的越权风险。新增角色 11 菜单 6311（`system:todo:query`）
  临时授予/停用/移除的回归测试。
- 修复数据权限依赖登录 `LoginUser.roleIds` 快照导致角色停用/恢复后旧会话误拒或越权的问题：
  `DataScopeAspect` 改为通过 `IDataScopeService.getActiveRoleIdsByUserId` 实时查询数据库
  当前启用的角色（`sys_role.status=1 AND deleted=0`），角色恢复后旧 token 无需重新登录
  即可恢复数据权限；同步补齐旧快照不生效、当前无启用角色返回 403 的测试。
- 修复禁用角色或菜单后已登录 token 权限未即时失效的问题：
  `SysUserMapper.selectPermissionsByUserId` 现连接 `sys_role` 并过滤
  `r.status = 1`、`r.deleted = 0`、`m.status = 1`，与角色编码查询保持一致。
- 已登录但无角色时 `@DataScope` 不再注入 `1 = 0`（Druid Wall 会将其判为恒假条件并返回 500），
  改为返回明确的 403 业务异常；新增角色停用、菜单停用和无角色回归测试。
- 修复用户导出绕过部门筛选并泄露密码哈希的问题：用户列表与导出共用 `deptId` 条件，
  导出改用 `SysUserExportDTO` 字段白名单（去掉 password、登录 IP、密码更新时间及
  roleIds 等内部字段）；同时让 `@DataScope` 的表名匹配去首尾空白且忽略大小写，
  避免合法表名因大小写差异而静默丢失行级规则。
- 将 4xx 业务异常的日志级别从 ERROR 调整为 WARN，5xx 业务异常仍记 ERROR，
  避免预期的鉴权/校验/不存在结果淹没真正的服务端错误；新增异常日志级别回归测试。

### 测试

- 本地 CI 的 `npm run build` 步骤新增 `npm run test:route-permissions` 门禁，确保
  19 个受保护页面的 route/layout 权限元数据一致性检查随本地构建运行。

### 新增

- 新增本地 Kubernetes（kind）部署资产 `deploy/k8s/`：包含集群配置、MySQL/Redis/后端/前端
  的 manifest、kustomization、Nginx 反代配置、镜像构建与加载脚本、部署脚本及使用说明。
  默认在本机 `18080` 暴露前端、`18082` 暴露后端 NodePort，数据库与 Redis 密码来自本地
  随机 Secret；DB 初始化经 Flyway 21 个迁移完成，已验证登录、dashboard 和用户列表。
- 将用户读接口接入行级数据权限：分页列表 `selectUserPage` 以及
  `getVisibleUser`、`getVisibleUserDetail`、`getUserRoles`、`getUserStats`、
  `exportUser` 统一应用 `@DataScope(type = "sys_user", menuId = 6301L)`，
  超范围详情/统计/角色返回 404、导出只含范围内的行；个人中心当前用户资料不受影响。
  V20 的 `system:user:query` 菜单授权与 `sys_user` 表行级规则现在可以配合生效；
  没有匹配规则时保持原查询结果，管理员的通配菜单权限不会被改变。
- 新增 V20 标准系统菜单权限种子：补齐“系统管理”目录、12 个后台页面的
  `query` 权限及 30 个操作权限，普通角色可在角色管理中选择授权；不默认授予
  任何角色，不恢复已删除的旧模块菜单。发布后空库/已有库均成功迁移，临时角色实测：
  授权前访问用户列表 403，仅授予用户查询菜单权限后 200，新增用户与角色列表仍 403。
- 补齐 11 个后台管理页面的路由 `meta.permission`，直接访问 URL 也会被权限守卫
  重定向；为 `GET /system/notice/stats/{noticeId}` 补上 `system:notice:query`
  权限，并在契约测试与集成测试中固定。
- 修复消息中心批量发送无法解析 JSON、指定接收人的批量消息被所有人看到且共享
  已读状态的问题：批量发送与 `receiverId=0` 全员发送均按接收人生成独立消息副本。
- 数据权限规则管理补齐：V19 新增 `system:data-permission:*` 菜单权限（不默认授权），
  新增仅校验并保存行级规则的分页/增删改接口，以及「系统管理 → 数据权限」配置页面；
  修复此前规则只能手写 SQL、普通角色无法配置的缺口。
- 补齐工作流权限菜单种子 V18：新增 10 个 `system:workflow:*` 权限（查询、启动、办理、
  删除、挂起、激活、保存、部署、委派、转办），管理员可在角色管理中按需授权；不默认
  授予普通角色。`FlywayMigrationTest` 通过真实迁移断言权限集合。
- 数据权限行级过滤真正接入 SQL：新增 `@DataScope(type, menuId)` 线程上下文、
  `DataPermissionSqlHandler` 与 MyBatis-Plus `DataPermissionInterceptor`，按角色/菜单
  读取规则、多角色 OR 并集、无角色 `1=0`，严格 SQL 解析失败即中止；维修工单列表首批接入，
  全量 155 tests。
- V17 Flyway 迁移创建 `sys_audit_log` 表（含索引），修复审计日志 list/stats 等接口 500。
- License 运行期到期强制：业务请求按当前时间实时判断，后台定时任务同步跳过。
- License 时钟回拨检测：本地时间水位持久化，重启后仍生效。
- 授权状态页新增“重新加载”按钮，并在无效/过期时提示业务已停用。
- 交付 JAR 使用 ClassFinal 1.4.2 做字节码加密，覆盖应用类和 `mp-common-*` 项目模块；
  `package.sh` 只分发加密 JAR。
- 新增 `scripts/run-jar.sh`，统一为 systemd、process 模式和容器启动添加 javaagent。
- V16 迁移：补齐 `sys_data_permission_rule` 表，数据权限规则接口增加权限校验。
- 恢复 `mp-common-core` 测试依赖并把无启动配置的占位测试替换为可执行单元测试；
  修正数据权限 SpEL 测试表达式，补数据权限切面无登录角色时的安全放行。

### 新增（Form Studio）

- 苹果风可视化表单构建器 `/tool/build`：三栏玻璃面板、10 类字段组件、拖拽/点击添加、
  上下移动、复制、删除、半宽布局、右侧实时属性检查器。
- 支持草稿自动保存到本地、JSON 导入导出、示例表单、响应式预览和必填校验。
- Form Studio 支持“存入表单库”：按编码自动新增/更新表单定义，生成 `formSchema.fields`，
  可选普通/流程类型和立即发布。
- Form Studio 支持“从表单库打开”：选择已有表单定义后回填画布、表单编码、描述和发布状态。

### 优化

- 强制模式到期时返回 HTTP 403（`code=40301`），登录与 License 管理入口保留用于续期。
- `verify-package.sh` 校验 ClassFinal agent、密文条目和明文源码缺失。
- 补齐全量打包所需的 `commons-lang3` 依赖，并修复数据权限切面/配置的既有编译错误。

### 修复

- 工作流 8 个需要 `system:workflow:query` 的页面补齐静态路由和侧栏入口权限：
  无权限用户不再看到入口，直接访问会被重定向到首页；“我的待办/任务管理”保持自服务
  可访问。新增 `npm run test:route-permissions` 元数据契约测试。
- 维修工单详情与统计绕过列表的可见性限制：详情改用带同一 `@DataScope` 与
  `WorkOrderAccess.assertCanView` 的 `getVisibleWorkOrder`（主详情与协作详情共用），
  stats 的 total/各状态计数改用带可见性过滤的查询；补越权详情与统计口径集成回归，
  并让 `DataScopeAspect` 不再把正常的 403/404 业务拒绝写成 ERROR 堆栈，全量 157 tests。
- 资源不存在统一返回业务 404：管理员 GET 路由巡检发现用户详情/角色、用户统计和流程定义
  BPMN 4 个接口在不存在 ID 上仍返回业务 500；修复并把 `mp-system` 中 30 处默认 500 的
  “不存在”异常统一为业务 404，保留原有错误提示，扩展缺失资源审计回归，全量 146 tests。
- 修复 License 仅在启动时校验、运行中到期或重新加载过期文件后仍可使用的问题。
- 数据权限条件生成按目标 `tableName` 与行级 `permissionType=1` 过滤规则，避免跨表/列级规则被拼入 WHERE；本轮已由 MyBatis-Plus 数据权限拦截器把条件应用到维修工单列表查询（列级过滤仍未实现）。
- 工作流统计/任务查询的非法日期参数改为业务 400（原统计 500、待办静默忽略）；已办任务补齐 `startTime`/`endTime` 完成时间筛选，结束日期按次日零点开区间；补 3 个回归测试，全量 146 tests。
- 真正启用 Caffeine 缓存（此前缺 `@EnableCaching` 导致 `@Cacheable/@CacheEvict` 全部无效）：
  修正部门过滤缓存 key（不存在的 `dictType` → `deptName+status`）、修复自调用缓存绕过，
  补齐部门增改删/状态修改与流程定义 suspend/activate 的缓存失效。
- 缺少必填 query 参数或参数类型不匹配不再返回 500，GlobalExceptionHandler 统一返回
  `code=400` 与具体参数名。
- 修复 `WorkflowFormBindingMapper.xml` JOIN 的 `form_type` 歧义与重复列（workflow-form
  start/task/process 等接口 500）；显式列清单 + `COALESCE(b.form_schema, a.form_schema)`。
- 新增 `SysMenuMapper.xml` 补全 `selectMenusByUserId/selectMenuTree/selectMenusByRoleId`
  缺失 SQL，修复 `/system/menu/role/{roleId}` 等 `Invalid bound statement` 500。
- 不存在的流程实例变量查询返回业务 404（捕获 FlowableObjectNotFoundException）；
  不存在的任务附件下载/删除返回业务 404，不再落入系统 500。
- 删除两个无调用且无 SQL 绑定的 Mapper 死方法（SysDeptMapper.selectDeptTree、
  SysTodoMapper.getTodoStats），新增全 Mapper statement 绑定扫描测试。
- 将剩余 8 个资源不存在场景统一为业务 404：工作流任务/实例、工单详情与附件、
  表单渲染、在线会话等，不再返回业务 code=500。
- 收紧 Redis 的 Jackson 多态反序列化：把 `LaissezFaireSubTypeValidator` 换成只允许
  `java.lang/java.util/java.time/com.micro.platform` 与数组的 `BasicPolymorphicTypeValidator`，
  阻止恶意 `@class` 反序列化利用链。
- 同步收紧 SaToken 自己的 Redis mapper（init 后会恢复默认宽松 typing），白名单额外允许
  `cn.dev33.satoken.`；system `RedisConfig` 也改用安全 mapper。
- 移除 3 个无断言且被跳过的 CachePerformanceTest，新增 CacheConfigContractTest 校验
  @EnableCaching 与 5 个缓存配置，实现 0 skipped 测试基线。
- 恢复被遗漏的 `SysDataPermissionRule` 实体，使 `mp-system` 可重新编译打包。
- 修复异步线程无 Sa-Token Web 上下文时操作日志写入失败，以及数据权限拦截器对空登录用户取部门导致的异常。
- 移除工作流表单绑定 Mapper 与 XML 重复声明的 statement，消除 MyBatis 启动期重复映射错误。
- 修复数据权限 SpEL 评估的任意类型引用风险：改用只读 `SimpleEvaluationContext`，并补回归测试。
- 修复测试链路：`mvn verify` 合计 142 tests / 0 failures / 0 errors / 0 skipped（Docker 集成测试已执行）。
- 启动 Docker 后跑通全部 Testcontainers 测试；修复 `FlywayMigrationTest` 仍按 V15 断言的
  失败，并校验 V16 数据权限规则表。当前 142 tests / 0 failures / 0 skipped。
- 数据权限规则改为从数据库按角色/菜单读取，登录会话补齐角色上下文，多角色规则取并集；
  移除未实际执行过滤的旧拦截器自动注册，避免它干扰或形成依赖环。
- 修复 `/common/upload`、`/common/download` 的权限与路径边界：接入文件权限，上传文件名由
  服务端随机生成并限制扩展名，下载拒绝目录穿越。
- 收紧剩余未授权接口：表单渲染要求 `system:workflow:query`；通用导入、导出、模板接口
  分别要求文件上传/查询权限。
- 修复 Excel 模板/导出 500：显式固定 `commons-compress 1.25.0`，并排除
  `easyexcel-core` 带入的旧 `poi-ooxml-schemas 4.1.2`，解决 POI 5.2.5 的
  `NoSuchFieldError: Factory`；补导入导出及 EasyExcel 兼容性回归测试。
- 修复待办越权：完成/取消/批量完成按 ID 更新前校验归属，非本人需 `system:todo:edit`；
  批量完成增加事务回滚并补真实 MySQL/Redis 集成测试。
- 修复文件上传路径穿越：`SysFileServiceImpl` 对原始文件名取 basename、只保留白名单扩展名，
  上传/删除物理文件都做上传根目录边界校验；补 2 个单元测试。
- 修复文件管理页：上传改到 `/system/file/upload`，新增权限保护的按 ID 下载接口
  `/system/file/{id}/download`，修正前端 blob 请求配置和下载文件名；补读取边界单测与
  上传-下载集成测试。
- 修复头像上传和任务附件的路径安全：共享 `UploadFileUtils` 清洗 basename、限制扩展名、
  强制目录边界，下载/删除历史附件路径也做校验；新增工具单测和头像集成测试。
- 修复任务附件越权：服务层按待办归属或 `system:todo:query/edit` 控制列表、计数、上传、
  下载、删除；下载接口业务异常返回对应 HTTP 状态码，并补真实容器集成测试。
- 修复待办评论越权及字段映射：评论列表/数量按待办归属校验；`commentContent`、`userName`
  映射到实际的 `content`、`create_by_name` 列，移除不存在的 `like_count` 持久化映射，
  修改评论只更新内容；补真实容器集成测试。
- 修复有数据时表单数据列表 500：`FormData.submitType` 映射了不存在的 `submit_type` 列，
  标记为非持久化字段并补存在数据的分页读取回归测试。
- 修复待办标签越权与绑定 500：标签详情/待办标签按归属校验，配置按键接口增加查询权限；
  标签列表删除条件加括号；批量标签关联生成并写入 `relation_id`，补真实容器测试。
- 修复 10 处前端导出/模板下载的 blob 参数错误，并为用户导入模板接口增加权限与集成测试。
- 修复文件管理页批量删除路径与请求体；为 `/system/message/stats` 增加 `system:message:query`
  权限并补集成测试。
- 修复 WebSocket 免认证订阅/伪造消息：增加 STOMP 通道认证与订阅目的地限制，排除冲突的
  Undertow starter 后恢复 Tomcat WebSocket 握手，并补 6 个单元测试与运行时验证。
- 修复工作流任务越权：委派、转办及旧版完成路径强制要求当前用户是任务处理人，补单元测试。
- 修复头像 URL 404：增加只读 `/uploads/avatar/**` 资源映射及 Vite/Nginx 代理，补上传后公开读取集成测试。
- 修复工作流设计器发起流程：改接 `/workflow/instance/start`，修正 processKey 与响应层级并补 BPMN 启动集成测试。
- 修复表单定义管理页与导出：补 `/form-definition/export`，修正数组列表、formId 字段、
  发布/停用为 PUT 更新；新增列表/导出集成测试。
- 修复旧在线用户管理页：改接 `/monitor/online/list` 与 `/monitor/online/{token}`，
  使用真实字段并修复用户名过滤及当前 token 判断。
- 加固找回密码：SecureRandom 验证码、常量时间比较、5 次失败封禁、60 秒重发冷却，
  并移除日志中的明文验证码。
- 修复个人中心修改手机号/邮箱可免验证码绕过：验证码必填、失败 5 次失效、发送冷却与
  SecureRandom；清除所有短信实现中的明文验证码日志。
- 修复找回密码手机号枚举：未注册手机号返回与已注册相同的成功响应，且不生成验证码。
- 修复登录图形验证码可重复尝试：错误一次即删除 captchaKey，比较改为常量时间。
- 修复表单定义新建 500：`FormDefinition`/`WfFormBinding` 的 `@TableId` 从错误的 AUTO
  改为 ASSIGN_ID，匹配无 AUTO_INCREMENT 的数据库列。
- 修复前端 POST/PUT/DELETE 请求去重从未生效：改为可调用 request 包装器，相同
  method+url+payload 的并发请求共享同一 Promise，完成后清理。
- 修复前端 GET 缓存错误短路导致 Axios `toUpperCase` /“网络错误”频发；移除该缓存。
- 修复 WebSocket 页 `/auth/me` 用户 ID、SockJS `/ws` 地址、Vite `/ws` 代理和 `global` 定义；
  修复登录页 `Shield` 图标缺失与 favicon 404。
- 随机工具方法改用 SecureRandom；移除无调用的 `batchDeleteFormBindings` 失效 API，补工具单测。

---

## [0.15.0] - 2026-11-28

### 新增

- 离线 License：RSA 2048 + SHA256，payload 原文签名。
- `LICENSE_ENABLED`/`LICENSE_ENFORCE`/`LICENSE_FILE`/`LICENSE_PUBLIC_KEY` 配置。
- License 状态/重新加载接口与前端状态页。
- `scripts/license-tool.sh`：keygen/sign 签发工具。

### 优化

- License 有效/过期/篡改/强制失败均有单元测试。
- 默认关闭，不影响现有部署。

### 修复

- 无。

---

## [0.14.0] - 2026-11-28

### 新增

- 在线用户列表修复：正确检索 Sa-Token token、解析 loginId、读取会话。
- 登录会话写入用户名/昵称/IP/归属地/浏览器/OS/登录时间/角色。
- 强制下线/批量下线按 token 精确处理。
- `SA_TOKEN_IS_CONCURRENT`、`SA_TOKEN_IS_SHARE`、`SA_TOKEN_MAX_LOGIN_COUNT` 可配置。

### 优化

- 在线用户页面可展示完整登录信息与在线时长。
- 单点登录策略由客户显式配置，默认保持多端。

### 修复

- 在线用户列表空结果、强制下线误用 loginId 的问题。

---

## [0.13.0] - 2026-11-28

### 新增

- V15 `password_update_time` 与 `sys_password_history`。
- 密码过期策略：本地密码过期返回一次性 ticket，改密后签发 token。
- 历史密码禁止复用（默认最近 5 次），覆盖新增/重置/修改/忘记密码/批量重置。
- 前端登录页密码过期弹窗；MFA 后过期同样处理。

### 优化

- 修改密码时更新密码时间并记录历史。
- 密码策略提示统一为 8 位/大写/小写/数字。

### 修复

- 批量重置密码增加历史校验，避免绕过复用限制。

---

## [0.12.0] - 2026-11-28

### 新增

- MFA 恢复码：8 个一次性 BCrypt 码，启用/重新生成时显示一次。
- V14 `sys_user_mfa_recovery`；关闭 MFA/管理员重置时一并删除。
- MFA ticket 5 次验证上限，超限 429。

### 优化

- 登录支持 TOTP 或恢复码；前端弹窗失败可重试。
- 个人中心展示恢复码与“重新生成”入口。

### 修复

- 恢复码重复使用被拒绝。

---

## [0.11.0] - 2026-11-28

### 新增

- TOTP MFA：个人中心绑定/关闭，AES-GCM 加密 secret。
- 两阶段登录：第一因素返回一次性 ticket，`/auth/mfa/verify` 通过后签发 token。
- 本地/LDAP/OIDC 登录统一接入 MFA。
- 管理员重置用户 MFA 接口。
- V13 `sys_user_mfa`。

### 优化

- 登录响应新增 `mfaRequired`/`mfaTicket`；前端登录页与 OIDC 回调页支持二次验证。
- MFA 未配置密钥时不影响正常登录，仅绑定返回 503。

### 修复

- MFA ticket 一次性消费，避免重放。

---

## [0.10.0] - 2026-11-28

### 新增

- 通用 OIDC 登录：discovery、JWKS、授权码 + PKCE + state/nonce。
- ID Token 校验（RS* 签名、iss/aud/exp/nonce），一次性登录码换取 Sa-Token。
- 登录页企业登录入口与 `/oidc-callback` 前端回调页。
- 可选 OIDC 自动开户与默认角色。

### 优化

- OIDC 回调不把 access/refresh token 放进 URL。
- OIDC 用户登录 `authSource=oidc`，操作日志不含 token。

### 修复

- 兼容 Redis < 6.2（不使用 GETDEL）的一次性 state/code 消费。

---

## [0.9.0] - 2026-11-28

### 新增

- LDAP 组属性读取与 `groupDn=roleCode` 角色映射，自动开户按组授权。
- 登录失败锁定：按用户名+IP 计数，默认 5 次/15 分钟，返回 429。
- 密码策略：8–72 位，默认大写/小写/数字，特殊字符可选。
- 认证错误码语义化：400 凭据错误、429 锁定、503 服务/配置错误。

### 优化

- 已存在本地用户的角色不随 LDAP 组自动变化，避免目录操作覆盖业务授权。
- 登录成功清除失败计数；验证码/禁用/LDAP 不可用不计入锁定。

### 修复

- 登录控制器不再把所有业务异常包装成 500，保留锁定/凭据错误 code。
- 操作日志密码/令牌脱敏回归通过。

---

## [0.8.0] - 2026-11-28

### 新增

- 可选 LDAP/AD 登录：直接 DN 绑定与服务账号搜索两种模式。
- `AUTH_LDAP_*` 环境变量配置；默认关闭。
- 自动开户（可选）并分配默认角色；本地密码兜底可配置开关。
- 登录响应新增 `authSource`（local/ldap/local-fallback）。
- LDAP 过滤器/DN 转义、空密码拒绝、异常归类。
- 操作日志对 password/passwd/pwd/secret/token 字段脱敏。
- UnboundID 内存 LDAP 单元测试 + MySQL/Redis 端到端登录测试。

### 优化

- 认证入口支持“本地 / LDAP / 兜底”三种来源，登录日志记录来源提示。

### 修复

- 登录与重置密码参数不再以明文写入操作日志。

---

## [0.7.0] - 2026-11-28

### 新增

- 私有化交付包：`VERSION`、`manifest.json`、`SHA256SUMS`、安装/升级/备份/恢复脚本。
- `install.sh`：systemd/process 双模式、可选 Nginx、环境文件、健康/版本校验。
- `upgrade.sh`：预升级备份、软链切换、失败自动回滚并恢复数据库。
- `backup.sh` / `restore.sh`：MySQL、上传文件、配置快照与校验和。
- `verify-package.sh`、`ci-local.sh`、`smoke-delivery.sh`、`smoke-container.sh`。
- `/actuator/info` 公开构建版本；`healthcheck.sh` 同时校验健康与版本。
- `application-prod.yml` 环境变量配置；systemd/Nginx 模板。

### 优化

- Maven 版本统一为 `0.7.0`，jar 统一为 `app/mp-system.jar`。
- CI 拆分为 backend/frontend/delivery/delivery-smoke/image-smoke。
- README/INSTALL 改为模块化单体与私有化安装口径。

### 修复

- 移除 `application-local.yml` 明文数据库密码。
- 归档引用已删除模块的旧启动/K8s 脚本，避免误用。

---

## [0.6.0] - 2026-11-28

### 新增

- 站内消息生命周期：`expire_time`、默认 90 天保留、每日清理任务与管理员手动清理接口。
- 通知模板：`sys_notification_template`，内置工单派工/提交验收/验收模板，支持站内信与邮件渠道。
- 邮件出箱：`sys_notification_outbox`，失败按 1/5/15/60/240 分钟退避重试，支持单条重试与立即调度。
- 管理端“通知模板”“邮件队列”页面；消息中心展示过期时间并支持清理。

### 优化

- 工单通知改为模板渲染，派工/提交验收/验收文案可按客户配置。
- 邮件与业务事务解耦，SMTP 故障不再阻塞工单流转。
- 新增 `SchedulingConfig`，消息清理与出箱调度按配置开关注册。

### 修复

- 此前 `@Scheduled` 未启用（缺少 `@EnableScheduling`），待办提醒等定时任务实际不会执行。
- 未读消息统计改为排除已删除/已过期消息。
- 旧待办邮件提醒任务改为显式配置开启，避免占位 SMTP 触发外连。

---

## [1.0.0] - 2026-03-18

### 新增

#### 核心功能
- 用户管理（增删改查、批量删除、重置密码、导入导出）
- 角色管理（增删改查、权限分配）
- 菜单管理（树形结构、按钮权限）
- 部门管理（树形结构）
- 岗位管理（增删改查）
- 字典管理（字典类型、字典数据）
- 参数配置（增删改查、缓存刷新）
- 通知公告（增删改查、已读未读统计）
- 日志管理（操作日志、登录日志）

#### 定时任务
- 任务管理（增删改查、启动/停止）
- 任务日志（查看、删除）

#### 系统监控
- 在线用户（列表、强制下线）
- Redis 监控
- 服务器监控（CPU、内存、磁盘）
- 缓存监控
- 健康检查

#### 代码生成
- 数据表管理
- 代码生成（支持多种模板）

#### 增强功能
- 缓存清除功能（清除指定缓存、清除所有缓存）
- 消息中心（站内消息、消息推送）
- 数据权限管理（更细粒度的数据权限控制）
- 审计日志（完整的操作审计追踪）
- 多租户支持
- 动态表单设计器
- 工作流引擎集成（Flowable）

### 优化

#### 后端
- 修复定时任务路由配置
- 优化数据库字段设计
- 完善 AOP 切面功能
- 优化工具类性能

#### 前端
- 优化页面加载性能
- 改进用户体验
- 修复样式问题

### 修复
- 修复用户管理模块的已知问题
- 修复字典管理缓存问题
- 修复日志记录异常

---

## 历史版本

### [0.9.0] - 2026-02-01

- 初始版本发布
- 基础框架搭建
- 核心模块开发

---

## 版本说明

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0.0 | 2026-03-18 | 首个正式发布版本 |
| 0.9.0 | 2026-02-01 | 初始预览版本 |

---

## 贡献者

感谢所有为项目做出贡献的开发者！

---

## 相关链接

- [GitHub Releases](https://github.com/xyx11/platform/releases)
- [问题反馈](https://github.com/xyx11/platform/issues)
- [项目文档](https://xyx11.github.io/platform/)
