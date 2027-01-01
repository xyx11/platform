<template>
  <el-input
    v-if="field.type === 'input'"
    v-bind="controlAttrs"
    v-model="value"
    :placeholder="field.placeholder || '请输入内容'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'password'"
    v-bind="controlAttrs"
    v-model="value"
    type="password"
    show-password
    autocomplete="new-password"
    :placeholder="field.placeholder || '请输入密码'"
    :disabled="field.disabled"
    clearable
  />
  <el-autocomplete
    v-else-if="field.type === 'autocomplete'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :fetch-suggestions="queryAutocomplete"
    :placeholder="field.placeholder || '输入或选择建议'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  >
    <template #default="{ item }">
      <span>{{ item.label }}</span>
    </template>
  </el-autocomplete>
  <el-input
    v-else-if="field.type === 'email'"
    v-bind="controlAttrs"
    v-model="value"
    type="email"
    autocomplete="email"
    :placeholder="field.placeholder || 'name@example.com'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'url'"
    v-bind="controlAttrs"
    v-model="value"
    type="url"
    autocomplete="url"
    :placeholder="field.placeholder || 'https://example.com'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'tel'"
    v-bind="controlAttrs"
    v-model="value"
    type="tel"
    autocomplete="tel"
    :placeholder="field.placeholder || '请输入联系电话'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'search'"
    v-bind="controlAttrs"
    v-model="value"
    type="search"
    :placeholder="field.placeholder || '请输入关键词'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'id-card'"
    v-bind="controlAttrs"
    v-model="value"
    autocomplete="off"
    maxlength="18"
    :placeholder="field.placeholder || '请输入 18 位身份证号'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'bank-card'"
    v-bind="controlAttrs"
    v-model="value"
    autocomplete="off"
    inputmode="numeric"
    maxlength="19"
    :placeholder="field.placeholder || '请输入银行卡号'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'vehicle-plate'"
    v-bind="controlAttrs"
    v-model="value"
    autocomplete="off"
    maxlength="8"
    :placeholder="field.placeholder || '例如 京A12345'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'postal-code'"
    v-bind="controlAttrs"
    v-model="value"
    autocomplete="off"
    inputmode="numeric"
    maxlength="6"
    :placeholder="field.placeholder || '请输入 6 位邮政编码'"
    :disabled="field.disabled"
    clearable
  />
  <el-input
    v-else-if="field.type === 'textarea'"
    v-bind="controlAttrs"
    v-model="value"
    type="textarea"
    :rows="3"
    :placeholder="field.placeholder || '请输入内容'"
    :disabled="field.disabled"
  />
  <el-input-number
    v-else-if="field.type === 'number'"
    ref="numberInputRef"
    v-bind="controlAttrs"
    v-model="value"
    :min="field.min"
    :max="field.max"
    :step="field.step || 1"
    :disabled="field.disabled"
    controls-position="right"
    style="width: 100%"
  />
  <el-input-number
    v-else-if="field.type === 'amount'"
    ref="numberInputRef"
    v-bind="controlAttrs"
    v-model="value"
    :min="field.min ?? 0"
    :max="field.max"
    :step="field.step || 0.01"
    :disabled="field.disabled"
    controls-position="right"
    style="width: 100%"
  />
  <el-input-number
    v-else-if="field.type === 'percent'"
    ref="numberInputRef"
    v-bind="controlAttrs"
    v-model="value"
    :min="field.min ?? 0"
    :max="field.max ?? 100"
    :step="field.step || 1"
    :disabled="field.disabled"
    controls-position="right"
    style="width: 100%"
  />
  <el-select
    v-else-if="field.type === 'select'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    @visible-change="handleSelectVisibilityChange"
    v-model="value"
    :placeholder="field.placeholder || '请选择'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  >
    <el-option
      v-for="option in field.options || []"
      :key="option.value"
      :label="option.label"
      :value="option.value"
    />
  </el-select>
  <el-select
    v-else-if="field.type === 'multiselect'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    @visible-change="handleSelectVisibilityChange"
    v-model="value"
    multiple
    collapse-tags
    :placeholder="field.placeholder || '请选择（可多选）'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  >
    <el-option
      v-for="option in field.options || []"
      :key="option.value"
      :label="option.label"
      :value="option.value"
    />
  </el-select>
  <el-select-v2
    v-else-if="field.type === 'select-v2'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    @visible-change="handleSelectVisibilityChange"
    v-model="value"
    :options="field.options || []"
    :placeholder="field.placeholder || '请选择'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  />
  <el-radio-group
    v-else-if="field.type === 'radio'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
  >
    <el-radio v-for="option in field.options || []" :key="option.value" :value="option.value">
      {{ option.label }}
    </el-radio>
  </el-radio-group>
  <el-radio-group
    v-else-if="field.type === 'radio-button'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
  >
    <el-radio-button v-for="option in field.options || []" :key="option.value" :value="option.value">
      {{ option.label }}
    </el-radio-button>
  </el-radio-group>
  <el-checkbox-group
    v-else-if="field.type === 'checkbox'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
  >
    <el-checkbox v-for="option in field.options || []" :key="option.value" :value="option.value">
      {{ option.label }}
    </el-checkbox>
  </el-checkbox-group>
  <el-checkbox-group
    v-else-if="field.type === 'checkbox-button'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
  >
    <el-checkbox-button v-for="option in field.options || []" :key="option.value" :value="option.value">
      {{ option.label }}
    </el-checkbox-button>
  </el-checkbox-group>
  <el-segmented
    v-else-if="field.type === 'segmented'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :options="field.options || []"
    :disabled="field.disabled"
  />
  <el-input-tag
    v-else-if="field.type === 'input-tag'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :placeholder="field.placeholder || '输入后回车添加标签'"
    :disabled="field.disabled"
    clearable
  />
  <el-date-picker
    v-else-if="field.type === 'date'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="date"
    value-format="YYYY-MM-DD"
    :placeholder="field.placeholder || '选择日期'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'month'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="month"
    value-format="YYYY-MM"
    :placeholder="field.placeholder || '选择月份'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'year'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="year"
    value-format="YYYY"
    :placeholder="field.placeholder || '选择年份'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'monthrange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="monthrange"
    value-format="YYYY-MM"
    range-separator="至"
    :start-placeholder="field.placeholder || '开始月份'"
    :end-placeholder="field.endPlaceholder || '结束月份'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'week'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="week"
    value-format="YYYY-[W]ww"
    :placeholder="field.placeholder || '选择周'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'yearrange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="yearrange"
    value-format="YYYY"
    range-separator="至"
    :start-placeholder="field.placeholder || '开始年份'"
    :end-placeholder="field.endPlaceholder || '结束年份'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'dates'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="dates"
    value-format="YYYY-MM-DD"
    :placeholder="field.placeholder || '选择日期'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-switch
    v-else-if="field.type === 'switch'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
  />
  <el-tree-select
    v-else-if="field.type === 'tree'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :data="field.options || []"
    :props="{ label: 'label', children: 'children' }"
    node-key="value"
    :placeholder="field.placeholder || '请选择'"
    :disabled="field.disabled"
    :filterable="field.filterable !== false"
    clearable
    check-strictly
    :render-after-expand="false"
    style="width: 100%"
  />
  <el-tree-select
    v-else-if="field.type === 'tree-multi'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    multiple
    show-checkbox
    :data="field.options || []"
    :props="{ label: 'label', children: 'children' }"
    node-key="value"
    :placeholder="field.placeholder || '请选择多个节点'"
    :disabled="field.disabled"
    :filterable="field.filterable !== false"
    clearable
    :render-after-expand="false"
    style="width: 100%"
  />
  <el-cascader
    v-else-if="field.type === 'cascader'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :options="field.options || []"
    :placeholder="field.placeholder || '请选择'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  />
  <el-cascader
    v-else-if="field.type === 'cascader-multi'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :props="{ multiple: true, emitPath: false }"
    filterable
    :options="field.options || []"
    :placeholder="field.placeholder || '请选择多个分类'"
    :disabled="field.disabled"
    clearable
    style="width: 100%"
  />
  <el-slider
    v-else-if="field.type === 'slider'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :min="field.min ?? 0"
    :max="field.max ?? 100"
    :step="field.step || 1"
    :disabled="field.disabled"
  />
  <el-slider
    v-else-if="field.type === 'sliderrange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    range
    :min="field.min ?? 0"
    :max="field.max ?? 100"
    :step="field.step || 1"
    :disabled="field.disabled"
  />
  <el-rate
    v-else-if="field.type === 'rate'"
    v-bind="controlAttrs"
    v-model="value"
    :max="field.max || 5"
    :disabled="field.disabled"
    allow-half
  />
  <el-time-picker
    v-else-if="field.type === 'time'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    value-format="HH:mm:ss"
    :placeholder="field.placeholder || '选择时间'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'datetime'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="datetime"
    value-format="YYYY-MM-DD HH:mm:ss"
    :placeholder="field.placeholder || '选择日期时间'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-time-select
    v-else-if="field.type === 'time-select'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :start="field.start || '08:00'"
    :end="field.end || '20:00'"
    :step="field.step || '00:30'"
    :placeholder="field.placeholder || '选择时间'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'daterange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="daterange"
    value-format="YYYY-MM-DD"
    range-separator="至"
    :start-placeholder="field.placeholder || '开始日期'"
    :end-placeholder="field.endPlaceholder || '结束日期'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-time-picker
    v-else-if="field.type === 'timerange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    is-range
    value-format="HH:mm:ss"
    range-separator="至"
    :start-placeholder="field.placeholder || '开始时间'"
    :end-placeholder="field.endPlaceholder || '结束时间'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-date-picker
    v-else-if="field.type === 'datetimerange'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    type="datetimerange"
    value-format="YYYY-MM-DD HH:mm:ss"
    range-separator="至"
    :start-placeholder="field.placeholder || '开始日期时间'"
    :end-placeholder="field.endPlaceholder || '结束日期时间'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-color-picker
    v-else-if="field.type === 'color'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
    show-alpha
  />
  <el-select
    v-else-if="field.type === 'tags'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    @visible-change="handleSelectVisibilityChange"
    v-model="value"
    multiple
    filterable
    allow-create
    default-first-option
    :reserve-keyword="false"
    :placeholder="field.placeholder || '输入后回车添加标签'"
    :disabled="field.disabled"
    style="width: 100%"
  >
    <el-option
      v-for="option in field.options || []"
      :key="option.value"
      :label="option.label"
      :value="option.value"
    />
  </el-select>
  <el-transfer
    v-else-if="field.type === 'transfer'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    role="group"
    v-model="value"
    :data="transferData"
    :titles="field.transferTitles || ['待选择', '已选择']"
    :disabled="field.disabled"
  />
  <el-upload
    v-else-if="field.type === 'upload'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    role="group"
    :tabindex="-1"
    v-model:file-list="uploadFiles"
    :auto-upload="false"
    :limit="1"
    :accept="field.accept || ''"
    :disabled="field.disabled"
    class="studio-upload"
  >
    <el-button :disabled="field.disabled" :aria-label="`${accessibleLabel}，选择文件`">
      <el-icon><Upload /></el-icon>
      <span>选择文件</span>
    </el-button>
  </el-upload>
  <div v-else-if="field.type === 'progress'" class="studio-progress">
    <el-progress
      :percentage="progressPercent"
      :aria-label="`${accessibleLabel}，完成进度`"
      :status="progressPercent >= 100 ? 'success' : undefined"
      :stroke-width="10"
    />
    <el-input-number
      ref="numberInputRef"
      v-bind="controlAttrs"
      v-model="value"
      :min="field.min ?? 0"
      :max="field.max ?? 100"
      :step="field.step || 1"
      :disabled="field.disabled"
      controls-position="right"
      :aria-label="`${accessibleLabel}，完成百分比`"
    />
  </div>
  <el-tabs v-else-if="field.type === 'tabs'" v-model="activeTab" class="studio-tabs" role="group" v-bind="controlAttrs">
    <el-tab-pane
      v-for="(tab, index) in field.tabs || []"
      :key="index"
      :label="tab.label || `页签 ${index + 1}`"
      :name="tabPaneName(index)"
    >
      <p class="studio-tab-content">{{ tab.content }}</p>
    </el-tab-pane>
  </el-tabs>
  <div
    v-else-if="field.type === 'alert'"
    class="studio-alert"
    :class="`studio-alert--${field.tone || 'info'}`"
    role="note"
  >
    <strong v-if="field.label">{{ field.label }}</strong>
    <p v-if="field.help">{{ field.help }}</p>
  </div>
  <el-steps
    v-else-if="field.type === 'steps'"
    v-bind="controlAttrs"
    role="group"
    :active="Math.max(0, Math.min(Number(field.activeStep) || 0, (field.steps || []).length - 1))"
    align-center
    finish-status="success"
    class="studio-steps"
  >
    <el-step
      v-for="(step, index) in field.steps || []"
      :key="index"
      :title="step.title || `步骤 ${index + 1}`"
      :description="step.description || ''"
    />
  </el-steps>
  <el-mention
    v-else-if="field.type === 'mention'"
    ref="ariaControlRef"
    v-bind="controlAttrs"
    v-model="value"
    :options="mentionOptions"
    :placeholder="field.placeholder || '输入 @ 唤起建议列表'"
    :disabled="field.disabled"
    style="width: 100%"
  />
  <el-radio-group
    v-else-if="field.type === 'radio-card'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
    class="studio-card-options"
  >
    <el-radio v-for="option in field.options || []" :key="option.value" :value="option.value" border class="studio-card-option">
      {{ option.label }}
    </el-radio>
  </el-radio-group>
  <el-checkbox-group
    v-else-if="field.type === 'checkbox-card'"
    v-bind="controlAttrs"
    v-model="value"
    :disabled="field.disabled"
    class="studio-card-options"
  >
    <el-checkbox v-for="option in field.options || []" :key="option.value" :value="option.value" border class="studio-card-option">
      {{ option.label }}
    </el-checkbox>
  </el-checkbox-group>
  <el-tree
    v-else-if="field.type === 'tree-check'"
    ref="treeCheckRef"
    v-bind="controlAttrs"
    class="studio-tree-check"
    :class="{ 'is-disabled': field.disabled }"
    :data="treeCheckData"
    :props="{ label: 'label', children: 'children', disabled: 'disabled' }"
    node-key="value"
    show-checkbox
    default-expand-all
    :default-checked-keys="Array.isArray(value) ? value : []"
    @check="onTreeCheck"
  />
  <div v-else-if="field.type === 'number-range'" class="studio-number-range">
    <el-input-number
      ref="numberRangeMinInputRef"
      v-bind="controlAttrs"
      :aria-label="`${accessibleLabel}，最小值`"
      :model-value="pairValueAt(0)"
      :min="field.min"
      :max="field.max"
      :step="field.step || 1"
      :disabled="field.disabled"
      controls-position="right"
      :placeholder="field.placeholder || '最小值'"
      style="width: 100%"
      @update:model-value="setPairValueAt(0, $event)"
    />
    <span class="studio-range-separator">至</span>
    <el-input-number
      ref="numberRangeMaxInputRef"
      v-bind="controlAttrs"
      :aria-label="`${accessibleLabel}，最大值`"
      :model-value="pairValueAt(1)"
      :min="field.min"
      :max="field.max"
      :step="field.step || 1"
      :disabled="field.disabled"
      controls-position="right"
      :placeholder="field.endPlaceholder || '最大值'"
      style="width: 100%"
      @update:model-value="setPairValueAt(1, $event)"
    />
  </div>
  <div v-else-if="field.type === 'time-select-range'" class="studio-time-select-range">
    <el-time-select
      ref="timeRangeStartRef"
      v-bind="controlAttrs"
      :aria-label="`${accessibleLabel}，开始时间`"
      :model-value="pairValueAt(0)"
      :start="field.start || '08:00'"
      :end="field.end || '20:00'"
      :step="field.step || '00:30'"
      :placeholder="field.placeholder || '开始时间'"
      :disabled="field.disabled"
      style="width: 100%"
      @update:model-value="setPairValueAt(0, $event)"
    />
    <span class="studio-range-separator">至</span>
    <el-time-select
      ref="timeRangeEndRef"
      v-bind="controlAttrs"
      :aria-label="`${accessibleLabel}，结束时间`"
      :model-value="pairValueAt(1)"
      :start="field.start || '08:00'"
      :end="field.end || '20:00'"
      :step="field.step || '00:30'"
      :placeholder="field.endPlaceholder || '结束时间'"
      :disabled="field.disabled"
      style="width: 100%"
      @update:model-value="setPairValueAt(1, $event)"
    />
  </div>
  <div v-else-if="field.type === 'signature'" class="studio-signature" :class="{ 'is-disabled': field.disabled }">
    <canvas
      ref="signatureCanvas"
      v-bind="controlAttrs"
      class="studio-signature-canvas"
      width="720"
      height="180"
      role="img"
      :aria-label="`${accessibleLabel}，手写签名区`"
      @pointerdown="beginSignature"
      @pointermove="moveSignature"
      @pointerup="finishSignature"
      @pointercancel="finishSignature"
      @pointerleave="finishSignature"
    />
    <div class="studio-signature-actions">
      <span class="studio-signature-hint">{{ value ? '已签名，可重新书写或清除' : '请在框内手写签名，或上传签名图片' }}</span>
      <div class="studio-signature-buttons">
        <el-button text size="small" type="primary" :disabled="field.disabled" :aria-label="`${accessibleLabel}，上传签名图片`" @click="chooseSignatureImage">上传签名图片</el-button>
        <el-button text size="small" type="primary" :disabled="field.disabled || !value" :aria-label="`${accessibleLabel}，清除签名`" @click="clearSignature">清除签名</el-button>
      </div>
      <input ref="signatureInputRef" class="studio-image-input" type="file" accept="image/png,image/jpeg,image/webp" :disabled="field.disabled" @change="handleSignatureImageChange">
    </div>
  </div>
  <div v-else-if="field.type === 'image'" class="studio-image-field">
    <img v-if="value" :src="value" alt="已选择图片的预览" class="studio-image-preview">
    <div class="studio-image-actions">
      <el-button v-bind="controlAttrs" :aria-label="`${accessibleLabel}，选择图片`" :disabled="field.disabled" @click="chooseImage">选择图片</el-button>
      <el-button v-if="value" text size="small" type="primary" :disabled="field.disabled" :aria-label="`${accessibleLabel}，清除图片`" @click="clearImage">清除图片</el-button>
      <input ref="imageInputRef" class="studio-image-input" type="file" :accept="field.accept || 'image/*'" :disabled="field.disabled" @change="handleImageChange">
    </div>
    <p class="studio-image-hint">图片仅在浏览器本地预览，不会上传服务器</p>
  </div>
  <div v-else-if="field.type === 'table' || field.type === 'paged-table' || field.type === 'summary-table' || field.type === 'indexed-table'" ref="tableFieldRef" class="studio-table-field" role="group" v-bind="controlAttrs">
    <el-table
      :data="visibleTableRows"
      border
      size="small"
      :empty-text="field.placeholder || '还没有数据，点击下方按钮添加一行'"
      :show-summary="field.type === 'summary-table'"
      :summary-method="getTableSummary"
    >
      <el-table-column v-if="field.type === 'indexed-table'" type="index" label="序号" width="72" />
      <el-table-column
        v-for="column in tableColumns"
        :key="column.id"
        :label="column.label"
        :prop="column.key"
        min-width="120"
      >
        <template #default="{ row, $index }">
          <el-input
            :model-value="row[column.key]"
            :placeholder="column.label"
            :aria-label="`${accessibleLabel}，${column.label}，第 ${tableRowOffset + $index + 1} 行`"
            :disabled="field.disabled"
            @update:model-value="updateTableCell(tableRowOffset + $index, column.key, $event)"
          />
        </template>
      </el-table-column>
      <el-table-column v-if="!field.disabled" label="操作" width="260" align="center">
        <template #default="{ $index }">
          <el-button
            text
            type="primary"
            size="small"
            :disabled="tableRowOffset + $index === 0"
            :aria-label="`${accessibleLabel}，上移第 ${tableRowOffset + $index + 1} 行`"
            @click="moveTableRow(tableRowOffset + $index, -1)"
          >上移</el-button>
          <el-button
            text
            type="primary"
            size="small"
            :disabled="tableRowOffset + $index === tableRows.length - 1"
            :aria-label="`${accessibleLabel}，下移第 ${tableRowOffset + $index + 1} 行`"
            @click="moveTableRow(tableRowOffset + $index, 1)"
          >下移</el-button>
          <el-button
            text
            type="primary"
            size="small"
            :aria-label="`${accessibleLabel}，复制第 ${tableRowOffset + $index + 1} 行`"
            @click="duplicateTableRow(tableRowOffset + $index)"
          >复制</el-button>
          <el-button
            text
            type="danger"
            size="small"
            :aria-label="`${accessibleLabel}，删除第 ${tableRowOffset + $index + 1} 行`"
            @click="removeTableRow(tableRowOffset + $index)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-if="field.type === 'paged-table'"
      v-model:current-page="tablePage"
      class="studio-table-pagination"
      role="group"
      :page-size="tablePageSize"
      :total="tableRows.length"
      layout="total, prev, pager, next"
      size="small"
      background
      :aria-label="`${accessibleLabel}，表格分页`"
    />
    <el-button
      v-if="!field.disabled"
      text
      type="primary"
      size="small"
      class="studio-table-add"
      data-preview-focus="true"
      :aria-label="`${accessibleLabel}，添加一行`"
      @click="addTableRow"
    >添加一行</el-button>
  </div>
  <div v-else-if="field.type === 'radio-table' || field.type === 'checkbox-table'" class="studio-table-field studio-choice-table" role="group" v-bind="controlAttrs">
    <el-table :data="tableColumns" border size="small" :empty-text="field.placeholder || '还没有选项，点击下方按钮添加选项'">
      <el-table-column label="选项" min-width="220">
        <template #default="{ row }">
          <el-radio
            v-if="field.type === 'radio-table'"
            :model-value="value"
            :value="row.key"
            :disabled="field.disabled"
            @update:model-value="value = $event"
          >{{ row.label }}</el-radio>
          <el-checkbox
            v-else
            :model-value="isTableChoiceChecked(row.key)"
            :value="row.key"
            :disabled="field.disabled"
            @update:model-value="toggleTableChoice(row.key, $event)"
          >{{ row.label }}</el-checkbox>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, onUpdated, ref, useId, watch } from 'vue'
import { Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { summarizeWorkflowTable } from '@/utils/workflowFormSchema'

const props = defineProps({
  field: { type: Object, required: true },
  modelValue: { default: undefined },
  invalid: { type: Boolean, default: false },
  describedBy: { type: String, default: undefined }
})
const emit = defineEmits(['update:modelValue'])
const value = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const accessibleLabel = computed(() => {
  const label = String(props.field.label || '').trim() || '未命名字段'
  return props.field.required ? `${label}（必填）` : label
})
// aria-required is not supported on generic containers (group, none, region…).
// FieldControl forwards controlAttrs to the root of many Element Plus
// components, so keep the attribute off those hosts and let the interactive
// target sync helpers (spinbuttons, combobox inputs, sliders, switches) apply
// it only where ARIA allows it. Requiredness is also spoken in accessibleLabel.
const ariaRequiredUnsupportedTypes = new Set([
  'number-range', 'time-select-range', 'upload', 'select', 'switch', 'number',
  'amount', 'percent', 'multiselect', 'checkbox', 'checkbox-button',
  'time-select', 'slider', 'sliderrange', 'select-v2', 'checkbox-card',
  'signature', 'image', 'table', 'paged-table', 'radio-table', 'checkbox-table',
  'summary-table', 'indexed-table', 'color', 'tags', 'transfer', 'progress',
  'tabs', 'steps', 'tree', 'tree-multi'
])
const controlAttrs = computed(() => ({
  'aria-label': accessibleLabel.value,
  ...(!ariaRequiredUnsupportedTypes.has(props.field.type)
    ? { 'aria-required': props.field.required ? 'true' : 'false' }
    : {}),
  'aria-invalid': props.invalid ? 'true' : 'false',
  ...(props.describedBy ? { 'aria-describedby': props.describedBy } : {})
}))

// Element Plus only mirrors its initial min/max into aria-valuemin/valuemax,
// and it applies validation attrs to the InputNumber wrapper rather than the
// native spinbutton. Sync both bounds and validation state after every update.
const numberInputRef = ref(null)
const numberRangeMinInputRef = ref(null)
const numberRangeMaxInputRef = ref(null)
const tableFieldRef = ref(null)
const treeCheckRef = ref(null)
const treeCheckData = computed(() => {
  const markDisabled = nodes => (Array.isArray(nodes) ? nodes.map(node => ({
    ...node,
    ...(props.field.disabled || node.disabled ? { disabled: true } : {}),
    children: Array.isArray(node.children) ? markDisabled(node.children) : node.children
  })) : [])
  return markDisabled(props.field.options)
})

function syncNumberInputAriaState() {
  const components = [numberInputRef.value, numberRangeMinInputRef.value, numberRangeMaxInputRef.value]
  for (const component of components) {
    const input = component?.$el?.querySelector('input[role="spinbutton"]')
    if (!input) continue
    for (const bound of ['min', 'max']) {
      const attribute = `aria-value${bound}`
      const value = input.getAttribute(bound)
      if (value === null || value === '') input.removeAttribute(attribute)
      else input.setAttribute(attribute, value)
    }
    input.setAttribute('aria-invalid', props.invalid ? 'true' : 'false')
    input.setAttribute('aria-required', props.field.required ? 'true' : 'false')
    if (props.describedBy) input.setAttribute('aria-describedby', props.describedBy)
    else input.removeAttribute('aria-describedby')
  }
}

onMounted(syncNumberInputAriaState)
onUpdated(syncNumberInputAriaState)

// Several Element Plus controls render their focusable input inside a wrapper
// that does not forward aria-invalid/aria-required/aria-describedby. Keep that
// native target in sync for selects, pickers, sliders, switches and cascaders.
const ariaControlRef = ref(null)
const timeRangeStartRef = ref(null)
const timeRangeEndRef = ref(null)

const ariaRequiredRoles = new Set([
  'checkbox', 'combobox', 'gridcell', 'listbox', 'radiogroup', 'spinbutton',
  'switch', 'textbox', 'tree', 'treegrid'
])
function supportsAriaRequired(target) {
  const role = target.getAttribute('role')
  if (role) return ariaRequiredRoles.has(role)
  if (target.tagName === 'TEXTAREA') return true
  if (target.tagName === 'INPUT') {
    return ['text', 'search', 'email', 'tel', 'url', 'password', 'number', 'checkbox']
      .includes((target.getAttribute('type') || 'text').toLowerCase())
  }
  return false
}

function applyAriaState(target) {
  target.setAttribute('aria-invalid', props.invalid ? 'true' : 'false')
  if (supportsAriaRequired(target)) {
    target.setAttribute('aria-required', props.field.required ? 'true' : 'false')
  } else {
    target.removeAttribute('aria-required')
  }
  if (props.describedBy) target.setAttribute('aria-describedby', props.describedBy)
  else target.removeAttribute('aria-describedby')
  if (!target.hasAttribute('aria-label')) target.setAttribute('aria-label', accessibleLabel.value)
}

function syncTreeCheckAccessibleNames() {
  const root = treeCheckRef.value?.$el
  if (!root || typeof root.querySelectorAll !== 'function') return
  for (const content of root.querySelectorAll('.el-tree-node__content')) {
    const input = content.querySelector('input.el-checkbox__original')
    if (!input) continue
    const labels = []
    let node = content.closest('.el-tree-node')
    while (node) {
      const label = node.querySelector(':scope > .el-tree-node__content .el-tree-node__label')?.textContent?.trim()
      if (label) labels.unshift(label)
      node = node.parentElement?.closest('.el-tree-node')
    }
    if (labels.length) input.setAttribute('aria-label', `${accessibleLabel.value}，${labels.join(' / ')}`)
    applyAriaState(input)
  }
}

function syncTransferAccessibleNames() {
  const root = ariaControlRef.value?.$el
  if (!root?.classList?.contains('el-transfer')) return
  const buttons = root.querySelectorAll('.el-transfer__button')
  buttons.forEach((button, index) => {
    button.setAttribute('aria-label', `${accessibleLabel.value}，${index === 0 ? '移至左侧' : '移至右侧'}`)
  })
}

function clearInvalidActiveDescendants(root) {
  if (!root || typeof root.querySelectorAll !== 'function') return
  const candidates = []
  if (root.matches?.('[aria-activedescendant]')) candidates.push(root)
  candidates.push(...root.querySelectorAll('[aria-activedescendant]'))
  for (const element of candidates) {
    const activeId = element.getAttribute('aria-activedescendant')
    if (!activeId || !document.getElementById(activeId)) {
      element.removeAttribute('aria-activedescendant')
    }
  }
}

// el-table puts horizontal overflow inside a focusable-less .el-scrollbar__wrap.
// A keyboard user therefore cannot reach or scroll a wide table. Only expose
// the wrapper as a tab stop when it really overflows, and remove the extra
// stop again when a later layout no longer needs it.
function syncTableScrollAriaState() {
  const root = tableFieldRef.value
  if (!root || typeof root.querySelectorAll !== 'function') return
  for (const scroller of root.querySelectorAll('.el-table__body-wrapper .el-scrollbar__wrap')) {
    const scrollable = scroller.scrollWidth > scroller.clientWidth + 1
    if (scrollable) {
      scroller.setAttribute('tabindex', '0')
      scroller.setAttribute('role', 'group')
      scroller.setAttribute('aria-label', `${accessibleLabel.value}，表格横向滚动区域`)
      scroller.dataset.studioTableScroller = 'true'
    } else if (scroller.dataset.studioTableScroller === 'true') {
      scroller.removeAttribute('tabindex')
      scroller.removeAttribute('role')
      scroller.removeAttribute('aria-label')
      delete scroller.dataset.studioTableScroller
    }
  }
}

function handleSelectVisibilityChange() {
  nextTick(syncComplexControlAriaState)
}

function syncComplexControlAriaState() {
  for (const component of [ariaControlRef.value, timeRangeStartRef.value, timeRangeEndRef.value]) {
    const ownRoot = component?.$el
    // DatePicker and Cascader expose a fragment, so their public $el is a text
    // anchor. Use the nearest parent to find the actual focusable input.
    const root = ownRoot && typeof ownRoot.querySelectorAll === 'function'
      ? ownRoot
      : component?.$.subTree?.el?.parentElement
    if (!root || typeof root.querySelectorAll !== 'function') continue
    const selector = 'input:not([type="hidden"]), [role="combobox"], [role="slider"], [role="switch"], [role="button"]'
    const targets = new Set(root.matches?.(selector) ? [root] : [])
    for (const target of root.querySelectorAll(selector)) targets.add(target)
    for (const target of targets) applyAriaState(target)
    clearInvalidActiveDescendants(root)
  }
  syncTableScrollAriaState()
  const uploadWrapper = ariaControlRef.value?.$el?.querySelector?.('.el-upload--text')
  if (uploadWrapper) {
    // ElUpload itself puts role=button + tabindex=0 on a wrapper around the
    // real "<选择文件>" button. That creates nested interactive controls; keep
    // the wrapper mouse-clickable but out of the tab order and outside the
    // accessibility tree's button role.
    uploadWrapper.removeAttribute('role')
    uploadWrapper.removeAttribute('aria-label')
    uploadWrapper.tabIndex = -1
  }
  syncTreeCheckAccessibleNames()
  syncTransferAccessibleNames()
}

onMounted(syncComplexControlAriaState)
onMounted(() => {
  // el-table fills its column widths after FieldControl's first mount tick.
  // Re-check after the browser has laid out the table so the newly scrollable
  // body wrapper gets its keyboard tab stop.
  nextTick(() => requestAnimationFrame(syncTableScrollAriaState))
  window.addEventListener('resize', syncTableScrollAriaState)
})
onUpdated(syncComplexControlAriaState)
onBeforeUnmount(() => window.removeEventListener('resize', syncTableScrollAriaState))

const tabInstanceId = useId()
function tabPaneName(index) {
  return `${tabInstanceId}-${props.field.id || 'tabs'}--${index}`
}
const activeTab = ref(tabPaneName(0))
watch(() => [props.field.id, props.field.tabs?.length], () => {
  if (!(props.field.tabs || []).some((_, index) => tabPaneName(index) === activeTab.value)) {
    activeTab.value = tabPaneName(0)
  }
})

const transferData = computed(() => (props.field.options || []).map(option => ({
  key: String(option.value),
  label: option.label
})))

function queryAutocomplete(query, callback) {
  const keyword = String(query || '').trim().toLowerCase()
  const suggestions = (props.field.options || [])
    .filter(option => !keyword || String(option.label ?? option.value ?? '').toLowerCase().includes(keyword))
    .slice(0, 10)
    .map(option => ({
      value: String(option.label ?? option.value ?? ''),
      label: String(option.label ?? option.value ?? '')
    }))
  callback(suggestions)
}

const mentionOptions = computed(() => (props.field.options || []).map(option => ({
  label: String(option.label ?? option.value ?? ''),
  value: String(option.value ?? option.label ?? '')
})))

function pairValueAt(index) {
  return Array.isArray(props.modelValue) ? props.modelValue[index] : undefined
}

function setPairValueAt(index, nextValue) {
  const pair = Array.isArray(props.modelValue) ? [...props.modelValue] : []
  while (pair.length < 2) pair.push('')
  pair[index] = nextValue
  value.value = pair
}

function onTreeCheck(node, checked) {
  if (props.field.disabled) return
  value.value = Array.isArray(checked?.checkedKeys) ? [...checked.checkedKeys] : []
}

// Element Plus only applies default-checked-keys when the tree mounts. The
// preview dialog keeps its fields mounted while reopening, so an externally
// reset model (empty canvas values, undo, another document) must replace the
// tree's internal checked state instead of leaving stale checkboxes behind.
watch(
  () => props.modelValue,
  keys => {
    const tree = treeCheckRef.value
    if (!tree || !Array.isArray(keys)) return
    const current = tree.getCheckedKeys(false)
    if (current.length === keys.length && keys.every(key => current.includes(key))) return
    tree.setCheckedKeys([...keys])
  },
  { deep: true }
)

const progressPercent = computed(() => Math.max(0, Math.min(100, Number(value.value) || 0)))

const uploadFiles = ref([])

function uploadNames(files) {
  return (files || []).map(file => file.name).filter(Boolean)
}

watch(
  () => (props.field.type === 'upload' && Array.isArray(props.modelValue) ? props.modelValue : []),
  names => {
    if (props.field.type !== 'upload') return
    const current = uploadNames(uploadFiles.value)
    if (names.length === current.length && names.every((name, index) => name === current[index])) return
    uploadFiles.value = names.map((name, index) => ({
      name: String(name),
      uid: `${props.field.id || 'upload'}-${index}-${name}`,
      status: 'success'
    }))
  },
  { immediate: true, deep: true }
)

watch(uploadFiles, files => {
  if (props.field.type !== 'upload') return
  const names = uploadNames(files)
  const current = Array.isArray(props.modelValue) ? props.modelValue : []
  if (names.length === current.length && names.every((name, index) => name === current[index])) return
  emit('update:modelValue', names)
}, { deep: true })

const signatureCanvas = ref(null)
const signatureInputRef = ref(null)
let signatureDrawing = false
let signatureHasStroke = false
let signatureLoadVersion = 0
let signatureUploadVersion = 0

function signaturePoint(event) {
  const canvas = signatureCanvas.value
  const bounds = canvas.getBoundingClientRect()
  return {
    x: (event.clientX - bounds.left) * canvas.width / Math.max(1, bounds.width),
    y: (event.clientY - bounds.top) * canvas.height / Math.max(1, bounds.height)
  }
}

function beginSignature(event) {
  if (props.field.disabled) return
  const canvas = signatureCanvas.value
  const context = canvas?.getContext('2d')
  if (!context) return
  const point = signaturePoint(event)
  signatureDrawing = true
  signatureHasStroke = false
  context.beginPath()
  context.lineWidth = 2.4
  context.lineCap = 'round'
  context.lineJoin = 'round'
  context.strokeStyle = '#1f2d3d'
  context.moveTo(point.x, point.y)
  if (canvas.setPointerCapture) {
    try {
      canvas.setPointerCapture(event.pointerId)
    } catch {
      // Synthetic pointer events used by automated checks have no active pointer to capture.
    }
  }
  if (event.preventDefault) event.preventDefault()
}

function moveSignature(event) {
  if (!signatureDrawing) return
  const context = signatureCanvas.value?.getContext('2d')
  if (!context) return
  const point = signaturePoint(event)
  context.lineTo(point.x, point.y)
  context.stroke()
  signatureHasStroke = true
  if (event.preventDefault) event.preventDefault()
}

function finishSignature(event) {
  if (!signatureDrawing) return
  signatureDrawing = false
  const canvas = signatureCanvas.value
  if (canvas?.releasePointerCapture && event?.pointerId !== undefined) {
    try {
      canvas.releasePointerCapture(event.pointerId)
    } catch {
      // Pointer capture may already have been released by the browser.
    }
  }
  if (canvas && signatureHasStroke) value.value = canvas.toDataURL('image/png')
}

function clearSignature() {
  signatureUploadVersion += 1
  signatureHasStroke = false
  if (signatureInputRef.value) signatureInputRef.value.value = ''
  const canvas = signatureCanvas.value
  const context = canvas?.getContext('2d')
  if (context) context.clearRect(0, 0, canvas.width, canvas.height)
  value.value = ''
}

function chooseSignatureImage() {
  if (props.field.disabled) return
  signatureInputRef.value?.click()
}

function handleSignatureImageChange(event) {
  const input = event.target
  const file = input?.files?.[0]
  if (!file) return
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
    ElMessage.warning('仅支持 PNG、JPEG 或 WebP 格式的签名图片')
    input.value = ''
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('签名图片不能超过 2MB')
    input.value = ''
    return
  }
  const version = ++signatureUploadVersion
  const reader = new FileReader()
  reader.onload = () => {
    if (version !== signatureUploadVersion || props.field.disabled) return
    if (typeof reader.result === 'string' && reader.result.startsWith('data:image/')) {
      value.value = reader.result
      input.value = ''
    }
  }
  reader.onerror = () => {
    if (version === signatureUploadVersion) ElMessage.error('签名图片读取失败，请重试')
    input.value = ''
  }
  reader.readAsDataURL(file)
}

