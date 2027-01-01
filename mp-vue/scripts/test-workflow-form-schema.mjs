// Guards the contract between Form Studio form definitions and the workflow
// start/task pages. Both pages must render the shared 61-widget field control,
// accept the backend `formContent` envelope, and submit values by field.prop.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import {
  normalizeWorkflowFormFields,
  normalizeWorkflowFormOptions,
  hasAuthoredWorkflowFormOptions,
  filterWorkflowLibraryForms,
  assignUniqueWorkflowFieldIds,
  defaultWorkflowFieldValue,
  formatWorkflowPreviewData,
  workflowFieldValidationMessage,
  workflowFieldOptionError,
  nextWorkflowFieldOption,
  clearRemovedWorkflowFieldOptionValue,
  pruneRemovedWorkflowTreeValue,
  renameWorkflowFieldOptionValue,
  workflowFieldConstraintError,
  normalizeWorkflowTablePageSize,
  summarizeWorkflowTable,
  buildWorkflowFormRules,
  moveWorkflowFieldValue,
  clampWorkflowFieldValue
} from '../src/utils/workflowFormSchema.mjs'

const vueRoot = dirname(dirname(fileURLToPath(import.meta.url)))
const read = path => readFileSync(join(vueRoot, path), 'utf8')

const fromFormContent = normalizeWorkflowFormFields({
  formContent: JSON.stringify({
    type: 'object',
    fields: [
      {
        name: 'name',
        type: 'input',
        label: '姓名',
        required: true,
        placeholder: '请输入姓名',
        options: '[{"label":"甲","value":"a"}]'
      },
      {
        name: 'tags',
        type: 'tags',
        options: ['紧急', { label: '普通', value: 'normal' }]
      },
      { name: 'range', type: 'daterange', endPlaceholder: '结束日期' },
      { name: 'tree', type: 'tree', options: [{ label: '根节点', value: 'root', children: [] }] },
      { name: 'agreement', type: 'switch' }
    ]
  })
})
assert.equal(fromFormContent.length, 5)
assert.equal(fromFormContent[0].name, 'name')
assert.equal(fromFormContent[0].prop, 'name')
assert.equal(fromFormContent[0].label, '姓名')
assert.equal(fromFormContent[0].required, true)
assert.deepEqual(fromFormContent[0].options, [{ label: '甲', value: 'a' }])
assert.deepEqual(fromFormContent[1].options, [
  { label: '紧急', value: '紧急' },
  { label: '普通', value: 'normal' }
])
assert.equal(fromFormContent[2].endPlaceholder, '结束日期')
assert.equal(fromFormContent[3].options[0].label, '根节点')

const legacy = normalizeWorkflowFormFields([
  { prop: 'oldTitle', type: 'input', label: '旧标题' },
  { type: 'heading', text: '分组' },
  { type: 'input' }
])
assert.equal(legacy.length, 2)
assert.equal(legacy[0].name, 'oldTitle')
assert.equal(legacy[0].prop, 'oldTitle')
assert.equal(legacy[1].type, 'heading')

assert.deepEqual(normalizeWorkflowFormFields('{bad json'), [])
assert.deepEqual(normalizeWorkflowFormFields({ formContent: JSON.stringify({ fields: 'no' }) }), [])
assert.deepEqual(
  normalizeWorkflowFormOptions([null, undefined, '紧急', 7, { label: '普通', value: 'normal' }, { value: 'v-only' }]),
  [
    { label: '紧急', value: '紧急' },
    { label: '7', value: '7' },
    { label: '普通', value: 'normal' },
    { label: 'v-only', value: 'v-only' }
  ],
  'option normalization must skip nulls, accept scalar options and keep object values'
)
assert.deepEqual(normalizeWorkflowFormOptions(null), [])
assert.equal(hasAuthoredWorkflowFormOptions({ options: [] }), true,
  'an explicitly saved empty options list must not be mistaken for a missing one')
assert.equal(hasAuthoredWorkflowFormOptions({ label: '标签' }), false)
assert.equal(hasAuthoredWorkflowFormOptions(null), false)
assert.equal(
  normalizeWorkflowFormFields([{ name: 'mixed', type: 'select', options: [null, { label: '甲', value: 'a' }] }])[0].options.length,
  1,
  'a null option must not discard the remaining valid workflow options'
)
const libraryForms = [
  { formName: '访客信息登记', formCode: 'visitor_registration', remark: 'Front Desk' },
  { formName: '请假申请', formCode: 'leave_request' }
]
assert.deepEqual(
  filterWorkflowLibraryForms(libraryForms, ' visitor ').map(form => form.formCode),
  ['visitor_registration'],
  'library search should trim, lowercase and match form code'
)
assert.deepEqual(
  filterWorkflowLibraryForms(libraryForms, '请假').map(form => form.formCode),
  ['leave_request'],
  'library search should match form name'
)
assert.deepEqual(
  filterWorkflowLibraryForms(libraryForms, 'front ').map(form => form.formCode),
  ['visitor_registration'],
  'library search should match remark'
)
assert.equal(filterWorkflowLibraryForms(libraryForms, '  ').length, 2)
assert.equal(filterWorkflowLibraryForms(libraryForms, 'missing').length, 0)
assert.deepEqual(filterWorkflowLibraryForms(null, 'x'), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'checkbox' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'tags' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'daterange' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'upload' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'timerange' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'datetimerange' }), [])
assert.equal(defaultWorkflowFieldValue({ type: 'progress' }), 0)
assert.equal(defaultWorkflowFieldValue({ type: 'autocomplete' }), undefined)
assert.equal(defaultWorkflowFieldValue({ type: 'switch' }), false)
assert.equal(defaultWorkflowFieldValue({ type: 'input' }), undefined)
assert.deepEqual(defaultWorkflowFieldValue({ type: 'multiselect' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'monthrange' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'sliderrange', min: 10, max: 20 }), [10, 20])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'checkbox-button' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'tree-multi' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'cascader-multi' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'input-tag' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'yearrange' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'dates' }), [])
assert.equal(defaultWorkflowFieldValue({ type: 'amount' }), 0)
assert.equal(defaultWorkflowFieldValue({ type: 'percent' }), 0)
assert.equal(defaultWorkflowFieldValue({ type: 'number' }), 0,
  'number fields must share Form Studio’s default instead of leaving the workflow value empty')
assert.equal(defaultWorkflowFieldValue({ type: 'number', min: 5 }), 5,
  'number defaults must respect the configured minimum')
assert.equal(defaultWorkflowFieldValue({ type: 'slider', min: 10 }), 10)
assert.equal(defaultWorkflowFieldValue({ type: 'amount', min: '' }), 0,
  'empty minimum values must fall back to zero')
assert.equal(defaultWorkflowFieldValue({ type: 'percent', min: 'not-a-number' }), 0,
  'invalid minimum values must not leak into the default')

const previewSource = {
  fullName: '张三',
  avatar: `data:image/png;base64,${'A'.repeat(4096)}`,
  attachments: [{ name: 'receipt', data: `data:image/jpeg;base64,${'B'.repeat(2048)}` }]
}
const previewOriginal = JSON.stringify(previewSource)
const previewDisplay = formatWorkflowPreviewData(previewSource)
assert.equal(previewDisplay.foldedCount, 2,
  'image payloads nested in arrays and objects must be folded in the preview')
assert.ok(previewDisplay.text.includes('[PNG 图片数据已折叠，3.0 KB]') &&
  previewDisplay.text.includes('[JPEG 图片数据已折叠，1.5 KB]'),
  'folded preview labels must keep the image type and size readable')
assert.ok(!previewDisplay.text.includes('data:image') &&
  previewDisplay.text.includes('张三'),
  'the readable preview must omit raw image data URLs while keeping ordinary values')
assert.equal(JSON.stringify(previewSource), previewOriginal,
  'formatting the preview must never mutate or truncate the submitted model')
assert.equal(formatWorkflowPreviewData({ name: '普通文本' }).foldedCount, 0)

assert.equal(clampWorkflowFieldValue({ type: 'number', min: 0, max: 20 }, 30), 20)
assert.equal(clampWorkflowFieldValue({ type: 'percent', min: 20, max: 80 }, 0), 20)
assert.equal(clampWorkflowFieldValue({ type: 'progress', min: 20, max: 80 }, 150), 80,
  'progress values must reconcile with configured bounds like other numeric fields')
assert.equal(clampWorkflowFieldValue({ type: 'progress', min: 20, max: 80 }, 10), 20)
assert.equal(clampWorkflowFieldValue({ type: 'slider', min: 5, max: 20 }, 4), 5)
assert.equal(clampWorkflowFieldValue({ type: 'amount', min: 100, max: 1000 }, 50), 100)
assert.equal(clampWorkflowFieldValue({ type: 'amount' }, -1), 0,
  'amount defaults to a zero minimum even when min is omitted')
assert.equal(clampWorkflowFieldValue({ type: 'slider' }, -1), 0)
assert.equal(clampWorkflowFieldValue({ type: 'percent' }, 150), 100)
assert.equal(clampWorkflowFieldValue({ type: 'progress' }, 150), 100)
assert.deepEqual(clampWorkflowFieldValue({ type: 'sliderrange' }, [-1, 150]), [0, 100],
  'slider ranges must reconcile with the implicit 0–100 bounds')
assert.equal(clampWorkflowFieldValue({ type: 'slider', max: 120 }, 150), 120,
  'an explicit max must override the implicit slider bound')
assert.equal(clampWorkflowFieldValue({ type: 'percent', min: 'not-a-number' }, -1), -1,
  'an invalid explicit bound must not fall back to the implicit default')
assert.equal(clampWorkflowFieldValue({ type: 'rate' }, 6), 5,
  'rate without max must clamp to the implicit five-star limit')
assert.equal(clampWorkflowFieldValue({ type: 'rate', max: 3 }, 4), 3)
assert.deepEqual(clampWorkflowFieldValue({ type: 'sliderrange', min: 10, max: 20 }, [0, 30]), [10, 20])
assert.deepEqual(clampWorkflowFieldValue({ type: 'number-range', min: 10, max: 20 }, [0, '']), [10, ''])
assert.deepEqual(clampWorkflowFieldValue({ type: 'sliderrange', min: 10, max: 20 }, [5, 15]), [10, 15])
assert.deepEqual(clampWorkflowFieldValue({ type: 'sliderrange' }, [0, '']), [0, ''],
  'blank range endpoints stay blank instead of becoming a number')
assert.equal(clampWorkflowFieldValue({ type: 'number', min: 20, max: 10 }, 3), 3,
  'reversed bounds remain untouched for configuration validation')
assert.equal(clampWorkflowFieldValue({ type: 'number', min: '', max: '' }, 3), 3)
assert.equal(clampWorkflowFieldValue({ type: 'input', min: 0, max: 1 }, 3), 3)
assert.equal(clampWorkflowFieldValue({ type: 'number', min: 0, max: 20 }, 20), 20)
assert.equal(clampWorkflowFieldValue({ type: 'number', min: 0, max: 20 }, '3'), '3',
  'in-range values keep their original representation')

// The workflow renderer must use the same validation semantics as Form Studio.
assert.equal(workflowFieldValidationMessage({ type: 'input', required: true }, ''), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox', required: true }, ['a']), '')
assert.equal(
  workflowFieldValidationMessage({ type: 'input', required: true }, '   '),
  '请填写此项',
  'required text fields must reject whitespace-only values'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'textarea', required: true }, '\n\t  '),
  '请填写此项',
  'required textarea must reject values containing only line breaks and whitespace'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'autocomplete', required: true }, '   '),
  '请填写此项',
  'required autocomplete must reject whitespace-only values'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'input', required: false }, '   '),
  '',
  'whitespace-only values remain allowed when a text field is optional'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'email' }, '   '),
  '',
  'an optional email containing only whitespace is treated as empty'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'url' }, ' \t '),
  '',
  'an optional URL containing only whitespace is treated as empty'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'input', pattern: '^\\d+$' }, '   '),
  '',
  'optional whitespace must not run a pattern rule meant for a supplied value'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'number', required: true }, '   '),
  '请填写此项',
  'whitespace is empty for required numeric fields instead of becoming zero'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'number', required: false }, '   '),
  '',
  'an optional numeric field containing only whitespace is treated as empty'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'slider', required: true }, ' \t '),
  '请填写此项',
  'whitespace-only sliders must not pass required validation through implicit zero bounds'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'select', required: true }, '   '),
  '请填写此项',
  'whitespace-only single-choice values must be treated as empty'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'date', required: true }, '   '),
  '请填写此项',
  'whitespace-only date values must be treated as empty'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'checkbox', required: true }, ['   ']),
  '请填写此项',
  'an array containing only whitespace passes no required selection'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'daterange', required: true }, ['   ', '   ']),
  '请填写此项',
  'range endpoints containing only whitespace mean no range was entered'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'daterange', required: true }, ['2025-01-01', '   ']),
  '请完整填写范围',
  'a real start date with a whitespace-only end is an incomplete range'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'number-range' }, ['   ', 5]),
  '请完整填写范围',
  'a numeric range with one whitespace-only endpoint is incomplete'
)
assert.equal(workflowFieldValidationMessage({ type: 'input', minLength: 2 }, 'a'), '至少输入 2 个字符')
assert.equal(workflowFieldValidationMessage({ type: 'input', maxLength: 2 }, 'abc'), '最多输入 2 个字符')
assert.equal(
  workflowFieldValidationMessage({ type: 'input', pattern: '^\\d+$', patternMessage: '仅数字' }, 'x'),
  '仅数字'
)
assert.equal(workflowFieldValidationMessage({ type: 'input', pattern: '^\\d+$' }, '123'), '')
assert.equal(workflowFieldValidationMessage({ type: 'input', pattern: '[' }, 'x'), '校验正则表达式无效')
assert.equal(workflowFieldValidationMessage({ type: 'autocomplete', minLength: 2 }, 'a'), '至少输入 2 个字符')
assert.equal(workflowFieldValidationMessage({ type: 'autocomplete', pattern: '^\\d+$' }, '123'), '')
assert.equal(workflowFieldValidationMessage({ type: 'timerange', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'datetimerange', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'number', min: 1, max: 3 }, 0), '不能小于 1')
assert.equal(workflowFieldValidationMessage({ type: 'number', min: 1, max: 3 }, 4), '不能大于 3')
assert.equal(workflowFieldValidationMessage({ type: 'number', required: true }, 0), '')
assert.equal(
  workflowFieldValidationMessage({ type: 'number', min: '', max: '' }, -1),
  '',
  'empty numeric bounds must behave as absent, not as zero'
)
assert.equal(workflowFieldValidationMessage({ type: 'number', min: 'not-a-number' }, -1), '')
assert.equal(workflowFieldValidationMessage({ type: 'number', min: 0 }, -1), '不能小于 0')
assert.equal(workflowFieldValidationMessage({ type: 'slider', min: 0, max: 20 }, 30), '不能大于 20')
assert.equal(workflowFieldValidationMessage({ type: 'slider', min: 5, max: 20 }, 4), '不能小于 5')
assert.equal(workflowFieldValidationMessage({ type: 'progress', min: 20, max: 80 }, 150), '不能大于 80',
  'progress validation must enforce the configured maximum')
assert.equal(workflowFieldValidationMessage({ type: 'progress', min: 20, max: 80 }, 10), '不能小于 20',
  'progress validation must enforce the configured minimum')
assert.equal(workflowFieldValidationMessage({ type: 'progress', min: 20, max: 80 }, 50), '')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange', min: 0, max: 20 }, [0, 30]), '不能大于 20')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange', min: 0, max: 20 }, [30, 10]), '起始值不能大于结束值')
assert.equal(workflowFieldValidationMessage({ type: 'amount' }, -1), '不能小于 0')
assert.equal(workflowFieldValidationMessage({ type: 'percent' }, -1), '不能小于 0')
assert.equal(workflowFieldValidationMessage({ type: 'percent' }, 100), '')
assert.equal(workflowFieldValidationMessage({ type: 'percent' }, 101), '不能大于 100')
assert.equal(workflowFieldValidationMessage({ type: 'progress' }, 101), '不能大于 100')
assert.equal(workflowFieldValidationMessage({ type: 'slider' }, -1), '不能小于 0')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange' }, [-1, 50]), '不能小于 0')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange' }, [0, 101]), '不能大于 100')
assert.equal(workflowFieldValidationMessage({ type: 'slider', max: 120 }, 101), '',
  'an explicit max must override the implicit slider bound')
assert.equal(workflowFieldValidationMessage({ type: 'percent', max: 'not-a-number' }, 101), '',
  'an invalid explicit bound must not fall back to the implicit default')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange', required: true }, [10, '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange', min: 0, max: 20 }, [5, 15]), '')
assert.equal(workflowFieldValidationMessage({ type: 'rate', max: 3 }, 4), '不能大于 3')
assert.equal(workflowFieldValidationMessage({ type: 'rate', max: 3 }, 3), '')
assert.equal(workflowFieldValidationMessage({ type: 'rate' }, 5), '')
assert.equal(workflowFieldValidationMessage({ type: 'rate' }, 5.5), '不能大于 5',
  'a rate without an explicit max must still obey Element Plus’ five-star default')
assert.equal(workflowFieldValidationMessage({ type: 'switch', required: true }, false), '请填写此项',
  'a required switch must be turned on')
