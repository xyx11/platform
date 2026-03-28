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
              :disabled="row.suspended"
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

        <el-alert
          v-if="startFormInfo"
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
            <template v-for="(field, index) in startFormSchema.fields" :key="field.id || index">
              <!-- 单行文本 -->
              <el-form-item 
                v-if="field.type === 'input'" 
                :label="field.label" 
                :prop="field.name"
                :rules="field.rules || []"
              >
                <el-input 
                  v-model="dynamicFormData[field.name]" 
                  :placeholder="field.placeholder || '请输入' + field.label"
                  :maxlength="field.maxlength || 100"
                />
              </el-form-item>

              <!-- 多行文本 -->
              <el-form-item 
                v-else-if="field.type === 'textarea'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-input
                  v-model="dynamicFormData[field.name]"
                  type="textarea"
                  :rows="field.rows || 3"
                  :placeholder="field.placeholder || '请输入' + field.label"
                />
              </el-form-item>

              <!-- 数字输入 -->
              <el-form-item 
                v-else-if="field.type === 'number'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-input-number 
                  v-model="dynamicFormData[field.name]" 
                  :min="field.min"
                  :max="field.max"
                  :step="field.step || 1"
                  :placeholder="field.placeholder || '请输入' + field.label"
                  style="width: 100%;"
                />
              </el-form-item>

              <!-- 下拉选择 -->
              <el-form-item 
                v-else-if="field.type === 'select'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-select 
                  v-model="dynamicFormData[field.name]" 
                  :placeholder="field.placeholder || '请选择' + field.label"
                  style="width: 100%;"
                  :multiple="field.multiple"
                  :clearable="field.clearable !== false"
                >
                  <el-option
                    v-for="opt in field.options"
                    :key="opt.value"
                    :label="opt.label"
                    :value="opt.value"
                  />
                </el-select>
              </el-form-item>

              <!-- 单选框 -->
              <el-form-item 
                v-else-if="field.type === 'radio'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-radio-group v-model="dynamicFormData[field.name]">
                  <el-radio
                    v-for="opt in field.options"
                    :key="opt.value"
                    :label="opt.value"
                  >{{ opt.label }}</el-radio>
                </el-radio-group>
              </el-form-item>

              <!-- 日期选择 -->
              <el-form-item 
                v-else-if="field.type === 'date'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-date-picker
                  v-model="dynamicFormData[field.name]"
                  type="date"
                  :placeholder="field.placeholder || '选择日期'"
                  value-format="YYYY-MM-DD"
                  style="width: 100%;"
                />
              </el-form-item>

              <!-- 日期时间选择 -->
              <el-form-item 
                v-else-if="field.type === 'datetime'" 
                :label="field.label" 
                :prop="field.name"
              >
                <el-date-picker
                  v-model="dynamicFormData[field.name]"
                  type="datetime"
                  :placeholder="field.placeholder || '选择日期时间'"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  style="width: 100%;"
                />
              </el-form-item>
            </template>
          </el-form>
        </div>

        <el-empty v-else description="该流程无需填写表单" :image-size="80" />
      </el-form>

      <template #footer>
        <el-button @click="startDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitStart" :loading="starting">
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

const loading = ref(false)
const starting = ref(false)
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
  currentDefinition.value = { ...row }
  startForm.processDefinitionId = row.id
  startForm.processDefinitionKey = row.key
  startForm.businessKey = ''
  startForm.title = ''
  startForm.variables = {}

  // 加载启动表单配置
  try {
    const res = await request({
      url: `/system/workflow/form/start/${row.key}`,
      method: 'get'
    })
    if (res.data) {
      startFormInfo.value = res.data
      // 解析表单 Schema
      if (res.data.formSchema) {
        try {
          startFormSchema.value = typeof res.data.formSchema === 'string' 
            ? JSON.parse(res.data.formSchema) 
            : res.data.formSchema
        } catch (e) {
          console.error('解析表单 Schema 失败:', e)
          startFormSchema.value = null
        }
      }
    }
  } catch (error) {
    // 404 表示没有配置启动表单
    startFormInfo.value = null
    startFormSchema.value = null
  }

  startDialogVisible.value = true
}

// 关闭启动对话框
const handleStartDialogClose = () => {
  startFormRef.value?.resetFields()
  dynamicFormRef.value?.resetFields()
  startFormInfo.value = null
  startFormSchema.value = null
  Object.keys(dynamicFormData).forEach(key => delete dynamicFormData[key])
  Object.keys(dynamicFormRules).forEach(key => delete dynamicFormRules[key])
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

  :deep(.suspended-row) {
    background-color: #f5f7fa;
  }
}
</style>