function loadSignatureImage(source) {
  const canvas = signatureCanvas.value
  const context = canvas?.getContext('2d')
  if (!context) return
  signatureHasStroke = false
  context.clearRect(0, 0, canvas.width, canvas.height)
  const version = ++signatureLoadVersion
  if (typeof source !== 'string' || !source.startsWith('data:image/')) return
  const image = new Image()
  image.onload = () => {
    if (version !== signatureLoadVersion) return
    context.clearRect(0, 0, canvas.width, canvas.height)
    context.drawImage(image, 0, 0, canvas.width, canvas.height)
  }
  image.src = source
}

onMounted(() => {
  if (props.field.type === 'signature') loadSignatureImage(props.modelValue)
})

watch(() => props.modelValue, nextValue => {
  if (props.field.type === 'signature') loadSignatureImage(nextValue)
})

const imageInputRef = ref(null)
let imageUploadVersion = 0

function chooseImage() {
  imageInputRef.value?.click()
}

function clearImage() {
  imageUploadVersion += 1
  value.value = ''
  if (imageInputRef.value) imageInputRef.value.value = ''
}

function handleImageChange(event) {
  const input = event.target
  const file = input?.files?.[0]
  if (!file) return
  if (!String(file.type || '').startsWith('image/')) {
    ElMessage.warning('仅支持图片文件')
    input.value = ''
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 2MB')
    input.value = ''
    return
  }
  const version = ++imageUploadVersion
  const reader = new FileReader()
  reader.onload = () => {
    if (version !== imageUploadVersion || props.field.disabled) return
    if (typeof reader.result === 'string' && reader.result.startsWith('data:image/')) {
      value.value = reader.result
    }
    input.value = ''
  }
  reader.onerror = () => {
    if (version === imageUploadVersion) ElMessage.error('图片读取失败，请重试')
    input.value = ''
  }
  reader.readAsDataURL(file)
}