assert.equal(workflowFieldValidationMessage({ type: 'switch', required: true }, true), '')
assert.equal(workflowFieldValidationMessage({ type: 'switch' }, false), '')
assert.equal(workflowFieldValidationMessage({ type: 'select', required: true }, ''), '请填写此项')
assert.equal(
  workflowFieldValidationMessage({ type: 'rate', required: true, max: 5 }, 0),
  '请填写此项',
  'a zero-star rating is still unselected and must not satisfy a required rating field'
)
assert.equal(workflowFieldValidationMessage({ type: 'rate', required: true, max: 5 }, 0.5), '')
assert.equal(
  workflowFieldValidationMessage({ type: 'rate', required: false, max: 5 }, 0),
  '',
  'an optional rating may still be left unselected'
)
assert.equal(
  workflowFieldValidationMessage({ type: 'input', required: true, disabled: true }, ''),
  '',
  'disabled fields cannot block validation because they cannot be edited'
)
assert.equal(workflowFieldOptionError({ type: 'select', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'transfer', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'tags', options: [] }), '')
assert.equal(workflowFieldOptionError({ type: 'autocomplete', options: [] }), '')
assert.equal(workflowFieldOptionError({ type: 'radio', options: [{ label: '', value: 'a' }] }), '第 1 个选项缺少显示名称')
assert.equal(workflowFieldOptionError({ type: 'checkbox', options: [{ label: '甲', value: ' ' }] }), '第 1 个选项缺少值')
assert.equal(
  workflowFieldOptionError({ type: 'select', options: [{ label: '甲', value: 'a' }, { label: '乙', value: ' a ' }] }),
  '选项值“a”重复'
)
assert.equal(
  workflowFieldOptionError({ type: 'select', options: [{ label: '同意', value: 'yes' }, { label: ' 同意 ', value: 'no' }] }),
  '选项显示名称“同意”重复',
  'duplicate Option labels are indistinguishable after trimming'
)
assert.equal(workflowFieldOptionError({ type: 'select', options: [{ label: '甲', value: 'a' }] }), '')
assert.equal(workflowFieldOptionError({ type: 'input', options: [] }), '')
assert.equal(
  workflowFieldOptionError({ type: 'select', options: [], disabled: true }),
  '至少添加一个选项',
  'disabled fields still need valid saved option configuration'
)
assert.equal(
  workflowFieldOptionError({ type: 'radio', disabled: true, options: [{ label: '', value: 'a' }] }),
  '第 1 个选项缺少显示名称'
)
const optionWithGap = {
  type: 'select',
  options: [
    { label: '选项 1', value: 'option_1' },
    { label: '选项 2', value: 'option_2' },
    { label: '选项 4', value: 'option_4' },
  ],
}
assert.deepEqual(nextWorkflowFieldOption(optionWithGap), { label: '选项 5', value: 'option_5' })
assert.deepEqual(nextWorkflowFieldOption({ type: 'select', options: [] }), { label: '选项 1', value: 'option_1' })
assert.deepEqual(nextWorkflowFieldOption({ type: 'table', options: [
  { label: '列 1', value: 'col_1' },
  { label: '列 2', value: 'col_2' },
  { label: '列 4', value: 'col_4' },
] }), { label: '列 5', value: 'col_5' })
assert.deepEqual(nextWorkflowFieldOption({ type: 'select', options: [{ label: '选项 2', value: 'custom' }] }),
  { label: '选项 3', value: 'option_3' })
const afterAdd = nextWorkflowFieldOption(optionWithGap)
optionWithGap.options.push(afterAdd)
assert.equal(workflowFieldOptionError(optionWithGap), '')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'select' }, 'option_1', 'option_1'), '',
  'removing the selected single choice must clear its stale value')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'select' }, 'option_2', 'option_1'), 'option_2',
  'removing a different option must retain the current selection')
const multiValue = ['option_1', 'option_2']
const prunedMulti = clearRemovedWorkflowFieldOptionValue({ type: 'checkbox' }, multiValue, 'option_1')
assert.deepEqual(prunedMulti, ['option_2'], 'removing a multi-choice option must filter out its value')
assert.deepEqual(multiValue, ['option_1', 'option_2'], 'option value cleanup must not mutate the existing array')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'checkbox' }, multiValue, 'missing'), multiValue,
  'unchanged multi-choice values should keep their original array reference')
const rowValue = [{ item: 'A', quantity: 2 }, { item: 'B', quantity: 3 }]
const prunedRows = clearRemovedWorkflowFieldOptionValue({ type: 'table' }, rowValue, 'item')
assert.deepEqual(prunedRows, [{ quantity: 2 }, { quantity: 3 }],
  'removing a table column must remove that key from every row')
assert.deepEqual(rowValue, [{ item: 'A', quantity: 2 }, { item: 'B', quantity: 3 }],
  'table row cleanup must return fresh rows without mutating designer values')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'table' }, rowValue, 'unknown'), rowValue,
  'no-op table cleanup should retain its array reference')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'tags' }, ['option_1'], 'option_1').length, 1,
  'free-text suggestion fields must keep user-entered tag values')
assert.equal(clearRemovedWorkflowFieldOptionValue({ type: 'autocomplete' }, 'typed text', 'option_1'), 'typed text',
  'free-text autocomplete values must not be cleared with an option')
assert.equal(renameWorkflowFieldOptionValue({ type: 'select' }, 'option_1', 'option_1', 'renamed'), 'renamed',
  'renaming the selected single option must migrate its canvas value')
assert.equal(renameWorkflowFieldOptionValue({ type: 'select' }, 'option_2', 'option_1', 'renamed'), 'option_2',
  'renaming a different single option must retain the current selection')
const renamedMultiValue = ['option_1', 'option_2']
assert.deepEqual(renameWorkflowFieldOptionValue({ type: 'checkbox' }, renamedMultiValue, 'option_1', 'renamed'),
  ['renamed', 'option_2'], 'renaming an option must migrate all matching multi-choice values')
assert.deepEqual(renamedMultiValue, ['option_1', 'option_2'],
  'option rename migration must not mutate the existing multi-choice array')
assert.equal(renameWorkflowFieldOptionValue({ type: 'checkbox' }, renamedMultiValue, 'missing', 'renamed'),
  renamedMultiValue, 'unrelated multi-choice selections should retain their array reference')
const renamedRows = renameWorkflowFieldOptionValue({ type: 'table' }, rowValue, 'item', 'title')
assert.deepEqual(renamedRows, [{ quantity: 2, title: 'A' }, { quantity: 3, title: 'B' }],
  'renaming a table column must replace that property name in every row')
assert.deepEqual(rowValue, [{ item: 'A', quantity: 2 }, { item: 'B', quantity: 3 }],
  'table rename migration must return fresh rows without mutating designer values')
assert.equal(renameWorkflowFieldOptionValue({ type: 'table' }, rowValue, 'missing', 'title'),
  rowValue, 'unrelated table rows should retain their array reference')
assert.equal(renameWorkflowFieldOptionValue({ type: 'autocomplete' }, 'typed text', 'option_1', 'renamed'),
  'typed text', 'free-text values must not be rewritten when an option value is edited')
for (const type of ['select-v2', 'radio', 'radio-button', 'segmented', 'radio-card', 'radio-table']) {
  assert.equal(clearRemovedWorkflowFieldOptionValue({ type }, 'option_1', 'option_1'), '',
    `${type} must clear a deleted selected option`)
}
for (const type of ['multiselect', 'checkbox-button', 'checkbox-card', 'checkbox-table', 'transfer']) {
  assert.deepEqual(clearRemovedWorkflowFieldOptionValue({ type }, ['option_1', 'option_2'], 'option_1'),
    ['option_2'], `${type} must drop a deleted selected option`)
}
const treeNodes = [
  { label: '浙江', value: 'zj', children: [{ label: '杭州', value: 'hz' }, { label: '宁波', value: 'nb' }] },
  { label: '江苏', value: 'js' }
]
assert.equal(pruneRemovedWorkflowTreeValue({ type: 'tree', options: treeNodes }, 'removed'), '',
  'a removed single tree node must clear the stale selection')
assert.equal(pruneRemovedWorkflowTreeValue({ type: 'tree', options: treeNodes }, 'zj'), 'zj',
  'check-strictly single tree accepts any still-present node')
assert.deepEqual(pruneRemovedWorkflowTreeValue({ type: 'tree-multi', options: treeNodes }, ['hz', 'removed']),
  ['hz'], 'removed tree-multi values must be filtered out')
assert.deepEqual(pruneRemovedWorkflowTreeValue({ type: 'tree-check', options: treeNodes }, ['zj', 'gone']),
  ['zj'], 'removed tree-check values must be filtered out')
assert.deepEqual(pruneRemovedWorkflowTreeValue({ type: 'cascader', options: treeNodes }, ['zj', 'hz']),
  ['zj', 'hz'], 'an existing cascader path must be retained')
assert.deepEqual(pruneRemovedWorkflowTreeValue({ type: 'cascader', options: treeNodes }, ['zj', 'gone']), [],
  'a removed leaf in a cascader path must clear the path')
assert.deepEqual(pruneRemovedWorkflowTreeValue({ type: 'cascader-multi', options: treeNodes }, ['hz', 'js', 'gone']),
  ['hz', 'js'], 'cascader-multi must keep present leaf values only')
const unchangedTreeValue = ['hz']
assert.equal(pruneRemovedWorkflowTreeValue({ type: 'tree-multi', options: treeNodes }, unchangedTreeValue),
  unchangedTreeValue, 'unchanged tree values should retain their array reference')
assert.equal(pruneRemovedWorkflowTreeValue({ type: 'select', options: treeNodes }, 'gone'), 'gone',
  'the tree pruner must not affect non-tree option fields')
assert.equal(workflowFieldConstraintError({ type: 'input', minLength: 3, maxLength: 2 }), '最小长度不能大于最大长度')
assert.equal(workflowFieldConstraintError({ type: 'textarea', minLength: 0, maxLength: 2 }), '')
assert.equal(workflowFieldConstraintError({ type: 'input', minLength: 'oops' }), '最小长度需为非负整数')
assert.equal(workflowFieldConstraintError({ type: 'input', maxLength: -1 }), '最大长度需为非负整数')
assert.equal(workflowFieldConstraintError({ type: 'input', minLength: 1.5 }), '最小长度需为非负整数')
assert.equal(workflowFieldConstraintError({ type: 'input', minLength: '2', maxLength: '10' }), '')
assert.equal(workflowFieldConstraintError({ type: 'input', minLength: '', maxLength: null }), '')
assert.equal(workflowFieldConstraintError({ type: 'input', pattern: '[' }), '校验正则表达式无效')
assert.equal(workflowFieldConstraintError({ type: 'autocomplete', pattern: '^\\d+$' }), '')
assert.equal(workflowFieldConstraintError({ type: 'number', min: 10, max: 5 }), '最小值不能大于最大值')
assert.equal(workflowFieldConstraintError({ type: 'slider', min: 90, max: 20 }), '最小值不能大于最大值')
assert.equal(workflowFieldConstraintError({ type: 'number', min: 1, max: 3 }), '')
for (const type of ['number', 'slider', 'sliderrange', 'amount', 'percent', 'progress', 'number-range']) {
  assert.equal(workflowFieldConstraintError({ type, min: 'oops' }), '最小值需为数字',
    `${type} must reject a non-numeric minimum`)
  assert.equal(workflowFieldConstraintError({ type, max: 'oops' }), '最大值需为数字',
    `${type} must reject a non-numeric maximum`)
  assert.equal(workflowFieldConstraintError({ type, min: '20', max: '80' }), '',
    `${type} must accept numeric string bounds`)
  assert.equal(workflowFieldConstraintError({ type, min: '', max: null }), '',
    `${type} must still treat empty bounds as unset`)
  assert.equal(workflowFieldConstraintError({ type, step: 0 }), '步长需为大于 0 的数字',
    `${type} must reject a zero step`)
  assert.equal(workflowFieldConstraintError({ type, step: -1 }), '步长需为大于 0 的数字',
    `${type} must reject a negative step`)
  assert.equal(workflowFieldConstraintError({ type, step: 'oops' }), '步长需为大于 0 的数字',
    `${type} must reject a non-numeric step`)
  assert.equal(workflowFieldConstraintError({ type, step: '0.5' }), '',
    `${type} must accept a positive numeric string step`)
  assert.equal(workflowFieldConstraintError({ type, step: '' }), '',
    `${type} must treat an empty step as unset`)
}
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 0 }), '最高分需为 1 到 10 的整数')
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 11 }), '最高分需为 1 到 10 的整数')
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 5.5 }), '最高分需为 1 到 10 的整数')
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 'nope' }), '最高分需为 1 到 10 的整数')
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 1 }), '')
assert.equal(workflowFieldConstraintError({ type: 'rate', max: 10 }), '')
assert.equal(workflowFieldConstraintError({ type: 'rate' }), '', 'a missing max keeps the implicit five-star default')
for (const type of ['time-select', 'time-select-range']) {
  assert.equal(workflowFieldConstraintError({ type }), '', `${type} must allow its default time window`)
  assert.equal(workflowFieldConstraintError({ type, start: '8:30', end: '17:45', step: '00:15' }), '',
    `${type} must accept unpadded valid hours and a normal time step`)
  assert.equal(workflowFieldConstraintError({ type, start: '25:00' }), '开始时间需为有效的 HH:mm 时间',
    `${type} must reject an out-of-range start`)
  assert.equal(workflowFieldConstraintError({ type, end: '20:60' }), '结束时间需为有效的 HH:mm 时间',
    `${type} must reject an out-of-range end`)
  assert.equal(workflowFieldConstraintError({ type, start: '20:00', end: '08:00' }), '开始时间不能晚于结束时间',
    `${type} must reject an inverted time window`)
  assert.equal(workflowFieldConstraintError({ type, step: '00:00' }), '步长需为有效的 HH:mm 时间',
    `${type} must reject a zero-length time step`)
  assert.equal(workflowFieldConstraintError({ type, step: 'oops' }), '步长需为有效的 HH:mm 时间',
    `${type} must reject a malformed time step`)
}
assert.equal(
  workflowFieldConstraintError({ type: 'input', required: true, disabled: true, pattern: '[' }),
  '校验正则表达式无效',
  'disabled fields still need valid saved constraint configuration'
)

const dynamicFields = normalizeWorkflowFormFields([
  { name: 'name', type: 'input', required: true, minLength: 2 },
  { name: 'count', type: 'number', min: 1, max: 3 },
  { name: 'heading', type: 'heading' }
])
const dynamicRules = buildWorkflowFormRules(dynamicFields)
assert.equal(dynamicRules.name.length, 1)
assert.equal(dynamicRules.name[0].required, true)
assert.equal(typeof dynamicRules.name[0].validator, 'function')
let ruleError = ''
dynamicRules.name[0].validator({}, '', error => { ruleError = error?.message || '' })
assert.equal(ruleError, '请填写此项')
let rulePassed = false
dynamicRules.name[0].validator({}, '王小明', error => { rulePassed = !error })
assert.equal(rulePassed, true)
let countPassed = false
dynamicRules.count[0].validator({}, 2, error => { countPassed = !error })
assert.equal(countPassed, true)
assert.equal(dynamicRules.heading, undefined)

const disabledFields = normalizeWorkflowFormFields([
  { name: 'locked', type: 'input', required: true, disabled: true },
  { name: 'editable', type: 'input', required: true }
])
assert.equal(disabledFields[0].required, false, 'disabled field should not stay required after normalization')
assert.equal(disabledFields[1].required, true)
const disabledRules = buildWorkflowFormRules(disabledFields)
assert.equal(disabledRules.locked, undefined, 'disabled field must not build a blocking rule')
assert.ok(disabledRules.editable, 'enabled required field still builds a rule')
const invalidOptionRules = buildWorkflowFormRules([
  normalizeWorkflowFormFields([{ name: 'choice', type: 'select', options: [] }])[0]
])
let optionRuleError = ''
invalidOptionRules.choice[0].validator({}, '', error => { optionRuleError = error?.message || '' })
assert.equal(optionRuleError, '至少添加一个选项')
const invalidConstraintRules = buildWorkflowFormRules([
  normalizeWorkflowFormFields([{ name: 'count', type: 'number', min: 10, max: 5 }])[0]
])
let constraintRuleError = ''
invalidConstraintRules.count[0].validator({}, 7, error => { constraintRuleError = error?.message || '' })
assert.equal(constraintRuleError, '最小值不能大于最大值')
const invalidNumericBoundsRules = buildWorkflowFormRules([
  normalizeWorkflowFormFields([{ name: 'badCount', type: 'number', min: 'oops' }])[0]
])
let invalidNumericBoundsRuleError = ''
invalidNumericBoundsRules.badCount[0].validator({}, 7, error => { invalidNumericBoundsRuleError = error?.message || '' })
assert.equal(invalidNumericBoundsRuleError, '最小值需为数字')
const invalidStepRules = buildWorkflowFormRules([
  normalizeWorkflowFormFields([{ name: 'badStep', type: 'number', step: 0 }])[0]
])
let invalidStepRuleError = ''
invalidStepRules.badStep[0].validator({}, 7, error => { invalidStepRuleError = error?.message || '' })
assert.equal(invalidStepRuleError, '步长需为大于 0 的数字')

for (const type of ['number', 'amount', 'percent', 'slider', 'progress', 'rate']) {
  assert.equal(workflowFieldValidationMessage({ type, required: true }, 'abc'), '请输入有效数字', `${type} must reject non-numeric values`)
  assert.equal(workflowFieldValidationMessage({ type, required: true }, Number.NaN), '请输入有效数字', `${type} must reject NaN`)
}
assert.equal(workflowFieldValidationMessage({ type: 'number-range' }, ['abc', 5]), '请输入有效数字')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange' }, [5, 'abc']), '请输入有效数字')

