<template>
  <div class="form-studio">
    <header class="studio-header">
      <div class="studio-brand">
        <div class="brand-mark"><el-icon :size="25"><MagicStick /></el-icon></div>
        <div>
          <div class="eyebrow">APPLE-INSPIRED FORM WORKSPACE</div>
          <h1>Form Studio</h1>
          <p>把想法拖进来，剩下的交给画布。</p>
        </div>
      </div>
      <div class="studio-actions">
        <span class="save-status" :class="{ 'is-error': Boolean(draftSaveError) }" role="status" aria-live="polite"><i class="save-dot"></i>{{ savedLabel }}</span>
        <button type="button" class="shortcut-help-button" title="查看快捷键（?）" aria-label="查看键盘快捷键" aria-keyshortcuts="?" @click="openShortcutHelp">快捷键</button>
        <div class="history-tools" role="group" aria-label="编辑历史">
          <button
            type="button"
            class="pill-button icon-only"
            :disabled="!canUndo"
            title="撤销（Ctrl/⌘ + Z）"
            aria-label="撤销"
            aria-keyshortcuts="Meta+Z Control+Z"
            @click="undo"
          >
            <el-icon><RefreshLeft /></el-icon>
          </button>
          <button
            type="button"
            class="pill-button icon-only"
            :disabled="!canRedo"
            title="重做（Ctrl/⌘ + Shift + Z）"
            aria-label="重做"
            aria-keyshortcuts="Meta+Shift+Z Control+Shift+Z Meta+Y Control+Y"
            @click="redo"
          >
            <el-icon><RefreshRight /></el-icon>
          </button>
          <span v-if="history.length" class="history-count" title="可撤销的历史位置">{{ historyIndex + 1 }}/{{ history.length }}</span>
        </div>
        <button type="button" class="pill-button" @click="fileInput?.click()">
          <el-icon><Upload /></el-icon>导入
        </button>
        <button type="button" class="pill-button" aria-label="从剪贴板导入 JSON" @click="importFromClipboard">
          <el-icon><Document /></el-icon>粘贴导入
        </button>
        <button type="button" class="pill-button" @click="exportJson">
          <el-icon><Download /></el-icon>导出 JSON
        </button>
        <button type="button" class="pill-button" aria-label="复制 JSON" @click="copyJson">
          <el-icon><CopyDocument /></el-icon>复制 JSON
        </button>
        <button type="button" class="pill-button" title="保存草稿（Ctrl/⌘ + S）" @click="saveDraft()">
          <el-icon><Check /></el-icon>保存草稿
        </button>
        <button type="button" class="pill-button primary" @click="openLibraryDialog">
          <el-icon><Finished /></el-icon>存入表单库
        </button>
        <button type="button" class="pill-button" @click="openPreview">
          <el-icon><View /></el-icon>预览
        </button>
      </div>
    </header>

    <div class="studio-grid">
      <section class="glass-panel palette-panel" aria-label="组件库">
        <div class="panel-heading">
          <div>
            <div class="eyebrow">ELEMENTS</div>
            <h2>组件库</h2>
          </div>
          <span class="count-badge">{{ components.length }}</span>
        </div>
        <div class="palette-search">
          <el-input
            ref="paletteSearchInput"
            v-model="paletteQuery"
            size="small"
            clearable
            placeholder="搜索组件（按 /）"
            title="搜索组件（Ctrl/⌘ + K 或 /，↓ 进入结果，Esc 返回搜索）"
            aria-label="搜索组件"
            aria-keyshortcuts="Control+K Meta+K /"
            aria-controls="palette-list"
            aria-describedby="palette-tip"
            @keydown="handlePaletteSearchKeydown"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </div>
        <div
          v-if="paletteQuery.trim()"
          class="palette-search-count"
          role="status"
          aria-live="polite"
          aria-atomic="true"
        >
          找到 {{ filteredPaletteCount }} 个组件
        </div>
        <div id="palette-list" class="palette-scroll">
          <section v-for="group in filteredPaletteGroups" :key="group.title" class="palette-group">
            <div class="palette-group-title">{{ group.title }}</div>
            <button
              v-for="item in group.items"
              :key="item.type"
              type="button"
              class="palette-card"
              draggable="true"
              :data-palette-type="item.type"
              :tabindex="paletteActiveType === item.type ? 0 : -1"
              @click="addComponent(item.type)"
              @focus="paletteActiveType = item.type"
              @keydown="handlePaletteCardKeydown($event, item.type)"
              @dragstart="handlePaletteDragStart($event, item.type)"
              @dragend="dragType = null"
            >
              <span class="palette-icon"><el-icon><component :is="item.icon" /></el-icon></span>
              <span class="palette-copy">
                <strong>{{ item.label }}</strong>
                <small>{{ item.hint }}</small>
              </span>
              <el-icon class="palette-add"><Plus /></el-icon>
            </button>
          </section>
          <div v-if="!filteredPaletteGroups.length" class="palette-empty">
            没有匹配“{{ paletteQuery.trim() }}”的组件
          </div>
          <div id="palette-tip" class="palette-tip">点击添加或拖到画布；↑↓ 选择，Enter 添加</div>
        </div>
      </section>

      <section class="workspace" aria-label="表单画布">
        <div class="workspace-bar">
          <div class="workspace-title">画布 <span>{{ components.length }} 个字段</span></div>
          <div class="workspace-actions">
            <button type="button" class="text-button" @click="openLibraryList">从表单库打开</button>
            <button type="button" class="text-button" @click="restoreSample">示例</button>
            <button type="button" class="text-button" @click="clearCanvas">清空</button>
          </div>
        </div>

        <div class="paper-shell" @dragover.prevent @drop="handleCanvasDrop">
          <article class="paper">
            <header class="paper-head">
              <div class="eyebrow">FORM CANVAS</div>
              <input
                v-model="formName"
                class="form-title-input"
                maxlength="60"
                placeholder="未命名表单"
                aria-label="表单名称"
              />
              <input
                v-model="formDescription"
                class="form-desc-input"
                maxlength="120"
                placeholder="添加一句说明，让表单更有温度"
                aria-label="表单说明"
              />
            </header>

            <draggable
              v-if="components.length"
              v-model="components"
              class="field-list"
              item-key="id"
              handle=".drag-handle"
              :animation="180"
              ghost-class="field-ghost"
              @end="dragType = null"
            >
              <template #item="{ element, index }">
                <div class="field-wrap" :class="{ half: element.half && !isStructural(element.type) }">
                  <article
                    class="field-card"
                    :data-field-id="element.id"
                    :class="{ selected: selectedId === element.id, structural: isStructural(element.type), 'has-key-error': !!fieldKeyErrors[element.id] || !!fieldOptionErrors[element.id] || !!fieldConstraintErrors[element.id] }"
                    tabindex="0"
                    :aria-label="`字段：${element.label || typeName(element.type)}（${typeName(element.type)}）${selectedId === element.id ? '，已选中' : ''}`"
                    :aria-current="selectedId === element.id ? 'true' : undefined"
                    @click="selectComponent(element)"
                    @focus="selectComponent(element)"
                    @keydown.enter.self.prevent="selectComponent(element)"
                    @keydown.space.self.prevent="selectComponent(element)"
                  >
                    <button
                      type="button"
                      class="drag-handle"
                      :title="`拖动排序：${fieldLabelName(element)}，第 ${index + 1} 项`"
                      :aria-label="`拖动排序：${fieldLabelName(element)}，第 ${index + 1} 项`"
                      :aria-keyshortcuts="'ArrowUp ArrowDown'"
                      @keydown.arrow-up.prevent.stop="moveFieldWithKeyboard(index, -1)"
                      @keydown.arrow-down.prevent.stop="moveFieldWithKeyboard(index, 1)"
                      @click.stop
                    ><el-icon><Rank /></el-icon></button>

                    <div class="field-body">
                      <template v-if="element.type === 'heading'">
                        <div class="heading-preview">{{ element.label || '分组标题' }}</div>
                        <div v-if="element.help" class="field-help">{{ element.help }}</div>
                      </template>
                      <template v-else-if="element.type === 'divider'">
                        <div class="divider-preview"><span>{{ element.label || '分割线' }}</span></div>
                        <div v-if="element.help" :id="`canvas-help-${element.id}`" class="field-help">{{ element.help }}</div>
                      </template>
                      <template v-else-if="['tabs', 'steps'].includes(element.type)">
                        <FieldControl :field="element" :described-by="element.help ? `canvas-help-${element.id}` : undefined" />
                        <div v-if="element.help" :id="`canvas-help-${element.id}`" class="field-help">{{ element.help }}</div>
                      </template>
                      <template v-else-if="element.type === 'alert'">
                        <FieldControl :field="element" />
                      </template>
                      <template v-else>
                        <div class="field-label-row">
                          <label class="field-label">{{ element.label || '未命名字段' }}</label>
                          <span v-if="element.required" class="required-mark">*</span>
                          <span v-if="fieldKeyErrors[element.id]" class="field-key-warning" :title="fieldKeyErrors[element.id]">Key 有误</span>
                          <span v-if="fieldOptionErrors[element.id]" class="field-key-warning" :title="fieldOptionErrors[element.id]">选项有误</span>
                          <span v-if="fieldConstraintErrors[element.id]" class="field-key-warning" :title="fieldConstraintErrors[element.id]">约束有误</span>
                        </div>
                        <div v-if="element.help" :id="`canvas-help-${element.id}`" class="field-help">{{ element.help }}</div>
                        <FieldControl
                          v-model="canvasModel[element.prop]"
                          :field="element"
                          :described-by="element.help ? `canvas-help-${element.id}` : undefined"
                        />
                      </template>
                    </div>

                    <div class="field-tools" @click.stop>
                      <button
                        type="button"
                        :title="`上移：${fieldLabelName(element)}`"
                        :aria-label="`上移：${fieldLabelName(element)}，第 ${index + 1} 项`"
                        :disabled="index === 0"
                        @click.stop="moveComponent(index, -1)"
                      ><el-icon><ArrowUp /></el-icon></button>
                      <button
                        type="button"
                        :title="`下移：${fieldLabelName(element)}`"
                        :aria-label="`下移：${fieldLabelName(element)}，第 ${index + 1} 项`"
                        :disabled="index === components.length - 1"
                        @click.stop="moveComponent(index, 1)"
                      ><el-icon><ArrowDown /></el-icon></button>
                      <button type="button" :title="`复制：${fieldLabelName(element)}`" :aria-label="`复制：${fieldLabelName(element)}，第 ${index + 1} 项`" @click.stop="duplicateComponent(index)">
                        <el-icon><CopyDocument /></el-icon>
                      </button>
                      <button type="button" class="danger" :title="`删除：${fieldLabelName(element)}`" :aria-label="`删除：${fieldLabelName(element)}，第 ${index + 1} 项`" @click.stop="removeComponent(index)">
                        <el-icon><Delete /></el-icon>
                      </button>
                    </div>
                  </article>
                </div>
              </template>
            </draggable>

            <div
              v-else
              class="empty-state"
              role="button"
              tabindex="0"
              aria-label="添加第一个字段"
              @click="addComponent('input')"
              @keydown.enter.self.prevent="addComponent('input')"
              @keydown.space.self.prevent="addComponent('input')"
            >
              <div class="empty-orb"><el-icon :size="26"><Plus /></el-icon></div>
              <h3>从一个字段开始</h3>
              <p>点击左侧组件，或把组件拖进这张画布</p>
            </div>

            <footer class="paper-foot">
              <span>第 1 页 · {{ components.length }} 个字段</span>
              <span>拖动调整顺序 · Ctrl/⌘ + Z 撤销 · Ctrl/⌘ + S 保存</span>
            </footer>
          </article>
        </div>
      </section>

      <section class="glass-panel inspector-panel" aria-label="属性检查器">
        <template v-if="selectedComponent">
          <div class="inspector-head">
            <div class="eyebrow">INSPECTOR</div>
            <div class="inspector-title-row">
              <span class="inspector-type-icon">
                <el-icon><component :is="typeIcon(selectedComponent.type)" /></el-icon>
              </span>
              <h2>{{ typeName(selectedComponent.type) }}</h2>
            </div>
          </div>
          <div class="inspector-scroll">
            <label class="mini-label">{{ isStructural(selectedComponent.type) ? '文字内容' : '字段名称' }}</label>
            <el-input
              v-model="selectedComponent.label"
              maxlength="60"
              :placeholder="isStructural(selectedComponent.type) ? '输入标题文字' : '输入字段名称'"
              :aria-label="isStructural(selectedComponent.type) ? '文字内容' : '字段名称'"
              :aria-invalid="!!fieldLabelErrors[selectedComponent.id]"
              :aria-describedby="fieldLabelErrors[selectedComponent.id] ? 'field-label-hint' : undefined"
            />
            <p
              v-if="fieldLabelErrors[selectedComponent.id]"
              id="field-label-hint"
              class="inspector-hint key-error"
              role="alert"
            >{{ fieldLabelErrors[selectedComponent.id] }}</p>

            <template v-if="selectedComponent.type === 'heading'">
              <label class="mini-label">辅助说明</label>
              <el-input v-model="selectedComponent.help" maxlength="120" placeholder="可选说明" aria-label="分组标题辅助说明" />
            </template>

            <template v-if="!isStructural(selectedComponent.type)">
              <label class="mini-label">字段 Key</label>
              <el-input
                :model-value="selectedComponent.prop"
                @update:model-value="value => renameFieldProp(selectedComponent, value)"
                @focus="beginFieldPropEdit(selectedComponent)"
                @blur="finishFieldPropEdit(selectedComponent)"
                placeholder="用于提交数据的字段名"
                aria-label="字段 Key"
                :aria-invalid="!!fieldKeyErrors[selectedComponent.id]"
                aria-describedby="field-key-hint"
              />
              <p
                id="field-key-hint"
                class="inspector-hint"
                :class="{ 'key-error': !!fieldKeyErrors[selectedComponent.id] }"
                role="status"
                aria-live="polite"
              >{{ fieldKeyErrors[selectedComponent.id] || '只能使用字母、数字和下划线' }}</p>
              <p
                v-if="fieldConstraintErrors[selectedComponent.id]"
                :id="`constraint-error-${selectedComponent.id}`"
                class="inspector-hint key-error"
                role="alert"
              >{{ fieldConstraintErrors[selectedComponent.id] }}</p>

              <label v-if="['input', 'password', 'textarea', 'autocomplete', 'select', 'multiselect', 'email', 'url', 'tel', 'search', 'date', 'month', 'year', 'monthrange', 'week', 'yearrange', 'time-select', 'tree', 'cascader', 'tree-multi', 'cascader-multi', 'time', 'datetime', 'tags', 'input-tag', 'dates', 'daterange', 'timerange', 'datetimerange', 'mention', 'number-range', 'time-select-range', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code', 'table', 'paged-table', 'radio-table', 'checkbox-table', 'summary-table', 'indexed-table'].includes(selectedComponent.type)" class="mini-label">占位提示</label>
              <el-input
                v-if="['input', 'password', 'textarea', 'autocomplete', 'select', 'multiselect', 'email', 'url', 'tel', 'search', 'date', 'month', 'year', 'monthrange', 'week', 'yearrange', 'time-select', 'tree', 'cascader', 'tree-multi', 'cascader-multi', 'time', 'datetime', 'tags', 'input-tag', 'dates', 'daterange', 'timerange', 'datetimerange', 'mention', 'number-range', 'time-select-range', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code', 'table', 'paged-table', 'radio-table', 'checkbox-table', 'summary-table', 'indexed-table'].includes(selectedComponent.type)"
                v-model="selectedComponent.placeholder"
                placeholder="输入占位提示"
                aria-label="占位提示"
              />
              <el-input
                v-if="['daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange', 'number-range', 'time-select-range'].includes(selectedComponent.type)"
                v-model="selectedComponent.endPlaceholder"
                placeholder="结束时间提示"
                aria-label="结束时间占位提示"
              />

              <template v-if="['input', 'password', 'textarea', 'autocomplete', 'email', 'url', 'tel', 'search', 'mention', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code'].includes(selectedComponent.type)">
                <label class="mini-label">文本校验</label>
                <div class="number-grid">
                  <el-input-number :model-value="inspectorNumberValue(selectedComponent.minLength)" @change="setInspectorNumber('minLength', $event)" :min="0" :max="1000" controls-position="right" aria-label="最小长度" :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]" :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined" />
                  <el-input-number :model-value="inspectorNumberValue(selectedComponent.maxLength)" @change="setInspectorNumber('maxLength', $event)" :min="0" :max="1000" controls-position="right" aria-label="最大长度" :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]" :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined" />
                </div>
                <p class="inspector-hint">最小/最大字符数，0 表示不限制</p>
                <label class="mini-label">正则表达式</label>
                <el-input
                  v-model="selectedComponent.pattern"
                  placeholder="可选，例如 ^1[3-9]\\d{9}$"
                  aria-label="校验正则表达式"
                  :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]"
                  :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined"
                />
                <label class="mini-label">格式提示</label>
                <el-input
                  v-model="selectedComponent.patternMessage"
                  maxlength="80"
                  placeholder="格式不正确时显示的提示"
                  aria-label="正则校验提示"
                />
              </template>

              <label v-if="!['switch'].includes(selectedComponent.type)" class="mini-label">辅助说明</label>
              <el-input
                v-if="!['switch'].includes(selectedComponent.type)"
                v-model="selectedComponent.help"
                placeholder="显示在字段下方的帮助文字"
                aria-label="辅助说明"
              />

              <template v-if="['select', 'multiselect', 'radio', 'checkbox', 'segmented', 'radio-button', 'checkbox-button', 'tags', 'transfer', 'autocomplete', 'select-v2', 'mention', 'radio-card', 'checkbox-card', 'table', 'paged-table', 'radio-table', 'checkbox-table', 'summary-table', 'indexed-table'].includes(selectedComponent.type)">
                <div class="option-head">
                  <label class="mini-label">{{ isTableType(selectedComponent.type) ? '列' : '选项' }}</label>
                  <button type="button" class="tiny-link" @click="addOption">{{ isTableType(selectedComponent.type) ? '添加列' : '添加选项' }}</button>
                </div>
                <div v-if="!selectedComponent.options.length" class="option-empty">{{ isTableType(selectedComponent.type) ? '还没有列' : '还没有选项' }}</div>
                <div v-for="(option, optionIndex) in selectedComponent.options" :key="optionIndex" class="option-row">
                  <el-input
                    v-model="option.label"
                    :placeholder="isTableType(selectedComponent.type) ? '列标题' : '显示名称'"
                    :aria-label="isTableType(selectedComponent.type) ? `列 ${optionIndex + 1} 标题` : `选项 ${optionIndex + 1} 显示名称`"
                    :aria-invalid="!!fieldOptionErrors[selectedComponent.id]"
                    :aria-describedby="fieldOptionErrors[selectedComponent.id] ? `option-error-${selectedComponent.id}` : undefined"
                  />
                  <el-input
                    :model-value="optionValueInput(option)"
                    :placeholder="isTableType(selectedComponent.type) ? '列 Key' : '值'"
                    :aria-label="isTableType(selectedComponent.type) ? `列 ${optionIndex + 1} Key` : `选项 ${optionIndex + 1} 值`"
                    :aria-invalid="!!fieldOptionErrors[selectedComponent.id]"
                    :aria-describedby="fieldOptionErrors[selectedComponent.id] ? `option-error-${selectedComponent.id}` : undefined"
                    @focus="rememberOptionValue(option)"
                    @input="updateOptionValueDraft(option, $event)"
                    @blur="commitOptionValueDraft(option)"
                    @change="commitOptionValueDraft(option)"
                  />
                  <button
                    type="button"
                    class="icon-button"
                    :disabled="optionIndex === 0"
                    :title="isTableType(selectedComponent.type) ? '上移列' : '上移选项'"
                    :aria-label="isTableType(selectedComponent.type) ? `上移列 ${optionIndex + 1}` : `上移选项 ${optionIndex + 1}`"
                    @click="moveOption(optionIndex, -1)"
                  >
                    <el-icon><ArrowUp /></el-icon>
                  </button>
                  <button
                    type="button"
                    class="icon-button"
                    :disabled="optionIndex === selectedComponent.options.length - 1"
                    :title="isTableType(selectedComponent.type) ? '下移列' : '下移选项'"
                    :aria-label="isTableType(selectedComponent.type) ? `下移列 ${optionIndex + 1}` : `下移选项 ${optionIndex + 1}`"
                    @click="moveOption(optionIndex, 1)"
                  >
                    <el-icon><ArrowDown /></el-icon>
                  </button>
                  <button type="button" class="icon-button danger" :title="isTableType(selectedComponent.type) ? '删除列' : '删除选项'" :aria-label="isTableType(selectedComponent.type) ? `删除列 ${optionIndex + 1}` : `删除选项 ${optionIndex + 1}`" @click="removeOption(optionIndex)">
                    <el-icon><Close /></el-icon>
                  </button>
                </div>
                <p
                  v-if="fieldOptionErrors[selectedComponent.id]"
                  :id="`option-error-${selectedComponent.id}`"
                  class="inspector-hint key-error"
                  role="alert"
                >{{ fieldOptionErrors[selectedComponent.id] }}</p>
                <template v-if="selectedComponent.type === 'paged-table'">
                  <label class="mini-label">每页行数</label>
                  <el-input-number
                    :model-value="inspectorNumberValue(selectedComponent.pageSize)"
                    @change="setInspectorNumber('pageSize', $event)"
                    :min="1"
                    :max="20"
                    :step="1"
                    step-strictly
                    controls-position="right"
                    aria-label="每页行数"
                    :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]"
                    :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined"
                  />
                  <p class="inspector-hint">每页显示的行数，范围 1 到 20</p>
                </template>
              </template>

              <template v-if="['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(selectedComponent.type)">
                <div class="option-head">
                  <label class="mini-label">树节点数据</label>
                  <button type="button" class="tiny-link" @click="applyTreeJsonDraft">应用 JSON</button>
                </div>
                <el-input
                  v-model="treeJsonDraft"
                  type="textarea"
                  :rows="7"
                  spellcheck="false"
                  aria-label="树节点数据 JSON"
                  @input="onTreeJsonInput"
                  @change="applyTreeJsonDraft"
                />
                <p class="inspector-hint" :class="{ 'key-error': !!treeJsonError }" role="status" aria-live="polite">
                  {{ treeJsonError || 'JSON 数组，每项包含 label、value 和可选 children' }}
                </p>
              </template>

              <template v-if="['number', 'slider', 'sliderrange', 'amount', 'percent', 'progress', 'number-range'].includes(selectedComponent.type)">
                <label class="mini-label">数值范围</label>
                <div class="number-grid">
                  <el-input-number :model-value="inspectorNumberValue(selectedComponent.min)" @change="setInspectorNumber('min', $event)" controls-position="right" aria-label="最小值" :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]" :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined" />
                  <el-input-number :model-value="inspectorNumberValue(selectedComponent.max)" @change="setInspectorNumber('max', $event)" controls-position="right" aria-label="最大值" :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]" :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined" />
                </div>
                <label class="mini-label">步长</label>
                <el-input-number
                  :model-value="inspectorNumberValue(selectedComponent.step)"
                  @change="setInspectorNumber('step', $event)"
                  controls-position="right"
                  aria-label="步长"
                  :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]"
                  :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : 'field-step-hint'"
                />
                <p id="field-step-hint" class="inspector-hint">数值输入每次增减的步长，需大于 0</p>
              </template>

              <template v-if="selectedComponent.type === 'rate'">
                <label class="mini-label">最高分</label>
                <el-input-number :model-value="inspectorNumberValue(selectedComponent.max)" @change="setInspectorNumber('max', $event)" :min="1" :max="10" controls-position="right" aria-label="最高分" :aria-invalid="!!fieldConstraintErrors[selectedComponent.id]" :aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined" />
              </template>

              <template v-if="selectedComponent.type === 'upload'">
                <label class="mini-label">允许的文件类型</label>
                <el-input
                  v-model="selectedComponent.accept"
                  placeholder="例如 .pdf,.docx 或 image/*"
                  aria-label="允许的文件类型"
                />
                <p class="inspector-hint">留空表示不限类型；预览只在浏览器本地选择文件，不会上传服务器</p>
              </template>

              <div v-if="['tree', 'tree-multi'].includes(selectedComponent.type)" class="switch-row">
                <div>
                  <strong>可搜索</strong>
                  <small>{{ selectedComponent.type === 'tree' ? '在树形选择中按关键字过滤' : '在树形多选中按关键字过滤' }}</small>
                </div>
                <el-switch
                  v-model="selectedComponent.filterable"
                  :aria-label="selectedComponent.type === 'tree' ? '树形选择可搜索' : '树形多选可搜索'"
                />
              </div>
              <div class="switch-row">
                <div>
                  <strong>必填项</strong>
                  <small>{{ selectedComponent.disabled ? '禁用字段不参与必填校验' : '提交前必须填写' }}</small>
                </div>
                <el-switch
                  v-model="selectedComponent.required"
                  :disabled="selectedComponent.disabled"
                  aria-label="必填项"
                />
              </div>
              <div class="switch-row">
                <div><strong>半宽字段</strong><small>与相邻半宽字段同一行</small></div>
                <el-switch v-model="selectedComponent.half" aria-label="半宽字段" />
              </div>
              <div class="switch-row">
                <div><strong>禁用</strong><small>展示但不可编辑</small></div>
                <el-switch v-model="selectedComponent.disabled" aria-label="禁用字段" @change="onDisabledChange" />
              </div>
            </template>

            <template v-else>
              <label v-if="selectedComponent.type === 'divider'" class="mini-label">辅助说明</label>
              <el-input v-if="selectedComponent.type === 'divider'" v-model="selectedComponent.help" placeholder="可选" aria-label="分割线辅助说明" />
              <template v-if="selectedComponent.type === 'tabs'">
                <div class="option-head">
                  <label class="mini-label">页签</label>
                  <button type="button" class="tiny-link" @click="addTab">添加页签</button>
                </div>
                <div v-for="(tab, tabIndex) in selectedComponent.tabs || []" :key="tabIndex" class="option-row tab-editor-row">
                  <el-input v-model="tab.label" placeholder="页签标题" :aria-label="`页签 ${tabIndex + 1} 标题`" />
                  <el-input v-model="tab.content" type="textarea" :rows="2" placeholder="页签内容" :aria-label="`页签 ${tabIndex + 1} 内容`" />
                  <button
                    type="button"
                    class="icon-button danger"
                    title="删除页签"
                    aria-label="删除页签"
                    :disabled="(selectedComponent.tabs || []).length <= 1"
                    @click="removeTab(tabIndex)"
                  >
                    <el-icon><Close /></el-icon>
                  </button>
                </div>
                <label class="mini-label">辅助说明</label>
                <el-input v-model="selectedComponent.help" placeholder="可选说明" aria-label="页签辅助说明" />
              </template>
              <template v-if="selectedComponent.type === 'alert'">
                <label class="mini-label">提示类型</label>
                <el-select v-model="selectedComponent.tone" style="width: 100%" aria-label="提示类型">
                  <el-option label="普通提示" value="info" />
                  <el-option label="成功提示" value="success" />
                  <el-option label="警示提示" value="warning" />
                </el-select>
                <label class="mini-label">提示内容</label>
                <el-input v-model="selectedComponent.help" type="textarea" :rows="3" placeholder="显示在提示框内的文字" aria-label="提示内容" />
              </template>
              <template v-if="selectedComponent.type === 'steps'">
                <div class="option-head">
                  <label class="mini-label">步骤</label>
                  <button type="button" class="tiny-link" @click="addStep">添加步骤</button>
                </div>
                <div v-for="(step, stepIndex) in selectedComponent.steps || []" :key="stepIndex" class="option-row tab-editor-row">
                  <el-input v-model="step.title" placeholder="步骤标题" :aria-label="`步骤 ${stepIndex + 1} 标题`" />
                  <el-input v-model="step.description" type="textarea" :rows="2" placeholder="步骤说明（可选）" :aria-label="`步骤 ${stepIndex + 1} 说明`" />
                  <button
                    type="button"
                    class="icon-button danger"
                    title="删除步骤"
                    aria-label="删除步骤"
                    :disabled="(selectedComponent.steps || []).length <= 1"
                    @click="removeStep(stepIndex)"
                  >
                    <el-icon><Close /></el-icon>
                  </button>
                </div>
                <label class="mini-label">当前步骤</label>
                <el-input-number
                  v-model="selectedComponent.activeStep"
                  :min="0"
                  :max="Math.max(0, (selectedComponent.steps || []).length - 1)"
                  controls-position="right"
                  aria-label="当前步骤"
                />
                <label class="mini-label">辅助说明</label>
                <el-input v-model="selectedComponent.help" placeholder="可选说明" aria-label="步骤辅助说明" />
              </template>
            </template>
          </div>
        </template>
        <div v-else class="inspector-empty">
          <div class="empty-orb muted"><el-icon :size="24"><EditPen /></el-icon></div>
          <h3>选中一个组件</h3>
          <p>在这里调整名称、占位提示、必填和选项</p>
        </div>
      </section>
    </div>

    <input ref="fileInput" class="hidden-file" type="file" accept=".json,application/json" @change="handleImportFile" />

    <el-dialog v-model="previewVisible" width="760px" class="preview-dialog" append-to-body>
      <template #header="{ titleId }">
        <div>
          <div class="eyebrow">PREVIEW</div>
          <h2 :id="titleId" class="preview-dialog-title">{{ formName || '未命名表单' }}</h2>
        </div>
      </template>
      <div class="preview-paper">
        <div v-if="formDescription" class="preview-description">{{ formDescription }}</div>
        <div class="preview-grid">
          <div
            v-for="element in components"
            :key="element.id"
            class="preview-field"
            :data-preview-field-id="element.id"
            :class="{ half: element.half && !isStructural(element.type) }"
          >
            <template v-if="element.type === 'heading'">
              <div class="heading-preview">{{ element.label }}</div>
              <div v-if="element.help" class="field-help">{{ element.help }}</div>
            </template>
            <template v-else-if="element.type === 'divider'">
              <div class="divider-preview"><span>{{ element.label }}</span></div>
              <div v-if="element.help" :id="`preview-help-${element.id}`" class="field-help">{{ element.help }}</div>
            </template>
            <template v-else-if="['tabs', 'steps'].includes(element.type)">
              <FieldControl :field="element" :described-by="element.help ? `preview-help-${element.id}` : undefined" />
              <div v-if="element.help" :id="`preview-help-${element.id}`" class="field-help">{{ element.help }}</div>
            </template>
            <template v-else-if="element.type === 'alert'">
              <FieldControl :field="element" />
            </template>
            <template v-else>
              <div class="field-label-row">
                <label class="field-label">{{ element.label }}</label>
                <span v-if="element.required" class="required-mark">*</span>
              </div>
              <div v-if="element.help" :id="`preview-help-${element.id}`" class="field-help">{{ element.help }}</div>
              <FieldControl
                v-model="previewModel[element.prop]"
                :field="element"
                :invalid="!!previewErrors[element.prop]"
                :described-by="previewDescribedBy(element)"
                @update:model-value="clearPreviewError(element)"
              />
              <p v-if="previewErrors[element.prop]" :id="`preview-error-${element.id}`" class="error-text" role="alert">{{ previewErrors[element.prop] }}</p>
            </template>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">稍后再看</el-button>
        <el-button type="primary" @click="submitPreview">提交预览</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="previewDataVisible"
      title="表单数据预览"
      width="640px"
      append-to-body
      class="preview-data-dialog"
      @closed="handlePreviewDataClosed"
    >
      <div v-if="previewFoldedCount" class="preview-data-fold-note" role="status">
        为便于查看，已折叠 {{ previewFoldedCount }} 个图片数据；复制的完整 JSON 仍包含全部内容。
      </div>
      <pre class="preview-data-json" tabindex="0" aria-label="表单数据 JSON">{{ previewDataText }}</pre>
      <template #footer>
        <el-button v-if="previewFoldedCount" @click="copyPreviewData">复制完整 JSON</el-button>
        <el-button type="primary" @click="completePreviewData">完成</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="shortcutHelpVisible"
      title="Form Studio 快捷键"
      width="560px"
      append-to-body
      class="shortcut-help-dialog"
      @closed="restoreShortcutHelpFocus"
    >
      <p class="shortcut-help-lead">不用离开键盘也能流畅搭表单；按 <kbd>?</kbd> 或点顶部「快捷键」可再次查看。</p>
      <dl class="shortcut-list">
        <div class="shortcut-row"><dt>搜索组件</dt><dd><kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>K</kbd> 或 <kbd>/</kbd></dd></div>
        <div class="shortcut-row"><dt>撤销</dt><dd><kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>Z</kbd></dd></div>
        <div class="shortcut-row"><dt>重做</dt><dd><kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>Shift</kbd> + <kbd>Z</kbd> 或 <kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>Y</kbd></dd></div>
        <div class="shortcut-row"><dt>保存草稿</dt><dd><kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>S</kbd></dd></div>
        <div class="shortcut-row"><dt>复制所选字段</dt><dd><kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>D</kbd></dd></div>
        <div class="shortcut-row"><dt>删除所选字段</dt><dd><kbd>Delete</kbd> 或 <kbd>Backspace</kbd></dd></div>
        <div class="shortcut-row"><dt>组件库搜索结果</dt><dd><kbd>↑</kbd> <kbd>↓</kbd> 选择，<kbd>Enter</kbd> 添加</dd></div>
        <div class="shortcut-row"><dt>清空组件搜索</dt><dd>在搜索框或结果卡按 <kbd>Esc</kbd></dd></div>
      </dl>
      <p class="shortcut-help-note">在文本输入框内，撤销、删除等按键会优先用于编辑文字；输入框中的问号不会打开本面板。</p>
    </el-dialog>

    <el-dialog v-model="libraryVisible" title="存入表单库" width="520px" class="library-dialog" append-to-body>
      <div class="library-intro">
        当前画布会保存为系统表单定义，之后可以在「表单定义管理」中查看、发布或绑定流程。
      </div>
      <el-form label-position="top" class="library-form" @submit.prevent>
        <el-form-item label="表单名称">
          <el-input v-model="formName" maxlength="60" placeholder="请输入表单名称" />
        </el-form-item>
        <el-form-item label="表单编码">
          <el-input v-model="libraryForm.formCode" maxlength="64" placeholder="例如 visitor_registration" />
        </el-form-item>
        <el-form-item label="表单类型">
          <el-radio-group v-model="libraryForm.formType">
            <el-radio :value="1">普通表单</el-radio>
            <el-radio :value="2">流程表单</el-radio>
          </el-radio-group>
        </el-form-item>
        <div class="switch-row library-publish-row">
          <div><strong>保存后立即发布</strong><small>发布后可通过表单编码渲染</small></div>
          <el-switch v-model="libraryForm.publish" aria-label="保存后立即发布" />
        </div>
      </el-form>
      <template #footer>
        <el-button @click="libraryVisible = false">取消</el-button>
        <el-button type="primary" :loading="librarySaving" @click="saveToLibrary">存入表单库</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="libraryListVisible" title="从表单库打开" width="620px" append-to-body class="library-list-dialog" @closed="librarySearch = ''">
      <div v-loading="libraryListLoading" class="library-list-wrap">
        <div class="library-search-row">
          <el-input
            ref="librarySearchInput"
            v-model="librarySearch"
            clearable
            aria-label="搜索表单库"
            placeholder="搜索表单名称、编码或说明"
            title="搜索表单库（Esc 清空）"
            @keydown="handleLibrarySearchKeydown"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <span class="library-search-count" role="status" aria-live="polite">
            显示 {{ filteredLibraryList.length }} / {{ libraryList.length }} 个
          </span>
        </div>
        <div v-if="!libraryListLoading && libraryListError" class="library-empty library-load-error">
          <p role="alert">{{ libraryListError }}，请重试</p>
          <el-button size="small" @click="loadLibraryList">重试</el-button>
        </div>
        <div v-else-if="!libraryListLoading && !libraryList.length" class="library-empty">
          还没有保存过表单定义
        </div>
        <div v-else-if="!libraryListLoading && !filteredLibraryList.length" class="library-empty">
          没有匹配“{{ librarySearch.trim() }}”的表单
        </div>
        <div v-for="form in filteredLibraryList" :key="form.formCode" class="library-item-row">
          <button type="button" class="library-item" @click="loadFromLibrary(form)">
            <span class="library-item-icon"><el-icon><Document /></el-icon></span>
            <span class="library-item-copy">
              <strong>{{ form.formName || '未命名表单' }}</strong>
              <small>{{ form.formCode }} · {{ form.formType === 2 ? '流程表单' : '普通表单' }}</small>
            </span>
            <el-tag size="small" :type="form.status === 1 ? 'success' : 'info'">
              {{ form.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </button>
          <el-button
            v-if="canDeleteLibraryForm"
            link
            type="danger"
            class="library-delete-button"
            :aria-label="`删除表单${form.formName || '未命名表单'}`"
            :disabled="libraryDeletingId === form.formId"
            @click="deleteLibraryForm(form)"
          >删除</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, onUpdated, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import draggable from 'vuedraggable'
import request from '@/utils/request'
import { hasPermission } from '@/utils/permission'
import {
  ArrowDown, ArrowUp, Calendar, Check, CircleCheck, Close, Collection, CopyDocument,
  DataAnalysis, Delete, Document, Download, EditPen, Finished, Grid, List, Lock, MagicStick, Memo,
  Operation, Picture, Plus, Rank, RefreshLeft, RefreshRight, Search, Share, Sort, Star,
  Switch as SwitchIcon, Tickets, Timer, Upload, View
} from '@element-plus/icons-vue'
import FieldControl from './FieldControl.vue'
import { assignUniqueWorkflowFieldIds, clampWorkflowFieldValue, clearRemovedWorkflowFieldOptionValue, filterWorkflowLibraryForms, formatWorkflowPreviewData, hasAuthoredWorkflowFormOptions, nextWorkflowFieldOption, normalizeWorkflowFormOptions, normalizeWorkflowTablePageSize, pruneRemovedWorkflowTreeValue, renameWorkflowFieldOptionValue, workflowFieldConstraintError, workflowFieldOptionError, workflowFieldValidationMessage } from '@/utils/workflowFormSchema.mjs'

const DEFAULT_FORM_NAME = '访客信息登记'
const DEFAULT_FORM_DESCRIPTION = '请填写以下信息，我们会在前台为您办理访客证。'
const formName = ref(DEFAULT_FORM_NAME)
const formDescription = ref(DEFAULT_FORM_DESCRIPTION)
const components = ref([])
const selectedId = ref(null)
const canvasModel = reactive({})
const previewModel = reactive({})
const previewErrors = reactive({})
const previewVisible = ref(false)
const previewDataVisible = ref(false)
const closePreviewAfterData = ref(false)
const previewDataText = ref('')
const previewDataRaw = ref('')
const previewFoldedCount = ref(0)
const shortcutHelpVisible = ref(false)
let shortcutHelpReturnFocus = null
const libraryVisible = ref(false)
const librarySaving = ref(false)
const libraryForm = reactive({ formCode: '', formType: 1, publish: true })
const libraryListVisible = ref(false)
const libraryListLoading = ref(false)
const libraryList = ref([])
const libraryListError = ref('')
const libraryDeletingId = ref(null)
const librarySearch = ref('')
const librarySearchInput = ref(null)
const filteredLibraryList = computed(() => filterWorkflowLibraryForms(libraryList.value, librarySearch.value))
const canDeleteLibraryForm = computed(() => hasPermission('system:workflow:delete'))
const fileInput = ref(null)
const savedAt = ref('')
const draftSaveError = ref('')
const dragType = ref(null)
const paletteQuery = ref('')
const paletteSearchInput = ref(null)
const paletteActiveType = ref('')
const history = ref([])
const historyIndex = ref(-1)

let fieldSerial = 0
let propSerial = 0
let autoSaveTimer = null
let historyTimer = null
let draftRevision = 0
let draftSnapshotRevision = -1
let draftSnapshotCache = ''

const typeIcons = {
  input: EditPen,
  password: Lock,
  autocomplete: EditPen,
  textarea: Memo,
  number: Tickets,
  select: Tickets,
  multiselect: Tickets,
  radio: CircleCheck,
  checkbox: List,
  segmented: Collection,
  date: Calendar,
  month: Calendar,
  year: Calendar,
  monthrange: Calendar,
  switch: SwitchIcon,
  tree: Share,
  cascader: Operation,
  slider: Sort,
  sliderrange: Sort,
  rate: Star,
  time: Timer,
  datetime: Calendar,
  daterange: Calendar,
  timerange: Timer,
  datetimerange: Calendar,
  color: MagicStick,
  tags: Collection,
  transfer: Operation,
  upload: Upload,
  progress: DataAnalysis,
  heading: Document,
  divider: Operation,
  tabs: Collection,
  alert: DataAnalysis,
  steps: Finished,
  email: Memo,
  url: Share,
  tel: View,
  search: Search,
  'radio-button': CircleCheck,
  'checkbox-button': List,
  'tree-multi': Share,
  'cascader-multi': Operation,
  'input-tag': Collection,
  week: Calendar,
  yearrange: Calendar,
  'time-select': Timer,
  amount: Tickets,
  percent: DataAnalysis,
  dates: Calendar,
  'select-v2': Tickets,
  mention: Memo,
  'number-range': Tickets,
  'time-select-range': Timer,
  'radio-card': CircleCheck,
  'checkbox-card': List,
  'tree-check': Share,
  signature: EditPen,
  image: Picture,
  table: Grid,
  'paged-table': Grid,
  'id-card': Document,
  'bank-card': Tickets,
  'vehicle-plate': Tickets,
  'postal-code': Memo,
  'radio-table': Grid,
  'checkbox-table': Grid,
  'summary-table': DataAnalysis,
  'indexed-table': Rank
}

const typeNames = {
  input: '单行文本',
  password: '密码输入',
  autocomplete: '自动完成',
  textarea: '多行文本',
  number: '数字输入',
  select: '下拉选择',
  multiselect: '多选下拉',
  radio: '单选框',
  checkbox: '多选框',
  segmented: '分段选择',
  date: '日期选择',
  month: '月份选择',
  year: '年份选择',
  monthrange: '月份范围',
  switch: '开关',
  tree: '树形选择',
  cascader: '级联选择',
  slider: '滑块',
  sliderrange: '区间滑块',
  rate: '评分',
  time: '时间选择',
  datetime: '日期时间',
  daterange: '日期范围',
  timerange: '时间范围',
  datetimerange: '日期时间范围',
  color: '颜色选择',
  tags: '标签输入',
  transfer: '穿梭框',
  upload: '文件上传',
  progress: '进度条',
  heading: '分组标题',
  divider: '分割线',
  tabs: '标签页',
  alert: '提示说明',
  steps: '步骤条',
  email: '邮箱输入',
  url: '网址输入',
  tel: '电话输入',
  search: '搜索输入',
  'radio-button': '按钮单选',
  'checkbox-button': '按钮多选',
  'tree-multi': '树形多选',
  'cascader-multi': '级联多选',
  'input-tag': '标签输入框',
  week: '周选择',
  yearrange: '年份范围',
  'time-select': '时间选择器',
  amount: '金额输入',
  percent: '百分比',
  dates: '多日期选择',
  'select-v2': '虚拟化下拉',
  mention: '提及输入',
  'number-range': '数值范围',
  'time-select-range': '时间选择范围',
  'radio-card': '卡片单选',
  'checkbox-card': '卡片多选',
  'tree-check': '树形复选',
  signature: '手写签名',
  image: '图片选择',
  table: '表格输入',
  'paged-table': '分页表格',
  'id-card': '身份证号',
  'bank-card': '银行卡号',
  'vehicle-plate': '车牌号',
  'postal-code': '邮政编码',
  'radio-table': '单选表格',
  'checkbox-table': '多选表格',
  'summary-table': '合计表格',
  'indexed-table': '序号表格'
}

const paletteGroups = [
  {
    title: '输入字段',
    items: [
      { type: 'input', label: '单行文本', hint: '姓名、标题、编号', icon: EditPen },
      { type: 'password', label: '密码输入', hint: '隐藏内容，可切换显示', icon: Lock },
      { type: 'autocomplete', label: '自动完成', hint: '输入时匹配建议', icon: EditPen },
      { type: 'textarea', label: '多行文本', hint: '描述、留言、备注', icon: Memo },
      { type: 'number', label: '数字输入', hint: '数量、金额、评分', icon: Tickets },
      { type: 'select', label: '下拉选择', hint: '部门、类型、状态', icon: Tickets },
      { type: 'multiselect', label: '多选下拉', hint: '保留已选多个选项', icon: Tickets },
      { type: 'email', label: '邮箱输入', hint: '邮箱地址与格式校验', icon: Memo },
      { type: 'url', label: '网址输入', hint: '链接地址与格式校验', icon: Share },
      { type: 'tel', label: '电话输入', hint: '手机或联系电话', icon: View },
      { type: 'search', label: '搜索输入', hint: '带搜索语义的文本框', icon: Search },
      { type: 'amount', label: '金额输入', hint: '带步进的金额控件', icon: Tickets },
      { type: 'percent', label: '百分比', hint: '0 到 100 的百分比', icon: DataAnalysis },
      { type: 'id-card', label: '身份证号', hint: '18 位居民身份证号', icon: Document },
      { type: 'bank-card', label: '银行卡号', hint: '银行卡号 Luhn 校验', icon: Tickets },
      { type: 'vehicle-plate', label: '车牌号', hint: '常见蓝牌与新能源号牌', icon: Tickets },
      { type: 'postal-code', label: '邮政编码', hint: '6 位数字邮编', icon: Memo }
    ]
  },
  {
    title: '选择字段',
    items: [
      { type: 'radio', label: '单选框', hint: '在一组选项中单选', icon: CircleCheck },
      { type: 'checkbox', label: '多选框', hint: '在一组选项中多选', icon: List },
      { type: 'segmented', label: '分段选择', hint: '按钮式分段单选', icon: Collection },
      { type: 'radio-button', label: '按钮单选', hint: '按钮样式的单选项', icon: CircleCheck },
      { type: 'checkbox-button', label: '按钮多选', hint: '按钮样式的多选项', icon: List },
      { type: 'input-tag', label: '标签输入框', hint: '回车添加自由标签', icon: Collection },
      { type: 'date', label: '日期选择', hint: '日期、到期日', icon: Calendar },
      { type: 'month', label: '月份选择', hint: '年度、月份', icon: Calendar },
      { type: 'year', label: '年份选择', hint: '按年份选择', icon: Calendar },
      { type: 'monthrange', label: '月份范围', hint: '开始月份、结束月份', icon: Calendar },
      { type: 'week', label: '周选择', hint: '选择一年中的周', icon: Calendar },
      { type: 'yearrange', label: '年份范围', hint: '开始年份、结束年份', icon: Calendar },
      { type: 'time-select', label: '时间选择器', hint: '从步进时刻中选择', icon: Timer },
      { type: 'switch', label: '开关', hint: '是 / 否，开启 / 关闭', icon: SwitchIcon }
    ]
  },
  {
    title: '高级组件',
    items: [
      { type: 'tree', label: '树形选择', hint: '部门、分类、层级', icon: Share },
      { type: 'cascader', label: '级联选择', hint: '省市区、多级分类', icon: Operation },
      { type: 'slider', label: '滑块', hint: '范围、进度、评分', icon: Sort },
      { type: 'sliderrange', label: '区间滑块', hint: '选择一个数值范围', icon: Sort },
      { type: 'rate', label: '评分', hint: '星级评价', icon: Star },
      { type: 'time', label: '时间选择', hint: '选择具体时间', icon: Timer },
      { type: 'datetime', label: '日期时间', hint: '日期 + 时间', icon: Calendar },
      { type: 'daterange', label: '日期范围', hint: '开始日期、结束日期', icon: Calendar },
      { type: 'timerange', label: '时间范围', hint: '开始时间、结束时间', icon: Timer },
      { type: 'datetimerange', label: '日期时间范围', hint: '开始与结束的完整时间', icon: Calendar },
      { type: 'color', label: '颜色选择', hint: '品牌色、主题色', icon: MagicStick },
      { type: 'tags', label: '标签输入', hint: '自由输入多个标签', icon: Collection },
      { type: 'transfer', label: '穿梭框', hint: '在左右列表间选择', icon: Operation },
      { type: 'upload', label: '文件上传', hint: '选择附件，本地预览', icon: Upload },
      { type: 'progress', label: '进度条', hint: '展示或填写完成比例', icon: DataAnalysis },
      { type: 'tree-multi', label: '树形多选', hint: '按层级选择多个节点', icon: Share },
      { type: 'cascader-multi', label: '级联多选', hint: '多级分类多选', icon: Operation },
      { type: 'dates', label: '多日期选择', hint: '一次选择多个日期', icon: Calendar },
      { type: 'select-v2', label: '虚拟化下拉', hint: '大数据量选项的虚拟列表', icon: Tickets },
      { type: 'mention', label: '提及输入', hint: '输入 @ 唤起建议列表', icon: Memo },
      { type: 'number-range', label: '数值范围', hint: '分别填写起始值和结束值', icon: Tickets },
      { type: 'time-select-range', label: '时间选择范围', hint: '分别选择开始和结束时间', icon: Timer },
      { type: 'radio-card', label: '卡片单选', hint: '卡片样式的单选项', icon: CircleCheck },
      { type: 'checkbox-card', label: '卡片多选', hint: '卡片样式的多选项', icon: List },
      { type: 'tree-check', label: '树形复选', hint: '直接在树中勾选多个节点', icon: Share },
      { type: 'signature', label: '手写签名', hint: '在画布上书写签名', icon: EditPen },
      { type: 'image', label: '图片选择', hint: '本地选择图片并预览', icon: Picture },
      { type: 'table', label: '表格输入', hint: '逐行填写多列数据', icon: Grid },
      { type: 'paged-table', label: '分页表格', hint: '按页浏览多行多列数据', icon: Grid },
      { type: 'radio-table', label: '单选表格', hint: '在表格中单选一项', icon: Grid },
      { type: 'checkbox-table', label: '多选表格', hint: '在表格中勾选多项', icon: Grid },
      { type: 'summary-table', label: '合计表格', hint: '自动计算数值列合计', icon: DataAnalysis },
      { type: 'indexed-table', label: '序号表格', hint: '自动生成行序号', icon: Rank }
    ]
  },
  {
    title: '结构与文字',
    items: [
      { type: 'heading', label: '分组标题', hint: '给一组字段加标题', icon: Document },
      { type: 'divider', label: '分割线', hint: '优雅地分隔内容', icon: Operation },
      { type: 'tabs', label: '标签页', hint: '用页签切换内容区', icon: Collection },
      { type: 'alert', label: '提示说明', hint: '提示信息与注意事项', icon: DataAnalysis },
      { type: 'steps', label: '步骤条', hint: '用步骤引导填写者', icon: Finished }
    ]
  }
]

const defaultTreeOptions = [
  {
    label: '华东大区',
    value: 'east',
    children: [
      { label: '上海', value: 'shanghai' },
      {
        label: '杭州',
        value: 'hangzhou',
        children: [
          { label: '西湖区', value: 'xihu' },
          { label: '滨江区', value: 'binjiang' }
        ]
      }
    ]
  },
  {
    label: '华南大区',
    value: 'south',
    children: [
      { label: '广州', value: 'guangzhou' },
      { label: '深圳', value: 'shenzhen' }
    ]
  }
]

const componentTemplates = {
  input: { type: 'input', label: '单行文本', prop: '', placeholder: '请输入内容', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  password: { type: 'password', label: '密码输入', prop: '', placeholder: '请输入密码', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  autocomplete: { type: 'autocomplete', label: '自动完成', prop: '', placeholder: '输入或选择建议', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  textarea: { type: 'textarea', label: '多行文本', prop: '', placeholder: '请输入内容', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  number: { type: 'number', label: '数字输入', prop: '', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  amount: { type: 'amount', label: '金额输入', prop: '', min: 0, max: 9999999, step: 0.01, required: false, disabled: false, half: false, help: '' },
  percent: { type: 'percent', label: '百分比', prop: '', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  select: { type: 'select', label: '下拉选择', prop: '', placeholder: '请选择', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  multiselect: { type: 'multiselect', label: '多选下拉', prop: '', placeholder: '请选择（可多选）', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  email: { type: 'email', label: '邮箱输入', prop: '', placeholder: 'name@example.com', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  url: { type: 'url', label: '网址输入', prop: '', placeholder: 'https://example.com', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  tel: { type: 'tel', label: '电话输入', prop: '', placeholder: '请输入联系电话', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  search: { type: 'search', label: '搜索输入', prop: '', placeholder: '请输入关键词', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  radio: { type: 'radio', label: '单选框', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  checkbox: { type: 'checkbox', label: '多选框', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  segmented: { type: 'segmented', label: '分段选择', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'radio-button': { type: 'radio-button', label: '按钮单选', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'checkbox-button': { type: 'checkbox-button', label: '按钮多选', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'input-tag': { type: 'input-tag', label: '标签输入框', prop: '', placeholder: '输入后回车添加标签', required: false, disabled: false, half: false, help: '' },
  date: { type: 'date', label: '日期选择', prop: '', placeholder: '选择日期', required: false, disabled: false, half: false, help: '' },
  month: { type: 'month', label: '月份选择', prop: '', placeholder: '选择月份', required: false, disabled: false, half: false, help: '' },
  year: { type: 'year', label: '年份选择', prop: '', placeholder: '选择年份', required: false, disabled: false, half: false, help: '' },
  monthrange: { type: 'monthrange', label: '月份范围', prop: '', placeholder: '开始月份', endPlaceholder: '结束月份', required: false, disabled: false, half: false, help: '' },
  week: { type: 'week', label: '周选择', prop: '', placeholder: '选择周', required: false, disabled: false, half: false, help: '' },
  yearrange: { type: 'yearrange', label: '年份范围', prop: '', placeholder: '开始年份', endPlaceholder: '结束年份', required: false, disabled: false, half: false, help: '' },
  'time-select': { type: 'time-select', label: '时间选择器', prop: '', placeholder: '选择时间', start: '08:00', end: '20:00', step: '00:30', required: false, disabled: false, half: false, help: '' },
  switch: { type: 'switch', label: '开关', prop: '', required: false, disabled: false, half: false, help: '' },
  tree: { type: 'tree', label: '树形选择', prop: '', placeholder: '请选择', options: defaultTreeOptions, filterable: true, required: false, disabled: false, half: false, help: '' },
  'tree-multi': { type: 'tree-multi', label: '树形多选', prop: '', placeholder: '请选择多个节点', options: defaultTreeOptions, filterable: true, required: false, disabled: false, half: false, help: '' },
  cascader: { type: 'cascader', label: '级联选择', prop: '', placeholder: '请选择', options: defaultTreeOptions, required: false, disabled: false, half: false, help: '' },
  'cascader-multi': { type: 'cascader-multi', label: '级联多选', prop: '', placeholder: '请选择多个分类', options: defaultTreeOptions, required: false, disabled: false, half: false, help: '' },
  slider: { type: 'slider', label: '滑块', prop: '', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  sliderrange: { type: 'sliderrange', label: '区间滑块', prop: '', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  rate: { type: 'rate', label: '评分', prop: '', max: 5, required: false, disabled: false, half: false, help: '' },
  'select-v2': { type: 'select-v2', label: '虚拟化下拉', prop: '', placeholder: '请选择', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  mention: { type: 'mention', label: '提及输入', prop: '', placeholder: '输入 @ 唤起成员建议', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  'number-range': { type: 'number-range', label: '数值范围', prop: '', placeholder: '最小值', endPlaceholder: '最大值', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  'time-select-range': { type: 'time-select-range', label: '时间选择范围', prop: '', placeholder: '开始时间', endPlaceholder: '结束时间', start: '08:00', end: '20:00', step: '00:30', required: false, disabled: false, half: false, help: '' },
  'radio-card': { type: 'radio-card', label: '卡片单选', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'checkbox-card': { type: 'checkbox-card', label: '卡片多选', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'tree-check': { type: 'tree-check', label: '树形复选', prop: '', options: defaultTreeOptions, required: false, disabled: false, half: false, help: '' },
  signature: { type: 'signature', label: '手写签名', prop: '', required: false, disabled: false, half: false, help: '' },
  image: { type: 'image', label: '图片选择', prop: '', accept: 'image/*', required: false, disabled: false, half: false, help: '' },
  table: { type: 'table', label: '表格输入', prop: '', placeholder: '还没有数据，点击下方按钮添加一行', options: [{ label: '项目', value: 'item' }, { label: '数量', value: 'quantity' }, { label: '备注', value: 'note' }], required: false, disabled: false, half: false, help: '' },
  'paged-table': { type: 'paged-table', label: '分页表格', prop: '', placeholder: '还没有数据，点击下方按钮添加一行', options: [{ label: '项目', value: 'item' }, { label: '数量', value: 'quantity' }, { label: '备注', value: 'note' }], pageSize: 3, required: false, disabled: false, half: false, help: '' },
  'id-card': { type: 'id-card', label: '身份证号', prop: '', placeholder: '请输入 18 位身份证号', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  'bank-card': { type: 'bank-card', label: '银行卡号', prop: '', placeholder: '请输入银行卡号', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  'vehicle-plate': { type: 'vehicle-plate', label: '车牌号', prop: '', placeholder: '例如 京A12345', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  'postal-code': { type: 'postal-code', label: '邮政编码', prop: '', placeholder: '请输入 6 位邮政编码', required: false, disabled: false, half: false, help: '', minLength: 0, maxLength: 0, pattern: '', patternMessage: '' },
  'radio-table': { type: 'radio-table', label: '单选表格', prop: '', placeholder: '请选择', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'checkbox-table': { type: 'checkbox-table', label: '多选表格', prop: '', placeholder: '请选择', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  'summary-table': { type: 'summary-table', label: '合计表格', prop: '', placeholder: '还没有数据，点击下方按钮添加一行', options: [{ label: '项目', value: 'item' }, { label: '数量', value: 'quantity' }, { label: '备注', value: 'note' }], required: false, disabled: false, half: false, help: '' },
  'indexed-table': { type: 'indexed-table', label: '序号表格', prop: '', placeholder: '还没有数据，点击下方按钮添加一行', options: [{ label: '项目', value: 'item' }, { label: '数量', value: 'quantity' }, { label: '备注', value: 'note' }], required: false, disabled: false, half: false, help: '' },
  time: { type: 'time', label: '时间选择', prop: '', placeholder: '选择时间', required: false, disabled: false, half: false, help: '' },
  datetime: { type: 'datetime', label: '日期时间', prop: '', placeholder: '选择日期时间', required: false, disabled: false, half: false, help: '' },
  daterange: { type: 'daterange', label: '日期范围', prop: '', placeholder: '开始日期', endPlaceholder: '结束日期', required: false, disabled: false, half: false, help: '' },
  timerange: { type: 'timerange', label: '时间范围', prop: '', placeholder: '开始时间', endPlaceholder: '结束时间', required: false, disabled: false, half: false, help: '' },
  datetimerange: { type: 'datetimerange', label: '日期时间范围', prop: '', placeholder: '开始日期时间', endPlaceholder: '结束日期时间', required: false, disabled: false, half: false, help: '' },
  color: { type: 'color', label: '颜色选择', prop: '', required: false, disabled: false, half: false, help: '' },
  dates: { type: 'dates', label: '多日期选择', prop: '', placeholder: '选择日期', required: false, disabled: false, half: false, help: '' },
  tags: { type: 'tags', label: '标签输入', prop: '', placeholder: '输入后回车添加标签', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  transfer: { type: 'transfer', label: '穿梭框', prop: '', options: [{ label: '选项 A', value: 'option_a' }, { label: '选项 B', value: 'option_b' }], required: false, disabled: false, half: false, help: '' },
  upload: { type: 'upload', label: '文件上传', prop: '', accept: '', required: false, disabled: false, half: false, help: '' },
  progress: { type: 'progress', label: '进度条', prop: '', min: 0, max: 100, step: 1, required: false, disabled: false, half: false, help: '' },
  heading: { type: 'heading', label: '分组标题', prop: '', help: '', required: false, disabled: false, half: true },
  divider: { type: 'divider', label: '分割线', prop: '', help: '', required: false, disabled: false, half: true },
  tabs: { type: 'tabs', label: '补充信息', prop: '', tabs: [{ label: '基本信息', content: '这里展示基本信息。' }, { label: '更多信息', content: '这里展示更多内容。' }], help: '', required: false, disabled: false, half: true },
  alert: { type: 'alert', label: '温馨提示', help: '这里填写需要提醒填写者的内容。', tone: 'info', prop: '', required: false, disabled: false, half: true },
  steps: { type: 'steps', label: '步骤条', prop: '', steps: [{ title: '提交申请', description: '填写并提交基本信息' }, { title: '等待审核', description: '等待负责人确认' }, { title: '完成', description: '流程结束' }], activeStep: 1, help: '', required: false, disabled: false, half: true }
}

const selectedComponent = computed(() => components.value.find(item => item.id === selectedId.value) || null)

const FIELD_KEY_PATTERN = /^[A-Za-z_][A-Za-z0-9_]*$/

const fieldLabelErrors = computed(() => {
  const errors = {}
  for (const field of components.value) {
    if (isStructural(field.type)) continue
    if (!String(field.label || '').trim()) errors[field.id] = '字段名称不能为空'
  }
  return errors
})

const fieldKeyErrors = computed(() => {
  const errors = {}
  const groups = new Map()
  const reservedFieldKeys = new Map()
  for (const field of components.value) {
    const edit = fieldPropEdits.get(field.id)
    if (!edit || !edit.lastProp || edit.lastProp === field.prop) continue
    reservedFieldKeys.set(edit.lastProp, field.id)
  }
  for (const field of components.value) {
    if (isStructural(field.type)) continue
    const prop = String(field.prop ?? '')
    if (!prop) {
      errors[field.id] = '字段 Key 不能为空'
      continue
    }
    if (!FIELD_KEY_PATTERN.test(prop)) {
      errors[field.id] = '字段 Key 需以字母或下划线开头，只能包含字母、数字和下划线'
      continue
    }
    if (Object.prototype.hasOwnProperty.call(Object.prototype, prop)) {
      errors[field.id] = `字段 Key “${prop}” 是保留名称，请更换`
      continue
    }
    if (reservedFieldKeys.has(prop) && reservedFieldKeys.get(prop) !== field.id) {
      errors[field.id] = `字段 Key “${prop}” 仍被待迁移字段占用，请先修正其他冲突`
      continue
    }
    if (!groups.has(prop)) groups.set(prop, [])
    groups.get(prop).push(field.id)
  }
  for (const [prop, ids] of groups) {
    if (ids.length < 2) continue
    for (const id of ids) errors[id] = `字段 Key “${prop}” 重复`
  }
  return errors
})

const fieldOptionErrors = computed(() => {
  const errors = {}
  for (const field of components.value) {
    if (isStructural(field.type)) continue
    const message = workflowFieldOptionError(field)
    if (message) errors[field.id] = message
  }
  return errors
})

const fieldConstraintErrors = computed(() => {
  const errors = {}
  for (const field of components.value) {
    if (isStructural(field.type)) continue
    const message = workflowFieldConstraintError(field)
    if (message) errors[field.id] = message
  }
  return errors
})

// Imported or restored JSON can contain malformed numeric configuration.
// Element Plus normalizes an invalid v-model number to null on mount, which
// would silently erase the bad value before the designer can show an error.
// Feed it only finite numbers and commit user edits on `change` instead.
function inspectorNumberValue(value) {
  if (value === '' || value === null || value === undefined) return undefined
  const number = Number(value)
  return Number.isFinite(number) ? number : undefined
}

function setInspectorNumber(key, value) {
  if (selectedComponent.value) selectedComponent.value[key] = value
}

// InputNumber falls back to its wrapper for aria-invalid/aria-describedby.
// Mirror those attributes onto the actual spinbutton after each render so
// assistive technology sees the constraint error and its message.
function syncInspectorNumberAria() {
  const roots = document.querySelectorAll('.inspector-panel .el-input-number[aria-invalid]')
  for (const root of roots) {
    const input = root.querySelector('input[role="spinbutton"]')
    if (!input) continue
    for (const attribute of ['aria-invalid', 'aria-describedby']) {
      const value = root.getAttribute(attribute)
      if (value === null) input.removeAttribute(attribute)
      else input.setAttribute(attribute, value)
    }
  }
}

const treeJsonDraft = ref('')
const treeJsonError = ref('')

function syncTreeJsonDraft() {
  const field = selectedComponent.value
  if (field && ['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(field.type)) {
    treeJsonDraft.value = JSON.stringify(field.options || [], null, 2)
  }
  treeJsonError.value = ''
}

function onTreeJsonInput() {
  // The JSON editor is local state until it parses, but typing still needs to
  // schedule autosave/history so Ctrl+S and pagehide cannot silently persist
  // the previous tree options.
  scheduleAutoSave()
  scheduleHistory()
}

watch(() => selectedComponent.value?.id || '', syncTreeJsonDraft, { immediate: true })
// Undo/redo can replace field.options while the selected field id stays the same.
// Keep the JSON editor in sync so it never shows a stale draft of reverted options.
watch(() => selectedComponent.value?.options, syncTreeJsonDraft, { deep: true })

const savedLabel = computed(() => draftSaveError.value || (savedAt.value ? `草稿已保存 ${savedAt.value}` : '草稿自动保存在本机'))

const filteredPaletteGroups = computed(() => {
  const keyword = paletteQuery.value.trim().toLowerCase()
  if (!keyword) return paletteGroups
  return paletteGroups
    .map(group => ({
      ...group,
      items: group.items.filter(item =>
        [item.label, item.hint, item.type].some(value => value.toLowerCase().includes(keyword))
      )
    }))
    .filter(group => group.items.length)
})

const filteredPaletteCount = computed(() =>
  filteredPaletteGroups.value.reduce((total, group) => total + group.items.length, 0)
)
const filteredPaletteItems = computed(() => filteredPaletteGroups.value.flatMap(group => group.items))

watch(filteredPaletteItems, items => {
  if (!items.some(item => item.type === paletteActiveType.value)) {
    paletteActiveType.value = items[0]?.type || ''
  }
}, { immediate: true })

const canUndo = computed(() => historyIndex.value > 0)
const canRedo = computed(() => historyIndex.value >= 0 && historyIndex.value < history.value.length - 1)

function isStructural(type) {
  return ['heading', 'divider', 'tabs', 'alert', 'steps'].includes(type)
}

function isTableType(type) {
  return ['table', 'paged-table', 'summary-table', 'indexed-table'].includes(type)
}

function typeName(type) {
  return typeNames[type] || type
}

function fieldLabelName(field) {
  return field?.label || typeName(field?.type) || '未命名字段'
}

function typeIcon(type) {
  return typeIcons[type] || EditPen
}

function makeFieldId() {
  return `field-${Date.now().toString(36)}-${++fieldSerial}`
}

function nextProp() {
  return `field_${++propSerial}`
}

function defaultValue(type, field = null) {
  if (type === 'sliderrange') {
    const min = Number(field?.min)
    const max = Number(field?.max)
    return [Number.isFinite(min) ? min : 0, Number.isFinite(max) ? max : 100]
  }
  if (['checkbox', 'tags', 'transfer', 'daterange', 'upload', 'timerange', 'datetimerange', 'multiselect', 'monthrange', 'checkbox-button', 'tree-multi', 'cascader-multi', 'input-tag', 'yearrange', 'dates', 'number-range', 'time-select-range', 'checkbox-card', 'checkbox-table', 'tree-check', 'table', 'paged-table', 'summary-table', 'indexed-table'].includes(type)) return []
  if (type === 'switch') return false
  if (['number', 'slider', 'rate', 'progress', 'amount', 'percent'].includes(type)) {
    const min = Number(field?.min)
    return Number.isFinite(min) ? min : 0
  }
  return ''
}

function fieldDefaults() {
  return JSON.parse(JSON.stringify(componentTemplates))
}

function createField(type) {
  const field = JSON.parse(JSON.stringify(componentTemplates[type]))
  field.id = makeFieldId()
  field.prop = isStructural(type) ? '' : nextProp()
  return field
}

function normalizeTreeOptions(nodes, depth = 0) {
  if (!Array.isArray(nodes) || depth > 8) return []
  return nodes
    .filter(node => node && typeof node === 'object' && !Array.isArray(node))
    .map((node, index) => {
      const value = String(node.value ?? `node_${depth}_${index + 1}`)
      const item = { label: String(node.label ?? value), value }
      if (Array.isArray(node.children) && node.children.length) {
        const children = normalizeTreeOptions(node.children, depth + 1)
        if (children.length) item.children = children
      }
      return item
    })
}

function normalizeFields(list) {
  if (!Array.isArray(list)) return null
  const defaults = fieldDefaults()
  const normalized = []
  const usedProps = new Set(list.map(raw => raw?.prop).filter(prop => typeof prop === 'string' && prop))
  for (const raw of list) {
    const template = raw && Object.prototype.hasOwnProperty.call(defaults, raw.type) ? defaults[raw.type] : null
    if (!template) continue
    const authoredOptions = hasAuthoredWorkflowFormOptions(raw)
    const field = Object.assign(JSON.parse(JSON.stringify(template)), raw)
    field.help = field.help || ''
    if (isStructural(field.type)) {
      field.prop = ''
    } else if (!field.prop) {
      do {
        field.prop = nextProp()
      } while (usedProps.has(field.prop))
    }
    if (field.prop) usedProps.add(field.prop)
    if (['select', 'multiselect', 'radio', 'checkbox', 'segmented', 'radio-button', 'checkbox-button', 'tags', 'transfer', 'autocomplete', 'select-v2', 'mention', 'radio-card', 'checkbox-card', 'table', 'paged-table', 'radio-table', 'checkbox-table', 'summary-table', 'indexed-table'].includes(field.type)) {
      const options = normalizeWorkflowFormOptions(field.options)
      field.options = options.length
        ? options.map(option => ({
            label: String(option.label ?? option.value ?? ''),
            value: String(option.value ?? option.label ?? '')
          }))
        : authoredOptions
          ? []
          : JSON.parse(JSON.stringify(defaults[field.type].options))
    }
    if (['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(field.type)) {
      const normalizedOptions = normalizeTreeOptions(field.options)
      field.options = normalizedOptions.length
        ? normalizedOptions
        : JSON.parse(JSON.stringify(defaults[field.type].options))
    }
    if (field.type === 'tabs') {
      field.tabs = Array.isArray(field.tabs) && field.tabs.length
        ? field.tabs.map((tab, index) => ({
            label: String(tab?.label || `页签 ${index + 1}`),
            content: String(tab?.content || '')
          }))
        : JSON.parse(JSON.stringify(defaults[field.type].tabs))
    }
    if (field.type === 'steps') {
      field.steps = Array.isArray(field.steps) && field.steps.length
        ? field.steps.map((step, index) => ({
            title: String(step?.title || `步骤 ${index + 1}`),
            description: String(step?.description || '')
          }))
        : JSON.parse(JSON.stringify(defaults[field.type].steps))
      field.activeStep = Math.max(0, Math.min(Number(field.activeStep) || 0, field.steps.length - 1))
    }
    if (field.type === 'alert' && !['info', 'success', 'warning'].includes(field.tone)) {
      field.tone = 'info'
    }
    if (field.disabled) field.required = false
    if (field.type === 'paged-table') field.pageSize = normalizeWorkflowTablePageSize(field.pageSize)
    normalized.push(field)
  }
  return assignUniqueWorkflowFieldIds(normalized, makeFieldId)
}

function syncPropSerial() {
  for (const field of components.value) {
    const match = /^field_(\d+)$/.exec(field.prop || '')
    if (match) propSerial = Math.max(propSerial, Number(match[1]))
  }
  for (const field of components.value) {
    const id = typeof field.id === 'string' ? field.id : ''
    if (id.startsWith('field-')) {
      const suffix = Number(id.split('-').pop())
      if (Number.isFinite(suffix)) fieldSerial = Math.max(fieldSerial, suffix)
    }
  }
}

const fieldPropEdits = reactive(new Map())

function beginFieldPropEdit(field) {
  if (!field || fieldPropEdits.has(field.id)) return
  fieldPropEdits.set(field.id, {
    originalProp: field.prop || '',
    lastProp: field.prop || '',
    value: canvasModel[field.prop]
  })
}

function finishFieldPropEdit(field) {
  if (!field || !fieldPropEdits.has(field.id)) return
  if (!fieldKeyErrors.value[field.id]) fieldPropEdits.delete(field.id)
}

// A duplicate key temporarily blocks its migration. Once another field-key
// edit clears that collision, replay every valid pending migration so the
// authored value follows its field instead of being replaced by a default.
function reconcileFieldPropEdits() {
  let progressed = true
  while (progressed) {
    progressed = false
    const pending = []
    for (const field of components.value) {
      const edit = fieldPropEdits.get(field.id)
      if (!edit || !field.prop || edit.lastProp === field.prop || fieldKeyErrors.value[field.id]) continue
      pending.push({
        field,
        edit,
        hasValue: Object.prototype.hasOwnProperty.call(canvasModel, edit.lastProp),
        value: canvasModel[edit.lastProp]
      })
    }
    if (!pending.length) break
    // Remove every old key first. A swap (A→B, B→A) and a duplicate-key
    // resolution (A→B, B→C) would otherwise overwrite one value with another.
    for (const entry of pending) delete canvasModel[entry.edit.lastProp]
    for (const entry of pending) {
      if (entry.hasValue) canvasModel[entry.field.prop] = entry.value
      entry.edit.lastProp = entry.field.prop
      if (entry.hasValue) entry.edit.value = entry.value
    }
    progressed = true
  }
}

function renameFieldProp(field, nextValue) {
  if (!field) return
  if (!fieldPropEdits.has(field.id)) beginFieldPropEdit(field)
  const nextProp = typeof nextValue === 'string' ? nextValue : ''
  field.prop = nextProp
  reconcileFieldPropEdits()
  if (!nextProp || fieldKeyErrors.value[field.id]) return
  ensureCanvasModel()
}

function ensureCanvasModel() {
  for (const field of components.value) {
    if (isStructural(field.type) || !field.prop) continue
    if (!(field.prop in canvasModel)) {
      canvasModel[field.prop] = defaultValue(field.type, field)
    }
    if (['checkbox', 'tags', 'transfer', 'daterange', 'upload', 'timerange', 'datetimerange', 'multiselect', 'monthrange', 'sliderrange', 'checkbox-button', 'tree-multi', 'cascader-multi', 'input-tag', 'yearrange', 'dates', 'number-range', 'time-select-range', 'checkbox-card', 'checkbox-table', 'tree-check', 'table', 'paged-table', 'summary-table', 'indexed-table'].includes(field.type) && !Array.isArray(canvasModel[field.prop])) {
      canvasModel[field.prop] = []
    }
    // Changing min/max must also reconcile an authored value that is now
    // outside the configured range instead of waiting for preview to clamp it.
    const clampedValue = clampWorkflowFieldValue(field, canvasModel[field.prop])
    if (clampedValue !== canvasModel[field.prop]) canvasModel[field.prop] = clampedValue
  }
}

function resetCanvasModel(rawValues) {
  fieldPropEdits.clear()
  for (const key of Object.keys(canvasModel)) delete canvasModel[key]
  const values = rawValues && typeof rawValues === 'object' && !Array.isArray(rawValues) ? rawValues : {}
  for (const field of components.value) {
    if (isStructural(field.type) || !field.prop) continue
    if (!Object.prototype.hasOwnProperty.call(values, field.prop)) continue
    const value = values[field.prop]
    canvasModel[field.prop] = Array.isArray(value) ? [...value] : value
  }
  ensureCanvasModel()
}

function onDisabledChange(disabled) {
  if (disabled && selectedComponent.value) selectedComponent.value.required = false
}

function focusFieldCard(fieldId) {
  if (!fieldId) return
  nextTick(() => {
    const card = Array.from(document.querySelectorAll('.field-card'))
      .find(node => node.dataset.fieldId === fieldId)
    if (!card) return
    card.focus({ preventScroll: true })
    card.scrollIntoView({ block: 'nearest' })
  })
}

function focusRepeatableEditorRow(selector, index, fallbackSelector = '') {
  nextTick(() => {
    const rows = document.querySelectorAll(selector)
    const row = rows[Math.min(Math.max(index, 0), rows.length - 1)]
    const target = row?.querySelector('input, textarea') || (fallbackSelector ? document.querySelector(fallbackSelector) : null)
    if (!target) return
    target.focus({ preventScroll: true })
    target.scrollIntoView({ block: 'nearest' })
  })
}

function addComponent(type) {
  if (!guardInvalidTreeJsonSelection()) return
  const field = createField(type)
  components.value.push(field)
  ensureCanvasModel()
  selectedId.value = field.id
  focusFieldCard(field.id)
}

function guardInvalidTreeJsonSelection() {
  if (!treeJsonError.value) return true
  ElMessage.warning('当前树节点 JSON 不合法，请先修正或恢复 JSON 再切换字段')
  return false
}

function selectComponent(field) {
  if (field.id !== selectedId.value && !guardInvalidTreeJsonSelection()) return
  selectedId.value = field.id
}

function moveComponent(index, offset) {
  const target = index + offset
  if (target < 0 || target >= components.value.length) return
  const [item] = components.value.splice(index, 1)
  components.value.splice(target, 0, item)
}

async function moveFieldWithKeyboard(index, offset) {
  const fieldId = components.value[index]?.id
  moveComponent(index, offset)
  await nextTick()
  if (!fieldId) return
  const handle = [...document.querySelectorAll('.field-card')]
    .find(card => card.dataset.fieldId === fieldId)?.querySelector('.drag-handle')
  handle?.focus()
}

function duplicateComponent(index) {
  if (!guardInvalidTreeJsonSelection()) return
  const source = components.value[index]
  const copy = JSON.parse(JSON.stringify(source))
  copy.id = makeFieldId()
  copy.prop = isStructural(copy.type) ? '' : nextProp()
  components.value.splice(index + 1, 0, copy)
  ensureCanvasModel()
  selectedId.value = copy.id
  focusFieldCard(copy.id)
}

function removeComponent(index) {
  const [removed] = components.value.splice(index, 1)
  if (!removed) return
  fieldPropEdits.delete(removed.id)
  const neighborId = components.value[index]?.id || components.value[index - 1]?.id || null
  if (removed.id === selectedId.value) selectedId.value = neighborId
  if (removed.prop && !components.value.some(field => !isStructural(field.type) && field.prop === removed.prop)) {
    delete canvasModel[removed.prop]
  }
  // Deleting the other field can resolve a duplicate-key error. Replay the
  // surviving field's pending migration now instead of keeping the deleted
  // field's value under the same key.
  reconcileFieldPropEdits()
  ensureCanvasModel()
  // Delete from the canvas or its toolbar removes the focused element. Move
  // focus to the adjacent field (or the now-empty prompt) instead of letting
  // it fall back to <body>, so keyboard editing can continue in place.
  nextTick(() => {
    if (neighborId) {
      const card = Array.from(document.querySelectorAll('.field-card'))
        .find(node => node.dataset.fieldId === neighborId)
      if (card) {
        card.focus({ preventScroll: true })
        card.scrollIntoView({ block: 'nearest' })
      }
      return
    }
    document.querySelector('.empty-state')?.focus({ preventScroll: true })
  })
}

function addOption() {
  const field = selectedComponent.value
  if (!field || !Array.isArray(field.options)) return
  field.options.push(nextWorkflowFieldOption(field))
  focusRepeatableEditorRow('.inspector-panel .option-row', field.options.length - 1)
}

function removeOption(index) {
  const field = selectedComponent.value
  if (!field || !Array.isArray(field.options)) return
  const [removed] = field.options.splice(index, 1)
  optionValueDrafts.delete(removed)
  if (!removed) return
  focusRepeatableEditorRow(
    '.inspector-panel .option-row',
    Math.min(index, field.options.length - 1),
    '.inspector-panel .option-head .tiny-link'
  )
  if (!field.prop) return
  const next = clearRemovedWorkflowFieldOptionValue(field, canvasModel[field.prop], removed.value)
  if (next !== canvasModel[field.prop]) canvasModel[field.prop] = next
}


const optionValueDrafts = reactive(new Map())

function rememberOptionValue(option) {
  if (!optionValueDrafts.has(option)) optionValueDrafts.set(option, String(option.value ?? ''))
}

function optionValueInput(option) {
  return optionValueDrafts.has(option) ? optionValueDrafts.get(option) : option.value
}

function updateOptionValueDraft(option, value) {
  optionValueDrafts.set(option, value)
  scheduleAutoSave()
}

function commitOptionValueDraft(option) {
  if (!optionValueDrafts.has(option)) return false
  const field = components.value.find(item => Array.isArray(item.options) && item.options.includes(option))
  const nextText = optionValueDrafts.get(option)
  optionValueDrafts.delete(option)
  if (!field) return false
  const previous = option.value
  if (String(previous) === String(nextText)) return false
  const isTable = isTableType(field.type)
  const nextValue = String(nextText ?? '').trim()
  const duplicateValue = field.options.some(item => item !== option && String(item.value ?? '').trim() === nextValue)
  if (duplicateValue) {
    ElMessage.warning(`${isTable ? '列 Key' : '选项值'}“${nextValue}”已存在，请使用唯一的值`)
    return false
  }
  option.value = nextText
  const next = renameWorkflowFieldOptionValue(field, canvasModel[field.prop], previous, nextText)
  if (next !== canvasModel[field.prop]) canvasModel[field.prop] = next
  draftRevision += 1
  return true
}

function flushPendingOptionValueEdits() {
  let changed = false
  for (const option of Array.from(optionValueDrafts.keys())) {
    if (commitOptionValueDraft(option)) changed = true
  }
  return changed
}

function moveOption(index, direction) {
  const options = selectedComponent.value?.options
  if (!Array.isArray(options)) return
  const target = index + direction
  if (target < 0 || target >= options.length) return
  const [option] = options.splice(index, 1)
  options.splice(target, 0, option)
  focusRepeatableEditorRow('.inspector-panel .option-row', target)
}

function applyTreeJsonDraft() {
  const field = selectedComponent.value
  if (!field || !['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(field.type)) return
  try {
    const parsed = JSON.parse(treeJsonDraft.value)
    if (!Array.isArray(parsed)) throw new Error('节点数据必须是数组')
    const options = normalizeTreeOptions(parsed)
    if (!options.length) throw new Error('至少需要保留一个节点')
    field.options = options
    const nextValue = pruneRemovedWorkflowTreeValue(field, canvasModel[field.prop])
    if (nextValue !== canvasModel[field.prop]) canvasModel[field.prop] = nextValue
    treeJsonDraft.value = JSON.stringify(options, null, 2)
    treeJsonError.value = ''
  } catch (error) {
    treeJsonError.value = `树节点 JSON 不合法：${error.message || '无法解析'}`
  }
}

function flushPendingTreeJsonDraft() {
  const field = selectedComponent.value
  if (!field || !['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(field.type)) return false
  if (treeJsonDraft.value === JSON.stringify(field.options || [], null, 2)) return false
  const before = JSON.stringify(field.options || [])
  applyTreeJsonDraft()
  return treeJsonError.value === '' && JSON.stringify(field.options || []) !== before
}

function addTab() {
  const field = selectedComponent.value
  if (!field || field.type !== 'tabs') return
  if (!Array.isArray(field.tabs)) field.tabs = []
  field.tabs.push({ label: `页签 ${field.tabs.length + 1}`, content: '' })
  focusRepeatableEditorRow('.inspector-panel .tab-editor-row', field.tabs.length - 1)
}

function removeTab(index) {
  const field = selectedComponent.value
  if (!field || field.type !== 'tabs' || field.tabs.length <= 1) return
  field.tabs.splice(index, 1)
  focusRepeatableEditorRow('.inspector-panel .tab-editor-row', Math.min(index, field.tabs.length - 1))
}

function addStep() {
  const field = selectedComponent.value
  if (!field || field.type !== 'steps') return
  if (!Array.isArray(field.steps)) field.steps = []
  field.steps.push({ title: `步骤 ${field.steps.length + 1}`, description: '' })
  field.activeStep = Math.min(Number(field.activeStep) || 0, field.steps.length - 1)
  focusRepeatableEditorRow('.inspector-panel .tab-editor-row', field.steps.length - 1)
}

function removeStep(index) {
  const field = selectedComponent.value
  if (!field || field.type !== 'steps' || field.steps.length <= 1) return
  field.steps.splice(index, 1)
  field.activeStep = Math.min(Number(field.activeStep) || 0, field.steps.length - 1)
  focusRepeatableEditorRow('.inspector-panel .tab-editor-row', Math.min(index, field.steps.length - 1))
}

function handlePaletteDragStart(event, type) {
  dragType.value = type
  event.dataTransfer.effectAllowed = 'copy'
  event.dataTransfer.setData('text/plain', type)
}

function focusPaletteItemAt(index) {
  const items = filteredPaletteItems.value
  if (!items.length) return
  const item = items[(index + items.length) % items.length]
  paletteActiveType.value = item.type
  nextTick(() => {
    document.querySelector(`#palette-list .palette-card[data-palette-type="${item.type}"]`)?.focus()
  })
}

function handlePaletteSearchKeydown(event) {
  if (event.key === 'Escape' && paletteQuery.value) {
    event.preventDefault()
    paletteQuery.value = ''
    paletteActiveType.value = null
    nextTick(() => paletteSearchInput.value?.focus())
    return
  }
  if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
    event.preventDefault()
    focusPaletteItemAt(event.key === 'ArrowDown' ? 0 : -1)
  }
}

function handleLibrarySearchKeydown(event) {
  if (event.key !== 'Escape' || !librarySearch.value) return
  event.preventDefault()
  event.stopPropagation()
  librarySearch.value = ''
  nextTick(() => librarySearchInput.value?.focus())
}

function handlePaletteCardKeydown(event, type) {
  if (event.key === 'Escape') {
    event.preventDefault()
    event.stopPropagation()
    paletteQuery.value = ''
    paletteActiveType.value = null
    nextTick(() => paletteSearchInput.value?.focus())
    return
  }
  if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) return
  event.preventDefault()
  const items = filteredPaletteItems.value
  const current = items.findIndex(item => item.type === type)
  if (event.key === 'Home') focusPaletteItemAt(0)
  else if (event.key === 'End') focusPaletteItemAt(items.length - 1)
  else focusPaletteItemAt(current + (event.key === 'ArrowDown' ? 1 : -1))
}

function handleCanvasDrop() {
  if (dragType.value) {
    addComponent(dragType.value)
    dragType.value = null
  }
}

function sampleSpecs() {
  return [
    { type: 'heading', label: '访客登记', help: '请留下您的基本信息，我们会在前台为您办理访客证。' },
    { type: 'input', label: '姓名', placeholder: '请输入真实姓名', required: true, half: true },
    { type: 'select', label: '到访部门', placeholder: '请选择', required: true, half: true, options: [{ label: '产品设计', value: 'product' }, { label: '研发中心', value: 'tech' }, { label: '运营团队', value: 'ops' }] },
    { type: 'date', label: '到访日期', required: true, half: true },
    { type: 'input', label: '手机号', placeholder: '请输入手机号', half: true },
    { type: 'textarea', label: '来访事由', placeholder: '简单说明来访目的', required: true, help: '便于我们提前准备接待。' },
    { type: 'switch', label: '需要停车位', help: '我们会计入访客停车场。' },
    { type: 'divider', label: '其他补充' },
    { type: 'textarea', label: '备注', placeholder: '还有什么想告诉我们？' }
  ]
}

function loadSample(confirmFirst = true) {
  const apply = () => {
    formName.value = DEFAULT_FORM_NAME
    formDescription.value = DEFAULT_FORM_DESCRIPTION
    Object.assign(libraryForm, { formCode: '', formType: 1, publish: true })
    components.value = sampleSpecs().map(spec => Object.assign(createField(spec.type), spec))
    for (const field of components.value) {
      if (isStructural(field.type)) field.prop = ''
    }
    syncPropSerial()
    resetCanvasModel()
    selectedId.value = components.value.find(field => !isStructural(field.type))?.id || null
    resetHistory()
    focusFieldCard(selectedId.value)
  }
  if (!confirmFirst) {
    apply()
    return
  }
  confirmCanvasReplacement(
    '将当前画布替换为示例表单，确定吗？',
    '载入示例',
    '载入示例',
    apply
  )
}

function restoreSample() {
  loadSample(true)
}

function clearCanvas() {
  if (!components.value.length) return
  ElMessageBox.confirm('将清空画布上的所有字段，确定吗？', '清空画布', {
    type: 'warning', confirmButtonText: '清空', cancelButtonText: '取消',
    customClass: 'form-studio-confirm'
  }).then(() => {
    components.value = []
    selectedId.value = null
    resetCanvasModel()
    resetHistory()
    nextTick(() => document.querySelector('.empty-state')?.focus({ preventScroll: true }))
  }).catch(() => {})
}

function getStorageKey() {
  try {
    const user = JSON.parse(localStorage.getItem('user_info') || '{}')
    return `mp-form-studio-draft-v1:${user.userId ?? 'guest'}`
  } catch (e) {
    return 'mp-form-studio-draft-v1:guest'
  }
}

function formatSavedAt(timestamp) {
  if (!timestamp) return ''
  return new Date(timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function restoreFromLocal() {
  try {
    const raw = localStorage.getItem(getStorageKey())
    if (!raw) return false
    const draft = JSON.parse(raw)
    if (!Array.isArray(draft?.components)) return false
    const list = normalizeFields(draft.components)
    // 空数组是用户主动清空画布后保存的合法草稿；只有存在无法归一化的
    // 非空数据时才回退到示例，避免刷新后把已清空的画布换回示例表单。
    if (!list || (!list.length && draft.components.length)) return false
    components.value = list
    formName.value = draft.name || '未命名表单'
    formDescription.value = draft.description || ''
    libraryForm.formCode = draft.formCode || ''
    libraryForm.formType = draft.formType === 2 ? 2 : 1
    libraryForm.publish = draft.publish !== false
    savedAt.value = formatSavedAt(draft.savedAt)
    syncPropSerial()
    resetCanvasModel(draft.canvasModel)
    selectedId.value = list.find(field => !isStructural(field.type))?.id || null
    return true
  } catch (e) {
    draftSaveError.value = '无法读取本地草稿，自动保存可能不可用'
    return false
  }
}

function saveDraft(silent = false) {
  try {
    const savedAtMillis = Date.now()
    // snapshotDraft() is shared with the undo stack. Reuse its serialized
    // document instead of stringifying the whole form a second time.
    const snapshot = snapshotDraft()
    localStorage.setItem(getStorageKey(), `${snapshot.slice(0, -1)},"savedAt":${savedAtMillis}}`)
    savedAt.value = formatSavedAt(savedAtMillis)
    draftSaveError.value = ''
    if (!silent) ElMessage.success('草稿已保存到本机')
  } catch (e) {
    draftSaveError.value = '草稿保存失败：本机存储不可用，请先导出 JSON'
    if (!silent) ElMessage.error('保存失败：' + e.message)
  }
}

function scheduleAutoSave() {
  draftRevision += 1
  clearTimeout(autoSaveTimer)
  autoSaveTimer = setTimeout(() => {
    autoSaveTimer = null
    saveDraft(true)
  }, 600)
}

function flushPendingAutoSave() {
  const hadPendingOptionValue = flushPendingOptionValueEdits()
  if (!autoSaveTimer && !hadPendingOptionValue) return
  clearTimeout(autoSaveTimer)
  autoSaveTimer = null
  // 同步写入 localStorage，刷新/关闭标签页时也不会丢掉最后 600ms 内的编辑。
  saveDraft(true)
}

function snapshotDraft() {
  flushPendingTreeJsonDraft()
  flushPendingOptionValueEdits()
  if (draftSnapshotRevision === draftRevision) return draftSnapshotCache
  // resetCanvasModel() 按字段顺序重建 key，排序后再序列化才能让
  // 撤销/重做恢复后的状态与对应历史快照保持同一表示。
  const orderedCanvasModel = Object.fromEntries(
    Object.keys(canvasModel).sort().map(key => [key, canvasModel[key]])
  )
  draftSnapshotCache = JSON.stringify({
    name: formName.value,
    description: formDescription.value,
    components: components.value,
    canvasModel: orderedCanvasModel,
    selectedId: selectedId.value,
    formCode: libraryForm.formCode,
    formType: libraryForm.formType,
    publish: libraryForm.publish
  })
  draftSnapshotRevision = draftRevision
  return draftSnapshotCache
}

function pushHistoryNow() {
  const next = snapshotDraft()
  if (next === history.value[historyIndex.value]) return
  const nextHistory = history.value.slice(0, historyIndex.value + 1)
  nextHistory.push(next)
  if (nextHistory.length > 60) nextHistory.splice(0, nextHistory.length - 60)
  history.value = nextHistory
  historyIndex.value = nextHistory.length - 1
}

function flushPendingHistory() {
  if (!historyTimer) return
  clearTimeout(historyTimer)
  historyTimer = null
  pushHistoryNow()
}

function scheduleHistory() {
  draftRevision += 1
  clearTimeout(historyTimer)
  historyTimer = setTimeout(() => {
    historyTimer = null
    pushHistoryNow()
  }, 260)
}

function resetHistory() {
  if (historyTimer) {
    clearTimeout(historyTimer)
    historyTimer = null
  }
  // Document replacement mutates reactive state before the watcher that bumps
  // draftRevision runs. Invalidate the snapshot cache here, or the baseline
  // would hold the previous canvas and the queued watcher would add a second
  // undo entry pointing at the new document.
  draftRevision += 1
  history.value = [snapshotDraft()]
  historyIndex.value = 0
}

function restoreHistory(index) {
  const snapshot = history.value[index]
  if (!snapshot) return
  const state = JSON.parse(snapshot)
  historyIndex.value = index
  formName.value = state.name
  formDescription.value = state.description
  components.value = state.components
  selectedId.value = state.selectedId
  libraryForm.formCode = state.formCode || ''
  libraryForm.formType = state.formType === 2 ? 2 : 1
  libraryForm.publish = state.publish !== false
  syncPropSerial()
  resetCanvasModel(state.canvasModel)
  // 撤销/重做会恢复选中字段，但当前焦点可能还留在已被替换的节点上
  // （例如删除后焦点在相邻字段，Ctrl+Z 恢复的却是被删字段）。让键盘焦点
  // 跟随恢复后的选择，避免选中态和焦点指向两个字段。
  nextTick(() => {
    const selectedCard = selectedId.value
      ? Array.from(document.querySelectorAll('.field-card'))
        .find(card => card.dataset.fieldId === selectedId.value)
      : null
    if (selectedCard) {
      selectedCard.focus({ preventScroll: true })
      selectedCard.scrollIntoView({ block: 'nearest' })
      return
    }
    if (!components.value.length) {
      document.querySelector('.empty-state')?.focus({ preventScroll: true })
    }
  })
}

function undo() {
  flushPendingHistory()
  if (canUndo.value) restoreHistory(historyIndex.value - 1)
}

function redo() {
  flushPendingHistory()
  if (canRedo.value) restoreHistory(historyIndex.value + 1)
}

function isEditableTarget(target) {
  return target?.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(target?.tagName)
}

function isShortcutGuardTarget(target) {
  return isEditableTarget(target) || ['BUTTON', 'A', 'SUMMARY'].includes(target?.tagName)
}

function isBlockingOverlayOpen() {
  // Element Plus 的 Dialog / MessageBox 关闭后 overlay 仍在 DOM 中，
  // 用 getClientRects 判断可见性，避免用 v-if 或异步动画时序做状态假设。
  return Array.from(document.querySelectorAll('.el-overlay')).some(overlay => overlay.getClientRects().length > 0)
}

function focusPaletteSearch() {
  paletteSearchInput.value?.focus()
  // A repeated Ctrl/Cmd+K or "/" should let the next query replace the old
  // one directly instead of appending to it.
  nextTick(() => paletteSearchInput.value?.select?.())
}

function openShortcutHelp() {
  if (isBlockingOverlayOpen()) return
  shortcutHelpReturnFocus = document.activeElement instanceof HTMLElement && document.activeElement !== document.body
    ? document.activeElement
    : null
  shortcutHelpVisible.value = true
}

function restoreShortcutHelpFocus() {
  const target = shortcutHelpReturnFocus
  shortcutHelpReturnFocus = null
  nextTick(() => {
    if (target?.isConnected) target.focus({ preventScroll: true })
    else focusFieldCard(selectedId.value)
  })
}

function handleStudioShortcut(event) {
  if (isBlockingOverlayOpen()) return
  const modifier = event.metaKey || event.ctrlKey
  const key = event.key.toLowerCase()
  if (!modifier && !event.altKey && event.key === '?') {
    if (isEditableTarget(event.target)) return
    event.preventDefault()
    openShortcutHelp()
    return
  }
  if (modifier && key === 's') {
    event.preventDefault()
    saveDraft()
    return
  }
  if (modifier && key === 'z') {
    // 在文本控件内保留浏览器原生的文字撤销，不抢占输入体验。
    if (isEditableTarget(event.target)) return
    event.preventDefault()
    if (event.shiftKey) redo()
    else undo()
    return
  }
  if (modifier && key === 'y') {
    if (isEditableTarget(event.target)) return
    event.preventDefault()
    redo()
    return
  }
  if (modifier && key === 'd') {
    if (isEditableTarget(event.target) || !selectedComponent.value) return
    event.preventDefault()
    const index = components.value.findIndex(item => item.id === selectedComponent.value.id)
    if (index >= 0) duplicateComponent(index)
    return
  }
  if (!event.altKey && !event.shiftKey &&
      ((modifier && key === 'k') || (!modifier && event.key === '/'))) {
    if (isEditableTarget(event.target)) {
      // Ctrl/Cmd+K on the palette search box itself should behave like a
      // command palette: select the existing query for immediate replacement.
      if (modifier && event.target === paletteSearchInput.value?.input) {
        event.preventDefault()
        paletteSearchInput.value?.select?.()
      }
      return
    }
    event.preventDefault()
    focusPaletteSearch()
    return
  }
  if (!modifier && (key === 'delete' || key === 'backspace') &&
      !isShortcutGuardTarget(event.target) && selectedComponent.value) {
    event.preventDefault()
    const index = components.value.findIndex(item => item.id === selectedComponent.value.id)
    if (index >= 0) removeComponent(index)
  }
}

function buildJsonExport() {
  return JSON.stringify({
    version: 1,
    name: formName.value,
    description: formDescription.value,
    components: components.value
  }, null, 2)
}

function buildExportFileName() {
  const base = String(formName.value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '_')
    .replace(/^\.+/, '')
    .trim()
  return `${base || 'form'}.json`
}

async function copyTextToClipboard(text) {
  if (navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text)
      return true
    } catch (error) {
      // Clipboard API 可能因权限或非安全上下文被拒绝，继续尝试兼容方案。
    }
  }
  const textarea = document.createElement('textarea')
  const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
  textarea.value = text
  textarea.setAttribute('readonly', '')
  textarea.style.position = 'fixed'
  textarea.style.left = '-9999px'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  let copied = false
  try {
    copied = document.execCommand('copy')
  } catch (error) {
    copied = false
  } finally {
    document.body.removeChild(textarea)
    if (previousFocus?.isConnected) previousFocus.focus({ preventScroll: true })
  }
  return copied
}

async function copyJson() {
  if (!components.value.length) {
    ElMessage.warning('请先添加至少一个字段')
    return
  }
  try {
    const copied = await copyTextToClipboard(buildJsonExport())
    if (!copied) throw new Error('clipboard unavailable')
    ElMessage.success('JSON 已复制')
  } catch (error) {
    ElMessage.error('复制失败，请使用导出 JSON')
  }
}

function exportJson() {
  if (!components.value.length) {
    ElMessage.warning('请先添加至少一个字段')
    return
  }
  const payload = buildJsonExport()
  const blob = new Blob([payload], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = buildExportFileName()
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 0)
  ElMessage.success('JSON 已导出')
}

function confirmCanvasReplacement(message, title, confirmButtonText, apply) {
  if (!components.value.length) {
    apply()
    return
  }
  ElMessageBox.confirm(message, title, {
    type: 'warning', confirmButtonText, cancelButtonText: '取消',
    customClass: 'form-studio-confirm'
  }).then(apply).catch(() => {})
}

function importJsonText(rawText) {
  try {
    const parsed = JSON.parse(String(rawText || ''))
    const list = normalizeFields(Array.isArray(parsed) ? parsed : parsed.components)
    if (!list || !list.length) throw new Error('没有可用的字段')
    const applyImport = () => {
      components.value = list
      if (!Array.isArray(parsed)) {
        formName.value = parsed.name || formName.value
        formDescription.value = parsed.description || ''
      }
      Object.assign(libraryForm, { formCode: '', formType: 1, publish: true })
      syncPropSerial()
      resetCanvasModel()
      selectedId.value = list.find(field => !isStructural(field.type))?.id || null
      // Replacing the document must not leave its undo stack pointing at the
      // previous canvas.
      resetHistory()
      focusFieldCard(selectedId.value)
      ElMessage.success(`已导入 ${list.length} 个字段`)
    }
    confirmCanvasReplacement(
      `导入将替换当前画布中的 ${components.value.length} 个字段，确定吗？`,
      '导入 JSON',
      '替换并导入',
      applyImport
    )
  } catch (e) {
    ElMessage.error('导入失败：' + e.message)
  }
}

function handleImportFile(event) {
  const input = event.target
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => importJsonText(reader.result)
  reader.onerror = () => ElMessage.error('文件读取失败')
  reader.readAsText(file)
}

async function importFromClipboard() {
  if (!navigator.clipboard?.readText) {
    ElMessage.error('无法读取剪贴板，请使用导入选择 JSON 文件')
    return
  }
  try {
    const text = await navigator.clipboard.readText()
    if (!String(text || '').trim()) {
      ElMessage.warning('剪贴板为空，请先复制表单 JSON')
      return
    }
    importJsonText(text)
  } catch (e) {
    ElMessage.error('无法读取剪贴板，请使用导入选择 JSON 文件')
  }
}

function openPreview() {
  if (!components.value.length) {
    ElMessage.warning('请先添加至少一个字段')
    return
  }
  if (!validateFieldConfig()) return
  for (const key of Object.keys(previewModel)) delete previewModel[key]
  for (const key of Object.keys(previewErrors)) delete previewErrors[key]
  for (const field of components.value) {
    if (isStructural(field.type) || !field.prop) continue
    previewModel[field.prop] = Array.isArray(canvasModel[field.prop])
      ? [...canvasModel[field.prop]]
      : (canvasModel[field.prop] ?? defaultValue(field.type, field))
  }
  previewVisible.value = true
}

function clearPreviewError(field) {
  if (field && previewErrors[field.prop]) delete previewErrors[field.prop]
}

function previewDescribedBy(field) {
  const ids = []
  if (field.help) ids.push(`preview-help-${field.id}`)
  if (previewErrors[field.prop]) ids.push(`preview-error-${field.id}`)
  return ids.join(' ') || undefined
}

function getPreviewValidationMessage(field) {
  return workflowFieldValidationMessage(field, previewModel[field.prop])
}

function focusPreviewField(field) {
  if (!field) return
  nextTick(() => {
    const wrapper = Array.from(document.querySelectorAll('.preview-field'))
      .find(node => node.dataset.previewFieldId === field.id)
    if (!wrapper) return
    const control = wrapper.querySelector('[data-preview-focus="true"]:not(:disabled)') ||
      wrapper.querySelector('input:not([type="hidden"]):not(:disabled), textarea:not(:disabled), select:not(:disabled), button:not(:disabled), [tabindex]:not([tabindex="-1"]):not(:disabled)')
    if (!control) return
    control.focus({ preventScroll: true })
    control.scrollIntoView({ block: 'center', behavior: 'smooth' })
  })
}

function submitPreview() {
  if (!validateFieldConfig()) return
  let valid = true
  let firstInvalid = null
  for (const field of components.value) {
    if (isStructural(field.type)) continue
    const message = getPreviewValidationMessage(field)
    if (message) {
      previewErrors[field.prop] = message
      valid = false
      if (!firstInvalid) firstInvalid = field
    } else {
      delete previewErrors[field.prop]
    }
  }
  if (!valid) {
    ElMessage.warning('请先修正表单中的校验错误')
    focusPreviewField(firstInvalid)
    return
  }
  // The validation toast from an earlier attempt would otherwise outlive
  // this successful submit and sit above the freshly opened data dialog.
  ElMessage.closeAll()
  const formatted = formatWorkflowPreviewData(previewModel)
  previewDataRaw.value = JSON.stringify(previewModel, null, 2)
  previewDataText.value = formatted.text
  previewFoldedCount.value = formatted.foldedCount
  previewDataVisible.value = true
}

function completePreviewData() {
  closePreviewAfterData.value = true
  previewDataVisible.value = false
}

function handlePreviewDataClosed() {
  if (closePreviewAfterData.value) previewVisible.value = false
  closePreviewAfterData.value = false
}

async function copyPreviewData() {
  try {
    const copied = await copyTextToClipboard(previewDataRaw.value)
    if (!copied) throw new Error('clipboard unavailable')
    ElMessage.success('完整 JSON 已复制')
  } catch (error) {
    ElMessage.error('复制失败，请重试')
  }
}

function focusInvalidField(field) {
  if (!field) return
  selectedId.value = field.id
  nextTick(() => {
    const card = Array.from(document.querySelectorAll('.field-card'))
      .find(node => node.dataset.fieldId === field.id)
    if (!card) return
    card.focus({ preventScroll: true })
    card.scrollIntoView({ block: 'center', behavior: 'smooth' })
  })
}

function validateFieldConfig() {
  flushPendingTreeJsonDraft()
  const missingLabel = components.value.find(field => !isStructural(field.type) && fieldLabelErrors.value[field.id])
  if (missingLabel) {
    ElMessage.warning(`字段“${missingLabel.prop || '未命名'}”：${fieldLabelErrors.value[missingLabel.id]}`)
    focusInvalidField(missingLabel)
    return false
  }
  if (treeJsonError.value) {
    ElMessage.warning(`字段“${selectedComponent.value?.label || '未命名'}”：${treeJsonError.value}`)
    focusInvalidField(selectedComponent.value)
    return false
  }
  const firstInvalid = components.value.find(field => !isStructural(field.type) && fieldKeyErrors.value[field.id])
  if (firstInvalid) {
    ElMessage.warning(`字段“${firstInvalid.label || '未命名'}”：${fieldKeyErrors.value[firstInvalid.id]}`)
    focusInvalidField(firstInvalid)
    return false
  }
  const constraintInvalid = components.value.find(field => !isStructural(field.type) && fieldConstraintErrors.value[field.id])
  if (constraintInvalid) {
    ElMessage.warning(`字段“${constraintInvalid.label || '未命名'}”：${fieldConstraintErrors.value[constraintInvalid.id]}`)
    focusInvalidField(constraintInvalid)
    return false
  }
  const optionInvalid = components.value.find(field => !isStructural(field.type) && fieldOptionErrors.value[field.id])
  if (optionInvalid) {
    ElMessage.warning(`字段“${optionInvalid.label || '未命名'}”：${fieldOptionErrors.value[optionInvalid.id]}`)
    focusInvalidField(optionInvalid)
    return false
  }
  return true
}

function validateLibraryFields() {
  const fields = components.value.filter(field => !isStructural(field.type))
  if (!fields.length) {
    ElMessage.warning('请至少添加一个可填写字段')
    return false
  }
  return validateFieldConfig()
}

function suggestFormCode() {
  let code = formName.value.trim().toLowerCase()
    .replace(/[^a-z0-9_]+/g, '_')
    .replace(/_+/g, '_')
    .replace(/^_+|_+$/g, '')
  if (!code || !/^[a-z_]/.test(code)) code = `form_${Date.now().toString(36)}`
  return code.slice(0, 50)
}

function openLibraryDialog() {
  if (!formName.value.trim()) {
    ElMessage.warning('请先填写表单名称')
    return
  }
  if (!validateLibraryFields()) return
  if (!libraryForm.formCode) libraryForm.formCode = suggestFormCode()
  libraryVisible.value = true
}

function buildLibrarySchema() {
  const fields = components.value
    .map(field => {
      if (isStructural(field.type)) {
        const structural = {
          type: field.type,
          label: field.label || '',
          help: field.help || ''
        }
        if (field.type === 'tabs') {
          structural.tabs = (field.tabs || []).map(tab => ({
            label: tab.label || '',
            content: tab.content || ''
          }))
        }
        if (field.type === 'alert') structural.tone = field.tone || 'info'
        if (field.type === 'steps') {
          structural.steps = (field.steps || []).map(step => ({
            title: step.title || '',
            description: step.description || ''
          }))
          structural.activeStep = Number.isFinite(Number(field.activeStep)) ? Number(field.activeStep) : 0
        }
        return structural
      }
      const result = {
        name: field.prop,
        label: field.label,
        type: field.type,
        required: !!field.required && !field.disabled,
        disabled: !!field.disabled,
        half: !!field.half,
        placeholder: field.placeholder || '',
        help: field.help || ''
      }
      if (['select', 'multiselect', 'radio', 'checkbox', 'segmented', 'radio-button', 'checkbox-button', 'tags', 'transfer', 'autocomplete', 'select-v2', 'mention', 'radio-card', 'checkbox-card', 'table', 'paged-table', 'radio-table', 'checkbox-table', 'summary-table', 'indexed-table'].includes(field.type)) {
        result.options = (field.options || []).map(option => ({ label: option.label, value: option.value }))
      }
      if (['tree', 'cascader', 'tree-multi', 'cascader-multi', 'tree-check'].includes(field.type)) {
        result.options = JSON.parse(JSON.stringify(field.options || []))
      }
      if (['tree', 'tree-multi'].includes(field.type)) result.filterable = !!field.filterable
      if (['number', 'slider', 'sliderrange', 'amount', 'percent', 'progress', 'number-range'].includes(field.type)) {
        result.min = field.min
        result.max = field.max
        result.step = field.step
      }
      if (['input', 'password', 'textarea', 'autocomplete', 'email', 'url', 'tel', 'search', 'mention', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code'].includes(field.type)) {
        const min = Number(field.minLength) || 0
        const max = Number(field.maxLength) || 0
        if (min > 0) result.minLength = min
        if (max > 0) result.maxLength = max
        if (field.pattern) result.pattern = field.pattern
        if (field.patternMessage) result.patternMessage = field.patternMessage
      }
      if (['daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange', 'number-range', 'time-select-range'].includes(field.type)) result.endPlaceholder = field.endPlaceholder || ''
      if (field.type === 'time-select' || field.type === 'time-select-range') {
        result.start = field.start
        result.end = field.end
        result.step = field.step
      }
      if (['upload', 'image'].includes(field.type) && field.accept) result.accept = field.accept
      if (field.type === 'rate') result.max = field.max
      if (field.type === 'paged-table') result.pageSize = normalizeWorkflowTablePageSize(field.pageSize)
      return result
    })
  return {
    type: 'object',
    title: formName.value,
    fields,
    required: fields.filter(field => field.required).map(field => field.name),
    builder: {
      version: 1,
      name: formName.value,
      description: formDescription.value,
      components: components.value
    }
  }
}

async function saveToLibrary() {
  if (librarySaving.value) return
  if (!formName.value.trim()) {
    ElMessage.warning('请先填写表单名称')
    return
  }
  if (!validateLibraryFields()) return
  const formCode = libraryForm.formCode.trim()
  if (!/^[a-z_][a-z0-9_]*$/.test(formCode)) {
    ElMessage.warning('表单编码只能包含小写字母、数字和下划线，且以字母或下划线开头')
    return
  }
  librarySaving.value = true
  try {
    const existingRes = await request.get('/system/form-definition/list', { params: { formCode } })
    const existing = (Array.isArray(existingRes.data) ? existingRes.data : [])
      .find(item => item.formCode === formCode)
    const payload = {
      formName: formName.value.trim(),
      formCode,
      formType: libraryForm.formType,
      formSchema: JSON.stringify(buildLibrarySchema()),
      status: libraryForm.publish ? 1 : 0,
      remark: formDescription.value
    }
    if (existing?.formId) payload.formId = existing.formId
    if (existing?.formId) {
      await request.put('/system/form-definition', payload)
    } else {
      await request.post('/system/form-definition', payload)
    }
    libraryForm.formCode = formCode
    saveDraft(true)
    libraryVisible.value = false
    ElMessage.success(existing?.formId ? '已更新表单库中的表单' : '已存入表单库')
  } catch (error) {
    // 请求拦截器已经展示具体错误；这里只需避免未处理的 Promise 拒绝。
  } finally {
    librarySaving.value = false
  }
}

async function loadLibraryList() {
  libraryListLoading.value = true
  libraryListError.value = ''
  try {
    const res = await request.get('/system/form-definition/list')
    libraryList.value = Array.isArray(res.data) ? res.data : []
  } catch (error) {
    libraryList.value = []
    libraryListError.value = '表单库加载失败'
  } finally {
    libraryListLoading.value = false
    nextTick(() => librarySearchInput.value?.focus())
  }
}

async function openLibraryList() {
  libraryListVisible.value = true
  librarySearch.value = ''
  await loadLibraryList()
}

async function deleteLibraryForm(form) {
  if (!form?.formId || libraryDeletingId.value) return
  try {
    await ElMessageBox.confirm(`删除表单“${form.formName || '未命名表单'}”后将无法恢复，确定吗？`, '删除表单', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消',
      customClass: 'form-studio-confirm'
    })
  } catch {
    return
  }
  libraryDeletingId.value = form.formId
  try {
    await request.delete(`/system/form-definition/${form.formId}`)
    ElMessage.success('已删除表单')
    await loadLibraryList()
  } catch (error) {
    // 请求拦截器已经展示具体错误；这里只需避免未处理的 Promise 拒绝。
  } finally {
    libraryDeletingId.value = null
  }
}

function loadFromLibrary(form) {
  try {
    const schema = JSON.parse(form.formSchema || '{}')
    const list = normalizeFields(schema?.builder?.components)
    if (!list || !list.length) {
      ElMessage.warning('该表单不是由 Form Studio 创建的，无法载入画布')
      return
    }
    const applyLibraryForm = () => {
      components.value = list
      formName.value = form.formName || '未命名表单'
      formDescription.value = schema?.builder?.description || form.remark || ''
      libraryForm.formCode = form.formCode || ''
      libraryForm.formType = form.formType === 2 ? 2 : 1
      libraryForm.publish = form.status === 1
      syncPropSerial()
      resetCanvasModel()
      selectedId.value = list.find(field => !isStructural(field.type))?.id || null
      resetHistory()
      libraryListVisible.value = false
      focusFieldCard(selectedId.value)
      ElMessage.success('已从表单库载入')
    }
    confirmCanvasReplacement(
      `从表单库载入“${form.formName || '未命名表单'}”将替换当前画布中的 ${components.value.length} 个字段，确定吗？`,
      '从表单库载入',
      '载入表单',
      applyLibraryForm
    )
  } catch (error) {
    ElMessage.error('表单 Schema 不是有效 JSON：' + error.message)
  }
}

watch([formName, formDescription, components], () => {
  scheduleAutoSave()
  scheduleHistory()
}, { deep: true })
watch(libraryForm, () => {
  scheduleAutoSave()
  scheduleHistory()
}, { deep: true })
watch(components, ensureCanvasModel, { deep: true })
watch(canvasModel, scheduleAutoSave, { deep: true })
watch(canvasModel, scheduleHistory, { deep: true })

onMounted(() => {
  if (!restoreFromLocal()) loadSample(false)
  ensureCanvasModel()
  resetHistory()
  syncInspectorNumberAria()
  window.addEventListener('keydown', handleStudioShortcut)
  window.addEventListener('pagehide', flushPendingAutoSave)
})

onUpdated(syncInspectorNumberAria)

onBeforeUnmount(() => {
  flushPendingAutoSave()
  clearTimeout(historyTimer)
  window.removeEventListener('keydown', handleStudioShortcut)
  window.removeEventListener('pagehide', flushPendingAutoSave)
})
</script>

<style scoped lang="scss">
.form-studio {
  --ink: #1d1d1f;
  --muted: #6e6e73;
  --line: rgba(60, 60, 67, 0.14);
  --blue: #0071e3;
  --surface: rgba(255, 255, 255, 0.76);
  min-height: calc(100vh - 100px);
  padding: 28px;
  border-radius: 28px;
  color: var(--ink);
  font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "PingFang SC", "Helvetica Neue", Arial, sans-serif;
  background:
    radial-gradient(1200px 500px at 8% -12%, rgba(10, 132, 255, 0.18), transparent 62%),
    radial-gradient(900px 500px at 100% 0%, rgba(191, 90, 242, 0.13), transparent 55%),
    linear-gradient(145deg, #f5f5f7 0%, #eef2f7 100%);
}

.form-studio * { box-sizing: border-box; }

.studio-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 18px;
  margin-bottom: 20px;
}

.studio-brand { display: flex; align-items: center; gap: 14px; }

.brand-mark {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  color: #fff;
  border-radius: 17px;
  background: linear-gradient(145deg, #0a84ff, #5e5ce6);
  box-shadow: 0 12px 26px rgba(70, 90, 230, 0.28), inset 0 1px 0 rgba(255,255,255,.35);
}

.eyebrow { font-size: 10px; letter-spacing: .13em; font-weight: 700; color: #636366; }
.studio-brand h1 { margin: 2px 0 1px; font-size: 27px; line-height: 1.1; letter-spacing: -.035em; }
.studio-brand p { margin: 0; font-size: 13px; color: var(--muted); }

.studio-actions { display: flex; align-items: center; flex-wrap: wrap; gap: 9px; }

.save-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-right: 4px;
  color: #6e6e73;
  font-size: 12px;
}
.save-dot { width: 7px; height: 7px; border-radius: 50%; background: #30d158; box-shadow: 0 0 0 3px rgba(48,209,88,.14); }
.save-status.is-error { color: #b42318; font-weight: 600; }
.save-status.is-error .save-dot { background: #ff3b30; box-shadow: 0 0 0 3px rgba(255,59,48,.14); }
.shortcut-help-button { padding: 4px 7px; border: 0; border-radius: 7px; background: transparent; color: #0071e3; font: inherit; font-size: 12px; cursor: pointer; }
.shortcut-help-button:hover { background: rgba(0,113,227,.08); }
.shortcut-help-button:focus-visible { outline: 2px solid #0a84ff; outline-offset: 2px; }
.shortcut-help-lead { margin: 0; color: #3a3a3c; font-size: 13px; line-height: 1.7; }
.shortcut-list { display: grid; gap: 2px; margin: 14px 0 0; }
.shortcut-row { display: flex; align-items: center; justify-content: space-between; gap: 18px; padding: 9px 0; border-top: 1px solid rgba(60,60,67,.1); }
.shortcut-row dt { flex: 0 0 auto; color: #1d1d1f; font-size: 13px; font-weight: 600; white-space: nowrap; }
.shortcut-row dd { display: flex; align-items: center; flex-wrap: wrap; justify-content: flex-end; gap: 4px; margin: 0; color: #636366; font-size: 12px; }
.shortcut-row kbd, .shortcut-help-lead kbd { display: inline-grid; place-items: center; min-width: 23px; padding: 3px 7px; border: 1px solid rgba(60,60,67,.18); border-bottom-width: 2px; border-radius: 6px; background: #f7f7fa; color: #1d1d1f; font: 600 11px/1.2 ui-monospace, SFMono-Regular, Menlo, monospace; }
.shortcut-help-note { margin: 12px 0 0; color: #636366; font-size: 12px; line-height: 1.6; }

.pill-button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid rgba(60,60,67,.12);
  border-radius: 999px;
  padding: 9px 13px;
  color: #1d1d1f;
  background: rgba(255,255,255,.72);
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  backdrop-filter: blur(16px);
  transition: transform .18s ease, box-shadow .18s ease, background .18s ease;
}
.pill-button:hover { background: #fff; box-shadow: 0 6px 18px rgba(0,0,0,.08); transform: translateY(-1px); }
.pill-button.primary { color: #fff; border-color: transparent; background: linear-gradient(135deg, #0a84ff, #0071e3); box-shadow: 0 8px 20px rgba(0,113,227,.25); }
.pill-button.icon-only { padding: 9px 10px; }
.pill-button:disabled { opacity: .38; cursor: not-allowed; transform: none; box-shadow: none; background: rgba(255,255,255,.45); }

.history-tools { display: inline-flex; align-items: center; gap: 5px; }
.history-count { min-width: 26px; color: #636366; font-size: 10px; font-variant-numeric: tabular-nums; text-align: center; }

.studio-grid {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr) 300px;
  gap: 18px;
  height: calc(100vh - 184px);
  min-height: 640px;
}

.glass-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  border: 1px solid rgba(255,255,255,.72);
  border-radius: 24px;
  background: var(--surface);
  box-shadow: 0 18px 45px rgba(25,35,60,.08), inset 0 1px 0 rgba(255,255,255,.85);
  backdrop-filter: blur(24px) saturate(165%);
}

.panel-heading, .inspector-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 20px 20px 12px;
}

.panel-heading h2, .inspector-head h2 { margin: 3px 0 0; font-size: 19px; letter-spacing: -.02em; }
.count-badge { min-width: 28px; padding: 4px 8px; border-radius: 999px; text-align: center; color: #6e6e73; background: rgba(118,118,128,.09); font-size: 12px; font-weight: 600; }

.palette-scroll, .inspector-scroll { flex: 1; min-height: 0; overflow-y: auto; padding: 0 16px 18px; }
.palette-search { padding: 0 16px 12px; }
.palette-search :deep(.el-input__wrapper) { border-radius: 11px; background: rgba(255,255,255,.65); box-shadow: 0 0 0 1px rgba(60,60,67,.08) inset; }
.palette-search-count { margin: -3px 4px 10px; color: #636366; font-size: 12px; line-height: 1.5; }
.palette-search :deep(.el-input__inner) { font-size: 12px; }
.palette-empty { padding: 26px 8px; border-radius: 14px; color: #636366; font-size: 12px; line-height: 1.6; text-align: center; background: rgba(255,255,255,.45); }

.palette-group { margin-bottom: 17px; }
.palette-group-title { margin: 0 4px 8px; color: #636366; font-size: 11px; font-weight: 600; letter-spacing: .05em; }
.palette-card {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
  gap: 10px;
  margin-bottom: 7px;
  padding: 9px 9px;
  border: 1px solid rgba(60,60,67,.08);
  border-radius: 14px;
  color: var(--ink);
  background: rgba(255,255,255,.68);
  text-align: left;
  font: inherit;
  cursor: pointer;
  transition: transform .16s ease, background .16s ease, box-shadow .16s ease;
}
.palette-card:hover { background: #fff; box-shadow: 0 5px 15px rgba(0,0,0,.07); transform: translateY(-1px); }
.palette-icon { display: grid; place-items: center; width: 30px; height: 30px; flex: 0 0 30px; border-radius: 10px; color: #0071e3; background: rgba(0,113,227,.09); }
.palette-copy { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.palette-copy strong { font-size: 13px; font-weight: 600; }
.palette-copy small { color: #636366; font-size: 11px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.palette-add { margin-left: auto; color: #c7c7cc; }
.palette-tip { padding: 9px 6px 0; color: #636366; font-size: 11px; line-height: 1.6; }

.workspace { display: flex; flex-direction: column; min-width: 0; min-height: 0; }

.workspace-bar { display: flex; justify-content: space-between; align-items: center; padding: 0 2px 10px 4px; }
.workspace-title { font-size: 13px; font-weight: 600; }
.workspace-title span { margin-left: 5px; color: #636366; font-weight: 400; }
.workspace-actions { display: flex; gap: 14px; }
.text-button { display: inline-flex; align-items: center; min-height: 24px; padding: 2px 2px; border: 0; background: transparent; color: #0071e3; font: inherit; font-size: 12px; cursor: pointer; }
.text-button:hover { text-decoration: underline; }

.paper-shell { flex: 1; min-height: 0; overflow-y: auto; padding: 3px 3px 20px; border-radius: 24px; }
.paper {
  max-width: 800px;
  min-height: 100%;
  margin: 0 auto;
  padding: 33px 38px 24px;
  border: 1px solid rgba(255,255,255,.9);
  border-radius: 26px;
  background: rgba(255,255,255,.88);
  box-shadow: 0 12px 45px rgba(30, 40, 70, .09), inset 0 1px 0 #fff;
  backdrop-filter: blur(18px);
}
.paper-head { padding-bottom: 24px; margin-bottom: 25px; border-bottom: 1px solid rgba(60,60,67,.1); }
.form-title-input, .form-desc-input { display: block; width: 100%; border: 0; outline: 0; padding: 0; font-family: inherit; background: transparent; }
.form-title-input:focus-visible,
.form-desc-input:focus-visible { outline: 2px solid #0a84ff; outline-offset: 2px; border-radius: 4px; }
.form-title-input { margin-top: 7px; color: var(--ink); font-size: 31px; font-weight: 700; letter-spacing: -.045em; line-height: 1.2; }
.form-title-input::placeholder { color: #c7c7cc; }
.form-desc-input { margin-top: 8px; color: #636366; font-size: 14px; }
.form-desc-input::placeholder { color: #c7c7cc; }

.field-list { display: flex; flex-wrap: wrap; gap: 15px; }
.field-wrap { width: 100%; }
.field-wrap.half { width: calc(50% - 8px); }

.field-card {
  position: relative;
  min-height: 84px;
  padding: 19px 16px 18px 33px;
  border: 1px solid rgba(60,60,67,.1);
  border-radius: 17px;
  background: #fff;
  box-shadow: 0 3px 12px rgba(30,40,70,.035);
  transition: border-color .18s ease, box-shadow .18s ease, transform .18s ease;
  cursor: pointer;
}
.field-card:hover { border-color: rgba(0,113,227,.25); box-shadow: 0 6px 18px rgba(0,113,227,.08); }
.field-card.selected { border-color: #4da3ff; box-shadow: 0 0 0 3px rgba(10,132,255,.1), 0 8px 20px rgba(0,113,227,.08); }
.field-card:focus-visible { outline: 2px solid #0a84ff; outline-offset: 3px; }
.field-card.has-key-error { border-color: rgba(255,149,0,.7); }
.field-card.has-key-error.selected { box-shadow: 0 0 0 3px rgba(255,159,10,.13), 0 8px 20px rgba(0,113,227,.08); }
.field-card.structural { padding-left: 40px; }

.field-body { min-width: 0; }
.field-label-row { display: flex; align-items: center; gap: 4px; margin-bottom: 8px; }
.field-label { color: #3a3a3c; font-size: 13px; font-weight: 600; line-height: 1.3; }
.field-key-warning { margin-left: 2px; padding: 1px 6px; border-radius: 999px; color: #9a5b00; background: #fff4d6; font-size: 10px; font-weight: 600; }
.required-mark { color: #ff3b30; font-size: 15px; line-height: 1; }
.field-help { margin: -3px 0 9px; color: #636366; font-size: 12px; line-height: 1.5; }
.heading-preview { color: #1d1d1f; font-size: 20px; font-weight: 650; letter-spacing: -.02em; line-height: 1.3; }
.divider-preview { display: flex; align-items: center; gap: 12px; color: #636366; font-size: 12px; }
.divider-preview::before, .divider-preview::after { content: ''; flex: 1; height: 1px; background: rgba(60,60,67,.13); }

.drag-handle {
  position: absolute;
  top: 17px;
  left: 8px;
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  padding: 0;
  border: 0;
  border-radius: 6px;
  color: #b1b1b6;
  background: transparent;
  cursor: grab;
}
.drag-handle:hover { color: #0071e3; background: rgba(0,113,227,.07); }

.field-tools {
  position: absolute;
  top: 10px;
  right: 10px;
  display: flex;
  gap: 2px;
  opacity: 0;
  pointer-events: none;
  transition: opacity .16s ease;
}
.field-card:hover .field-tools, .field-card.selected .field-tools { opacity: 1; pointer-events: auto; }
.field-tools button { display: grid; place-items: center; width: 26px; height: 26px; border: 0; border-radius: 8px; padding: 0; color: #636366; background: rgba(118,118,128,.07); cursor: pointer; }
.field-tools button:hover:not(:disabled) { color: #0071e3; background: rgba(0,113,227,.1); }
.field-tools button.danger:hover:not(:disabled) { color: #ff3b30; background: rgba(255,59,48,.1); }
.field-tools button:disabled { opacity: .35; cursor: default; }

.empty-state { padding: 58px 20px 80px; text-align: center; border: 1.5px dashed rgba(60,60,67,.16); border-radius: 19px; color: #636366; cursor: pointer; transition: border-color .18s ease, background .18s ease; }
.empty-state:hover { border-color: #8ec5ff; background: rgba(0,113,227,.025); }
.empty-orb { display: grid; place-items: center; width: 52px; height: 52px; margin: 0 auto 14px; border-radius: 18px; color: #0071e3; background: rgba(0,113,227,.1); }
.empty-orb.muted { color: #6e6e73; background: rgba(118,118,128,.1); }
.empty-state h3, .inspector-empty h3 { margin: 0 0 6px; color: #3a3a3c; font-size: 16px; font-weight: 600; }
.empty-state p, .inspector-empty p { margin: 0; font-size: 12px; line-height: 1.6; }

.paper-foot { display: flex; justify-content: space-between; flex-wrap: wrap; gap: 10px; margin-top: 27px; color: #a1a1a6; font-size: 11px; }

.inspector-type-icon { display: grid; place-items: center; width: 30px; height: 30px; border-radius: 10px; color: #0071e3; background: rgba(0,113,227,.09); }
.inspector-title-row { display: flex; align-items: center; gap: 9px; }
.inspector-title-row h2 { margin: 0; font-size: 18px; }

.mini-label { display: block; margin: 17px 0 6px; color: #6e6e73; font-size: 11px; font-weight: 600; letter-spacing: .02em; }
.inspector-hint { margin: 5px 0 -2px; color: #a1a1a6; font-size: 11px; }
.inspector-hint.key-error { color: #c93400; }
.inspector-empty { display: flex; flex-direction: column; align-items: center; justify-content: center; flex: 1; padding: 28px; text-align: center; color: #636366; }

.option-head { display: flex; justify-content: space-between; align-items: center; }
.option-head .mini-label { margin-bottom: 6px; }
.tiny-link { border: 0; padding: 0; color: #0071e3; background: transparent; font: inherit; font-size: 12px; cursor: pointer; }
.option-empty { padding: 12px; border-radius: 11px; color: #636366; background: rgba(118,118,128,.06); font-size: 12px; text-align: center; }
.option-row { display: grid; grid-template-columns: minmax(0,1fr) minmax(0,.8fr) 26px 26px 26px; gap: 6px; margin-bottom: 7px; align-items: center; }
.tab-editor-row { grid-template-columns: minmax(0,.8fr) minmax(0,1.2fr) 26px; align-items: start; }
.tab-editor-row :deep(.el-textarea__inner) { min-height: 32px !important; padding: 5px 11px; line-height: 1.5; }
.icon-button { display: grid; place-items: center; width: 26px; height: 26px; padding: 0; border: 0; border-radius: 8px; color: #636366; background: rgba(118,118,128,.07); cursor: pointer; }
.icon-button.danger:hover { color: #ff3b30; background: rgba(255,59,48,.1); }
.icon-button:disabled { opacity: .32; cursor: not-allowed; }

.number-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }

.switch-row { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 12px 0; border-top: 1px solid rgba(60,60,67,.09); margin-top: 15px; }
.switch-row strong { display: block; color: #3a3a3c; font-size: 13px; font-weight: 600; }
.switch-row small { display: block; margin-top: 2px; color: #636366; font-size: 11px; }

.hidden-file { display: none; }

.preview-dialog-title { margin: 3px 0 0; color: #1d1d1f; font-size: 22px; font-weight: 700; letter-spacing: -.03em; }
.preview-paper { padding: 4px 3px 2px; }
.preview-description { margin-bottom: 20px; color: #636366; font-size: 13px; }
:global(.preview-dialog),
:global(.preview-data-dialog),
:global(.shortcut-help-dialog),
:global(.library-dialog),
:global(.library-list-dialog) { max-width: calc(100vw - 24px); }
:global(.preview-dialog .el-select__placeholder.is-transparent) { color: #6b7280; background-color: #fff; }
.preview-grid { display: flex; flex-wrap: wrap; gap: 16px; }
.preview-field { width: 100%; }
.preview-field.half { width: calc(50% - 8px); }
.error-text { margin: 5px 0 0; color: #ff3b30; font-size: 12px; }
.preview-data-fold-note {
  margin-bottom: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  color: #8a5b00;
  background: #fff7e6;
  font-size: 12px;
  line-height: 1.6;
}
.preview-data-json {
  max-height: min(55vh, 520px);
  margin: 0;
  padding: 14px 16px;
  overflow: auto;
  border: 1px solid rgba(60,60,67,.1);
  border-radius: 12px;
  color: #1d1d1f;
  background: #f7f8fa;
  font: 12px/1.6 ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  white-space: pre-wrap;
  word-break: break-word;
}
.preview-data-json:focus-visible { outline: 2px solid #0a84ff; outline-offset: 2px; }

.library-intro { color: #6e6e73; font-size: 13px; line-height: 1.7; }
:global(.library-dialog) { --el-color-primary: #0071e3; }
:global(.form-studio-confirm) { --el-color-primary: #0071e3; }
.library-form { margin-top: 18px; }
.library-form :deep(.el-form-item__label) { color: #3a3a3c; font-size: 12px; font-weight: 600; }
.library-publish-row { margin-top: 4px; border-top: 1px solid rgba(60,60,67,.09); }
.library-list-wrap { display: flex; flex-direction: column; gap: 8px; min-height: 120px; }
.library-search-row { display: flex; align-items: center; gap: 10px; }
.library-search-row .el-input { flex: 1; }
.library-search-count { flex: 0 0 auto; color: #636366; font-size: 12px; white-space: nowrap; }
.library-empty { padding: 38px 10px; color: #636366; font-size: 13px; text-align: center; }
.library-load-error p { margin: 0 0 10px; }
.library-item-row { display: flex; align-items: center; gap: 6px; }
.library-item-row .library-item { flex: 1 1 auto; min-width: 0; }
.library-delete-button { flex: 0 0 auto; padding: 0 4px; }
.library-item {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 11px;
  padding: 11px 12px;
  border: 1px solid rgba(60,60,67,.1);
  border-radius: 14px;
  color: var(--ink);
  background: rgba(245,245,247,.82);
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: background .16s ease, border-color .16s ease, box-shadow .16s ease;
}
.library-item:hover { border-color: #8ec5ff; background: #fff; box-shadow: 0 6px 18px rgba(0,113,227,.08); }
.library-item-icon { display: grid; place-items: center; width: 34px; height: 34px; flex: 0 0 34px; border-radius: 11px; color: #0071e3; background: rgba(0,113,227,.09); }
.library-item-copy { display: flex; flex: 1; flex-direction: column; gap: 3px; min-width: 0; }
.library-item-copy strong { font-size: 13px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.library-item-copy small { color: #636366; font-size: 11px; }

.form-studio :deep(.el-input__wrapper),
.form-studio :deep(.el-textarea__inner),
.form-studio :deep(.el-select__wrapper) {
  border-radius: 11px;
  background: rgba(255,255,255,.76);
  box-shadow: 0 0 0 1px rgba(60,60,67,.12) inset;
}
.form-studio :deep(.el-input__wrapper.is-focus),
.form-studio :deep(.el-textarea__inner:focus),
.form-studio :deep(.el-select__wrapper.is-focused) {
  box-shadow: 0 0 0 2px rgba(0,113,227,.34) inset, 0 0 0 3px rgba(0,113,227,.08);
}
.form-studio :deep(.el-input-number) { width: 100%; }

@media (max-width: 1280px) {
  .studio-grid { grid-template-columns: 220px minmax(0, 1fr) 270px; gap: 14px; }
  .form-studio { padding: 20px; }
  .paper { padding-left: 27px; padding-right: 27px; }
}

@media (max-width: 1080px) {
  .studio-grid { display: flex; flex-direction: column; height: auto; min-height: 0; }
  .palette-scroll { max-height: 290px; }
  .inspector-scroll { max-height: 500px; }
  .paper-shell { overflow: visible; }
  .paper { min-height: 580px; }
  .form-title-input { font-size: 26px; }
}

@media (max-width: 680px) {
  .form-studio { padding: 14px; border-radius: 20px; }
  .paper { padding: 24px 18px; }
  .field-wrap.half, .preview-field.half { width: 100%; }
  .field-tools { opacity: 1; pointer-events: auto; }
  .studio-actions { width: 100%; }
  .save-status { width: 100%; }
}
</style>