const tableColumns = computed(() => (props.field.options || []).map((option, index) => {
  const key = String(option.value ?? '')
  return {
    id: `${index}-${key}`,
    key,
    label: String(option.label || option.value || `列 ${index + 1}`)
  }
}))

function getTableSummary({ columns = [], data = [] } = {}) {
  return summarizeWorkflowTable(
    columns.map((column, index) => ({ property: column.property || tableColumns.value[index]?.key })),
    data,
    tableColumns.value.length
  )
}

const tableRows = computed(() => (Array.isArray(props.modelValue) ? props.modelValue : [])
  .map(row => row && typeof row === 'object' && !Array.isArray(row) ? row : {}))
const tablePage = ref(1)
const tablePageSize = computed(() => {
  const size = Number(props.field.pageSize)
  return Number.isFinite(size) ? Math.max(1, Math.min(20, Math.trunc(size))) : 3
})
const tableRowOffset = computed(() => props.field.type === 'paged-table'
  ? (tablePage.value - 1) * tablePageSize.value
  : 0)
const visibleTableRows = computed(() => props.field.type === 'paged-table'
  ? tableRows.value.slice(tableRowOffset.value, tableRowOffset.value + tablePageSize.value)
  : tableRows.value)

watch([() => tableRows.value.length, tablePageSize], () => {
  const maxPage = Math.max(1, Math.ceil(tableRows.value.length / tablePageSize.value))
  if (tablePage.value > maxPage) tablePage.value = maxPage
  if (tablePage.value < 1) tablePage.value = 1
}, { immediate: true })
watch(() => props.field.id, () => { tablePage.value = 1 })