const invalidRateRules = buildWorkflowFormRules([
  normalizeWorkflowFormFields([{ name: 'starsBad', type: 'rate', max: 21 }])[0]
])
let rateRuleError = ''
invalidRateRules.starsBad[0].validator({}, 1, error => { rateRuleError = error?.message || '' })
assert.equal(rateRuleError, '最高分需为 1 到 10 的整数')

const invalidNumericValueRules = buildWorkflowFormRules(normalizeWorkflowFormFields([
  { name: 'invalidNumber', type: 'number', required: true },
  { name: 'invalidRange', type: 'number-range', required: true }
]))
let invalidNumericValueError = ''
invalidNumericValueRules.invalidNumber[0].validator({}, 'abc', error => {
  invalidNumericValueError = error?.message || ''
})
assert.equal(invalidNumericValueError, '请输入有效数字')
invalidNumericValueRules.invalidRange[0].validator({}, ['abc', 5], error => {
  invalidNumericValueError = error?.message || ''
})
assert.equal(invalidNumericValueError, '请输入有效数字')

const boundedRules = buildWorkflowFormRules(normalizeWorkflowFormFields([
  { name: 'sliderScore', type: 'slider', min: 0, max: 20 },
  { name: 'stars', type: 'rate', max: 3 },
  { name: 'band', type: 'sliderrange', min: 0, max: 20 }
]))
let boundedRuleError = ''
boundedRules.sliderScore[0].validator({}, 30, error => { boundedRuleError = error?.message || '' })
assert.equal(boundedRuleError, '不能大于 20')
boundedRules.stars[0].validator({}, 4, error => { boundedRuleError = error?.message || '' })
assert.equal(boundedRuleError, '不能大于 3')
boundedRules.band[0].validator({}, [0, 21], error => { boundedRuleError = error?.message || '' })
assert.equal(boundedRuleError, '不能大于 20')
let boundedRulePassed = false
boundedRules.sliderScore[0].validator({}, 20, error => { boundedRulePassed = !error })
assert.equal(boundedRulePassed, true)

const newWidgets = normalizeWorkflowFormFields([
  { name: 'suggestion', type: 'autocomplete', label: '建议' },
  { name: 'month', type: 'month', label: '月份' },
  { name: 'timeWindow', type: 'timerange', label: '时间范围' },
  { name: 'dateTimeWindow', type: 'datetimerange', label: '日期时间范围' },
  { type: 'steps', steps: [{ title: '第一步', description: '填写资料' }] },
  { name: 'percent', type: 'progress', label: '进度' }
])
assert.equal(newWidgets.length, 6)
assert.equal(newWidgets[0].type, 'autocomplete')
assert.equal(newWidgets[4].type, 'steps')
assert.deepEqual(defaultWorkflowFieldValue(newWidgets[2]), [])
assert.deepEqual(defaultWorkflowFieldValue(newWidgets[3]), [])
assert.equal(defaultWorkflowFieldValue(newWidgets[5]), 0)
assert.equal(buildWorkflowFormRules(newWidgets).steps, undefined)

const moreWidgets = normalizeWorkflowFormFields([
  { name: 'password', type: 'password', label: '密码' },
  { name: 'interests', type: 'multiselect', label: '兴趣', options: [{ label: '甲', value: 'a' }] },
  { name: 'year', type: 'year', label: '年份' },
  { name: 'monthWindow', type: 'monthrange', label: '月份范围', endPlaceholder: '结束月份' },
  { name: 'speed', type: 'segmented', label: '速度', options: [{ label: '慢', value: 'slow' }] },
  { name: 'budget', type: 'sliderrange', label: '预算', min: 10, max: 20 }
])
assert.equal(moreWidgets.length, 6)
assert.equal(moreWidgets[0].type, 'password')
assert.equal(moreWidgets[1].options[0].value, 'a')
assert.equal(moreWidgets[3].endPlaceholder, '结束月份')
assert.equal(moreWidgets[4].options[0].label, '慢')
assert.deepEqual(defaultWorkflowFieldValue(moreWidgets[1]), [])
assert.deepEqual(defaultWorkflowFieldValue(moreWidgets[3]), [])
assert.deepEqual(defaultWorkflowFieldValue(moreWidgets[5]), [10, 20])
assert.equal(workflowFieldValidationMessage({ type: 'password', required: true }, '   '), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'password', minLength: 4 }, 'abc'), '至少输入 4 个字符')
assert.equal(workflowFieldValidationMessage({ type: 'multiselect', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'monthrange', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'segmented', required: true }, ''), '请填写此项')
assert.equal(workflowFieldOptionError({ type: 'multiselect', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'segmented', options: [] }), '至少添加一个选项')
assert.equal(
  workflowFieldOptionError({ type: 'segmented', options: [{ label: '甲', value: 'a' }, { label: '乙', value: ' a ' }] }),
  '选项值“a”重复'
)
assert.equal(workflowFieldConstraintError({ type: 'sliderrange', min: 10, max: 5 }), '最小值不能大于最大值')

const fiftyOneWidgets = normalizeWorkflowFormFields([
  { name: 'email', type: 'email', label: '邮箱', required: true },
  { name: 'url', type: 'url', label: '网址' },
  { name: 'tel', type: 'tel', label: '电话' },
  { name: 'search', type: 'search', label: '搜索' },
  { name: 'radioButtons', type: 'radio-button', label: '按钮单选', options: [{ label: '甲', value: 'a' }] },
  { name: 'checkboxButtons', type: 'checkbox-button', label: '按钮多选', options: [{ label: '甲', value: 'a' }] },
  { name: 'nodes', type: 'tree-multi', label: '多选节点', options: [{ label: '根', value: 'root' }] },
  { name: 'cities', type: 'cascader-multi', label: '多选城市', options: [{ label: '浙江', value: 'zj' }] },
  { name: 'labels', type: 'input-tag', label: '标签' },
  { name: 'week', type: 'week', label: '周' },
  { name: 'years', type: 'yearrange', label: '年份范围', endPlaceholder: '结束年份' },
  { name: 'meeting', type: 'time-select', label: '会议时间' },
  { name: 'amount', type: 'amount', label: '金额', min: 0, max: 1000 },
  { name: 'percent', type: 'percent', label: '百分比' },
  { name: 'dates', type: 'dates', label: '多日期' },
  { name: 'selectV2', type: 'select-v2', label: '虚拟下拉', options: [{ label: '甲', value: 'a' }] }
])
assert.equal(fiftyOneWidgets.length, 16)
assert.equal(workflowFieldValidationMessage({ type: 'email' }, 'not-an-email'), '请输入有效的邮箱地址')
assert.equal(workflowFieldValidationMessage({ type: 'url' }, 'example.com'), '请输入以 http:// 或 https:// 开头的有效网址')
assert.equal(workflowFieldValidationMessage({ type: 'tel', required: true }, '  '), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'search', required: true }, ''), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'email' }, 'qa@example.com'), '')
assert.equal(workflowFieldValidationMessage({ type: 'url' }, 'https://example.com/a'), '')
assert.equal(workflowFieldOptionError({ type: 'radio-button', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'checkbox-button', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'select-v2', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldConstraintError({ type: 'amount', min: 1000, max: 10 }), '最小值不能大于最大值')
assert.equal(workflowFieldValidationMessage({ type: 'amount', min: 100 }, 50), '不能小于 100')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox-button', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'yearrange', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'input-tag', required: true }, []), '请填写此项')

const fiftyNineWidgets = normalizeWorkflowFormFields([
  { name: 'mention', type: 'mention', label: '提及', required: true },
  { name: 'countRange', type: 'number-range', label: '数量范围', min: 0, max: 100 },
  { name: 'timeWindow', type: 'time-select-range', label: '时段' },
  { name: 'cardChoice', type: 'radio-card', label: '卡片单选', options: [{ label: '甲', value: 'a' }] },
  { name: 'cardChoices', type: 'checkbox-card', label: '卡片多选', options: [{ label: '甲', value: 'a' }] },
  { name: 'checkedNodes', type: 'tree-check', label: '树形复选', options: [{ label: '根', value: 'root' }] },
  { name: 'signature', type: 'signature', label: '签名' },
  { name: 'picture', type: 'image', label: '图片', accept: 'image/png' }
])
assert.equal(fiftyNineWidgets.length, 8)
assert.equal(fiftyNineWidgets[0].type, 'mention')
assert.equal(fiftyNineWidgets[5].options[0].label, '根')
assert.equal(fiftyNineWidgets[7].accept, 'image/png')
assert.deepEqual(defaultWorkflowFieldValue(fiftyNineWidgets[1]), [])
assert.deepEqual(defaultWorkflowFieldValue(fiftyNineWidgets[2]), [])
assert.deepEqual(defaultWorkflowFieldValue(fiftyNineWidgets[4]), [])
assert.deepEqual(defaultWorkflowFieldValue(fiftyNineWidgets[5]), [])
assert.equal(defaultWorkflowFieldValue(fiftyNineWidgets[6]), undefined)
assert.equal(workflowFieldValidationMessage({ type: 'mention', required: true }, '   '), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'mention', minLength: 2 }, 'a'), '至少输入 2 个字符')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', required: true }, [3, '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'number-range' }, [3, '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'number-range' }, ['', '']), '')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', required: true }, ['', '']), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'number-range' }, [5, 3]), '起始值不能大于结束值')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', min: 10, max: 20 }, [5, 15]), '不能小于 10')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', min: 10, max: 20 }, [12, 25]), '不能大于 20')
assert.equal(workflowFieldValidationMessage({ type: 'number-range', min: 10, max: 20 }, [12, 18]), '')
assert.equal(workflowFieldValidationMessage({ type: 'time-select-range', required: true }, ['10:00', '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'time-select-range' }, ['10:00', '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'time-select-range' }, ['', '']), '')
assert.equal(workflowFieldValidationMessage({ type: 'time-select-range' }, ['10:00', '09:00']), '结束时间不能早于开始时间')
assert.equal(workflowFieldValidationMessage({ type: 'time-select-range' }, ['09:00', '10:00']), '')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange' }, [10, '']), '请完整填写范围')
assert.equal(workflowFieldValidationMessage({ type: 'sliderrange' }, ['', '']), '')
for (const type of ['daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange']) {
  assert.equal(workflowFieldValidationMessage({ type, required: true }, []), '请填写此项')
  assert.equal(workflowFieldValidationMessage({ type, required: true }, ['2025-01-01', '']), '请完整填写范围')
  assert.equal(workflowFieldValidationMessage({ type }, ['2025-01-01', '']), '请完整填写范围')
  assert.equal(workflowFieldValidationMessage({ type }, ['', '']), '')
  assert.equal(workflowFieldValidationMessage({ type, required: true }, ['', '']), '请填写此项')
}
for (const type of ['timerange', 'datetimerange']) {
  assert.equal(workflowFieldValidationMessage({ type }, ['2025-01-02 10:00:00', '2025-01-01 10:00:00']), '结束时间不能早于开始时间')
}
for (const type of ['daterange', 'monthrange', 'yearrange']) {
  assert.equal(workflowFieldValidationMessage({ type }, ['2025-02-01', '2025-01-01']), '结束日期不能早于开始日期')
}
assert.equal(workflowFieldValidationMessage({ type: 'daterange' }, ['2025-01-01', '2025-01-02']), '')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox-card', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'tree-check', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'signature', required: true }, ''), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'image', required: true }, ''), '请填写此项')
assert.equal(workflowFieldOptionError({ type: 'radio-card', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'checkbox-card', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'mention', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldConstraintError({ type: 'number-range', min: 100, max: 10 }), '最小值不能大于最大值')

const tableField = normalizeWorkflowFormFields([
  {
    name: 'rows',
    type: 'table',
    label: '明细表',
    options: [{ label: '项目', value: 'item' }, { label: '数量', value: 'quantity' }]
  }
])[0]
assert.equal(tableField.type, 'table')
assert.equal(tableField.options.length, 2)
assert.deepEqual(defaultWorkflowFieldValue(tableField), [])
assert.equal(workflowFieldOptionError({ type: 'table', options: [] }), '至少添加一列')
assert.equal(workflowFieldOptionError({ type: 'table', options: [{ label: '', value: 'a' }] }), '第 1 列缺少列标题')
assert.equal(workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: '' }] }), '第 1 列缺少列 Key')
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: 'x' }, { label: 'B', value: 'x' }] }),
  '列 Key“x”重复'
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: '金额', value: 'tax' }, { label: '金额', value: 'total' }] }),
  '列标题“金额”重复',
  'duplicate column titles make table columns indistinguishable'
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: 'a' }, { label: 'B', value: 'b' }] }),
  ''
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: 'bad-key' }] }),
  '第 1 列 Key 需以字母或下划线开头，只能包含字母、数字和下划线'
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: ' item ' }] }),
  '第 1 列 Key 不能包含首尾空格'
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: '__proto__' }] }),
  '第 1 列 Key “__proto__” 是保留名称，请更换'
)
assert.equal(
  workflowFieldOptionError({ type: 'table', options: [{ label: 'A', value: 'normal_1' }] }),
  ''
)
assert.equal(workflowFieldValidationMessage({ type: 'table', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'table', required: true }, [{ a: '   ', b: '' }]), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'table', required: true }, [null, { a: 'x' }]), '')
assert.equal(workflowFieldValidationMessage({ type: 'table' }, []), '')
assert.equal(workflowFieldValidationMessage({ type: 'paged-table', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'table', required: true }, [{ a: 'x' }]), '')
assert.deepEqual(defaultWorkflowFieldValue({ type: 'paged-table' }), [])
assert.equal(workflowFieldOptionError({ type: 'paged-table', options: [] }), '至少添加一列')
assert.equal(normalizeWorkflowTablePageSize('5'), 5)
assert.equal(normalizeWorkflowTablePageSize(5), 5)
assert.equal(normalizeWorkflowTablePageSize(0), 3)
assert.equal(normalizeWorkflowTablePageSize(21), 3)
assert.equal(normalizeWorkflowTablePageSize('2.5'), 3)
assert.equal(normalizeWorkflowTablePageSize(undefined), 3)
const pagedTableField = normalizeWorkflowFormFields([
  { name: 'pagedRows', type: 'paged-table', label: '分页明细', pageSize: '5' }
])[0]
assert.equal(pagedTableField.type, 'paged-table')
assert.equal(pagedTableField.pageSize, 5)
assert.deepEqual(defaultWorkflowFieldValue(pagedTableField), [])
assert.equal(workflowFieldConstraintError({ type: 'paged-table', pageSize: 0 }), '每页行数需为 1 到 20 的整数')
assert.equal(workflowFieldConstraintError({ type: 'paged-table', pageSize: 21 }), '每页行数需为 1 到 20 的整数')
assert.equal(workflowFieldConstraintError({ type: 'paged-table', pageSize: 'abc' }), '每页行数需为 1 到 20 的整数')
assert.equal(workflowFieldConstraintError({ type: 'paged-table', pageSize: 1 }), '')
assert.equal(workflowFieldConstraintError({ type: 'paged-table', pageSize: 20 }), '')

assert.deepEqual(defaultWorkflowFieldValue({ type: 'checkbox-table' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'summary-table' }), [])
assert.deepEqual(defaultWorkflowFieldValue({ type: 'indexed-table' }), [])
assert.equal(defaultWorkflowFieldValue({ type: 'radio-table' }), undefined)
assert.equal(workflowFieldOptionError({ type: 'radio-table', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'checkbox-table', options: [] }), '至少添加一个选项')
assert.equal(workflowFieldOptionError({ type: 'summary-table', options: [] }), '至少添加一列')
assert.equal(workflowFieldOptionError({ type: 'indexed-table', options: [] }), '至少添加一列')
assert.equal(workflowFieldValidationMessage({ type: 'radio-table', required: true }, ''), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'radio-table' }, 'option_a'), '')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox-table', required: true }, []), '请填写此项')
assert.equal(workflowFieldValidationMessage({ type: 'checkbox-table' }, ['option_a']), '')
assert.equal(workflowFieldValidationMessage({ type: 'summary-table', required: true }, [{ a: 'x' }]), '')
assert.equal(workflowFieldValidationMessage({ type: 'indexed-table', required: true }, []), '请填写此项')

assert.equal(workflowFieldValidationMessage({ type: 'id-card' }, '11010519491231002X'), '')
assert.equal(workflowFieldValidationMessage({ type: 'id-card' }, '11010519491231002x'), '')
assert.equal(workflowFieldValidationMessage({ type: 'id-card' }, '110105194912310021'), '请输入有效的 18 位身份证号')
assert.equal(workflowFieldValidationMessage({ type: 'id-card' }, '1101051949123100'), '请输入有效的 18 位身份证号')
assert.equal(workflowFieldValidationMessage({ type: 'bank-card' }, '622202123456789012'), '')
assert.equal(workflowFieldValidationMessage({ type: 'bank-card' }, '4111 1111 1111 1111'), '')
assert.equal(workflowFieldValidationMessage({ type: 'bank-card' }, '6222021234567890123'), '请输入有效的银行卡号')
assert.equal(workflowFieldValidationMessage({ type: 'bank-card' }, 'not-a-card'), '请输入有效的银行卡号')
assert.equal(workflowFieldValidationMessage({ type: 'vehicle-plate' }, '京A12345'), '')
assert.equal(workflowFieldValidationMessage({ type: 'vehicle-plate' }, '沪AD12345'), '')
assert.equal(workflowFieldValidationMessage({ type: 'vehicle-plate' }, '京A1234'), '请输入有效的车牌号')
assert.equal(workflowFieldValidationMessage({ type: 'vehicle-plate' }, 'AB12345'), '请输入有效的车牌号')
assert.equal(workflowFieldValidationMessage({ type: 'postal-code' }, '100000'), '')
assert.equal(workflowFieldValidationMessage({ type: 'postal-code' }, '012345'), '请输入 6 位邮政编码')
assert.equal(workflowFieldValidationMessage({ type: 'postal-code' }, '12345'), '请输入 6 位邮政编码')
assert.equal(workflowFieldConstraintError({ type: 'id-card', minLength: 18, maxLength: 10 }), '最小长度不能大于最大长度')

