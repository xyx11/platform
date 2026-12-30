const STRUCTURAL_TYPES = new Set(['heading', 'divider', 'tabs', 'alert', 'steps'])
const ARRAY_TYPES = new Set(['checkbox', 'tags', 'transfer', 'upload', 'daterange', 'timerange', 'datetimerange', 'multiselect', 'monthrange', 'sliderrange', 'checkbox-button', 'tree-multi', 'cascader-multi', 'input-tag', 'yearrange', 'dates', 'number-range', 'time-select-range', 'checkbox-card', 'checkbox-table', 'tree-check', 'table', 'paged-table', 'summary-table', 'indexed-table'])

function parseJson(value) {
  if (typeof value !== 'string') return value
  try {
    return JSON.parse(value)
  } catch {
    return null
  }
}

function parseTimeSelectMinutes(value) {
  const match = /^([01]?\d|2[0-3]):([0-5]\d)$/.exec(String(value ?? '').trim())
  if (!match) return null
  return Number(match[1]) * 60 + Number(match[2])
}

export function normalizeWorkflowFormOptions(options) {
  const parsed = parseJson(options)
  if (!Array.isArray(parsed)) return []
  return parsed
    .filter(option => option !== null && option !== undefined)
    .map(option => {
      if (typeof option !== 'object') {
        return { label: String(option), value: String(option) }
      }
      const value = option.value ?? option.label ?? ''
      return { ...option, label: String(option.label ?? value), value }
    })
}

/**
 * A saved component with an explicit options list means what it says,
 * including an intentionally empty tags/autocomplete suggestion list.
 */
export function hasAuthoredWorkflowFormOptions(field) {
  return Boolean(field && typeof field === 'object' && Object.prototype.hasOwnProperty.call(field, 'options'))
}

export function filterWorkflowLibraryForms(forms, query) {
  const list = Array.isArray(forms) ? forms : []
  const keyword = String(query ?? '').trim().toLowerCase()
  if (!keyword) return list
  return list.filter(form => [form?.formName, form?.formCode, form?.remark]
    .some(value => String(value ?? '').toLowerCase().includes(keyword)))
}

export function assignUniqueWorkflowFieldIds(fields, createId) {
  const usedIds = new Set()
  for (const field of fields) {
    const preferred = (typeof field.id === 'string' || typeof field.id === 'number')
      ? String(field.id).trim()
      : ''
    let id = preferred && !usedIds.has(preferred) ? preferred : ''
    while (!id || usedIds.has(id)) id = String(createId())
    field.id = id
    usedIds.add(id)
  }
  return fields
}

/**
 * Carry an authored canvas value to a renamed submission key.
 * Callers must reject invalid or already-owned destination keys first.
 */
export function moveWorkflowFieldValue(values, previousProp, nextProp) {
  if (!values || typeof values !== 'object' || Array.isArray(values)) return false
  if (!previousProp || !nextProp || previousProp === nextProp) return false
  if (!Object.prototype.hasOwnProperty.call(values, previousProp)) return false
  values[nextProp] = values[previousProp]
  delete values[previousProp]
  return true
}

export function normalizeWorkflowTablePageSize(value) {
  const number = Number(value)
  return Number.isInteger(number) && number >= 1 && number <= 20 ? number : 3
}

/**
 * Build the Element Plus table summary row without assuming the first column
 * holds the row label. Numeric columns can be placed or reordered anywhere.
 */
export function summarizeWorkflowTable(columns = [], data = [], dataColumnCount = columns.length) {
  const cells = columns.map(() => '')
  if (!columns.length) return cells
  const rows = Array.isArray(data) ? data : []
  const configured = Math.max(
    0,
    Math.min(columns.length, Number.isFinite(Number(dataColumnCount))
      ? Math.trunc(Number(dataColumnCount))
      : columns.length)
  )
  const numericIndexes = []
  columns.forEach((column, index) => {
    if (index >= configured) return
    const key = column?.property
    if (!key) return
    const values = rows
      .map(row => row?.[key])
      .filter(cell => String(cell ?? '').trim() !== '')
    if (!values.length) return
    const numbers = values.map(Number)
    if (numbers.some(value => !Number.isFinite(value))) return
    const sum = numbers.reduce((total, value) => total + value, 0)
    cells[index] = Number.isInteger(sum) ? String(sum) : String(Number(sum.toFixed(2)))
    numericIndexes.push(index)
  })
  if (!numericIndexes.length) {
    cells[0] = '合计'
    return cells
  }
  const labelIndex = columns.findIndex((_, index) => index < configured && !numericIndexes.includes(index))
  if (labelIndex >= 0) {
    cells[labelIndex] = '合计'
  } else {
    const actionIndex = columns.findIndex((column, index) => index >= configured && !column?.property)
    if (actionIndex >= 0) cells[actionIndex] = '合计'
    else cells[numericIndexes[0]] = `合计 ${cells[numericIndexes[0]]}`
  }
  return cells
}