function focusTableRowInput(rowIndex) {
  nextTick(() => {
    const root = tableFieldRef.value
    if (!root) return
    const rows = root.querySelectorAll('.el-table__body-wrapper tbody tr')
    const localIndex = Math.min(Math.max(rowIndex - tableRowOffset.value, 0), rows.length - 1)
    const target = rows[localIndex]?.querySelector('input')
      || root.querySelector('.studio-table-add')
    if (!target) return
    target.focus({ preventScroll: true })
    target.scrollIntoView({ block: 'nearest' })
  })
}

function addTableRow() {
  const rows = (Array.isArray(props.modelValue) ? props.modelValue : [])
    .map(row => row && typeof row === 'object' && !Array.isArray(row) ? { ...row } : {})
  const row = {}
  tableColumns.value.forEach(column => { row[column.key] = '' })
  value.value = [...rows, row]
  if (props.field.type === 'paged-table') {
    tablePage.value = Math.max(1, Math.ceil((rows.length + 1) / tablePageSize.value))
  }
  focusTableRowInput(rows.length)
}

function duplicateTableRow(rowIndex) {
  const rows = (Array.isArray(props.modelValue) ? props.modelValue : [])
    .map(row => row && typeof row === 'object' && !Array.isArray(row) ? { ...row } : {})
  if (rowIndex < 0 || rowIndex >= rows.length) return
  rows.splice(rowIndex + 1, 0, { ...rows[rowIndex] })
  value.value = rows
  if (props.field.type === 'paged-table') {
    tablePage.value = Math.floor((rowIndex + 1) / tablePageSize.value) + 1
  }
  focusTableRowInput(rowIndex + 1)
}