const startSource = read('src/views/system/start-process/index.vue')
const taskSource = read('src/views/system/task/index.vue')
const fieldControlSource = read('src/views/tool/build/FieldControl.vue')

for (const [name, source] of [['start-process', startSource], ['task', taskSource]]) {
  assert.match(source, /import FieldControl from '@\/views\/tool\/build\/FieldControl\.vue'/, `${name} must use the shared FieldControl`)
  assert.match(source, /<FieldControl v-model="[^"]+\[field\.(name|prop)\][^"]*" :field="field"/, `${name} must bind the normalized field prop`)
  assert.ok(source.includes('normalizeWorkflowFormFields'), `${name} must use the shared schema normalizer`)
}

assert.ok(startSource.includes('res.data.formContent ?? res.data.formSchema'))
assert.ok(!startSource.includes('res.data.formSchema) {\n'))
assert.ok(startSource.includes('resetDynamicForm(fields)'))
assert.ok(startSource.includes('buildWorkflowFormRules(fields)'))

assert.ok(taskSource.includes('request.get(`/system/workflow/form/task/${encodeURIComponent(taskKey)}`)'))
assert.ok(!taskSource.includes('/system/workflow/form/task/\\${taskKey}'))
assert.ok(taskSource.includes('completeForm.formValues[field.prop] = defaultWorkflowFieldValue(field)'))
assert.ok(taskSource.includes('variables[field.prop] = completeForm.formValues[field.prop]'))
assert.ok(taskSource.includes('Array.isArray(pageData) ? pageData : (pageData?.records || [])'),
  'task list must accept the List shape returned by /system/workflow/task/todo')
assert.ok(taskSource.includes('const completeFormRef = ref(null)'))
assert.ok(taskSource.includes(':rules="completeFormRules"'))
assert.ok(taskSource.includes(':model="completeForm.formValues"'),
  'task field validation must bind the model that actually holds field values')
assert.ok(taskSource.includes('buildWorkflowFormRules(fields)'))
assert.ok(taskSource.includes('await completeFormRef.value.validate().catch(() => { valid = false })'))
assert.ok(taskSource.includes('const formLoading = ref(false)'))
assert.ok(taskSource.includes('const formLoadError = ref(\'\')'))
assert.ok(taskSource.includes('if (requestId !== formRequestId) return'))
assert.ok(taskSource.includes("formLoadError.value = '任务表单加载失败，请重试'"))
assert.ok(taskSource.includes(':disabled="formLoading || !!formLoadError"'))
assert.ok(taskSource.includes('<el-skeleton v-if="formLoading"'))
assert.ok(startSource.includes('const formLoadError = ref(\'\')'))
assert.ok(startSource.includes('if (requestId !== formRequestId) return'))
assert.ok(startSource.includes("formLoadError.value = '启动表单加载失败，请重试'"))
assert.ok(startSource.includes(':disabled="!!formLoadError"'))
assert.ok(!taskSource.includes("comp.type === 'radio'"), 'task template should no longer have its own widget switch')
assert.ok(fieldControlSource.includes("field.type === 'tree'"), 'shared FieldControl must render tree')
assert.ok(fieldControlSource.includes("field.type === 'tabs'"), 'shared FieldControl must render tabs')
assert.ok(
  fieldControlSource.includes(':name="tabPaneName(index)"') &&
  fieldControlSource.includes('function tabPaneName(index)') &&
  fieldControlSource.includes('useId') &&
  fieldControlSource.includes('const tabInstanceId = useId()') &&
  fieldControlSource.includes('${tabInstanceId}-${props.field.id || \'tabs\'}--${index}') &&
  fieldControlSource.includes('props.field.id || \'tabs\'') &&
  fieldControlSource.includes('const activeTab = ref(tabPaneName(0))'),
  'tabs must use instance- and field-id-qualified pane names to avoid duplicate tab/pane ARIA ids between canvas and preview'
)
for (const type of ['autocomplete', 'month', 'timerange', 'datetimerange', 'progress', 'steps']) {
  assert.ok(fieldControlSource.includes(`field.type === '${type}'`), `shared FieldControl must render ${type}`)
}
const builderSource = read('src/views/tool/build/index.vue')
for (const type of ['autocomplete', 'month', 'timerange', 'datetimerange', 'progress', 'steps']) {
  assert.ok(builderSource.includes(`type: '${type}'`), `Form Studio must define ${type}`)
}
for (const type of ['password', 'multiselect', 'year', 'monthrange', 'segmented', 'sliderrange']) {
  assert.ok(fieldControlSource.includes(`field.type === '${type}'`), `shared FieldControl must render ${type}`)
  assert.ok(builderSource.includes(`type: '${type}'`), `Form Studio must define ${type}`)
}
for (const type of ['mention', 'number-range', 'time-select-range', 'radio-card', 'checkbox-card',
  'tree-check', 'signature', 'image', 'table', 'paged-table']) {
  assert.ok(fieldControlSource.includes(`field.type === '${type}'`), `shared FieldControl must render ${type}`)
  assert.ok(builderSource.includes(`type: '${type}'`), `Form Studio must define ${type}`)
}
for (const type of ['email', 'url', 'tel', 'search', 'radio-button', 'checkbox-button', 'tree-multi',
  'cascader-multi', 'input-tag', 'week', 'yearrange', 'time-select', 'amount', 'percent', 'dates', 'select-v2']) {
  assert.ok(fieldControlSource.includes(`field.type === '${type}'`), `shared FieldControl must render ${type}`)
  assert.ok(builderSource.includes(`type: '${type}'`), `Form Studio must define ${type}`)
}
for (const type of ['id-card', 'bank-card', 'vehicle-plate', 'postal-code', 'radio-table', 'checkbox-table',
  'summary-table', 'indexed-table']) {
  assert.ok(fieldControlSource.includes(`field.type === '${type}'`), `shared FieldControl must render ${type}`)
  assert.ok(builderSource.includes(`type: '${type}'`), `Form Studio must define ${type}`)
}
assert.ok(
  builderSource.includes("['tree', 'tree-multi'].includes(selectedComponent.type)") &&
  builderSource.includes("selectedComponent.type === 'tree' ? '树形选择可搜索' : '树形多选可搜索'"),
  'tree-multi must expose its existing filterable option in the inspector'
)
const treeCheckStart = fieldControlSource.indexOf("field.type === 'tree-check'")
const treeCheckEnd = fieldControlSource.indexOf("field.type === 'number-range'", treeCheckStart)
const treeCheckSection = fieldControlSource.slice(treeCheckStart, treeCheckEnd)
assert.ok(treeCheckSection.includes('ref="treeCheckRef"'),
  'tree-check must expose its Element Plus tree instance for external value synchronization')
assert.ok(fieldControlSource.includes('const treeCheckRef = ref(null)') &&
  fieldControlSource.includes('tree.setCheckedKeys([...keys])') &&
  fieldControlSource.includes('() => props.modelValue'),
  'tree-check must replace stale internal checked keys when its model is reset externally')
assert.ok(treeCheckSection.includes(':data="treeCheckData"') &&
  treeCheckSection.includes("disabled: 'disabled'") &&
  fieldControlSource.includes('const treeCheckData = computed') &&
  fieldControlSource.includes('props.field.disabled || node.disabled'),
  'disabled tree-check must disable every tree node instead of relying on pointer-events only')
const treeCheckHandlerStart = fieldControlSource.indexOf('function onTreeCheck(node, checked) {')
assert.ok(treeCheckHandlerStart >= 0 &&
  fieldControlSource.slice(treeCheckHandlerStart, treeCheckHandlerStart + 120).includes('if (props.field.disabled) return'),
  'tree-check check handler must ignore programmatic check events while the field is disabled')
assert.ok(fieldControlSource.includes('show-password') && fieldControlSource.includes('autocomplete="new-password"'),
  'password fields must use a masked input with a controlled toggle and no password-manager autofill')
assert.ok(fieldControlSource.includes("type=\"year\"") && fieldControlSource.includes("type=\"monthrange\""),
  'year and month-range fields must use the Element Plus date picker types')
assert.ok(fieldControlSource.includes("<el-segmented") && fieldControlSource.includes('range\n    :min="field.min ?? 0"'),
  'segmented and range-slider fields must use their dedicated Element Plus controls')
const percentControlSource = fieldControlSource.slice(
  fieldControlSource.indexOf("field.type === 'percent'"),
  fieldControlSource.indexOf('<el-select', fieldControlSource.indexOf("field.type === 'percent'")),
)
assert.ok(percentControlSource.includes(':min="field.min ?? 0"') &&
  percentControlSource.includes(':max="field.max ?? 100"'),
  'percent input must honour the configured min/max, falling back to 0..100')
assert.ok(
  fieldControlSource.includes('function syncNumberInputAriaState()') &&
  fieldControlSource.includes('onMounted(syncNumberInputAriaState)') &&
  fieldControlSource.includes('onUpdated(syncNumberInputAriaState)') &&
  fieldControlSource.includes('aria-value${bound}') &&
  fieldControlSource.includes("input.setAttribute('aria-invalid', props.invalid ? 'true' : 'false')") &&
  fieldControlSource.includes("input.setAttribute('aria-required', props.field.required ? 'true' : 'false')") &&
  fieldControlSource.includes("input.setAttribute('aria-describedby', props.describedBy)") &&
  fieldControlSource.includes('ref="numberInputRef"') &&
  fieldControlSource.includes('ref="numberRangeMinInputRef"') &&
  fieldControlSource.includes('ref="numberRangeMaxInputRef"'),
  'numeric InputNumber fields must mirror ARIA bounds and validation state onto the native spinbutton'
)
const complexAriaRefCount = (fieldControlSource.match(/ref="ariaControlRef"/g) || []).length
assert.ok(
  complexAriaRefCount >= 30 &&
  fieldControlSource.includes('function syncComplexControlAriaState()') &&
  fieldControlSource.includes('onMounted(syncComplexControlAriaState)') &&
  fieldControlSource.includes('onUpdated(syncComplexControlAriaState)') &&
  fieldControlSource.includes('const ownRoot = component?.$el') &&
  fieldControlSource.includes('component?.$.subTree?.el?.parentElement') &&
  fieldControlSource.includes('input:not([type="hidden"]), [role="combobox"], [role="slider"], [role="switch"], [role="button"]') &&
  fieldControlSource.includes('for (const target of targets) applyAriaState(target)') &&
  fieldControlSource.includes("target.setAttribute('aria-invalid', props.invalid ? 'true' : 'false')") &&
  fieldControlSource.includes("target.setAttribute('aria-required', props.field.required ? 'true' : 'false')") &&
  fieldControlSource.includes("target.setAttribute('aria-describedby', props.describedBy)") &&
  fieldControlSource.includes("if (!target.hasAttribute('aria-label')) target.setAttribute('aria-label', accessibleLabel.value)"),
  'complex Element Plus controls must mirror validation state onto their native interactive element'
)
assert.ok(
  fieldControlSource.includes('const timeRangeStartRef = ref(null)') &&
  fieldControlSource.includes('const timeRangeEndRef = ref(null)') &&
  fieldControlSource.includes('for (const component of [ariaControlRef.value, timeRangeStartRef.value, timeRangeEndRef.value])') &&
  (fieldControlSource.match(/ref="timeRangeStartRef"/g) || []).length === 1 &&
  (fieldControlSource.match(/ref="timeRangeEndRef"/g) || []).length === 1,
  'both time-range pickers must be included in the native ARIA validation-state sync'
)
assert.ok(
  builderSource.includes('function syncInspectorNumberAria()') &&
  builderSource.includes('onMounted(() => {') &&
  builderSource.includes('syncInspectorNumberAria()') &&
  builderSource.includes('onUpdated(syncInspectorNumberAria)') &&
  builderSource.includes("document.querySelectorAll('.inspector-panel .el-input-number[aria-invalid]')") &&
  builderSource.includes("for (const attribute of ['aria-invalid', 'aria-describedby'])") &&
  builderSource.includes("input.setAttribute(attribute, value)") &&
  builderSource.includes('最高分') &&
  builderSource.includes(':aria-describedby="fieldConstraintErrors[selectedComponent.id] ? `constraint-error-${selectedComponent.id}` : undefined"'),
  'inspector numeric controls must mirror invalid and describedby state from the InputNumber wrapper to its spinbutton'
)
assert.ok(builderSource.includes("['heading', 'divider', 'tabs', 'alert', 'steps'].includes(type)"))
assert.ok(read('src/views/tool/build/index.vue').includes('workflowFieldValidationMessage(field, previewModel[field.prop])'),
  'Form Studio preview validation must use the shared workflow field validator')
assert.ok(builderSource.includes('function resetCanvasModel(rawValues)'),
  'Form Studio needs a central reset for canvas model values')
assert.ok(builderSource.includes('Object.keys(canvasModel).sort()') &&
  builderSource.includes('canvasModel: orderedCanvasModel'),
  'local draft must persist designer-entered canvas values in an order-insensitive form')
assert.ok(builderSource.includes('resetCanvasModel(draft.canvasModel)'),
  'restoring a draft must restore saved canvas values')
assert.ok(builderSource.includes('watch(canvasModel, scheduleAutoSave, { deep: true })'),
  'typing values in the designer must autosave the draft')
assert.ok(builderSource.includes('watch(canvasModel, scheduleHistory, { deep: true })'),
  'typing values in the designer must create undo history snapshots')
assert.ok(builderSource.includes('watch(libraryForm, () => {\n  scheduleAutoSave()\n  scheduleHistory()\n}, { deep: true })'),
  'form code, type and publish changes must autosave with the rest of the library identity')
assert.ok(builderSource.includes('function fieldLabelName(field)'),
  'field tools need one consistent contextual field name helper')
assert.ok(builderSource.includes(':aria-label="`拖动排序：${fieldLabelName(element)}，第 ${index + 1} 项`"'),
  'drag handle accessible name should identify its field and position')
assert.ok(builderSource.includes('@keydown.arrow-up.prevent.stop="moveFieldWithKeyboard(index, -1)"') &&
  builderSource.includes('@keydown.arrow-down.prevent.stop="moveFieldWithKeyboard(index, 1)"'),
  'drag handle must expose ArrowUp/ArrowDown keyboard reordering')
assert.ok(builderSource.includes('async function moveFieldWithKeyboard(index, offset)') &&
  builderSource.includes('await nextTick()') &&
  builderSource.includes("find(card => card.dataset.fieldId === fieldId)?.querySelector('.drag-handle')") &&
  builderSource.includes('handle?.focus()'),
  'keyboard reorder must restore focus to the moved field handle after nextTick')
assert.ok(builderSource.includes(':aria-label="`上移：${fieldLabelName(element)}，第 ${index + 1} 项`"') &&
  builderSource.includes(':aria-label="`下移：${fieldLabelName(element)}，第 ${index + 1} 项`"') &&
  builderSource.includes(':aria-label="`复制：${fieldLabelName(element)}，第 ${index + 1} 项`"') &&
  builderSource.includes(':aria-label="`删除：${fieldLabelName(element)}，第 ${index + 1} 项`"'),
  'field-card reorder/copy/delete buttons must expose unique contextual accessible names')
assert.ok(builderSource.includes(':disabled="selectedComponent.disabled"'),
  'required switch must be disabled when the field itself is disabled')
assert.ok(builderSource.includes('@change="onDisabledChange"'),
  'disabling a field must clear its required flag')
assert.ok(
  builderSource.includes("['number', 'slider', 'rate', 'progress', 'amount', 'percent'].includes(type)") &&
    builderSource.includes('const min = Number(field?.min)'),
  'Form Studio numeric defaults must follow the configured minimum just like workflow forms'
)
assert.ok(
  builderSource.includes('clampWorkflowFieldValue') &&
    builderSource.includes('const clampedValue = clampWorkflowFieldValue(field, canvasModel[field.prop])') &&
    builderSource.includes('if (clampedValue !== canvasModel[field.prop]) canvasModel[field.prop] = clampedValue'),
  'canvas binding must reconcile numeric values after min/max changes'
)
assert.ok(
  builderSource.includes('function inspectorNumberValue(value)') &&
    builderSource.includes('Number.isFinite(number) ? number : undefined') &&
    builderSource.includes(':model-value="inspectorNumberValue(selectedComponent.min)"') &&
    builderSource.includes('@change="setInspectorNumber(\'min\', $event)"') &&
    builderSource.includes(':model-value="inspectorNumberValue(selectedComponent.maxLength)"') &&
    builderSource.includes(':model-value="inspectorNumberValue(selectedComponent.pageSize)"') &&
    builderSource.includes('@change="setInspectorNumber(\'pageSize\', $event)"'),
  'inspector numeric bindings must preserve malformed imported values instead of letting input-number normalize them to null'
)
assert.ok(
  builderSource.includes(':model-value="inspectorNumberValue(selectedComponent.step)"') &&
    builderSource.includes('@change="setInspectorNumber(\'step\', $event)"') &&
    builderSource.includes('aria-label="步长"') &&
    builderSource.includes('数值输入每次增减的步长，需大于 0'),
  'numeric fields must expose an editable, labelled step setting in the inspector'
)
const section = (from, to) => {
  const start = builderSource.indexOf(from)
  const end = builderSource.indexOf(to, start)
  assert.ok(start >= 0 && end > start, `could not locate source section ${from}..${to}`)
  return builderSource.slice(start, end)
}
const sampleSection = section('function loadSample', 'function restoreSample')
const clearSection = section('function clearCanvas', 'function getStorageKey')
const importSection = section('function importJsonText', 'function openPreview')
const librarySection = section('function loadFromLibrary', 'watch([formName')
const replaceConfirmSection = section('function confirmCanvasReplacement', 'function handleImportFile')
const historySection = section('function snapshotDraft', 'function undo')
const removeSection = section('function removeComponent', 'function addOption')
assert.ok(sampleSection.includes('resetCanvasModel()') && sampleSection.includes("formCode: '', formType: 1, publish: true"),
  'schema sample must reset canvas values and library identity')
