<template>
  <div class="task-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>任务管理</span>
          <el-radio-group v-model="activeTab" size="default" @change="switchTab">
            <el-radio-button label="todo">待办任务</el-radio-button>
            <el-radio-button label="done">已办任务</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <!-- 搜索表单 -->
      <el-form :inline="true" label-width="80px" class="mb-4">
        <el-form-item label="任务名称">
          <el-input v-model="queryParams.taskName" placeholder="请输入任务名称" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="queryParams.priority" placeholder="请选择优先级" clearable style="width: 120px">
            <el-option label="高" value="high" />
            <el-option label="普通" value="normal" />
            <el-option label="低" value="low" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon> 搜索
          </el-button>
          <el-button @click="resetSearch">
            <el-icon><Refresh /></el-icon> 重置
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 统计卡片 -->
      <el-row :gutter="16" class="mb-4">
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-item">
              <el-icon class="stat-icon" color="#409EFF"><Document /></el-icon>
              <div class="stat-content">
                <div class="stat-value">{{ stats.todoCount || 0 }}</div>
                <div class="stat-label">待办任务</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-item">
              <el-icon class="stat-icon" color="#67C23A"><Select /></el-icon>
              <div class="stat-content">
                <div class="stat-value">{{ stats.doneCount || 0 }}</div>
                <div class="stat-label">已办任务</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-item">
              <el-icon class="stat-icon" color="#E6A23C"><Warning /></el-icon>
              <div class="stat-content">
                <div class="stat-value">{{ stats.highPriorityCount || 0 }}</div>
                <div class="stat-label">高优先级</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-item">
              <el-icon class="stat-icon" color="#909399"><Clock /></el-icon>
              <div class="stat-content">
                <div class="stat-value">{{ stats.normalPriorityCount || 0 }}</div>
                <div class="stat-label">普通优先级</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 待办任务列表 -->
      <el-table v-if="activeTab === 'todo'" :data="todoList" v-loading="loading" border stripe>
        <el-table-column label="任务名称" prop="taskName" min-width="200" show-overflow-tooltip />
        <el-table-column label="任务 Key" prop="taskKey" width="150" />
        <el-table-column label="优先级" width="100">
          <template #default="{ row }">
            <el-tag :type="getPriorityColor(row.priority)" size="small">
              {{ getPriorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理人" prop="assignee" width="100" />
        <el-table-column label="创建时间" prop="createTime" width="180" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button type="success" link size="small" @click="handleComplete(row)">
              <el-icon><Select /></el-icon> 完成
            </el-button>
            <el-button type="primary" link size="small" @click="handleTransfer(row)">
              <el-icon><Switch /></el-icon> 转办
            </el-button>
            <el-button type="warning" link size="small" @click="handleDelegate(row)">
              <el-icon><User /></el-icon> 委派
            </el-button>
            <el-button type="info" link size="small" @click="handleDetail(row)">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 已办任务列表 -->
      <el-table v-else :data="doneList" v-loading="loading" border stripe>
        <el-table-column label="任务名称" prop="taskName" min-width="200" show-overflow-tooltip />
        <el-table-column label="任务 Key" prop="taskKey" width="150" />
        <el-table-column label="处理人" prop="assignee" width="100" />
        <el-table-column label="创建时间" prop="createTime" width="180" />
        <el-table-column label="完成时间" prop="endTime" width="180" />
        <el-table-column label="耗时" width="100">
          <template #default="{ row }">
            {{ formatDuration(row.duration) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="info" link size="small" @click="handleDetail(row)">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-show="total > 0"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </el-card>

    <!-- 任务详情对话框 -->
    <el-dialog v-model="detailVisible" title="任务详情" width="700px">
      <el-descriptions :column="2" border v-if="currentTask">
        <el-descriptions-item label="任务 ID">{{ currentTask.taskId }}</el-descriptions-item>
        <el-descriptions-item label="任务名称">{{ currentTask.taskName }}</el-descriptions-item>
        <el-descriptions-item label="任务 Key">{{ currentTask.taskKey }}</el-descriptions-item>
        <el-descriptions-item label="处理人">{{ currentTask.assignee }}</el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="getPriorityColor(currentTask.priority)" size="small">
            {{ getPriorityLabel(currentTask.priority) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ currentTask.createTime }}</el-descriptions-item>
        <el-descriptions-item label="流程实例 ID" :span="2">{{ currentTask.processInstanceId }}</el-descriptions-item>
        <el-descriptions-item label="流程定义 ID" :span="2">{{ currentTask.processDefinitionId }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ currentTask.description || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-divider>流程变量</el-divider>
      <el-table :data="variableList" border size="small" v-if="currentTask?.variables">
        <el-table-column prop="key" label="变量名" width="200" />
        <el-table-column prop="value" label="变量值" show-overflow-tooltip />
      </el-table>
      <el-empty v-else description="暂无流程变量" />

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 完成任务对话框 -->
    <el-dialog v-model="completeVisible" title="完成任务" width="700px" @closed="handleCompleteDialogClosed">
      <el-form
        ref="completeFormRef"
        :model="completeForm.formValues"
        :rules="completeFormRules"
        label-width="100px"
      >
        <el-form-item label="任务名称">
          <span>{{ currentTask?.taskName }}</span>
        </el-form-item>

        <!-- 任务表单 -->
        <el-skeleton v-if="formLoading" :rows="3" animated />
        <el-alert v-else-if="formLoadError" :title="formLoadError" type="error" :closable="false" show-icon>
          <template #default>
            <el-button type="primary" link @click="retryTaskForm">重试</el-button>
          </template>
        </el-alert>
        <template v-else-if="taskFormComponents.length > 0">
          <el-divider>任务表单</el-divider>
          <div class="task-form-container">
            <template v-for="(field, index) in taskFormComponents" :key="field.id || index">
              <div v-if="isStructuralField(field)" class="task-structural-field">
                <template v-if="field.type === 'heading'">
                  <div class="task-form-heading">{{ field.label || '分组标题' }}</div>
                  <div v-if="field.help" class="task-form-tip">{{ field.help }}</div>
                </template>
                <template v-else-if="field.type === 'divider'">
                  <el-divider content-position="left">{{ field.label || '分割线' }}</el-divider>
                  <div v-if="field.help" class="task-form-tip">{{ field.help }}</div>
                </template>
                <template v-else>
                  <FieldControl
                    :field="field"
                    :described-by="field.help && field.type !== 'alert' ? `task-form-help-${index}` : undefined"
                  />
                  <div v-if="field.help && field.type !== 'alert'" :id="`task-form-help-${index}`" class="task-form-tip">{{ field.help }}</div>
                </template>
              </div>
              <el-form-item
                v-else
                :label="field.label"
                :required="field.required"
                :prop="field.prop"
              >
                <FieldControl v-model="completeForm.formValues[field.prop]" :field="field" />
                <div v-if="field.help" class="task-form-tip">{{ field.help }}</div>
              </el-form-item>
            </template>
          </div>
        </template>
        <el-empty v-else description="该任务没有配置表单" />

        <!-- 流程变量 -->
        <el-divider>流程变量</el-divider>
        <el-table :data="completeForm.variables" border>
          <el-table-column prop="key" label="变量名" width="200">
            <template #header>
              <el-input v-model="newVar.key" placeholder="变量名" size="small" style="width: 180px" />
            </template>
            <template #default="{ row, $index }">
              <el-input v-model="row.key" size="small" />
            </template>
          </el-table-column>
          <el-table-column prop="value" label="变量值">
            <template #header>
              <el-input v-model="newVar.value" placeholder="变量值" size="small" />
            </template>
            <template #default="{ row }">
              <el-input v-model="row.value" size="small" />
            </template>
          </el-table-column>
          <el-table-column width="80" align="center">
            <template #default="{ $index }">
              <el-button type="danger" link @click="removeVariable($index)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-button type="primary" link @click="addVariable" style="margin-top: 10px">
          <el-icon><Plus /></el-icon> 添加变量
        </el-button>
      </el-form>
      <template #footer>
        <el-button @click="completeVisible = false">取消</el-button>
        <el-button type="primary" :disabled="formLoading || !!formLoadError" @click="submitComplete">确定</el-button>
      </template>
    </el-dialog>

    <!-- 转办/委派对话框 -->
    <el-dialog v-model="transferVisible" :title="transferType === 'transfer' ? '转办任务' : '委派任务'" width="500px">
      <el-form :model="transferForm" label-width="80px">
        <el-form-item label="任务名称">
          <span>{{ currentTask?.taskName }}</span>
        </el-form-item>
        <el-form-item label="原处理人">
          <span>{{ currentTask?.assignee }}</span>
        </el-form-item>
        <el-form-item :label="transferType === 'transfer' ? '新处理人' : '被委派人'">
          <el-input v-model="transferForm.targetUser" placeholder="请输入用户 ID" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" @click="submitTransfer">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="TaskManagement">
import { logger } from '@/utils/logger'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Select, Warning, Clock, Switch, User, Delete, Plus, Search, Refresh } from '@element-plus/icons-vue'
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

const activeTab = ref('todo')
const loading = ref(false)
const todoList = ref([])
const doneList = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const stats = ref({})

const detailVisible = ref(false)
const completeVisible = ref(false)
const transferVisible = ref(false)
const currentTask = ref(null)
const variableList = ref([])
const transferType = ref('transfer')

const completeForm = reactive({
  taskId: '',
  variables: [],
  formValues: {}
})

const completeFormRef = ref(null)
const completeFormRules = reactive({})
const taskFormComponents = ref([])
const formLoading = ref(false)
const formLoadError = ref('')
let formRequestId = 0

const newVar = reactive({
  key: '',
  value: ''
})

const transferForm = reactive({
  taskId: '',
  targetUser: ''
})

// 搜索表单
const queryParams = reactive({
  taskName: undefined,
  priority: undefined
})

// 获取统计信息
const getStats = () => {
  request.get('/system/workflow/task/stats').then(res => {
    stats.value = res.data || {}
  })
}

// 获取列表
const getList = () => {
  loading.value = true
  const url = activeTab.value === 'todo' ? '/system/workflow/task/todo' : '/system/workflow/task/done'
  request.get(url, {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...queryParams
    }
  })
    .then(res => {
      // WorkflowTaskController returns a List for /todo and /done. Older
      // backends returned a Page object ({records,total}); accept both so the
      // task form dialog is reachable for both response shapes.
      const pageData = res.data
      const list = Array.isArray(pageData) ? pageData : (pageData?.records || [])
      const pageTotal = Array.isArray(pageData) ? pageData.length : (pageData?.total || 0)
      if (activeTab.value === 'todo') {
        todoList.value = list
        total.value = pageTotal
      } else {
        doneList.value = list
        total.value = pageTotal
      }
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

// 搜索
const handleSearch = () => {
  pageNum.value = 1
  getList()
}

// 重置搜索
const resetSearch = () => {
  queryParams.taskName = undefined
  queryParams.priority = undefined
  handleSearch()
}

// 切换标签
const switchTab = () => {
  pageNum.value = 1
  getList()
}

// 获取优先级颜色
const getPriorityColor = (priority) => {
  const colors = { high: 'danger', normal: '', low: 'info' }
  return colors[priority] || ''
}

// 获取优先级标签
const getPriorityLabel = (priority) => {
  const labels = { high: '高', normal: '普通', low: '低' }
  return labels[priority] || '普通'
}

// 格式化耗时
const formatDuration = (ms) => {
  if (!ms) return '-'
  const seconds = Math.floor(ms / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  if (hours > 0) return `${hours}小时${minutes % 60}分钟`
  if (minutes > 0) return `${minutes}分钟${seconds % 60}秒`
  return `${seconds}秒`
}

// 解析选项
const parseOptions = (options) => {
  if (!options) return []
  if (typeof options === 'string') {
    try {
      return JSON.parse(options)
    } catch {
      return []
    }
  }
  return Array.isArray(options) ? options : []
}

// 加载任务表单（同时接受旧版数组和 Form Studio 的 { fields } Schema）
const loadTaskForm = async (taskKey, requestId = formRequestId) => {
  formLoading.value = true
  formLoadError.value = ''
  taskFormComponents.value = []
  completeForm.formValues = {}
  Object.keys(completeFormRules).forEach(key => delete completeFormRules[key])
  try {
    const { data } = await request.get(`/system/workflow/form/task/${encodeURIComponent(taskKey)}`)
    if (requestId !== formRequestId) return
    const fields = normalizeWorkflowFormFields(data?.formContent ?? data?.formSchema)
    taskFormComponents.value = fields
    fields.forEach(field => {
      completeForm.formValues[field.prop] = defaultWorkflowFieldValue(field)
    })
    Object.assign(completeFormRules, buildWorkflowFormRules(fields))
  } catch (error) {
    if (requestId !== formRequestId) return
    logger.error('加载任务表单失败:', error)
    taskFormComponents.value = []
    completeForm.formValues = {}
    // A missing task form is a valid empty form; a failed request must not
    // masquerade as one, or users could complete a task without its fields.
    if (error?.response?.status === 404 || error?.status === 404) return
    formLoadError.value = '任务表单加载失败，请重试'
    ElMessage.error('任务表单加载失败，请重试')
  } finally {
    if (requestId === formRequestId) formLoading.value = false
  }
}

// 完成任务
const handleComplete = (row) => {
  const requestId = ++formRequestId
  currentTask.value = row
  completeForm.taskId = row.taskId
  completeForm.variables = [{ key: '', value: '' }]
  completeForm.formValues = {}
  formLoadError.value = ''
  formLoading.value = false
  completeVisible.value = true
  // 加载任务表单
  if (row.taskKey) {
    loadTaskForm(row.taskKey, requestId)
  }
}

const retryTaskForm = () => {
  if (!currentTask.value?.taskKey) return
  loadTaskForm(currentTask.value.taskKey, ++formRequestId)
}

const handleCompleteDialogClosed = () => {
  formRequestId += 1
  formLoading.value = false
  formLoadError.value = ''
}

// 添加变量
const addVariable = () => {
  if (newVar.key || newVar.value) {
    completeForm.variables.push({ ...newVar })
    newVar.key = ''
    newVar.value = ''
  } else {
    completeForm.variables.push({ key: '', value: '' })
  }
}

// 移除变量
const removeVariable = (index) => {
  completeForm.variables.splice(index, 1)
}

// 提交完成
const submitComplete = async () => {
  if (!completeFormRef.value || formLoading.value || formLoadError.value) return
  let valid = true
  await completeFormRef.value.validate().catch(() => { valid = false })
  if (!valid) return

  const variables = {}
  // 任务表单字段与手填流程变量合并；手填变量同名时以手填值为准
  taskFormComponents.value.forEach(field => {
    if (field.prop) variables[field.prop] = completeForm.formValues[field.prop]
  })
  completeForm.variables.forEach(v => {
    if (v.key) variables[v.key] = v.value
  })

  request.post(`/system/workflow/task/${completeForm.taskId}/complete`, variables)
    .then(() => {
      ElMessage.success('任务已完成')
      completeVisible.value = false
      getList()
      getStats()
    })
    .catch(() => {})
}

// 转办任务
const handleTransfer = (row) => {
  currentTask.value = row
  transferForm.taskId = row.taskId
  transferType.value = 'transfer'
  transferForm.targetUser = ''
  transferVisible.value = true
}

// 委派任务
const handleDelegate = (row) => {
  currentTask.value = row
  transferForm.taskId = row.taskId
  transferType.value = 'delegate'
  transferForm.targetUser = ''
  transferVisible.value = true
}

// 提交转办/委派
const submitTransfer = () => {
  if (!transferForm.targetUser) {
    ElMessage.warning('请输入用户 ID')
    return
  }

  const url = transferType.value === 'transfer' ? '/transfer' : '/delegate'
  request.post(`/system/workflow/task/${transferForm.taskId}${url}`, null, {
    params: { [transferType.value === 'transfer' ? 'newAssignee' : 'delegateUser']: transferForm.targetUser }
  })
    .then(() => {
      ElMessage.success(transferType.value === 'transfer' ? '转办成功' : '委派成功')
      transferVisible.value = false
      getList()
      getStats()
    })
    .catch(() => {})
}

// 查看详情
const handleDetail = async (row) => {
  try {
    const { data } = await request.get(`/system/workflow/task/${row.taskId}`)
    currentTask.value = data
    variableList.value = data.variables ? Object.entries(data.variables).map(([key, value]) => ({ key, value })) : []
    detailVisible.value = true
  } catch (error) {
    // 获取任务详情失败
    ElMessage.error('获取任务详情失败')
  }
}

onMounted(() => {
  getList()
  getStats()
})
</script>

<style scoped lang="scss">
.task-container {
  padding: 20px;

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .mb-4 {
    margin-bottom: 20px;
  }

  .stat-card {
    :deep(.el-card__body) {
      padding: 20px;
    }

    .stat-item {
      display: flex;
      align-items: center;

      .stat-icon {
        font-size: 40px;
        margin-right: 15px;
      }

      .stat-content {
        flex: 1;

        .stat-value {
          font-size: 24px;
          font-weight: bold;
          color: #333;
        }

        .stat-label {
          font-size: 14px;
          color: #999;
          margin-top: 5px;
        }
      }
    }
  }

  .pagination-container {
    margin-top: 20px;
    display: flex;
    justify-content: flex-end;
  }

  .task-form-container {
    max-height: 400px;
    overflow-y: auto;
    margin-bottom: 15px;
  }

  .task-structural-field {
    margin-bottom: 18px;
  }

  .task-form-heading {
    color: #1d1d1f;
    font-size: 20px;
    font-weight: 650;
    letter-spacing: -.02em;
    line-height: 1.3;
  }

  .task-form-container :deep(.el-divider) {
    margin: 14px 0 10px;
  }
}
</style>