function moveTableRow(rowIndex, direction) {
  const rows = Array.isArray(props.modelValue) ? [...props.modelValue] : []
  const target = rowIndex + direction
  if (rowIndex < 0 || rowIndex >= rows.length || target < 0 || target >= rows.length) return
  const [row] = rows.splice(rowIndex, 1)
  rows.splice(target, 0, row)
  value.value = rows
  if (props.field.type === 'paged-table') {
    tablePage.value = Math.floor(target / tablePageSize.value) + 1
  }
  focusTableRowInput(target)
}

function updateTableCell(rowIndex, columnKey, nextValue) {
  const rows = (Array.isArray(props.modelValue) ? props.modelValue : [])
    .map(row => row && typeof row === 'object' && !Array.isArray(row) ? { ...row } : {})
  while (rows.length <= rowIndex) rows.push({})
  rows[rowIndex] = { ...rows[rowIndex], [columnKey]: nextValue || '' }
  value.value = rows
}

function removeTableRow(rowIndex) {
  const rows = (Array.isArray(props.modelValue) ? [...props.modelValue] : [])
  rows.splice(rowIndex, 1)
  value.value = rows
  focusTableRowInput(Math.min(rowIndex, rows.length - 1))
}

function isTableChoiceChecked(choice) {
  return Array.isArray(props.modelValue) && props.modelValue.map(item => String(item)).includes(String(choice))
}