function isValidChineseIdCard(value) {
  const text = String(value ?? '').trim().toUpperCase()
  if (!/^\d{17}[\dX]$/.test(text)) return false
  const year = Number(text.slice(6, 10))
  const month = Number(text.slice(10, 12))
  const day = Number(text.slice(12, 14))
  const date = new Date(year, month - 1, day)
  if (
    year < 1900 ||
    date.getFullYear() !== year ||
    date.getMonth() !== month - 1 ||
    date.getDate() !== day ||
    date.getTime() > Date.now()
  ) return false
  const weights = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
  const checkCodes = '10X98765432'
  const sum = weights.reduce((total, weight, index) => total + weight * Number(text[index]), 0)
  return checkCodes[sum % 11] === text[17]
}

function isValidBankCardNumber(value) {
  const text = String(value ?? '').replace(/[\s-]/g, '')
  if (!/^\d{13,19}$/.test(text)) return false
  let sum = 0
  for (let index = 0; index < text.length; index += 1) {
    const digit = Number(text[text.length - 1 - index])
    if (index % 2 === 1) {
      const doubled = digit * 2
      sum += doubled > 9 ? doubled - 9 : doubled
    } else {
      sum += digit
    }
  }
  return sum % 10 === 0
}

function isValidVehiclePlate(value) {
  const text = String(value ?? '').toUpperCase().replace(/[\s·-]/g, '')
  if (!/^[京津沪渝冀豫云辽黑湘皖鲁新苏浙赣鄂桂甘晋蒙陕吉闽贵粤青藏川宁琼][A-Z]/.test(text)) return false
  const serial = text.slice(2)
  if (serial.length === 5) return /^[A-HJ-NP-Z0-9]{5}$/.test(serial) || /^[A-HJ-NP-Z0-9]{4}[挂学警港澳]$/.test(serial)
  if (serial.length === 6) return /^[A-HJ-NP-Z0-9]{6}$/.test(serial) || /^[A-HJ-NP-Z0-9]{5}[挂学警港澳]$/.test(serial)
  return false
}

const OPTION_TYPES = new Set(['select', 'radio', 'checkbox', 'tags', 'transfer', 'autocomplete', 'multiselect', 'segmented', 'radio-button', 'checkbox-button', 'select-v2', 'mention', 'radio-card', 'checkbox-card', 'radio-table', 'checkbox-table', 'table', 'paged-table', 'summary-table', 'indexed-table'])
const REQUIRED_OPTION_TYPES = new Set(['select', 'radio', 'checkbox', 'transfer', 'multiselect', 'segmented', 'radio-button', 'checkbox-button', 'select-v2', 'mention', 'radio-card', 'checkbox-card', 'radio-table', 'checkbox-table', 'table', 'paged-table', 'summary-table', 'indexed-table'])

/**
 * Options are part of the saved configuration, not just a designer hint.
 * Tags and autocomplete can also accept values typed by the user, so an empty
 * suggestion list is valid for those two types.
 */
