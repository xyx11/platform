<template>
  <div class="data-permission-process-container">
    <!-- 面包屑导航 -->
    <el-card class="breadcrumb-card">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>系统管理</el-breadcrumb-item>
        <el-breadcrumb-item>数据权限流程</el-breadcrumb-item>
        <el-breadcrumb-item>流程管理</el-breadcrumb-item>
      </el-breadcrumb>
    </el-card>

    <!-- 搜索和操作区域 -->
    <el-card class="search-card">
      <el-form :model="queryParams" label-width="100px" size="small">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="流程名称">
              <el-input
                v-model="queryParams.processName"
                placeholder="请输入流程名称"
                clearable
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
                <el-option label="启用" value="1" />
                <el-option label="停用" value="0" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-button type="primary" @click="handleQuery">查询</el-button>
            <el-button @click="resetQuery">重置</el-button>
            <el-button type="success" @click="handleAdd">新增流程</el-button>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <!-- 流程列表 -->
    <el-card class="list-card">
      <template #header>
        <div class="card-header">
          <span>流程列表</span>
        </div>
      </template>

      <el-table
        :data="processList"
        border
        style="width: 100%"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="processName" label="流程名称" width="200" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
              {{ scope.row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" align="center" width="250">
          <template #default="scope">
            <el-button
              type="primary"
              link
              @click="handleEdit(scope.row)"
              size="small"
            >
              编辑
            </el-button>
            <el-button
              type="primary"
              link
              @click="handleView(scope.row)"
              size="small"
            >
              查看
            </el-button>
            <el-button
              type="primary"
              link
              @click="handleDelete(scope.row)"
              size="small"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 流程设计器对话框 -->
    <el-dialog
      :title="dialogTitle"
      v-model="dialogVisible"
      width="90%"
      top="5vh"
      :fullscreen="true"
      destroy-on-close
    >
      <div class="process-designer-container">
        <el-row :gutter="20" style="height: 100%">
          <!-- 流程设计区域 -->
          <el-col :span="18" style="height: 100%; border-right: 1px solid #ebeef5;">
            <div class="designer-header">
              <h3>{{ processForm.processName || '新流程' }}</h3>
            </div>
            <div class="designer-content" id="processDesigner">
              <!-- 流程设计器画布 -->
              <div class="canvas-container">
                <div class="process-canvas" ref="canvasRef"></div>
              </div>
            </div>
          </el-col>

          <!-- 属性面板和工具栏 -->
          <el-col :span="6" style="height: 100%; overflow-y: auto;">
            <div class="property-panel">
              <h4>流程属性</h4>
              <el-form :model="processForm" label-width="100px" size="small">
                <el-form-item label="流程名称">
                  <el-input v-model="processForm.processName" placeholder="请输入流程名称" />
                </el-form-item>
                <el-form-item label="描述">
                  <el-input
                    v-model="processForm.description"
                    type="textarea"
                    placeholder="请输入描述"
                    :rows="3"
                  />
                </el-form-item>
                <el-form-item label="状态">
                  <el-switch v-model="processForm.status" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-form>
            </div>

            <div class="tools-panel">
              <h4>工具面板</h4>
              <div class="tool-buttons">
                <el-button type="primary" size="small" @click="saveProcess">保存流程</el-button>
                <el-button size="small" @click="previewProcess">预览</el-button>
                <el-button size="small" @click="clearCanvas">清空</el-button>
              </div>
            </div>

            <div class="elements-panel">
              <h4>元素面板</h4>
              <div class="element-list">
                <el-card class="element-item" @click="addElement('start')">
                  <div class="element-icon">●</div>
                  <div class="element-label">开始节点</div>
                </el-card>
                <el-card class="element-item" @click="addElement('end')">
                  <div class="element-icon">■</div>
                  <div class="element-label">结束节点</div>
                </el-card>
                <el-card class="element-item" @click="addElement('decision')">
                  <div class="element-icon">◇</div>
                  <div class="element-label">决策节点</div>
                </el-card>
                <el-card class="element-item" @click="addElement('task')">
                  <div class="element-icon">□</div>
                  <div class="element-label">任务节点</div>
                </el-card>
                <el-card class="element-item" @click="addElement('subprocess')">
                  <div class="element-icon">◆</div>
                  <div class="element-label">子流程</div>
                </el-card>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listProcess, getProcessById, addProcess, updateProcess, deleteProcess } from '@/api/system/dataPermissionProcess'

const loading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const processList = ref([])
const total = ref(0)
const multipleSelection = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  processName: null,
  status: null
})
const processForm = ref({
  id: null,
  processName: '',
  description: '',
  processDefinition: '',
  status: 1
})

