<template>
  <div class="app-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>发起新流程</span>
          <el-button type="primary" @click="refresh">
            <el-icon><Refresh /></el-icon> 刷新
          </el-button>
        </div>
      </template>

      <!-- 流程定义列表 -->
      <el-table :data="definitionList" v-loading="loading" style="width: 100%" :row-class-name="tableRowClassName">
        <el-table-column label="序号" type="index" width="60" align="center" />
        <el-table-column prop="name" label="流程名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="key" label="流程定义 Key" width="150" show-overflow-tooltip />
        <el-table-column prop="version" label="版本" width="80" />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.category === 'hr'" type="warning">人事</el-tag>
            <el-tag v-else-if="row.category === 'finance'" type="success">财务</el-tag>
            <el-tag v-else-if="row.category === 'admin'" type="info">行政</el-tag>
            <el-tag v-else-if="row.category === 'purchase'" type="danger">采购</el-tag>
            <el-tag v-else>其他</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.suspended ? 'danger' : 'success'">
              {{ row.suspended ? '已挂起' : '已激活' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="deploymentTime" label="部署时间" width="180" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button 
              type="primary" 
              size="small" 
              @click="handleStart(row)"
              :disabled="row.suspended || formLoading"
              :loading="formLoading && currentDefinition.id === row.id"
            >
              发起流程
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 启动流程对话框 -->
    <el-dialog
      v-model="startDialogVisible"
      :title="'发起流程：' + currentDefinition.name"
      width="800px"
      @close="handleStartDialogClose"
    >
      <el-form ref="startFormRef" :model="startForm" label-width="120px">
        <el-form-item label="流程信息">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="流程名称">{{ currentDefinition.name }}</el-descriptions-item>
            <el-descriptions-item label="流程版本">{{ currentDefinition.version }}</el-descriptions-item>
            <el-descriptions-item label="流程分类">
              <el-tag size="small" v-if="currentDefinition.category === 'hr'" type="warning">人事</el-tag>
              <el-tag size="small" v-else-if="currentDefinition.category === 'finance'" type="success">财务</el-tag>
              <el-tag size="small" v-else-if="currentDefinition.category === 'admin'" type="info">行政</el-tag>
              <el-tag size="small" v-else-if="currentDefinition.category === 'purchase'" type="danger">采购</el-tag>
              <el-tag size="small" v-else>其他</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-form-item>

        <el-divider content-position="left">业务信息</el-divider>

        <el-form-item label="业务单号" prop="businessKey">
          <el-input 
            v-model="startForm.businessKey" 
            placeholder="请输入业务单号（如：请假申请单号）"
            maxlength="64"
            show-word-limit
          />
          <div class="form-tip">用于关联业务数据，可不填</div>
        </el-form-item>

        <el-form-item label="流程标题" prop="title">
          <el-input 
            v-model="startForm.title" 
            placeholder="请输入流程标题（如：张三的请假申请）"
            maxlength="128"
            show-word-limit
          />
        </el-form-item>

        <!-- 启动表单区域 -->
        <el-divider content-position="left">表单填写</el-divider>

        <el-alert v-if="formLoadError" :title="formLoadError" type="error" :closable="false" show-icon>
          <template #default>
            <el-button type="primary" link @click="retryStartForm">重试</el-button>
          </template>
        </el-alert>

        <el-alert
          v-else-if="startFormInfo"
          title="请填写启动表单"
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 15px;"
        />

        <!-- 动态表单渲染区域 -->
        <div v-if="startFormSchema" class="form-renderer">
          <el-form 
            ref="dynamicFormRef"
            :model="dynamicFormData"
            label-width="120px"
            :rules="dynamicFormRules"
          >
            <template v-for="(field, index) in startFormSchema.fields" :key="field.id || field.name || index">
              <div v-if="isStructuralField(field)" class="form-structural-field">
                <template v-if="field.type === 'heading'">
                  <div class="runtime-form-heading">{{ field.label || '分组标题' }}</div>
                  <div v-if="field.help" class="form-tip">{{ field.help }}</div>
                </template>
                <template v-else-if="field.type === 'divider'">
                  <el-divider content-position="left">{{ field.label || '分割线' }}</el-divider>
                  <div v-if="field.help" class="form-tip">{{ field.help }}</div>
                </template>
                <template v-else>
                  <FieldControl
                    :field="field"
                    :described-by="field.help && field.type !== 'alert' ? `start-form-help-${index}` : undefined"
                  />
                  <div v-if="field.help && field.type !== 'alert'" :id="`start-form-help-${index}`" class="form-tip">{{ field.help }}</div>
                </template>
              </div>
              <el-form-item
                v-else
                :label="field.label"
                :prop="field.name"
                :required="field.required"
              >
                <FieldControl v-model="dynamicFormData[field.name]" :field="field" />
                <div v-if="field.help" class="form-tip">{{ field.help }}</div>
              </el-form-item>
            </template>
          </el-form>
        </div>

        <el-empty v-else-if="!formLoadError" description="该流程无需填写表单" :image-size="80" />
      </el-form>

      <template #footer>
        <el-button @click="startDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitStart" :loading="starting" :disabled="!!formLoadError">
          <el-icon><VideoPlay /></el-icon> 确认启动
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="StartProcess">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, VideoPlay } from '@element-plus/icons-vue'
import request from '@/utils/request'
import FieldControl from '@/views/tool/build/FieldControl.vue'
import {
  normalizeWorkflowFormFields,
  defaultWorkflowFieldValue,
  buildWorkflowFormRules
} from '@/utils/workflowFormSchema.mjs'

function isStructuralField(field) {
  return ['heading', 'divider', 'tabs', 'alert', 'steps'].includes(field?.type)
}

const loading = ref(false)
const starting = ref(false)
const formLoading = ref(false)
const formLoadError = ref('')
let formRequestId = 0
const startDialogVisible = ref(false)
const definitionList = ref([])
const currentDefinition = ref({})
const startFormRef = ref(null)
const dynamicFormRef = ref(null)

const startForm = reactive({
  processDefinitionId: '',
  processDefinitionKey: '',
  businessKey: '',
  title: '',
  variables: {}
})

const startFormInfo = ref(null)
const startFormSchema = ref(null)
const dynamicFormData = reactive({})
const dynamicFormRules = reactive({})

const resetDynamicForm = (fields = []) => {
  Object.keys(dynamicFormData).forEach(key => delete dynamicFormData[key])
  Object.keys(dynamicFormRules).forEach(key => delete dynamicFormRules[key])
  fields.forEach(field => {
    if (field.name) dynamicFormData[field.name] = defaultWorkflowFieldValue(field)
  })
  Object.assign(dynamicFormRules, buildWorkflowFormRules(fields))
}

// 获取流程定义列表
const getProcessDefinitions = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/system/workflow/definition/list',
      method: 'get'
    })
    definitionList.value = res.data?.records || res.data || []
  } catch (error) {
    ElMessage.error('获取流程定义列表失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 刷新
const refresh = () => {
  getProcessDefinitions()
}

// 发起流程
const handleStart = async (row) => {
  const requestId = ++formRequestId
  currentDefinition.value = { ...row }
  startForm.processDefinitionId = row.id
  startForm.processDefinitionKey = row.key
  startForm.businessKey = ''
  startForm.title = ''
  startForm.variables = {}

  // 加载启动表单配置
  startFormSchema.value = null
  resetDynamicForm([])
  formLoadError.value = ''
  formLoading.value = true
  try {
    const res = await request({
      url: `/system/workflow/form/start/${row.key}`,
      method: 'get'
    })
    if (requestId !== formRequestId) return
    if (res.data) {
      startFormInfo.value = res.data
      const fields = normalizeWorkflowFormFields(res.data.formContent ?? res.data.formSchema)
      startFormSchema.value = fields.length ? { fields } : null
      resetDynamicForm(fields)
    }
  } catch (error) {
    if (requestId !== formRequestId) return
    // 404 表示没有配置启动表单；其他失败不能伪装成“无需填写表单”。
    startFormInfo.value = null
    startFormSchema.value = null
    resetDynamicForm([])
    if (!(error?.response?.status === 404 || error?.status === 404)) {
      formLoadError.value = '启动表单加载失败，请重试'
      ElMessage.error('启动表单加载失败，请重试')
    }
  } finally {
    if (requestId === formRequestId) formLoading.value = false
  }

  startDialogVisible.value = true
}

const retryStartForm = () => {
  if (currentDefinition.value?.key) handleStart(currentDefinition.value)
}

// 关闭启动对话框
const handleStartDialogClose = () => {
  formRequestId += 1
  formLoading.value = false
  formLoadError.value = ''
  startFormRef.value?.resetFields()
  dynamicFormRef.value?.resetFields()
  startFormInfo.value = null
  startFormSchema.value = null
  resetDynamicForm([])
}

// 提交启动
const submitStart = async () => {
  if (!startFormRef.value) return

  let valid = true
  if (startFormRef.value) {
    await startFormRef.value.validate().catch(() => valid = false)
  }
  if (dynamicFormRef.value && valid) {
    await dynamicFormRef.value.validate().catch(() => valid = false)
  }

  if (valid) {
    starting.value = true
    try {
      // 合并表单数据到流程变量
      const variables = { ...startForm.variables }
      if (startFormSchema.value) {
        Object.keys(dynamicFormData).forEach(key => {
          variables[key] = dynamicFormData[key]
        })
      }
      if (startForm.title) {
        variables['title'] = startForm.title
      }

      await request({
        url: `/system/workflow/instance/start`,
        method: 'post',
        params: {
          processDefinitionId: startForm.processDefinitionId,
          businessKey: startForm.businessKey || ''
        },
        data: variables,
        headers: { 'Content-Type': 'application/json' }
      })

      ElMessage.success('流程启动成功')
      startDialogVisible.value = false
      getProcessDefinitions()
    } catch (error) {
      ElMessage.error('流程启动失败：' + error.message)
    } finally {
      starting.value = false
    }
  }
}

// 表格行样式
const tableRowClassName = ({ row }) => {
  if (row.suspended) {
    return 'suspended-row'
  }
  return ''
}

onMounted(() => {
  getProcessDefinitions()
})
</script>

<style scoped lang="scss">
.app-container {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .mt-4 {
    margin-top: 16px;
  }

  .form-tip {
    font-size: 12px;
    color: #909399;
    margin-top: 5px;
  }

  .form-renderer {
    padding: 10px 0;
  }

  .form-structural-field {
    margin-bottom: 18px;
  }

  .runtime-form-heading {
    color: #1d1d1f;
    font-size: 20px;
    font-weight: 650;
    letter-spacing: -.02em;
    line-height: 1.3;
  }

  .form-renderer :deep(.el-divider) {
    margin: 14px 0 10px;
  }

  :deep(.suspended-row) {
    background-color: #f5f7fa;
  }
}
</style>