export function workflowFieldOptionError(field) {
  if (!field || !OPTION_TYPES.has(field.type)) return ''
  const options = Array.isArray(field.options) ? field.options : []
  const isTable = ['table', 'paged-table', 'summary-table', 'indexed-table'].includes(field.type)
  if (!options.length) {
    if (!REQUIRED_OPTION_TYPES.has(field.type)) return ''
    return isTable ? '至少添加一列' : '至少添加一个选项'
  }
  const seen = new Set()
  const seenLabels = new Set()
  for (let index = 0; index < options.length; index += 1) {
    const option = options[index] || {}
    const label = String(option.label ?? '').trim()
    const rawValue = String(option.value ?? '')
    const value = rawValue.trim()
    if (!label) return isTable ? `第 ${index + 1} 列缺少列标题` : `第 ${index + 1} 个选项缺少显示名称`
    if (!value) return isTable ? `第 ${index + 1} 列缺少列 Key` : `第 ${index + 1} 个选项缺少值`
    if (isTable && rawValue !== value) return `第 ${index + 1} 列 Key 不能包含首尾空格`
    if (isTable && !/^[A-Za-z_][A-Za-z0-9_]*$/.test(rawValue)) {
      return `第 ${index + 1} 列 Key 需以字母或下划线开头，只能包含字母、数字和下划线`
    }
    if (isTable && Object.prototype.hasOwnProperty.call(Object.prototype, rawValue)) {
      return `第 ${index + 1} 列 Key “${rawValue}” 是保留名称，请更换`
    }
    if (seenLabels.has(label)) return isTable ? `列标题“${label}”重复` : `选项显示名称“${label}”重复`
    seenLabels.add(label)
    if (seen.has(value)) return isTable ? `列 Key“${value}”重复` : `选项值“${value}”重复`
    seen.add(value)
  }
  return ''
}

/**
 * Pick a label/value pair that is not already used by the field's options.
 * `options.length + 1` alone collides with an existing key after the user
 * deletes a middle item (for example [option_1, option_2, option_4]).
 */
export function nextWorkflowFieldOption(field) {
  const isTable = ['table', 'paged-table', 'summary-table', 'indexed-table'].includes(field?.type)
  const options = Array.isArray(field?.options) ? field.options : []
  const usedValues = new Set(options.map(option => String(option?.value ?? '').trim()))
  const usedLabels = new Set(options.map(option => String(option?.label ?? '').trim()))
  const valuePrefix = isTable ? 'col_' : 'option_'
  const labelPrefix = isTable ? '列 ' : '选项 '
  let number = options.length + 1
  while (usedValues.has(`${valuePrefix}${number}`) || usedLabels.has(`${labelPrefix}${number}`)) {
    number += 1
  }
  return {
    label: `${labelPrefix}${number}`,
    value: `${valuePrefix}${number}`,
  }
}

const SINGLE_CHOICE_OPTION_TYPES = new Set([
  'select', 'select-v2', 'radio', 'radio-button', 'segmented', 'radio-card', 'radio-table'
])
const MULTI_CHOICE_OPTION_TYPES = new Set([
  'multiselect', 'checkbox', 'checkbox-button', 'checkbox-card', 'checkbox-table', 'transfer'
])
const TABLE_OPTION_TYPES = new Set(['table', 'paged-table', 'summary-table', 'indexed-table'])

/**
 * Remove a designer-chosen value when its option or table column is deleted.
 * Free-text suggestion fields (tags / autocomplete / mention) keep their value.
 * Table values return fresh row objects only when a key was actually removed.
 */
export function clearRemovedWorkflowFieldOptionValue(field, value, removedValue) {
  if (!field || removedValue === undefined) return value
  if (TABLE_OPTION_TYPES.has(field.type)) {
    if (!Array.isArray(value)) return value
    const key = String(removedValue)
    let changed = false
    const rows = value.map(row => {
      if (!row || typeof row !== 'object' || Array.isArray(row) || !Object.prototype.hasOwnProperty.call(row, key)) {
        return row
      }
      const next = { ...row }
      delete next[key]
      changed = true
      return next
    })
    return changed ? rows : value
  }
  if (SINGLE_CHOICE_OPTION_TYPES.has(field.type)) {
    return String(value) === String(removedValue) ? '' : value
  }
  if (MULTI_CHOICE_OPTION_TYPES.has(field.type)) {
    if (!Array.isArray(value)) return value
    const next = value.filter(item => String(item) !== String(removedValue))
    return next.length === value.length ? value : next
  }
  return value
}

const TREE_VALUE_TYPES = new Set(['tree', 'tree-multi', 'tree-check', 'cascader', 'cascader-multi'])

/**
 * Drop designer values that point at tree/cascader nodes no longer present in
 * the edited node JSON. Without this, a removed node leaves a value that the
 * control can no longer render but validation still treats as filled.
 */