// 初始化
onMounted(() => {
  getList()
})

// 获取流程列表
function getList() {
  loading.value = true
  listProcess(queryParams.value).then(response => {
    processList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

// 搜索
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

// 重置搜索
function resetQuery() {
  queryParams.value = {
    pageNum: 1,
    pageSize: 10,
    processName: null,
    status: null
  }
  getList()
}

// 多选
function handleSelectionChange(selection) {
  multipleSelection.value = selection
}

// 新增流程
function handleAdd() {
  dialogTitle.value = '新增流程'
  processForm.value = {
    id: null,
    processName: '',
    description: '',
    processDefinition: '{}',
    status: 1
  }
  dialogVisible.value = true
}

// 编辑流程
function handleEdit(row) {
  dialogTitle.value = '编辑流程'
  getProcessById(row.id).then(response => {
    processForm.value = response.data
    dialogVisible.value = true
  })
}

// 查看流程
function handleView(row) {
  // 实现查看功能
  ElMessage.info('查看流程详情')
}

// 删除流程
function handleDelete(row) {
  ElMessageBox.confirm(
    `是否确认删除"${row.processName}"流程?`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    deleteProcess(row.id).then(() => {
      ElMessage.success('删除成功')
      getList()
    })
  })
}

// 保存流程
function saveProcess() {
  const processDefinition = JSON.stringify({
    nodes: [],
    edges: []
  })
  processForm.value.processDefinition = processDefinition

  if (processForm.value.id) {
    updateProcess(processForm.value).then(() => {
      ElMessage.success('更新成功')
      dialogVisible.value = false
      getList()
    })
  } else {
    addProcess(processForm.value).then(() => {
      ElMessage.success('创建成功')
      dialogVisible.value = false
      getList()
    })
  }
}

// 预览流程
function previewProcess() {
  ElMessage.info('预览流程功能')
}

// 清空画布
function clearCanvas() {
  // 实现清空画布功能
  ElMessage.info('清空画布')
}

// 添加元素
function addElement(elementType) {
  // 实现添加元素到画布功能
  ElMessage.success(`添加${elementType}节点`)
}

</script>

<style scoped>
.data-permission-process-container {
  padding: 20px;
}

.search-card {
  margin-bottom: 20px;
}

.list-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.process-designer-container {
  height: 80vh;
  overflow: hidden;
}

.designer-header {
  padding: 15px;
  border-bottom: 1px solid #ebeef5;
  background-color: #f5f7fa;
}

.designer-content {
  height: calc(100% - 60px);
  overflow: auto;
}

.canvas-container {
  width: 100%;
  height: 100%;
  position: relative;
}

.process-canvas {
  width: 100%;
  height: 100%;
  background-color: #ffffff;
  border: 1px solid #ebeef5;
}

.property-panel,
.tools-panel,
.elements-panel {
  margin-bottom: 20px;
  padding: 15px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}

.element-item {
  cursor: pointer;
  margin-bottom: 10px;
  transition: all 0.3s;
}

.element-item:hover {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.element-icon {
  font-size: 24px;
  text-align: center;
  margin-bottom: 5px;
}

.element-label {
  text-align: center;
  font-size: 12px;
}

.tool-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>