assert.ok(clearSection.includes('resetCanvasModel()'), 'clear canvas must reset preview state')
assert.ok(importSection.includes('resetCanvasModel()') && importSection.includes("formCode: '', formType: 1, publish: true"),
  'importing JSON must reset canvas values and library identity')
assert.ok(librarySection.includes('resetCanvasModel()'),
  'loading a library form must discard the previous document values')
assert.ok(replaceConfirmSection.includes('if (!components.value.length)') &&
  replaceConfirmSection.includes('ElMessageBox.confirm(message, title, {') &&
  replaceConfirmSection.includes('.then(apply).catch(() => {})'),
  'document replacement helpers must skip the prompt for an empty canvas but confirm before replacing authored fields')
assert.ok(importSection.includes('confirmCanvasReplacement(') &&
  importSection.includes('导入将替换当前画布中的 ${components.value.length} 个字段，确定吗？') &&
  importSection.includes('const applyImport = () => {') &&
  importSection.includes('components.value = list'),
  'JSON import must confirm and report the field count before replacing the current canvas')
assert.ok(sampleSection.includes('confirmCanvasReplacement(') &&
  sampleSection.includes('将当前画布替换为示例表单，确定吗？') &&
  sampleSection.includes("'载入示例'") &&
  sampleSection.includes('apply'),
  'sample loading must use the shared replacement helper so an empty canvas is not confirmed unnecessarily'
)
assert.ok(librarySection.includes('confirmCanvasReplacement(') &&
  librarySection.includes('从表单库载入“${form.formName || \'未命名表单\'}”将替换当前画布中的 ${components.value.length} 个字段，确定吗？') &&
  librarySection.includes('const applyLibraryForm = () => {') &&
  librarySection.includes('components.value = list'),
  'library load must confirm before replacing the current canvas')
assert.ok(historySection.includes('Object.keys(canvasModel).sort()') &&
  historySection.includes('canvasModel: orderedCanvasModel'),
  'undo/redo snapshots must include designer-entered canvas values with canonical key order')
assert.ok(historySection.includes('resetCanvasModel(state.canvasModel)'),
  'restoring a history snapshot must restore its canvas values (not keep newer input)')
assert.ok(removeSection.includes('delete canvasModel[removed.prop]'),
  'removing a field must clear its orphaned canvas value')
assert.ok(removeSection.indexOf('reconcileFieldPropEdits()') > removeSection.indexOf('delete canvasModel[removed.prop]') &&
  removeSection.indexOf('ensureCanvasModel()') > removeSection.indexOf('reconcileFieldPropEdits()'),
  'removing the colliding field must replay pending key-value migrations before normalizing the canvas model')
assert.ok(removeSection.includes('const neighborId = components.value[index]?.id || components.value[index - 1]?.id || null') &&
  removeSection.includes('selectedId.value = neighborId') &&
  removeSection.includes('card.focus({ preventScroll: true })') &&
  removeSection.includes("document.querySelector('.empty-state')?.focus({ preventScroll: true })"),
  'removing a field must select/focus the adjacent field, or the empty-canvas prompt')
const emptyStateMarkup = builderSource.slice(builderSource.indexOf('class="empty-state"'),
  builderSource.indexOf('class="empty-state"') + 500)
assert.ok(emptyStateMarkup.includes('role="button"') &&
  emptyStateMarkup.includes('tabindex="0"') &&
  emptyStateMarkup.includes('aria-label="添加第一个字段"') &&
  emptyStateMarkup.includes("@keydown.enter.self.prevent=\"addComponent('input')\"") &&
  emptyStateMarkup.includes("@keydown.space.self.prevent=\"addComponent('input')\""),
  'the empty-canvas prompt must be an operable keyboard-accessible button')
assert.ok(clearSection.includes("document.querySelector('.empty-state')?.focus({ preventScroll: true })"),
  'clearing the canvas must restore keyboard focus to the empty-canvas prompt')
const restoreDraftSection = section('function restoreFromLocal', 'function saveDraft')
assert.ok(restoreDraftSection.includes('if (!Array.isArray(draft?.components)) return false'),
  'restoring a draft must reject drafts without a components array')
assert.ok(restoreDraftSection.includes('if (!list || (!list.length && draft.components.length)) return false'),
  'restoring a draft must accept an explicitly empty components array, but reject non-empty invalid data')

const saveSection = section('function scheduleAutoSave', 'function snapshotDraft')
assert.ok(saveSection.includes('function flushPendingAutoSave') &&
  saveSection.includes('clearTimeout(autoSaveTimer)') &&
  saveSection.includes('const hadPendingOptionValue = flushPendingOptionValueEdits()') &&
  saveSection.includes('if (!autoSaveTimer && !hadPendingOptionValue) return') &&
  saveSection.includes('saveDraft(true)'),
  'pending autosave must be flushable synchronously on pagehide/unmount')
const overlaySection = section('function isBlockingOverlayOpen', 'function handleStudioShortcut')
assert.ok(overlaySection.includes('.el-overlay') &&
  overlaySection.includes('getClientRects().length > 0'),
  'shortcuts must detect visible Element Plus overlays')
const shortcutSection = section('function handleStudioShortcut', 'function exportJson')
assert.ok(shortcutSection.includes('if (isBlockingOverlayOpen()) return'))
assert.ok(shortcutSection.indexOf('if (isBlockingOverlayOpen()) return') <
  shortcutSection.indexOf('const modifier'),
  'the overlay guard must run before every Form Studio keyboard shortcut')
const mountedSection = section('onMounted(() =>', 'onBeforeUnmount(() =>')
const unmountSection = builderSource.slice(builderSource.indexOf('onBeforeUnmount(() =>'))
assert.ok(mountedSection.includes("window.addEventListener('pagehide', flushPendingAutoSave)"),
  'pagehide must flush a pending autosave before the tab reloads/closes')
assert.ok(unmountSection.includes('flushPendingAutoSave()') &&
  unmountSection.includes("window.removeEventListener('pagehide', flushPendingAutoSave)"),
  'unmount must flush pending draft edits and remove the pagehide listener')

const fieldControlTemplate = fieldControlSource.slice(0, fieldControlSource.indexOf('<script setup>'))
assert.ok(fieldControlSource.includes("const accessibleLabel = computed(() => {") &&
  fieldControlSource.includes("return props.field.required ? `${label}（必填）` : label"),
  'FieldControl must derive an accessible label from the field label and required state')
assert.ok(fieldControlSource.includes("'aria-required': props.field.required ? 'true' : 'false'") &&
  fieldControlSource.includes("'aria-invalid': props.invalid ? 'true' : 'false'") &&
  fieldControlSource.includes("...(props.describedBy ? { 'aria-describedby': props.describedBy } : {})"),
  'FieldControl must expose required, invalid and describedby state to assistive technology')
const unsupportedAriaRequiredTypes = fieldControlSource.match(
  /const ariaRequiredUnsupportedTypes = new Set\(\[([\s\S]*?)\]\)/
)?.[1].match(/'[^']+'/g)?.map(item => item.slice(1, -1)) || []
assert.deepEqual(unsupportedAriaRequiredTypes.slice().sort(), [
  'amount', 'checkbox', 'checkbox-button', 'checkbox-card', 'checkbox-table',
  'color', 'image', 'indexed-table', 'multiselect', 'number', 'number-range',
  'paged-table', 'percent', 'progress', 'radio-table', 'select', 'select-v2',
  'signature', 'slider', 'sliderrange', 'steps', 'summary-table', 'switch',
  'table', 'tabs', 'tags', 'time-select', 'time-select-range', 'transfer',
  'tree', 'tree-multi', 'upload'
])
assert.ok(fieldControlSource.includes('ariaRequiredUnsupportedTypes.has(props.field.type)') &&
  fieldControlSource.includes("? { 'aria-required': props.field.required ? 'true' : 'false' }\n    : {}"),
  'controlAttrs must omit aria-required on containers whose role does not support it')
assert.ok(fieldControlSource.includes('function supportsAriaRequired(target)') &&
  fieldControlSource.includes('const ariaRequiredRoles = new Set([') &&
  fieldControlSource.includes("'checkbox', 'combobox', 'gridcell', 'listbox', 'radiogroup', 'spinbutton',") &&
  fieldControlSource.includes('if (supportsAriaRequired(target))') &&
  fieldControlSource.includes("target.removeAttribute('aria-required')") &&
  fieldControlSource.includes("target.tagName === 'INPUT'") &&
  fieldControlSource.includes("['text', 'search', 'email', 'tel', 'url', 'password', 'number', 'checkbox']"),
  'applyAriaState must only set aria-required on ARIA roles/types that support it')
assert.ok(fieldControlSource.includes("const uploadWrapper = ariaControlRef.value?.$el?.querySelector?.('.el-upload--text')") &&
  fieldControlSource.includes('uploadWrapper.removeAttribute(\'role\')') &&
  fieldControlSource.includes('uploadWrapper.tabIndex = -1'),
  'the nested ElUpload role=button wrapper must leave the accessibility tree')
assert.ok(fieldControlTemplate.includes(':aria-label="`${accessibleLabel}，完成进度`"') &&
  fieldControlTemplate.includes('role="group"\n    :tabindex="-1"\n    v-model:file-list="uploadFiles"'),
  'progress must have a name and upload must expose a non-interactive group wrapper')
assert.ok(
  fieldControlTemplate.includes('v-else-if="field.type === \'autocomplete\'"\n    ref="ariaControlRef"') &&
  fieldControlSource.includes('function syncTreeCheckAccessibleNames()') &&
  fieldControlSource.includes("input.setAttribute('aria-label', `${accessibleLabel.value}，${labels.join(' / ')}`)") &&
  fieldControlSource.includes('function syncTransferAccessibleNames()') &&
  fieldControlSource.includes("button.setAttribute('aria-label', `${accessibleLabel.value}，${index === 0 ? '移至左侧' : '移至右侧'}`)") &&
  fieldControlSource.includes('syncTreeCheckAccessibleNames()\n  syncTransferAccessibleNames()'),
  'autocomplete, tree-check nodes and transfer buttons must expose specific accessible names'
)
assert.ok(
  fieldControlSource.includes('function clearInvalidActiveDescendants(root)') &&
  fieldControlSource.includes('if (!activeId || !document.getElementById(activeId))') &&
  fieldControlSource.includes("element.removeAttribute('aria-activedescendant')") &&
  fieldControlSource.includes('function handleSelectVisibilityChange()') &&
  fieldControlSource.includes('nextTick(syncComplexControlAriaState)') &&
  fieldControlSource.includes('clearInvalidActiveDescendants(root)') &&
  (fieldControlTemplate.match(/@visible-change="handleSelectVisibilityChange"/g) || []).length === 4,
  'empty or dangling aria-activedescendant references must be removed after autocomplete typing and select close'
)
assert.ok(
  fieldControlTemplate.includes('<el-transfer\n    v-else-if="field.type === \'transfer\'"\n    ref="ariaControlRef"\n    v-bind="controlAttrs"\n    role="group"') &&
  fieldControlTemplate.includes('class="studio-tabs" role="group"') &&
  fieldControlTemplate.includes('v-else-if="field.type === \'steps\'"\n    v-bind="controlAttrs"\n    role="group"') &&
  fieldControlTemplate.includes('class="studio-table-pagination"\n      role="group"') &&
  fieldControlSource.includes("uploadWrapper.removeAttribute('aria-label')") &&
  builderSource.includes('class="history-tools" role="group" aria-label="编辑历史"'),
  'aria-label is only allowed on named role-bearing wrappers; upload inner duplicate label must be removed'
)
assert.ok(
  builderSource.includes('class="library-dialog"') &&
  builderSource.includes(':global(.library-dialog) { --el-color-primary: #0071e3; }'),
  'the save-to-library dialog must use an accessible primary color for its selected radio label and primary button'
)
assert.ok(
  (builderSource.match(/customClass: 'form-studio-confirm'/g) || []).length === 3 &&
  builderSource.includes(':global(.form-studio-confirm) { --el-color-primary: #0071e3; }'),
  'every Form Studio confirmation dialog must use the accessible primary color for its confirm button'
)
const signatureTemplate = fieldControlTemplate.slice(
  fieldControlTemplate.indexOf("field.type === 'signature'"),
  fieldControlTemplate.indexOf("field.type === 'image'")
)
assert.ok(signatureTemplate.includes('ref="signatureInputRef"') &&
  signatureTemplate.includes('type="file"') &&
  signatureTemplate.includes('accept="image/png,image/jpeg,image/webp"') &&
  signatureTemplate.includes('@click="chooseSignatureImage"') &&
  signatureTemplate.includes('@change="handleSignatureImageChange"') &&
  signatureTemplate.includes('上传签名图片'),
  'signature must offer a keyboard focusable image-upload alternative')
assert.ok(fieldControlSource.includes('function chooseSignatureImage()') &&
  fieldControlSource.includes('function handleSignatureImageChange(event)') &&
  fieldControlSource.includes("['image/png', 'image/jpeg', 'image/webp'].includes(file.type)") &&
  fieldControlSource.includes('file.size > 2 * 1024 * 1024') &&
  fieldControlSource.includes('reader.readAsDataURL(file)') &&
  fieldControlSource.includes("reader.result.startsWith('data:image/')") &&
  fieldControlSource.includes('signatureUploadVersion') &&
  fieldControlSource.includes('signatureInputRef.value.value = \'\''),
  'signature upload must validate image type/size, read as data URL, keep drawable state and reset for retry')
const signaturePaintSource = fieldControlSource.slice(
  fieldControlSource.indexOf('let signatureDrawing = false'),
  fieldControlSource.indexOf('function handleSignatureImageChange')
)
assert.ok(signaturePaintSource.includes('let signatureHasStroke = false') &&
  (signaturePaintSource.match(/signatureHasStroke = false/g) || []).length >= 3 &&
  signaturePaintSource.includes('signatureHasStroke = true') &&
  signaturePaintSource.includes("if (canvas && signatureHasStroke) value.value = canvas.toDataURL('image/png')"),
  'a pointer click without a stroke must not turn a blank signature canvas into a submitted data URL')
const imageUploadSource = fieldControlSource.slice(
  fieldControlSource.indexOf('function handleImageChange'),
  fieldControlSource.indexOf('const tableColumns = computed')
)
assert.ok(imageUploadSource.includes('function handleImageChange(event)') &&
  imageUploadSource.includes("String(file.type || '').startsWith('image/')") &&
  imageUploadSource.includes('file.size > 2 * 1024 * 1024') &&
  imageUploadSource.includes('imageUploadVersion') &&
  imageUploadSource.includes('props.field.disabled') &&
  imageUploadSource.includes("reader.result.startsWith('data:image/')") &&
  imageUploadSource.includes('ElMessage.warning'),
  'generic image upload must reject non-images and oversized files, and ignore stale/disabled reads')
assert.ok((fieldControlTemplate.match(/v-bind="controlAttrs"/g) || []).length >= 57,
  'every rendered FieldControl branch must receive the shared aria attributes')
const progressTemplate = fieldControlTemplate.slice(
  fieldControlTemplate.indexOf("field.type === 'progress'"),
  fieldControlTemplate.indexOf("field.type === 'tabs'")
)
assert.ok(progressTemplate.includes('ref="numberInputRef"') &&
  progressTemplate.includes('v-bind="controlAttrs"') &&
  progressTemplate.includes(':min="field.min ?? 0"') &&
  progressTemplate.includes(':max="field.max ?? 100"') &&
  progressTemplate.includes(':step="field.step || 1"'),
  'progress must reuse numeric bounds, step and the shared ARIA bindings')
const uploadWatchers = fieldControlSource.slice(
  fieldControlSource.indexOf('watch(\n  () => (props.field.type === \'upload\''),
  fieldControlSource.indexOf('const signatureCanvas')
)
assert.ok(uploadWatchers.includes("props.field.type === 'upload' && Array.isArray(props.modelValue)") &&
  (uploadWatchers.match(/if \(props\.field\.type !== 'upload'\) return/g) || []).length >= 2,
  'upload normalization watchers must be scoped to upload fields so array-valued widgets stay arrays')
assert.ok(fieldControlTemplate.includes("field.type === 'table' || field.type === 'paged-table'") &&
  fieldControlTemplate.includes(':data="visibleTableRows"') &&
  fieldControlTemplate.includes('@update:model-value="updateTableCell(tableRowOffset + $index, column.key, $event)"') &&
  fieldControlTemplate.includes('@click="removeTableRow(tableRowOffset + $index)"') &&
  fieldControlTemplate.includes('@click="duplicateTableRow(tableRowOffset + $index)"') &&
  fieldControlTemplate.includes('${accessibleLabel}，复制第 ${tableRowOffset + $index + 1} 行'),
  'table and paged-table must render editable cells for their configured columns')