function toggleTableChoice(choice, checked) {
  const current = Array.isArray(props.modelValue) ? props.modelValue.map(item => String(item)) : []
  if (checked) {
    if (!current.includes(choice)) current.push(choice)
  } else {
    const index = current.indexOf(choice)
    if (index >= 0) current.splice(index, 1)
  }
  value.value = current
}
</script>

<style scoped>
.studio-tabs {
  margin-top: 4px;
}

.studio-upload :deep(.el-upload-list) {
  margin-top: 6px;
}

.studio-progress {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.studio-progress :deep(.el-progress) {
  flex: 1;
}

.studio-steps {
  padding: 8px 0 4px;
}

.studio-steps :deep(.el-step__title.is-process),
.studio-steps :deep(.el-step__description.is-process) {
  color: #0b63ce;
}

.studio-steps :deep(.el-step__title.is-success),
.studio-steps :deep(.el-step__description.is-success) {
  color: #2c7a1f;
}

.studio-steps :deep(.el-step__title.is-wait),
.studio-steps :deep(.el-step__description.is-wait) {
  color: #6b7280;
}

.studio-card-options {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 10px;
  width: 100%;
}

.studio-card-options :deep(.el-radio.is-bordered),
.studio-card-options :deep(.el-checkbox.is-bordered) {
  width: 100%;
  height: auto;
  margin: 0;
  padding: 12px 14px;
  border-radius: 12px;
}

.studio-tree-check {
  width: 100%;
  max-height: 260px;
  overflow: auto;
  padding: 8px;
  border: 1px solid #e4e9f2;
  border-radius: 12px;
}

.studio-tree-check.is-disabled {
  opacity: .65;
  pointer-events: none;
}

.studio-number-range,
.studio-time-select-range {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.studio-range-separator {
  color: #8a93a3;
  font-size: 12px;
}

.studio-signature {
  overflow: hidden;
  border: 1px dashed #cdd8e7;
  border-radius: 14px;
  background: #fbfdff;
}

.studio-signature-canvas {
  display: block;
  width: 100%;
  height: 160px;
  cursor: crosshair;
  touch-action: none;
}

.studio-signature.is-disabled canvas {
  cursor: not-allowed;
  opacity: .65;
}

.studio-signature-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 0 12px 8px;
}

.studio-signature-buttons {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 6px;
}

.studio-signature-hint,
.studio-image-hint {
  margin: 0;
  color: #8390a3;
  font-size: 12px;
}

.studio-image-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.studio-image-preview {
  display: block;
  max-width: 100%;
  max-height: 180px;
  border: 1px solid #e1e8f2;
  border-radius: 10px;
  object-fit: contain;
}

.studio-image-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.studio-image-input {
  display: none;
}

.studio-table-field {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.studio-table-field :deep(.el-table) {
  border-radius: 10px;
}

.studio-table-field :deep(.el-table__inner-wrapper::before) {
  display: none;
}

.studio-table-field :deep(.el-table .cell) {
  padding: 0 6px;
}

.studio-table-field :deep(.el-table th.el-table__cell) {
  background: #f7f9fc;
  color: #5c6779;
}

.studio-table-field :deep(.el-table__empty-text) {
  color: #636366;
}

.studio-table-field :deep(.studio-table-add) {
  color: #0b63ce;
}

.studio-table-field :deep(.el-table__body-wrapper .el-scrollbar__wrap:focus-visible) {
  outline: 2px solid #0a84ff;
  outline-offset: -2px;
  border-radius: 4px;
}

.studio-table-pagination {
  justify-content: flex-end;
}

.studio-tabs :deep(.el-tabs__header) {
  margin-bottom: 10px;
}

.studio-tab-content {
  margin: 0;
  color: #5e6777;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.studio-alert {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid #d9e6ff;
  border-radius: 12px;
  background: #f5f9ff;
  color: #36527a;
  font-size: 13px;
  line-height: 1.7;
}

.studio-alert strong {
  font-size: 14px;
}

.studio-alert p {
  margin: 0;
}

.studio-alert--success {
  border-color: #cdebd9;
  background: #f2fbf6;
  color: #2e674d;
}

.studio-alert--warning {
  border-color: #f3dfba;
  background: #fffaf0;
  color: #7a5726;
}
</style>
