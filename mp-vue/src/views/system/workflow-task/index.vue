<template>
  <div class="app-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>我的待办</span>
          <el-button type="primary" @click="refresh">
            <el-icon><Refresh /></el-icon> 刷新
          </el-button>
        </div>
      </template>

      <el-table :data="taskList" v-loading="loading" style="width: 100%">
        <el-table-column label="序号" type="index" width="60" align="center" />
        <el-table-column prop="taskName" label="任务名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="processInstanceName" label="流程实例" min-width="150" show-overflow-tooltip />
        <el-table-column prop="taskDefinitionKey" label="任务节点" width="120" show-overflow-tooltip />
        <el-table-column prop="assignee" label="处理人" width="100" />
        <el-table-column prop="priority" label="优先级" width="80">
          <template #default="{ row }">
            <el-tag :type="getPriorityType(row.priority)" size="small">
              {{ getPriorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleTask(row)">
              办理
            </el-button>
            <el-button type="info" size="small" @click="viewProcessInstance(row)">
              查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-show="total > 0"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="getTaskList"
          @current-change="getTaskList"
        />
      </div>
    </el-card>

    <!-- 任务办理对话框 -->
    <el-dialog
      v-model="taskDialogVisible"
      title="任务办理"
      width="800px"
      @close="handleTaskDialogClose"
    >
      <el-form ref="taskFormRef" :model="taskForm" label-width="100px">
        <el-form-item label="任务名称">
          <el-input v-model="currentTask.taskName" readonly />
        </el-form-item>
        <el-form-item label="流程实例">
          <el-input v-model="currentTask.processInstanceName" readonly />
        </el-form-item>
        <el-form-item label="办理意见">
          <el-input
            v-model="taskForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入办理意见"
          />
        </el-form-item>
        <el-form-item label="流程变量">
          <el-button type="primary" size="small" @click="addVariable">
            <el-icon><Plus /></el-icon> 添加变量
          </el-button>
          <div v-for="(variable, index) in taskForm.variables" :key="index" class="variable-item">
            <el-input
              v-model="variable.name"
              placeholder="变量名"
              style="width: 200px"
            />
            <el-input
              v-model="variable.value"
              placeholder="变量值"
              style="width: 300px; margin: 0 10px;"
            />
            <el-button type="danger" size="small" @click="removeVariable(index)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="taskDialogVisible = false">取消</el-button>
        <el-button type="success" @click="completeTask('agree')" :loading="completing">
          同意
        </el-button>
        <el-button type="danger" @click="completeTask('reject')" :loading="completing">
          拒绝
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="WorkflowTask">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Plus, Delete } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const completing = ref(false)
const taskDialogVisible = ref(false)
const taskList = ref([])
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const currentTask = ref({})
const taskFormRef = ref(null)
const taskForm = reactive({
  taskId: '',
  comment: '',
  variables: []
})

// 获取待办任务列表
const getTaskList = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/system/workflow/todo',
      method: 'get'
    })
    taskList.value = res.data || []
    total.value = res.data?.length || 0
  } catch (error) {
    ElMessage.error('获取待办任务失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 刷新
const refresh = () => {
  getTaskList()
}

// 办理任务
const handleTask = async (row) => {
  currentTask.value = { ...row }
  taskForm.taskId = row.taskId
  taskForm.comment = ''
  taskForm.variables = []
  taskDialogVisible.value = true
}

// 关闭任务对话框
const handleTaskDialogClose = () => {
  taskFormRef.value?.resetFields()
  taskForm.variables = []
}

// 添加变量
const addVariable = () => {
  taskForm.variables.push({ name: '', value: '' })
}

// 移除变量
const removeVariable = (index) => {
  taskForm.variables.splice(index, 1)
}

// 完成任务
const completeTask = async (action) => {
  completing.value = true
  try {
    const variables = {
      comment: taskForm.comment,
      action: action
    }
    taskForm.variables.forEach(v => {
      if (v.name && v.value) {
        variables[v.name] = v.value
      }
    })

    await request({
      url: `/system/workflow/complete/${taskForm.taskId}`,
      method: 'post',
      data: variables
    })

    ElMessage.success('任务办理成功')
    taskDialogVisible.value = false
    getTaskList()
  } catch (error) {
    ElMessage.error('任务办理失败：' + error.message)
  } finally {
    completing.value = false
  }
}

// 查看流程实例
const viewProcessInstance = (row) => {
  ElMessage.info('查看流程实例：' + row.processInstanceId)
}

// 获取优先级类型
const getPriorityType = (priority) => {
  if (priority >= 10) return 'danger'
  if (priority >= 5) return 'warning'
  return 'info'
}

// 获取优先级标签
const getPriorityLabel = (priority) => {
  if (priority >= 10) return '紧急'
  if (priority >= 5) return '重要'
  return '一般'
}

onMounted(() => {
  getTaskList()
})
</script>

<style scoped lang="scss">
.app-container {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .pagination-container {
    margin-top: 20px;
    display: flex;
    justify-content: flex-end;
  }

  .variable-item {
    display: flex;
    align-items: center;
    margin-bottom: 10px;
  }
}
</style>