assert.ok(fieldControlTemplate.includes('v-if="field.type === \'paged-table\'"') &&
  fieldControlTemplate.includes(':page-size="tablePageSize"') &&
  fieldControlTemplate.includes(':total="tableRows.length"') &&
  fieldControlSource.includes('const tablePage = ref(1)') &&
  fieldControlSource.includes('const tableRowOffset = computed') &&
  fieldControlSource.includes('const visibleTableRows = computed') &&
  fieldControlSource.includes('const maxPage = Math.max(1, Math.ceil(tableRows.value.length / tablePageSize.value))'),
  'paged-table must paginate rows without changing the stored table array')
assert.ok(fieldControlTemplate.includes(':show-summary="field.type === \'summary-table\'"') &&
  fieldControlTemplate.includes(':summary-method="getTableSummary"') &&
  fieldControlTemplate.includes('type="index"') &&
  fieldControlSource.includes('function getTableSummary({ columns = [], data = [] } = {})') &&
  fieldControlSource.includes('summarizeWorkflowTable(') &&
  fieldControlSource.includes("from '@/utils/workflowFormSchema'") &&
  fieldControlTemplate.includes('field.type === \'radio-table\' || field.type === \'checkbox-table\'') &&
  fieldControlSource.includes('function toggleTableChoice(choice, checked)'),
  'summary/indexed/radio/checkbox table variants must expose their dedicated table behavior')
assert.deepEqual(
  summarizeWorkflowTable([
    { property: 'quantity' }, { property: 'item' }, { property: 'note' }, {}
  ], [
    { quantity: 10, item: '苹果', note: '正常' }, { quantity: 20.5, item: '香蕉', note: '' }
  ], 3),
  ['30.5', '合计', '', ''],
  'summary-table must total a numeric first column and put 合计 in the first text column'
)
assert.deepEqual(
  summarizeWorkflowTable([
    { property: 'item' }, { property: 'quantity' }, { property: 'note' }, {}
  ], [
    { item: '苹果', quantity: 10 }, { item: '香蕉', quantity: 20.5 }
  ], 3),
  ['合计', '30.5', '', ''],
  'summary-table keeps 合计 in a text first column and totals later numeric columns'
)
assert.deepEqual(
  summarizeWorkflowTable([
    { property: 'quantity' }, { property: 'price' }, {}
  ], [{ quantity: 10, price: 1 }, { quantity: 20, price: 2 }], 2),
  ['30', '3', '合计'],
  'summary-table with only numeric columns uses the action column for 合计'
)
assert.deepEqual(
  summarizeWorkflowTable([
    { property: 'quantity' }, { property: 'price' }
  ], [{ quantity: 10, price: 1 }, { quantity: 20, price: 2 }], 2),
  ['合计 30', '3'],
  'a disabled numeric-only summary-table keeps the first total with a 合计 prefix'
)
assert.ok(builderSource.includes("'paged-table': '分页表格'") &&
  builderSource.includes("selectedComponent.type === 'paged-table'") &&
  builderSource.includes('field.pageSize = normalizeWorkflowTablePageSize(field.pageSize)') &&
  builderSource.includes('result.pageSize = normalizeWorkflowTablePageSize(field.pageSize)'),
  'Form Studio must define paged-table, its inspector page size and normalized schema output')
assert.ok(builderSource.includes("['daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange', 'number-range', 'time-select-range'].includes(selectedComponent.type)") &&
  !builderSource.includes("['daterange', 'timerange', 'datetimerange', 'monthrange', 'yearrange', 'number-range', 'time-select-range', 'table'].includes(selectedComponent.type)"),
  'table columns must not show the date/time end-placeholder inspector field')
assert.ok(fieldControlSource.includes('function addTableRow()') &&
  fieldControlSource.includes('function duplicateTableRow(rowIndex)') &&
  fieldControlSource.includes('function updateTableCell(rowIndex, columnKey, nextValue)') &&
  fieldControlSource.includes('function removeTableRow(rowIndex)') &&
  fieldControlSource.includes('tablePage.value = Math.max(1, Math.ceil((rows.length + 1) / tablePageSize.value))') &&
  fieldControlSource.includes('tablePage.value = Math.floor((rowIndex + 1) / tablePageSize.value) + 1') &&
  fieldControlSource.includes('function moveTableRow(rowIndex, direction)') &&
  fieldControlTemplate.includes('@click="moveTableRow(tableRowOffset + $index, -1)"') &&
  fieldControlTemplate.includes('@click="moveTableRow(tableRowOffset + $index, 1)"') &&
  fieldControlTemplate.includes('，上移第 ${tableRowOffset + $index + 1} 行') &&
  fieldControlTemplate.includes('，下移第 ${tableRowOffset + $index + 1} 行') &&
  fieldControlSource.includes('tablePage.value = Math.floor(target / tablePageSize.value) + 1'),
  'table must support adding, editing and removing rows')
assert.ok(fieldControlTemplate.includes(':props="{ multiple: true, emitPath: false }"'),
  'cascader-multi must emit flat leaf values so chosen values can be displayed and round-tripped')
assert.ok(fieldControlTemplate.includes('，选择文件') && fieldControlTemplate.includes('，完成百分比'),
  'upload and progress actions must distinguish their labels with the field name')
assert.ok(builderSource.includes('function previewDescribedBy(field)') &&
  builderSource.includes('previewDescribedBy(element)') &&
  builderSource.includes(':invalid="!!previewErrors[element.prop]"') &&
  builderSource.includes(':id="`preview-error-${element.id}`"') &&
  builderSource.includes(':id="`canvas-help-${element.id}`"'),
  'preview validation and help text must be programmatically linked to FieldControl')
assert.ok(builderSource.includes('aria-label="字段 Key"') &&
  builderSource.includes('? `列 ${optionIndex + 1} 标题` : `选项 ${optionIndex + 1} 显示名称`') &&
  builderSource.includes(':aria-label="`步骤 ${stepIndex + 1} 标题`"'),
  'inspector inputs must have accessible names')
assert.ok(builderSource.includes('function moveOption(index, direction)') &&
  builderSource.includes('@click="moveOption(optionIndex, -1)"') &&
  builderSource.includes('@click="moveOption(optionIndex, 1)"') &&
  builderSource.includes('? `上移列 ${optionIndex + 1}` :') &&
  builderSource.includes('? `下移列 ${optionIndex + 1}` :') &&
  builderSource.includes('grid-template-columns: minmax(0,1fr) minmax(0,.8fr) 26px 26px 26px'),
  'option and table column rows must support accessible move-up and move-down controls')
assert.ok(builderSource.includes('nextWorkflowFieldOption') &&
  builderSource.includes('field.options.push(nextWorkflowFieldOption(field))') &&
  !builderSource.includes('const number = field.options.length + 1'),
  'adding an option/column must derive a non-colliding label and value from existing items')
assert.ok(builderSource.includes('clearRemovedWorkflowFieldOptionValue') &&
  builderSource.includes('const [removed] = field.options.splice(index, 1)') &&
  builderSource.includes('if (next !== canvasModel[field.prop]) canvasModel[field.prop] = next'),
  'removing an option/column must prune its stale designer-selected value or table row key')
assert.ok(builderSource.includes(':model-value="optionValueInput(option)"') &&
  builderSource.includes('@focus="rememberOptionValue(option)"') &&
  builderSource.includes('@input="updateOptionValueDraft(option, $event)"') &&
  builderSource.includes('@blur="commitOptionValueDraft(option)"') &&
  builderSource.includes('@change="commitOptionValueDraft(option)"') &&
  builderSource.includes('const optionValueDrafts = reactive(new Map())') &&
  !builderSource.includes('v-model="option.value"') &&
  builderSource.includes('renameWorkflowFieldOptionValue(field, canvasModel[field.prop], previous, nextText)'),
  'editing an option/column value must use a pending draft before migrating the selected value or table row key')
assert.ok(builderSource.includes("const duplicateValue = field.options.some(item => item !== option && String(item.value ?? '').trim() === nextValue)") &&
  builderSource.includes('if (duplicateValue) {') &&
  !builderSource.includes('option.value = previous') &&
  builderSource.includes('ElMessage.warning(`') &&
  builderSource.includes('已存在，请使用唯一的值`)') &&
  builderSource.includes('if (String(previous) === String(nextText)) return false'),
  'a duplicate option/column key must be rejected before it can overwrite another value')
assert.ok(builderSource.includes('function flushPendingOptionValueEdits()') &&
  builderSource.includes('function snapshotDraft() {\n  flushPendingTreeJsonDraft()\n  flushPendingOptionValueEdits()') &&
  builderSource.includes('const hadPendingOptionValue = flushPendingOptionValueEdits()'),
  'pending option/column key edits must be committed before snapshots and pagehide autosave')
const normalizeFieldsSection = section('function normalizeFields', 'function syncPropSerial')
assert.ok(normalizeFieldsSection.includes('Object.prototype.hasOwnProperty.call(defaults, raw.type)'),
  'imported field types must be own keys of the component template map')
assert.ok(normalizeFieldsSection.includes('const authoredOptions = hasAuthoredWorkflowFormOptions(raw)') &&
  normalizeFieldsSection.includes(': authoredOptions') &&
  /\?\s*\[\]/.test(normalizeFieldsSection),
  'explicitly saved empty option lists must survive normalization instead of falling back to template defaults')
assert.ok(normalizeFieldsSection.includes('normalizeWorkflowFormOptions(field.options)'),
  'Form Studio must reuse the shared null-safe option normalizer')
assert.ok(!normalizeFieldsSection.includes('field.options.map(option =>'),
  'Form Studio must not call option.label on raw imported values')
assert.ok(normalizeFieldsSection.includes('const usedProps = new Set(list.map(raw => raw?.prop)') &&
  normalizeFieldsSection.includes('do {\n        field.prop = nextProp()\n      } while (usedProps.has(field.prop))') &&
  normalizeFieldsSection.includes('if (field.prop) usedProps.add(field.prop)'),
  'auto-generated field keys must skip explicit keys reserved elsewhere in the same import batch')
assert.ok(builderSource.includes('const fieldOptionErrors = computed(() => {') &&
  builderSource.includes('const message = workflowFieldOptionError(field)'),
  'Form Studio must derive per-field option errors from the shared validator')
assert.ok(builderSource.includes('fieldOptionErrors[element.id]') &&
  builderSource.includes('option-error-${selectedComponent.id}'),
  'the field card and option editor must expose option validation errors')
const validateSection = section('function validateFieldConfig', 'function validateLibraryFields')
assert.ok(validateSection.includes('fieldOptionErrors.value[field.id]') &&
  validateSection.includes('validateFieldConfig()'),
  'preview and library saving must block invalid choice options')
assert.ok(validateSection.includes('if (treeJsonError.value)') &&
  validateSection.includes('${treeJsonError.value}') &&
  validateSection.includes('return false'),
  'preview and library saving must block an unapplied or invalid tree JSON draft')
assert.ok(builderSource.includes('@change="applyTreeJsonDraft"') &&
  builderSource.includes('treeJsonError || \'JSON 数组，每项包含 label、value 和可选 children\''),
  'tree JSON errors must stay visible and run through the shared field validation')
assert.ok(builderSource.includes('@input="onTreeJsonInput"') &&
  builderSource.includes('function flushPendingTreeJsonDraft()') &&
  builderSource.includes('function snapshotDraft() {\n  flushPendingTreeJsonDraft()\n  flushPendingOptionValueEdits()') &&
  builderSource.includes('function validateFieldConfig() {\n  flushPendingTreeJsonDraft()'),
  'typing in tree JSON must schedule autosave/history and flush valid pending JSON before saving or previewing')
assert.ok(builderSource.includes('@click="selectComponent(element)"') &&
  builderSource.includes('function guardInvalidTreeJsonSelection()') &&
  builderSource.includes('当前树节点 JSON 不合法，请先修正或恢复 JSON 再切换字段') &&
  builderSource.includes('if (field.id !== selectedId.value && !guardInvalidTreeJsonSelection()) return') &&
  builderSource.includes('function addComponent(type) {\n  if (!guardInvalidTreeJsonSelection()) return') &&
  builderSource.includes('function duplicateComponent(index) {\n  if (!guardInvalidTreeJsonSelection()) return'),
  'switching away from an invalid tree JSON draft must be blocked instead of silently discarding the text')
const treeDraftSection = section('const treeJsonDraft = ref', 'const savedLabel')
assert.ok(treeDraftSection.includes('function syncTreeJsonDraft()') &&
  treeDraftSection.includes('watch(() => selectedComponent.value?.id || \'\', syncTreeJsonDraft, { immediate: true })') &&
  treeDraftSection.includes('watch(() => selectedComponent.value?.options, syncTreeJsonDraft, { deep: true })') &&
  treeDraftSection.includes('function onTreeJsonInput()') &&
  treeDraftSection.includes('scheduleAutoSave()') &&
  treeDraftSection.includes('scheduleHistory()'),
  'tree JSON draft and errors must resync when undo/redo replaces the selected field options')
assert.ok(builderSource.includes('const nextValue = pruneRemovedWorkflowTreeValue(field, canvasModel[field.prop])') &&
  builderSource.includes('if (nextValue !== canvasModel[field.prop]) canvasModel[field.prop] = nextValue'),
  'applying tree JSON must clear authored values whose tree/cascader nodes disappeared')
assert.ok(builderSource.includes('if (!validateFieldConfig()) return\n  let valid = true'),
  'preview submit must revalidate invalid option configuration')
assert.ok(builderSource.includes('const fieldConstraintErrors = computed(() => {') &&
  builderSource.includes('const message = workflowFieldConstraintError(field)'),
  'Form Studio must derive per-field constraint errors from the shared validator')
assert.ok(validateSection.includes('fieldConstraintErrors.value[field.id]'),
  'preview and library saving must block impossible length, range and regex constraints')
assert.ok(builderSource.includes('fieldConstraintErrors[element.id]') &&
  builderSource.includes('constraint-error-${selectedComponent.id}') &&
  builderSource.includes('aria-invalid="!!fieldConstraintErrors[selectedComponent.id]"'),
  'field card and inspector inputs must expose constraint errors accessibly')
assert.ok(read('src/utils/workflowFormSchema.mjs').includes('workflowFieldConstraintError(field) || workflowFieldOptionError(field) || workflowFieldValidationMessage(field, value)'),
  'workflow rules must surface constraint errors before value validation')
const focusSection = section('function focusInvalidField', 'function validateFieldConfig')
assert.ok(focusSection.includes('selectedId.value = field.id') &&
  focusSection.includes("node.dataset.fieldId === field.id") &&
  focusSection.includes('card.focus({ preventScroll: true })') &&
  focusSection.includes("card.scrollIntoView({ block: 'center', behavior: 'smooth' })"),
  'validation should select, focus and scroll to an invalid field card')
assert.ok(validateSection.includes('focusInvalidField(selectedComponent.value)') &&
  validateSection.includes('focusInvalidField(firstInvalid)') &&
  validateSection.includes('focusInvalidField(constraintInvalid)') &&
  validateSection.includes('focusInvalidField(optionInvalid)'),
  'every validation branch should reveal its offending field')
assert.ok(builderSource.includes('const fieldLabelErrors = computed(() => {') &&
  builderSource.includes("if (!String(field.label || '').trim()) errors[field.id] = '字段名称不能为空'"),
  'empty or whitespace-only field labels must be reported before preview or library save')
assert.ok(validateSection.includes('fieldLabelErrors.value[field.id]') &&
  validateSection.includes('fieldLabelErrors.value[missingLabel.id]'),
  'the field-label validation must block preview and reveal the offending field')
assert.ok(builderSource.includes(':aria-invalid="!!fieldLabelErrors[selectedComponent.id]"') &&
  builderSource.includes('fieldLabelErrors[selectedComponent.id] ? \'field-label-hint\' : undefined') &&
  builderSource.includes('id="field-label-hint"'),
  'the field-name editor must expose its invalid state and hint to assistive technology')
assert.ok(builderSource.includes(':data-field-id="element.id"') &&
  builderSource.includes("import { computed, nextTick, onBeforeUnmount, onMounted, onUpdated, reactive, ref, watch } from 'vue'"),
  'field cards must expose stable ids and the builder must import nextTick for focus navigation')
const propRenameSection = section('const fieldPropEdits = reactive(new Map())', 'function ensureCanvasModel')
assert.ok(propRenameSection.includes('fieldPropEdits.has(field.id)') &&
  propRenameSection.includes('lastProp: field.prop || \'\'') &&
  propRenameSection.includes('Object.prototype.hasOwnProperty.call(canvasModel, edit.lastProp)') &&
  propRenameSection.includes('reconcileFieldPropEdits()') &&
  propRenameSection.includes('if (!nextProp || fieldKeyErrors.value[field.id]) return'),
  'renaming a field key must move the authored canvas value only to a valid, unique new key')
assert.ok(propRenameSection.includes('edit.lastProp === field.prop || fieldKeyErrors.value[field.id]') &&
  propRenameSection.includes('canvasModel[entry.field.prop] = entry.value') &&
  propRenameSection.includes('for (const entry of pending) delete canvasModel[entry.edit.lastProp]') &&
  propRenameSection.includes('entry.edit.lastProp = entry.field.prop'),
  'clearing a temporary duplicate-key conflict must replay every valid pending field-key migration')