export function pruneRemovedWorkflowTreeValue(field, value) {
  if (!field || !TREE_VALUE_TYPES.has(field.type)) return value
  const nodes = Array.isArray(field.options) ? field.options : []
  const allValues = new Set()
  const leafValues = new Set()
  const nodePaths = new Set()
  const walk = (items, parentPath) => {
    if (!Array.isArray(items)) return
    for (const node of items) {
      if (!node || typeof node !== 'object' || Array.isArray(node)) continue
      const key = String(node.value)
      allValues.add(key)
      const path = [...parentPath, key]
      nodePaths.add(path.join('\u0000'))
      const children = Array.isArray(node.children) ? node.children : []
      if (children.length) walk(children, path)
      else leafValues.add(key)
    }
  }
  walk(nodes, [])
  if (field.type === 'tree') return allValues.has(String(value)) ? value : ''
  if (field.type === 'cascader') {
    if (!Array.isArray(value) || !value.length) return value
    return nodePaths.has(value.map(String).join('\u0000')) ? value : []
  }
  if (!Array.isArray(value)) return value
  const allowed = field.type === 'cascader-multi' ? leafValues : allValues
  const next = value.filter(item => allowed.has(String(item)))
  return next.length === value.length ? value : next
}

/**
 * Carry a designer-selected value to a newly edited option/table-column value.
 * Free-text suggestion fields keep their typed value (they are not bound to
 * option values). Row objects are copied before their key is renamed.
 */
export function renameWorkflowFieldOptionValue(field, value, previousValue, nextValue) {
  if (!field || previousValue === undefined || nextValue === undefined) return value
  if (String(previousValue) === String(nextValue)) return value
  if (TABLE_OPTION_TYPES.has(field.type)) {
    if (!Array.isArray(value)) return value
    const from = String(previousValue)
    const to = String(nextValue)
    let changed = false
    const rows = value.map(row => {
      if (!row || typeof row !== 'object' || Array.isArray(row) || !Object.prototype.hasOwnProperty.call(row, from)) return row
      const next = { ...row }
      next[to] = next[from]
      delete next[from]
      changed = true
      return next
    })
    return changed ? rows : value
  }
  if (SINGLE_CHOICE_OPTION_TYPES.has(field.type)) {
    return String(value) === String(previousValue) ? nextValue : value
  }
  if (MULTI_CHOICE_OPTION_TYPES.has(field.type)) {
    if (!Array.isArray(value)) return value
    let changed = false
    const next = value.map(item => {
      if (String(item) !== String(previousValue)) return item
      changed = true
      return nextValue
    })
    return changed ? next : value
  }
  return value
}

/**
 * Configuration mistakes that cannot be satisfied by entering a value.
 * Check these before previewing or saving so an imported scheme never creates
 * a field that is impossible to fill in.
 */
