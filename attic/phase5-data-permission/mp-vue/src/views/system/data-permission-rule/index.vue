<template>
  <div class="data-permission-rule-container">
    <el-card class="breadcrumb-card">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>系统管理</el-breadcrumb-item>
        <el-breadcrumb-item>数据权限规则</el-breadcrumb-item>
        <el-breadcrumb-item>规则管理</el-breadcrumb-item>
      </el-breadcrumb>
    </el-card>

    <el-card class="search-card">
      <el-form :model="queryParams" label-width="80px" size="small" @submit.prevent="handleQuery">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="规则名称">
              <el-input
                v-model="queryParams.ruleName"
                placeholder="请输入规则名称"
                clearable
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="数据表名">
              <el-input
                v-model="queryParams.tableName"
                placeholder="请输入数据表名"
                clearable
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="规则状态">
              <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
                <el-option
                  v-for="dict in statusOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item>
              <el-button type="primary" @click="handleQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <span>数据权限规则列表</span>
          <el-button type="primary" @click="handleAdd">新增</el-button>
          <el-button type="success" @click="handleTest">测试</el-button>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="ruleList"
        border
        size="small"
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="ruleName" label="规则名称" min-width="120" />
        <el-table-column prop="tableName" label="数据表名" min-width="150" />
        <el-table-column prop="description" label="描述" min-width="200" />
        <el-table-column prop="expression" label="权限表达式" min-width="300" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.status === '1' ? 'success' : 'danger'">
              {{ scope.row.status === '1' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button size="small" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 添加/编辑规则对话框 -->
    <el-dialog v-model="open" :title="title" width="600px">
      <el-form ref="ruleFormRef" :model="ruleForm" label-width="100px" size="small">
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="ruleForm.ruleName" placeholder="请输入规则名称" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="数据表名" prop="tableName">
              <el-input v-model="ruleForm.tableName" placeholder="请输入数据表名" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="权限表达式" prop="expression">
              <el-input
                v-model="ruleForm.expression"
                type="textarea"
                placeholder="请输入SpEL表达式，例如：#userId == 1 && #deptId == #request.deptId"
                rows="4"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="描述" prop="description">
              <el-input
                v-model="ruleForm.description"
                type="textarea"
                placeholder="请输入规则描述"
                rows="3"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-switch
                v-model="ruleForm.status"
                active-value="1"
                inactive-value="0"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '@/utils/request'
import Pagination from '@/components/Pagination.vue'

// 配置参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  ruleName: null,
  tableName: null,
  status: null
})

// 状态选项
const statusOptions = ref([
  { label: '启用', value: '1' },
  { label: '禁用', value: '0' }
])

// 数据列表
const ruleList = ref([])
const total = ref(0)

// 加载状态
const loading = ref(false)

// 对话框显示状态
const open = ref(false)

// 表单标题
const title = ref('')

// 表单数据
const ruleForm = ref({
  id: null,
  ruleName: '',
  tableName: '',
  expression: '',
  description: '',
  status: '1'
})

// 表单引用
const ruleFormRef = ref(null)

// 列表数据
function getList() {
  loading.value = true
  axios.get('/system/data-permission-rule/page', { params: queryParams.value })
    .then(response => {
      ruleList.value = response.data.rows
      total.value = response.data.total
      loading.value = false
    })
    .catch(error => {
      ElMessage.error('获取数据失败')
      loading.value = false
    })
}

// 查询操作
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

// 重置操作
function resetQuery() {
  queryParams.value = {
    pageNum: 1,
    pageSize: 10,
    ruleName: null,
    tableName: null,
    status: null
  }
  getList()
}

// 添加操作
function handleAdd() {
  resetForm()
  title.value = '添加数据权限规则'
  open.value = true
}

// 编辑操作
function handleEdit(row) {
  resetForm()
  axios.get('/system/data-permission-rule/' + row.id).then(response => {
    ruleForm.value = response.data
    title.value = '修改数据权限规则'
    open.value = true
  })
}

// 删除操作
function handleDelete(row) {
  ElMessageBox.confirm('确认删除该规则吗？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    axios.delete('/system/data-permission-rule/' + row.id).then(response => {
      ElMessage.success('删除成功')
      getList()
    })
  })
}

// 测试操作
function handleTest() {
  // 跳转到测试页面
  window.location.hash = '#/system/data-permission/rule/test'
}

// 重置表单
function resetForm() {
  ruleForm.value = {
    id: null,
    ruleName: '',
    tableName: '',
    expression: '',
    description: '',
    status: '1'
  }
  ruleFormRef.value?.resetFields()
}

// 提交表单
function submitForm() {
  ruleFormRef.value.validate(valid => {
    if (valid) {
      if (ruleForm.value.id !== null) {
        axios.put('/system/data-permission-rule', ruleForm.value).then(response => {
          ElMessage.success('修改成功')
          open.value = false
          getList()
        })
      } else {
        axios.post('/system/data-permission-rule', ruleForm.value).then(response => {
          ElMessage.success('新增成功')
          open.value = false
          getList()
        })
      }
    }
  })
}

// 取消操作
function cancel() {
  open.value = false
  resetForm()
}

// 初始化列表
getList()
</script>

<style scoped>
.data-permission-rule-container {
  padding: 20px;
}

.search-card {
  margin-bottom: 20px;
}

.table-card {
  min-height: 400px;
}
</style>