assert.ok(builderSource.includes('const reservedFieldKeys = new Map()') &&
  builderSource.includes("reservedFieldKeys.set(edit.lastProp, field.id)") &&
  builderSource.includes('仍被待迁移字段占用') &&
  propRenameSection.includes('while (progressed)') &&
  propRenameSection.includes('progressed = true'),
  'pending old field keys must be reserved against new collisions and reconciliation must continue after conflicts clear')
assert.ok(builderSource.includes(':model-value="selectedComponent.prop"') &&
  builderSource.includes('@update:model-value="value => renameFieldProp(selectedComponent, value)"') &&
  builderSource.includes('@focus="beginFieldPropEdit(selectedComponent)"') &&
  builderSource.includes('@blur="finishFieldPropEdit(selectedComponent)"') &&
  !builderSource.includes('v-model="selectedComponent.prop"'),
  'the field key input must track an explicit rename session instead of mutating the prop directly')
assert.ok(builderSource.includes('function reconcileFieldPropEdits') &&
  builderSource.includes('reconcileFieldPropEdits()'),
  'the builder must reconcile all valid pending key migrations whenever a collision clears')
assert.ok(builderSource.includes('fieldPropEdits.clear()') && builderSource.includes('fieldPropEdits.delete(removed.id)'),
  'reset and field removal must drop stale key-rename state')
const movedValues = { oldKey: ['a', 'b'] }
assert.equal(moveWorkflowFieldValue(movedValues, 'oldKey', 'newKey'), true)
assert.deepEqual(movedValues, { newKey: ['a', 'b'] },
  'moveWorkflowFieldValue must carry array values to the renamed key')
assert.equal(moveWorkflowFieldValue(movedValues, 'missing', 'next'), false)
assert.equal(moveWorkflowFieldValue(movedValues, 'newKey', 'newKey'), false)
assert.deepEqual(movedValues, { newKey: ['a', 'b'] },
  'invalid migration requests must leave the canvas model untouched')

let generatedFieldIds = 0
const idFields = [
  { id: 'same' },
  { id: 'same' },
  { id: '  padded  ' },
  { id: 42 },
  { id: '   ' },
  { id: undefined }
]
assignUniqueWorkflowFieldIds(idFields, () => `generated-${++generatedFieldIds}`)
assert.deepEqual(idFields.map(field => field.id), ['same', 'generated-1', 'padded', '42', 'generated-2', 'generated-3'],
  'field ids must be trimmed strings and duplicate/missing ids must get fresh ids')
const collidingIds = [{ id: 'taken' }, { id: 'taken' }]
const generatedCandidates = ['taken', 'taken', 'fresh']
assignUniqueWorkflowFieldIds(collidingIds, () => generatedCandidates.shift())
assert.deepEqual(collidingIds.map(field => field.id), ['taken', 'fresh'],
  'a generated id that collides with an already used id must be retried')
assert.ok(normalizeFieldsSection.includes('return assignUniqueWorkflowFieldIds(normalized, makeFieldId)'),
  'Form Studio must assign unique string ids after normalizing imported or restored fields')
assert.ok(!normalizeFieldsSection.includes('field.id = raw.id || makeFieldId()'),
  'Form Studio must not trust duplicate or non-string raw ids')
assert.ok(builderSource.includes("const id = typeof field.id === 'string' ? field.id : ''") &&
  builderSource.includes('if (id.startsWith(\'field-\'))'),
  'field serial scanning must tolerate legacy non-string ids')
assert.ok(builderSource.includes('assignUniqueWorkflowFieldIds') &&
  builderSource.includes('return assignUniqueWorkflowFieldIds(normalized, makeFieldId)'),
  'Form Studio must import and use the shared field id normalizer')

const appLayoutSource = read('src/layout/index.vue')
const tabActionTriggers = appLayoutSource.match(
  /class="extra-btn" role="button" tabindex="0" aria-label="标签页操作" title="标签页操作"/g
) || []
assert.equal(tabActionTriggers.length, 2,
  'both desktop and mobile tab action dropdown triggers must expose an accessible name')

assert.ok(appLayoutSource.includes("overflow.setAttribute('aria-label', '更多导航菜单')") &&
  appLayoutSource.includes('new MutationObserver(syncTopMenuA11y)') &&
  appLayoutSource.includes('@media (max-width: 1023px)') &&
  appLayoutSource.includes('flex-wrap: wrap') &&
  appLayoutSource.includes('order: 2') &&
  appLayoutSource.includes('overflow-x: visible'),
  'the narrow-screen top navigation must wrap into a second row and label the Element Plus overflow submenu')
assert.ok(appLayoutSource.lastIndexOf('</style>') > appLayoutSource.indexOf('@media (max-width: 1023px)') &&
  appLayoutSource.lastIndexOf('</style>') > appLayoutSource.indexOf('.page-loading {'),
  'all layout CSS, including page-loading and the narrow-screen navigation rule, must stay inside the scoped style block')
assert.ok(appLayoutSource.includes("document.addEventListener('keydown', handleTopNavKeydown, true)") &&
  appLayoutSource.includes("document.removeEventListener('keydown', handleTopNavKeydown, true)") &&
  appLayoutSource.includes('getVisibleTopSubmenuItems') &&
  appLayoutSource.includes("if (item.tabIndex !== 0) item.tabIndex = 0") &&
  appLayoutSource.includes('current.classList.contains(\'el-sub-menu\')') &&
  appLayoutSource.includes("event.key === 'ArrowRight'") &&
  appLayoutSource.includes("event.key === 'ArrowLeft'") &&
  appLayoutSource.includes("event.key === 'Home'") &&
  appLayoutSource.includes("event.key === 'End'") &&
  appLayoutSource.includes('.el-menu-item:focus-visible'),
  'the responsive top navigation must stay Tab reachable after Element Plus rerenders it and expose arrow/Enter menu keys')
assert.ok(appLayoutSource.includes(':global(.el-menu--popup .el-menu-item:focus-visible)'),
  'teleported submenu items must also keep a visible keyboard focus ring')
assert.ok(appLayoutSource.includes("submenu.hasAttribute('ariahaspopup')") &&
  appLayoutSource.includes("submenu.setAttribute('aria-haspopup', 'menu')") &&
  appLayoutSource.includes("submenu.removeAttribute('ariahaspopup')"),
  'top navigation submenu triggers must replace Element Plus\' malformed ariahaspopup attribute with aria-haspopup')
assert.ok(appLayoutSource.includes("item.classList.contains('is-active')") &&
  appLayoutSource.includes("item.setAttribute('aria-current', 'page')") &&
  appLayoutSource.includes("item.removeAttribute('aria-current')"),
  'the active top navigation item must announce the current page and stale aria-current values must be removed')
assert.ok(!appLayoutSource.includes('<div class="action-btn"') &&
  !appLayoutSource.includes('<div class="collapse-btn"') &&
  (appLayoutSource.match(/<button type="button" class="action-btn"/g) || []).length === 10 &&
  appLayoutSource.includes('<button type="button" class="collapse-btn"') &&
  appLayoutSource.includes(':aria-label="isCollapse ? \'展开侧边栏\' : \'收起侧边栏\'"') &&
  appLayoutSource.includes('aria-label="消息通知"') &&
  appLayoutSource.includes('const toggleLayoutMode = async () =>') &&
  appLayoutSource.includes('const nextLabel = layoutMode.value === \'horizontal\' ? \'切换到侧边栏模式\' : \'切换到顶部菜单模式\'') &&
  appLayoutSource.includes('.action-btn[aria-label="${nextLabel}"]') &&
  appLayoutSource.includes('?.focus()'),
  'layout header icon actions must be native buttons with accessible names instead of clickable divs')
const topNavPopupSource = appLayoutSource.slice(
  appLayoutSource.indexOf("if (current?.closest?.('.el-menu--popup'))"),
  appLayoutSource.indexOf('const sidebarWidth = computed')
)
assert.ok(topNavPopupSource.length > 0 &&
  topNavPopupSource.includes("event.key === 'Tab'") &&
  topNavPopupSource.includes('event.shiftKey ? -1 : 1') &&
  topNavPopupSource.includes('next?.focus()'),
  'Tab and Shift+Tab out of an open top-nav submenu must close it and move to the next/previous top-level item')

assert.ok(builderSource.includes("const draftSaveError = ref('')") &&
  builderSource.includes("draftSaveError.value = '草稿保存失败：本机存储不可用，请先导出 JSON'") &&
  builderSource.includes("draftSaveError.value = ''"),
  'draft save failures must be tracked and cleared after a successful write')
assert.ok(builderSource.includes(":class=\"{ 'is-error': Boolean(draftSaveError) }\"") &&
  builderSource.includes('.save-status.is-error') &&
  builderSource.includes('draftSaveError.value || (savedAt.value ?'),
  'save-status must visibly and accessibly switch to the storage failure state')

assert.ok(builderSource.includes(':data-preview-field-id="element.id"') &&
  builderSource.includes('function focusPreviewField(field)') &&
  builderSource.includes('node.dataset.previewFieldId === field.id') &&
  builderSource.includes('tabindex]:not([tabindex="-1"])') &&
  builderSource.includes("control.scrollIntoView({ block: 'center', behavior: 'smooth' })"),
  'preview validation must be able to locate and reveal the first invalid field')
assert.ok(builderSource.includes('wrapper.querySelector(\'[data-preview-focus="true"]:not(:disabled)\')') &&
  builderSource.includes(':not([tabindex="-1"]):not(:disabled)') &&
  fieldControlSource.includes('data-preview-focus="true"'),
  'preview focus must skip disabled controls and prefer the enabled add-row control for an empty table')
const submitPreviewSection = section('function submitPreview', 'async function copyPreviewData')
assert.ok(submitPreviewSection.includes('let firstInvalid = null') &&
  submitPreviewSection.includes('if (!firstInvalid) firstInvalid = field') &&
  submitPreviewSection.includes('focusPreviewField(firstInvalid)') &&
  submitPreviewSection.includes('formatWorkflowPreviewData(previewModel)') &&
  submitPreviewSection.indexOf('focusPreviewField(firstInvalid)') < submitPreviewSection.indexOf('previewDataVisible.value = true'),
  'invalid preview submit must focus the first invalid field before reporting success')
assert.ok(submitPreviewSection.includes('ElMessage.closeAll()') &&
  submitPreviewSection.indexOf('ElMessage.closeAll()') > submitPreviewSection.indexOf('focusPreviewField(firstInvalid)') &&
  submitPreviewSection.indexOf('ElMessage.closeAll()') < submitPreviewSection.indexOf('previewDataVisible.value = true'),
  'a successful preview must dismiss the stale validation warning from the previous attempt')
const previewDataDialogSection = section('v-model="previewDataVisible"', '<el-dialog v-model="libraryVisible"')
assert.ok(previewDataDialogSection.includes('class="preview-data-json"') &&
  previewDataDialogSection.includes('tabindex="0"') &&
  previewDataDialogSection.includes('aria-label="表单数据 JSON"') &&
  previewDataDialogSection.includes('已折叠 {{ previewFoldedCount }} 个图片数据') &&
  previewDataDialogSection.includes('@click="copyPreviewData">复制完整 JSON') &&
  previewDataDialogSection.includes('@closed="handlePreviewDataClosed"') &&
  previewDataDialogSection.includes('@click="completePreviewData">完成') &&
  builderSource.includes('const closePreviewAfterData = ref(false)') &&
  builderSource.includes('if (closePreviewAfterData.value) previewVisible.value = false') &&
  builderSource.includes('closePreviewAfterData.value = false') &&
  !builderSource.includes("ElMessageBox.alert(html, '表单数据预览'"),
  'valid preview data must use a bounded scrollable dialog instead of injecting image payloads into an unbounded message box')
assert.ok(section('function completePreviewData', 'async function copyPreviewData').includes('previewDataVisible.value = false') &&
  !previewDataDialogSection.includes('@closed="previewVisible = false"'),
  'Esc/X/overlay dismissal of the data dialog must leave the form preview open; only explicit 完成 may close both dialogs')
assert.ok(section('async function copyPreviewData', 'function focusInvalidField')
  .includes('copyTextToClipboard(previewDataRaw.value)') &&
  builderSource.includes("ElMessage.success('完整 JSON 已复制')"),
  'the data dialog must copy the original full JSON rather than the folded display text')

assert.ok(builderSource.includes('const librarySearch = ref(\'\')') &&
  builderSource.includes('const filteredLibraryList = computed(() => filterWorkflowLibraryForms(libraryList.value, librarySearch.value))') &&
  builderSource.includes('v-model="librarySearch"') &&
  builderSource.includes('v-for="form in filteredLibraryList"') &&
  builderSource.includes('没有匹配“{{ librarySearch.trim() }}”的表单') &&
  builderSource.includes('显示 {{ filteredLibraryList.length }} / {{ libraryList.length }} 个'),
  'library dialog must expose keyboard-accessible search, live counts and an empty-match state')
assert.ok(builderSource.includes('const filteredPaletteCount = computed(() =>') &&
  builderSource.includes('class="palette-search-count"') &&
  builderSource.includes('role="status"') &&
  builderSource.includes('aria-live="polite"') &&
  builderSource.includes('aria-atomic="true"') &&
  builderSource.includes('找到 {{ filteredPaletteCount }} 个组件') &&
  builderSource.includes('.palette-search-count {'),
  'palette search must announce the matching component count in a live status region')
assert.ok(builderSource.includes('ref="paletteSearchInput"') &&
  builderSource.includes('placeholder="搜索组件（按 /）"') &&
  builderSource.includes('aria-keyshortcuts="Control+K Meta+K /"') &&
  builderSource.includes('const paletteSearchInput = ref(null)') &&
  shortcutSection.includes("key === 'k'") &&
  shortcutSection.includes("event.key === '/'") &&
  shortcutSection.includes('focusPaletteSearch()') &&
  builderSource.includes('function focusPaletteSearch()') &&
  builderSource.includes('paletteSearchInput.value?.select?.()') &&
  builderSource.includes("event.target === paletteSearchInput.value?.input"),
  'palette search must be reachable by Ctrl/Cmd+K or slash without stealing keys from editable fields')
assert.ok(builderSource.includes("const paletteActiveType = ref('')") &&
  builderSource.includes('const filteredPaletteItems = computed') &&
  builderSource.includes(':tabindex="paletteActiveType === item.type ? 0 : -1"') &&
  builderSource.includes('@keydown="handlePaletteSearchKeydown"') &&
  builderSource.includes('@keydown="handlePaletteCardKeydown($event, item.type)"') &&
  builderSource.includes('function focusPaletteItemAt(index)') &&
  builderSource.includes('function handlePaletteSearchKeydown(event)') &&
  builderSource.includes('function handlePaletteCardKeydown(event, type)') &&
  builderSource.includes("event.key === 'ArrowDown'") &&
  builderSource.includes("event.key === 'Home'") &&
  builderSource.includes("event.key === 'End'") &&
  builderSource.includes('aria-controls="palette-list"') &&
  builderSource.includes('id="palette-list"'),
  'palette results must use one tab stop with Arrow/Home/End roving focus and a list-controls relationship')
assert.ok(
  section('function handlePaletteSearchKeydown', 'function handlePaletteCardKeydown').includes("event.key === 'Escape' && paletteQuery.value") &&
  builderSource.includes("paletteQuery.value = ''") &&
  builderSource.includes('paletteActiveType.value = null'),
  'Escape in a filtered palette search should clear only the query and restore the full component list'
)
assert.ok(
  section('function handleLibrarySearchKeydown', 'function handlePaletteCardKeydown').includes("event.key !== 'Escape' || !librarySearch.value") &&
  builderSource.includes('@keydown="handleLibrarySearchKeydown"') &&
  builderSource.includes("event.stopPropagation()") &&
  builderSource.includes("librarySearch.value = ''"),
  'Escape in a filtered library search should clear the query without dismissing the dialog'
)
assert.ok(
  section('function handlePaletteCardKeydown', 'function handleCanvasDrop').includes("event.key === 'Escape'") &&
  section('function handlePaletteCardKeydown', 'function handleCanvasDrop').includes('nextTick(() => paletteSearchInput.value?.focus())'),
  'Escape on a palette result should clear the query and return focus to the search field'
)
assert.ok(
  builderSource.includes('<dt>清空组件搜索</dt><dd>在搜索框或结果卡按 <kbd>Esc</kbd></dd>') &&
  builderSource.includes('↓ 进入结果，Esc 返回搜索'),
  'the search input title and shortcut help should describe Escape from both the search box and a result card'
)
assert.ok(
  builderSource.includes('@click="selectComponent(element)"') &&
  builderSource.includes('@focus="selectComponent(element)"') &&
  section('function selectComponent', 'function moveComponent').includes('selectedId.value = field.id'),
  'focusing a field card must make it the selected field so keyboard shortcuts act on the focused card'
)
assert.ok(
  builderSource.includes('class="shortcut-help-button"') &&
  builderSource.includes('aria-keyshortcuts="?"') &&
  builderSource.includes('v-model="shortcutHelpVisible"') &&
  builderSource.includes('title="Form Studio 快捷键"') &&
  builderSource.includes('@closed="restoreShortcutHelpFocus"') &&
  builderSource.includes('class="shortcut-list"') &&
  builderSource.includes('<kbd>Ctrl</kbd>/<kbd>⌘</kbd> + <kbd>D</kbd>') &&
  shortcutSection.includes("event.key === '?'") &&
  shortcutSection.includes('isEditableTarget(event.target)') &&
  shortcutSection.includes('openShortcutHelp()') &&
  builderSource.includes('function openShortcutHelp()') &&
  builderSource.includes('function restoreShortcutHelpFocus()'),
  'Form Studio should expose a discoverable shortcut guide via question mark without stealing text input'
)
const openLibrarySection = section('async function loadLibraryList', 'function loadFromLibrary')
assert.ok(openLibrarySection.includes("librarySearch.value = ''") &&
  openLibrarySection.includes('nextTick(() => librarySearchInput.value?.focus())'),
  'library dialog should reset and focus the search field on each open')