export function workflowFieldConstraintError(field) {
  if (!field || STRUCTURAL_TYPES.has(field.type)) return ''
  if (field.type === 'paged-table') {
    const pageSize = Number(field.pageSize)
    if (!Number.isInteger(pageSize) || pageSize < 1 || pageSize > 20) return '每页行数需为 1 到 20 的整数'
  }
  if (field.type === 'rate') {
    const hasMax = field.max !== undefined && field.max !== null && field.max !== ''
    const max = Number(field.max)
    if (hasMax && (!Number.isInteger(max) || max < 1 || max > 10)) {
      return '最高分需为 1 到 10 的整数'
    }
  }
  if (field.type === 'time-select' || field.type === 'time-select-range') {
    const start = parseTimeSelectMinutes(field.start || '08:00')
    const end = parseTimeSelectMinutes(field.end || '20:00')
    const step = parseTimeSelectMinutes(field.step || '00:30')
    if (start === null) return '开始时间需为有效的 HH:mm 时间'
    if (end === null) return '结束时间需为有效的 HH:mm 时间'
    if (step === null || step <= 0) return '步长需为有效的 HH:mm 时间'
    if (start > end) return '开始时间不能晚于结束时间'
  }
  if (['input', 'textarea', 'autocomplete', 'password', 'email', 'url', 'tel', 'search', 'mention', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code'].includes(field.type)) {
    const hasMinLength = field.minLength !== undefined && field.minLength !== null && field.minLength !== ''
    const hasMaxLength = field.maxLength !== undefined && field.maxLength !== null && field.maxLength !== ''
    const minLength = Number(field.minLength)
    const maxLength = Number(field.maxLength)
    if (hasMinLength && (!Number.isInteger(minLength) || minLength < 0)) return '最小长度需为非负整数'
    if (hasMaxLength && (!Number.isInteger(maxLength) || maxLength < 0)) return '最大长度需为非负整数'
    const min = Number(field.minLength) || 0
    const max = Number(field.maxLength) || 0
    if (min > 0 && max > 0 && min > max) return '最小长度不能大于最大长度'
    if (field.pattern) {
      try {
        new RegExp(field.pattern)
      } catch {
        return '校验正则表达式无效'
      }
    }
  }
  if (['number', 'slider', 'sliderrange', 'amount', 'percent', 'progress', 'number-range'].includes(field.type)) {
    const hasMin = field.min !== undefined && field.min !== null && field.min !== ''
    const hasMax = field.max !== undefined && field.max !== null && field.max !== ''
    const min = Number(field.min)
    const max = Number(field.max)
    if (hasMin && !Number.isFinite(min)) return '最小值需为数字'
    if (hasMax && !Number.isFinite(max)) return '最大值需为数字'
    if (hasMin && hasMax && Number.isFinite(min) && Number.isFinite(max) && min > max) {
      return '最小值不能大于最大值'
    }
    const hasStep = field.step !== undefined && field.step !== null && field.step !== ''
    if (hasStep && (!Number.isFinite(Number(field.step)) || Number(field.step) <= 0)) {
      return '步长需为大于 0 的数字'
    }
  }
  return ''
}

function normalizeField(field) {
  if (!field || typeof field !== 'object') return null
  const type = typeof field.type === 'string' ? field.type : ''
  if (!type) return null
  const preferredName = typeof field.name === 'string' && field.name
    ? field.name
    : (typeof field.prop === 'string' ? field.prop : '')
  if (!preferredName && !STRUCTURAL_TYPES.has(type)) return null
  const normalized = {
    ...field,
    type,
    name: preferredName,
    prop: preferredName,
    label: field.label || preferredName,
    options: normalizeWorkflowFormOptions(field.options),
    disabled: !!field.disabled,
    required: !!field.required && !field.disabled
  }
  if (normalized.type === 'paged-table') {
    normalized.pageSize = normalizeWorkflowTablePageSize(normalized.pageSize)
  }
  return normalized
}

/**
 * Accepts both legacy workflow-form arrays ({ prop, type, ... }) and the
 * form-definition/Form Studio JSON schema ({ fields: [{ name, type, ... }] }).
 * It also accepts the `{ formContent }` envelope returned by the workflow API.
 */
export function normalizeWorkflowFormFields(payload) {
  let schema = parseJson(payload)
  if (schema && !Array.isArray(schema) && schema.formContent !== undefined) {
    schema = parseJson(schema.formContent)
  }
  const fields = Array.isArray(schema)
    ? schema
    : (Array.isArray(schema?.fields) ? schema.fields : (Array.isArray(schema?.components) ? schema.components : []))
  return fields.map(normalizeField).filter(Boolean)
}

export function defaultWorkflowFieldValue(field) {
  if (!field) return undefined
  if (field.type === 'sliderrange') {
    const min = Number(field.min)
    const max = Number(field.max)
    return [Number.isFinite(min) ? min : 0, Number.isFinite(max) ? max : 100]
  }
  if (ARRAY_TYPES.has(field.type)) return []
  if (field.type === 'switch') return false
  if (['number', 'rate', 'slider', 'progress', 'amount', 'percent'].includes(field.type)) {
    const min = Number(field.min)
    return Number.isFinite(min) ? min : 0
  }
  return undefined
}

const PREVIEW_IMAGE_DATA_URL = /^data:image\/([a-z0-9.+-]+);base64,([\s\S]+)$/i

/**
 * Build a readable JSON preview without dumping inline image payloads into the
 * dialog. The submitted model is untouched; only the preview text is folded.
 */
export function formatWorkflowPreviewData(data) {
  let foldedCount = 0
  function displayValue(value) {
    if (Array.isArray(value)) return value.map(displayValue)
    if (value && typeof value === 'object') {
      const next = {}
      for (const [key, item] of Object.entries(value)) next[key] = displayValue(item)
      return next
    }
    if (typeof value === 'string') {
      const match = value.match(PREVIEW_IMAGE_DATA_URL)
      if (match) {
        const payload = match[2]
        const sizeInBytes = Math.max(0, Math.floor(payload.length * 3 / 4) -
          (payload.endsWith('==') ? 2 : payload.endsWith('=') ? 1 : 0))
        const size = sizeInBytes >= 1024 ? `${(sizeInBytes / 1024).toFixed(1)} KB` : `${sizeInBytes} B`
        foldedCount += 1
        return `[${match[1].toUpperCase()} 图片数据已折叠，${size}]`
      }
    }
    return value
  }
  const display = displayValue(data)
  return { text: JSON.stringify(display, null, 2), foldedCount }
}

function finiteNumericLimit(value) {
  if (value === undefined || value === null || value === '') return null
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

/**
 * FieldControl applies a few bounds when the config leaves them empty:
 * amount starts at zero, percent/slider/ranges/progress use 0–100 and an
 * unset rating limit means five stars. Use the same implicit limits here so
 * preview validation and workflow rules reject out-of-range values that the
 * rendered control would never offer.
 */
function effectiveNumericLimit(field, bound) {
  const configured = field[bound]
  if (configured !== undefined && configured !== null && configured !== '') return configured
  if (bound === 'min' && ['amount', 'percent', 'slider', 'sliderrange', 'progress'].includes(field.type)) return 0
  if (bound === 'max') {
    if (field.type === 'rate') return 5
    if (['percent', 'slider', 'sliderrange', 'progress'].includes(field.type)) return 100
  }
  return null
}

/**
 * Reconcile an already-authored value after configured numeric bounds change.
 * Element Plus only clamps its local display when mounted; without this the
 * canvas can keep showing an out-of-range value until the preview silently
 * replaces it. Invalid/reversed bounds are left untouched for configuration
 * validation to report.
 */
export function clampWorkflowFieldValue(field, value) {
  if (!field) return value
  const isRange = field.type === 'sliderrange' || field.type === 'number-range'
  const isSingle = ['number', 'slider', 'amount', 'percent', 'progress', 'rate'].includes(field.type)
  if (!isRange && !isSingle) return value

  const min = finiteNumericLimit(effectiveNumericLimit(field, 'min'))
  const max = finiteNumericLimit(effectiveNumericLimit(field, 'max'))
  if (min !== null && max !== null && min > max) return value

  if (isRange) {
    if (!Array.isArray(value) || value.length < 2) return value
    const next = [...value]
    let changed = false
    for (const index of [0, 1]) {
      const raw = value[index]
      if (raw === undefined || raw === null || raw === '') continue
      const number = Number(raw)
      if (!Number.isFinite(number)) continue
      let clamped = number
      if (min !== null && clamped < min) clamped = min
      if (max !== null && clamped > max) clamped = max
      if (clamped !== number) {
        next[index] = clamped
        changed = true
      }
    }
    return changed ? next : value
  }

  if (value === undefined || value === null || value === '') return value
  const number = Number(value)
  if (!Number.isFinite(number)) return value
  let clamped = number
  if (min !== null && clamped < min) clamped = min
  if (max !== null && clamped > max) clamped = max
  return clamped === number ? value : clamped
}

function isBlankWorkflowFieldValue(value) {
  return value === undefined || value === null || (typeof value === 'string' && value.trim() === '')
}

function isEmptyWorkflowFieldValue(value) {
  if (Array.isArray(value)) return value.length === 0 || value.every(isBlankWorkflowFieldValue)
  return isBlankWorkflowFieldValue(value)
}

/**
 * Mirrors Form Studio's preview validation so a field that validates in the
 * designer behaves the same when used by a workflow start/task form.
 */
export function workflowFieldValidationMessage(field, value) {
  if (!field || STRUCTURAL_TYPES.has(field.type) || field.disabled) return ''
  // A switch's default `false` means "not switched on", not a completed
  // required selection. Requiring a switch means the user must turn it on.
  if (field.type === 'switch' && field.required) return value === true ? '' : '请填写此项'
  // Element Plus rate uses zero to represent "no star selected". A required
  // rating must reject that default even though zero is a value for a number
  // or slider field.
  if (field.type === 'rate' && Number(value) === 0) return field.required ? '请填写此项' : ''
  if (isEmptyWorkflowFieldValue(value)) return field.required ? '请填写此项' : ''
  if (['table', 'paged-table', 'summary-table', 'indexed-table'].includes(field.type) && Array.isArray(value)) {
    const hasContent = value.some(row =>
      row && typeof row === 'object' && !Array.isArray(row) &&
      Object.values(row).some(cell => String(cell ?? '').trim() !== '')
    )
    if (field.required && !hasContent) return '请填写此项'
    return ''
  }
  if (['number-range', 'time-select-range', 'sliderrange', 'daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange'].includes(field.type)) {
    const pair = Array.isArray(value) ? value : []
    const hasEndpoint = pair.some(endpoint => !isBlankWorkflowFieldValue(endpoint))
    if (!hasEndpoint) return field.required ? '请填写此项' : ''
    const complete = pair.length >= 2 && !isBlankWorkflowFieldValue(pair[0]) && !isBlankWorkflowFieldValue(pair[1])
    if (!complete) return '请完整填写范围'
    if (['time-select-range', 'timerange', 'datetimerange'].includes(field.type) && String(pair[0]) > String(pair[1])) return '结束时间不能早于开始时间'
    if (['daterange', 'monthrange', 'yearrange'].includes(field.type) && String(pair[0]) > String(pair[1])) return '结束日期不能早于开始日期'
    if (field.type === 'number-range' || field.type === 'sliderrange') {
      const start = Number(pair[0])
      const end = Number(pair[1])
      if (!Number.isFinite(start) || !Number.isFinite(end)) return '请输入有效数字'
      if (start > end) return '起始值不能大于结束值'
      const min = effectiveNumericLimit(field, 'min')
      const max = effectiveNumericLimit(field, 'max')
      if (min !== null && Number.isFinite(Number(min)) && start < Number(min)) return `不能小于 ${min}`
      if (max !== null && Number.isFinite(Number(max)) && end > Number(max)) return `不能大于 ${max}`
    }
    return ''
  }
  if (['input', 'textarea', 'autocomplete', 'password', 'email', 'url', 'tel', 'search', 'mention', 'id-card', 'bank-card', 'vehicle-plate', 'postal-code'].includes(field.type)) {
    const text = String(value ?? '')
    // For optional text fields, whitespace means the same as an empty value:
    // it must not trip a format/minimum-length rule that only applies when a
    // value was actually supplied.
    if (!text.trim()) return field.required ? '请填写此项' : ''
    const min = Number(field.minLength) || 0
    const max = Number(field.maxLength) || 0
    if (min > 0 && text.length < min) return `至少输入 ${min} 个字符`
    if (max > 0 && text.length > max) return `最多输入 ${max} 个字符`
    if (field.pattern) {
      try {
        if (!new RegExp(field.pattern).test(text)) return field.patternMessage || '内容格式不符合要求'
      } catch {
        return '校验正则表达式无效'
      }
    }
    if (field.type === 'email' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(text)) return '请输入有效的邮箱地址'
    if (field.type === 'url' && !/^https?:\/\/\S+$/i.test(text)) return '请输入以 http:// 或 https:// 开头的有效网址'
    if (field.type === 'id-card' && !isValidChineseIdCard(text)) return '请输入有效的 18 位身份证号'
    if (field.type === 'bank-card' && !isValidBankCardNumber(text)) return '请输入有效的银行卡号'
    if (field.type === 'vehicle-plate' && !isValidVehiclePlate(text)) return '请输入有效的车牌号'
    if (field.type === 'postal-code' && !/^[1-9]\d{5}$/.test(text.trim())) return '请输入 6 位邮政编码'
  }
  if (['number', 'amount', 'percent', 'slider', 'progress', 'rate'].includes(field.type)) {
    const number = Number(value)
    if (!Number.isFinite(number)) return '请输入有效数字'
    const min = effectiveNumericLimit(field, 'min')
    const max = effectiveNumericLimit(field, 'max')
    if (min !== null && Number.isFinite(Number(min)) && number < Number(min)) return `不能小于 ${min}`
    if (max !== null && Number.isFinite(Number(max)) && number > Number(max)) return `不能大于 ${max}`
  }
  return ''
}

/**
 * Element Plus / async-validator rules for a normalized Form Studio schema.
 * The rule keeps `required` inline so Element Plus does not append a second
 * default-required rule with an English message.
 */
export function buildWorkflowFormRules(fields) {
  const rules = {}
  for (const field of fields || []) {
    if (!field?.name || STRUCTURAL_TYPES.has(field.type) || field.disabled) continue
    rules[field.name] = [{
      required: !!field.required,
      trigger: ['blur', 'change'],
      validator: (_rule, value, callback) => {
        const message = workflowFieldConstraintError(field) || workflowFieldOptionError(field) || workflowFieldValidationMessage(field, value)
        if (message) callback(new Error(message))
        else callback()
      }
    }]
  }
  return rules
}