assert.ok(builderSource.includes("const libraryListError = ref('')") &&
  builderSource.includes("libraryListError.value = '表单库加载失败'") &&
  builderSource.includes('<p role="alert">{{ libraryListError }}，请重试</p>') &&
  builderSource.includes('@click="loadLibraryList">重试</el-button>') &&
  builderSource.includes('async function loadLibraryList()'),
  'library dialog must show an error state with retry instead of a deceptive empty state')
assert.ok(builderSource.includes("import { hasPermission } from '@/utils/permission'") &&
  builderSource.includes("const canDeleteLibraryForm = computed(() => hasPermission('system:workflow:delete'))") &&
  builderSource.includes('class="library-item-row"') &&
  builderSource.includes('class="library-delete-button"') &&
  builderSource.includes('@click="deleteLibraryForm(form)"'),
  'library rows must expose a permission-gated delete action without nesting buttons')
const deleteLibrarySection = section('async function deleteLibraryForm', 'function loadFromLibrary')
assert.ok(deleteLibrarySection.includes('await ElMessageBox.confirm(`删除表单“${form.formName || \'未命名表单\'}”后将无法恢复，确定吗？`, \'删除表单\'') &&
  deleteLibrarySection.includes('await request.delete(`/system/form-definition/${form.formId}`)') &&
  deleteLibrarySection.includes('await loadLibraryList()') &&
  deleteLibrarySection.includes('libraryDeletingId.value = null'),
  'deleting a library form must confirm, call the delete endpoint, refresh the list, and reset loading')
assert.ok(builderSource.includes('aria-label="复制 JSON" @click="copyJson"') &&
  builderSource.includes('async function copyJson()') &&
  builderSource.includes('await copyTextToClipboard(buildJsonExport())') &&
  builderSource.includes("ElMessage.success('JSON 已复制')") &&
  builderSource.includes("ElMessage.error('复制失败，请使用导出 JSON')"),
  'the toolbar must expose clipboard copy JSON and report success or failure')
assert.ok(builderSource.includes('function buildJsonExport()') &&
  builderSource.includes('function exportJson()') &&
  section('function exportJson', 'function confirmCanvasReplacement').includes('const payload = buildJsonExport()'),
  'export and clipboard copy must share the same JSON payload builder')
assert.ok(builderSource.includes('function buildExportFileName()') &&
  builderSource.includes('.trim()') &&
  builderSource.includes(".replace(/^\\.+/, '')") &&
  builderSource.includes("return `${base || 'form'}.json`") &&
  builderSource.includes('link.download = buildExportFileName()') &&
  builderSource.includes('document.body.appendChild(link)') &&
  builderSource.includes('link.remove()') &&
  builderSource.includes('setTimeout(() => URL.revokeObjectURL(url), 0)'),
  'export filename must trim whitespace/leading dots and revoke its blob URL after the click is processed')
assert.ok(builderSource.includes('async function copyTextToClipboard(text)') &&
  builderSource.includes('await navigator.clipboard.writeText(text)') &&
  builderSource.includes("document.execCommand('copy')") &&
  builderSource.includes("textarea.style.position = 'fixed'"),
  'copy JSON must use the Clipboard API with a temporary-textarea fallback')
assert.ok(builderSource.includes('const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null') &&
  builderSource.includes('finally {') &&
  builderSource.includes('if (previousFocus?.isConnected) previousFocus.focus({ preventScroll: true })'),
  'copy-textarea fallback must return focus to the previously focused control')
assert.ok(builderSource.includes('aria-label="从剪贴板导入 JSON" @click="importFromClipboard"') &&
  builderSource.includes('async function importFromClipboard()') &&
  builderSource.includes('navigator.clipboard?.readText') &&
  builderSource.includes('await navigator.clipboard.readText()') &&
  builderSource.includes("ElMessage.warning('剪贴板为空，请先复制表单 JSON')") &&
  builderSource.includes("ElMessage.error('无法读取剪贴板，请使用导入选择 JSON 文件')"),
  'the toolbar must offer clipboard JSON import with empty and permission error handling')
assert.ok(builderSource.includes('function importJsonText(rawText)') &&
  builderSource.includes('reader.onload = () => importJsonText(reader.result)') &&
  builderSource.includes('importJsonText(text)'),
  'file and clipboard import must share the same JSON text import path')
assert.ok(
  builderSource.includes("['tabs', 'steps'].includes(element.type)") &&
  builderSource.includes('canvas-help-${element.id}') &&
  builderSource.includes('preview-help-${element.id}') &&
  (builderSource.match(/class="field-help">\{\{ element\.help \}\}<\/div>/g) || []).length >= 6 &&
  builderSource.includes('<FieldControl :field="element" :described-by="element.help ? `canvas-help-${element.id}` : undefined" />') &&
  builderSource.includes('<FieldControl :field="element" :described-by="element.help ? `preview-help-${element.id}` : undefined" />'),
  'divider, tabs and steps must render their configured help in canvas and preview (and expose it as described-by)'
)

const normalizedStructural = normalizeWorkflowFormFields({
  fields: [
    { type: 'heading', label: '分组标题', help: '分组说明' },
    { type: 'divider', label: '分割线', help: '分割说明' },
    { type: 'tabs', label: '补充信息', help: '页签说明', tabs: [{ label: '页签一', content: '内容一' }] },
    { type: 'alert', label: '温馨提示', help: '提示内容', tone: 'warning' },
    { type: 'steps', label: '步骤条', help: '步骤说明', steps: [{ title: '步骤一', description: '说明' }], activeStep: 1 },
    { type: 'input', label: '姓名', name: 'name', required: true }
  ]
})
assert.deepEqual(normalizedStructural.map(field => field.type), ['heading', 'divider', 'tabs', 'alert', 'steps', 'input'],
  'normalizing a library schema must retain every structural field')
assert.equal(normalizedStructural[2].tabs[0].content, '内容一')
assert.equal(normalizedStructural[3].help, '提示内容')
assert.equal(normalizedStructural[4].activeStep, 1)
assert.deepEqual(Object.keys(buildWorkflowFormRules(normalizedStructural)), ['name'],
  'structural fields must not produce workflow validation rules')

const libraryBuilderSection = section('function buildLibrarySchema', 'async function saveToLibrary')
assert.ok(!libraryBuilderSection.includes('.filter(field => !isStructural(field.type))'),
  'library serialization must not discard structural fields from its runtime fields list')
assert.ok(libraryBuilderSection.includes('if (isStructural(field.type))') &&
  libraryBuilderSection.includes('structural.tabs =') &&
  libraryBuilderSection.includes('structural.tone =') &&
  libraryBuilderSection.includes('structural.steps =') &&
  libraryBuilderSection.includes('structural.activeStep ='),
  'library serialization must copy structural tabs/steps/activeStep/tone into runtime fields')

for (const [name, source, helpPrefix, containerClass] of [
  ['start-process', startSource, 'start-form-help', 'form-structural-field'],
  ['task', taskSource, 'task-form-help', 'task-structural-field']
]) {
  assert.ok(source.includes('function isStructuralField(field)') &&
    source.includes('v-if="isStructuralField(field)"') &&
    source.includes("field.type === 'heading'") &&
    source.includes("field.type === 'divider'") &&
    source.includes(`class="${containerClass}"`),
    `${name} must explicitly render structural fields instead of wrapping them as form items`)
  assert.ok(source.includes('field.type !== \'alert\'') &&
    source.includes(`${helpPrefix}-\${index}`),
    `${name} must expose structural help ids without duplicating alert help`)
}

const sampleResetSection = section('function loadSample', 'function restoreSample')
assert.ok(sampleResetSection.includes('resetHistory()'),
  'loading the sample must start a fresh undo history instead of undoing into the previous document')
const clearResetSection = section('function clearCanvas', 'function getStorageKey')
assert.ok(clearResetSection.includes('resetHistory()'),
  'clearing the canvas after confirmation must start a fresh undo history')
const replacementResetSection = section('function importJsonText', 'function openPreview')
assert.ok(replacementResetSection.includes('resetHistory()'),
  'replacing the canvas through JSON import must reset history after the replacement is applied')
const libraryResetSection = section('function loadFromLibrary', 'watch([formName')
assert.ok(libraryResetSection.includes('resetHistory()'),
  'loading a saved form from the library must start a fresh undo history')
const resetHistorySection = section('function resetHistory', 'function restoreHistory')
assert.ok(resetHistorySection.includes('draftRevision += 1') &&
  resetHistorySection.indexOf('draftRevision += 1') < resetHistorySection.indexOf('history.value = [snapshotDraft()]'),
  'resetHistory must invalidate the cached snapshot before capturing the new document baseline')
const restoreHistorySection = section('function restoreHistory', 'function undo')
assert.ok(restoreHistorySection.includes('card.dataset.fieldId === selectedId.value') &&
  restoreHistorySection.includes('selectedCard.focus({ preventScroll: true })') &&
  restoreHistorySection.includes("document.querySelector('.empty-state')?.focus({ preventScroll: true })"),
  'undo/redo must move keyboard focus to the restored selected field (or the empty-state prompt)')
const addComponentSection = section('function addComponent', 'function guardInvalidTreeJsonSelection')
const duplicateComponentSection = section('function duplicateComponent', 'function removeComponent')
assert.ok(addComponentSection.includes('focusFieldCard(field.id)') &&
  duplicateComponentSection.includes('focusFieldCard(copy.id)') &&
  builderSource.includes('function focusFieldCard(fieldId)') &&
  builderSource.includes('card.focus({ preventScroll: true })') &&
  builderSource.includes("card.scrollIntoView({ block: 'nearest' })"),
  'adding or duplicating a field must focus the newly selected field card')
assert.ok(sampleResetSection.includes('focusFieldCard(selectedId.value)') &&
  replacementResetSection.includes('focusFieldCard(selectedId.value)') &&
  libraryResetSection.includes('focusFieldCard(selectedId.value)'),
  'loading a sample, importing JSON or loading a saved library form must focus its first selected field')
assert.ok(builderSource.includes('.form-title-input:focus-visible') &&
  builderSource.includes('.form-desc-input:focus-visible') &&
  builderSource.includes('outline: 2px solid #0a84ff'),
  'borderless form title and description inputs must retain a visible keyboard focus indicator')
assert.ok(builderSource.includes('<template #header="{ titleId }">') &&
  builderSource.includes('<h2 :id="titleId" class="preview-dialog-title">') &&
  builderSource.includes('.preview-dialog-title { margin: 3px 0 0;'),
  'the preview dialog must connect Element Plus titleId to its rendered title so the dialog has an accessible name')
assert.ok(builderSource.includes('class="library-list-dialog"') &&
  builderSource.includes(':global(.preview-data-dialog),') &&
  builderSource.includes(':global(.shortcut-help-dialog),') &&
  builderSource.includes(':global(.library-list-dialog) { max-width: calc(100vw - 24px); }') &&
  builderSource.includes('.shortcut-row dt { flex: 0 0 auto; color: #1d1d1f; font-size: 13px; font-weight: 600; white-space: nowrap; }'),
  'all Form Studio dialogs must cap their width inside a phone viewport')
assert.ok(builderSource.includes('<section class="glass-panel palette-panel" aria-label="组件库">') &&
  builderSource.includes('<section class="workspace" aria-label="表单画布">') &&
  builderSource.includes('<section class="glass-panel inspector-panel" aria-label="属性检查器">') &&
  !builderSource.includes('<main class="workspace">') &&
  !builderSource.includes('<aside class="glass-panel palette-panel">') &&
  !builderSource.includes('<aside class="glass-panel inspector-panel">') &&
  !builderSource.includes('</main>'),
  'Form Studio panels must be named regions without a nested main landmark')
assert.ok((appLayoutSource.match(/active-text-color="#0b63ce"/g) || []).length === 2 &&
  appLayoutSource.includes('role="navigation" aria-label="主导航"') &&
  (appLayoutSource.match(/class="tabs-container" role="region" aria-label="已打开页面"/g) || []).length === 2 &&
  (appLayoutSource.match(/<el-avatar :size="28" alt="" /g) || []).length === 2 &&
  appLayoutSource.includes('color: #666666;'),
  'navigation landmarks, decorative user avatars and active/tab text must meet the accessible contrast and landmark contract')
assert.ok(!builderSource.includes('#86868b') &&
  builderSource.includes('color: #636366;') &&
  builderSource.includes(':global(.preview-dialog .el-select__placeholder.is-transparent) { color: #6b7280; background-color: #fff; }') &&
  fieldControlSource.includes('color: #2c7a1f') &&
  fieldControlSource.includes('color: #6b7280') &&
  fieldControlSource.includes('color: #0b63ce') &&
  fieldControlSource.includes('.studio-table-field :deep(.el-table__empty-text)') &&
  fieldControlSource.includes('.studio-table-field :deep(.studio-table-add)'),
  'muted Form Studio labels must remain readable and step/placeholder text must clear WCAG AA contrast')

const addOptionSection = section('function addOption', 'function removeOption')
const removeOptionSection = section('function removeOption', 'const optionValueDrafts = reactive')
const moveOptionSection = section('function moveOption', 'function applyTreeJsonDraft')
const addTabSection = section('function addTab', 'function removeTab')
const removeTabSection = section('function removeTab', 'function addStep')
const addStepSection = section('function addStep', 'function removeStep')
const removeStepSection = section('function removeStep', 'function handlePaletteDragStart')
assert.ok(builderSource.includes('function focusRepeatableEditorRow(selector, index, fallbackSelector = \'\')') &&
  builderSource.includes("row?.querySelector('input, textarea') || (fallbackSelector ? document.querySelector(fallbackSelector) : null)") &&
  builderSource.includes('target.scrollIntoView({ block: \'nearest\' })'),
  'repeatable editor rows must focus and reveal their neighbour input after add/remove')
assert.ok(addOptionSection.includes("focusRepeatableEditorRow('.inspector-panel .option-row', field.options.length - 1)") &&
  removeOptionSection.includes('focusRepeatableEditorRow(') &&
  removeOptionSection.includes("'.inspector-panel .option-row'") &&
  removeOptionSection.includes('.inspector-panel .option-head .tiny-link') &&
  moveOptionSection.includes("focusRepeatableEditorRow('.inspector-panel .option-row', target)") &&
  addTabSection.includes("focusRepeatableEditorRow('.inspector-panel .tab-editor-row'") &&
  removeTabSection.includes("focusRepeatableEditorRow('.inspector-panel .tab-editor-row'") &&
  addStepSection.includes("focusRepeatableEditorRow('.inspector-panel .tab-editor-row'") &&
  removeStepSection.includes("focusRepeatableEditorRow('.inspector-panel .tab-editor-row'"),
  'adding/removing options, tabs and steps must keep keyboard focus inside the edited field instead of dropping to body')

const tableFocusStart = fieldControlSource.indexOf('function focusTableRowInput')
const tableFocusEnd = fieldControlSource.indexOf('function isTableChoiceChecked', tableFocusStart)
const tableFocusSection = fieldControlSource.slice(tableFocusStart, tableFocusEnd)
assert.ok(fieldControlSource.includes('ref="tableFieldRef"') &&
  fieldControlSource.includes('function focusTableRowInput(rowIndex)') &&
  fieldControlSource.includes("root.querySelectorAll('.el-table__body-wrapper tbody tr')") &&
  tableFocusSection.includes('focusTableRowInput(rows.length)') &&
  tableFocusSection.includes('focusTableRowInput(rowIndex + 1)') &&
  tableFocusSection.includes('focusTableRowInput(target)') &&
  tableFocusSection.includes('focusTableRowInput(Math.min(rowIndex, rows.length - 1))') &&
  fieldControlSource.includes("root.querySelector('.studio-table-add')"),
  'adding, duplicating, moving and removing table rows must focus the affected row input, then the add-row button when the table is empty')
assert.ok(fieldControlSource.includes('function syncTableScrollAriaState()') &&
  fieldControlSource.includes("root.querySelectorAll('.el-table__body-wrapper .el-scrollbar__wrap')") &&
  fieldControlSource.includes("scroller.setAttribute('tabindex', '0')") &&
  fieldControlSource.includes("scroller.setAttribute('role', 'group')") &&
  fieldControlSource.includes('表格横向滚动区域') &&
  fieldControlSource.includes("scroller.removeAttribute('tabindex')") &&
  fieldControlSource.includes('syncTableScrollAriaState()') &&
  fieldControlSource.includes('.el-table__body-wrapper .el-scrollbar__wrap:focus-visible'),
  'overflowing table scroll regions must be keyboard-focusable with a name and visible focus ring, then removed when no longer scrollable')

const targetSizeSource = read('src/views/tool/build/index.vue')
assert.ok(targetSizeSource.includes('.text-button { display: inline-flex; align-items: center; min-height: 24px;') &&
  targetSizeSource.includes('left: 8px;') &&
  targetSizeSource.includes('width: 24px;\n  height: 24px;'),
  'Form Studio text actions and field drag handles must keep a 24px minimum target size')

console.log('workflow form schema contract OK (normalization, defaults, validation, start/task wiring)')
