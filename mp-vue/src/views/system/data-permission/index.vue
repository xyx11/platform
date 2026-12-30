<template>
  <div class="data-permission-page">
    <el-alert class="page-tip" type="info" :closable="false" show-icon>
      <template #title>仅支持已实际生效的行级数据权限规则（permissionType = 1）</template>
      <p>规则表达式会作为 SQL 条件应用到绑定了 <code>@DataScope</code> 的业务查询。列级、字段级过滤尚未实现，因此当前配置入口会拒绝这两类规则。</p>
      <p>示例：<code>assignee_id = 11 OR reporter_id = 11</code>。请确认字段和表名与业务表一致。</p>
    </el-alert>

    <el-card shadow="never">
      <el-form :model="queryParams" inline label-width="80px">
        <el-form-item label="角色 ID">
          <el-input v-model.trim="queryParams.roleId" placeholder="例如 11" clearable style="width: 130px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="菜单 ID">
          <el-input v-model.trim="queryParams.menuId" placeholder="例如 3000" clearable style="width: 130px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="表名">
          <el-input v-model.trim="queryParams.tableName" placeholder="maint_work_order" clearable style="width: 190px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 110px">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="list-card" shadow="never">
      <template #header>
        <div class="list-header">
          <span>规则列表</span>
          <el-button v-if="canAdd" type="primary" icon="Plus" @click="openAdd">新增规则</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="rules" border stripe>
        <el-table-column prop="id" label="ID" width="82" />
        <el-table-column label="角色" min-width="130">
          <template #default="{ row }">{{ roleLabel(row.roleId) }}</template>
        </el-table-column>
        <el-table-column label="菜单" min-width="150">
          <template #default="{ row }">{{ menuLabel(row.menuId) }}</template>
        </el-table-column>
        <el-table-column prop="tableName" label="表名" min-width="150" />
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag type="success" size="small">{{ row.permissionType === 1 ? '行级' : '未支持' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="规则表达式" min-width="280">
          <template #default="{ row }"><code class="rule-expression">{{ row.ruleExpression }}</code></template>
        </el-table-column>
        <el-table-column label="状态" width="82" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canEdit" link type="primary" icon="Edit" @click="openEdit(row)">修改</el-button>
            <el-button v-if="canRemove" link type="danger" icon="Delete" @click="removeRule(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="getList"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="640px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="角色 ID" prop="roleId">
          <el-input v-model.trim="form.roleId" placeholder="请输入角色 ID" />
        </el-form-item>
        <el-form-item label="菜单 ID" prop="menuId">
          <el-input v-model.trim="form.menuId" placeholder="请输入菜单 ID" />
          <div class="form-hint">例如维修工单菜单 ID：3000（可在「系统管理 → 菜单管理」查看）</div>
        </el-form-item>
        <el-form-item label="表名" prop="tableName">
          <el-input v-model.trim="form.tableName" placeholder="例如 maint_work_order" maxlength="100" />
        </el-form-item>
        <el-form-item label="权限类型">
          <el-input value="行级（permissionType = 1）" disabled />
        </el-form-item>
        <el-form-item label="规则表达式" prop="ruleExpression">
          <el-input
            v-model="form.ruleExpression"
            type="textarea"
            :rows="4"
            maxlength="2000"
            show-word-limit
            placeholder="例如 assignee_id = 11 OR reporter_id = 11"
          />
          <div class="form-hint">保存时会使用 JSqlParser 完整校验 SQL 条件，并在业务查询中按角色 ID 和菜单 ID 匹配。</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="DataPermission">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPermission } from '@/utils/permission'
import {
  listDataPermissionRules,
  createDataPermissionRule,
  updateDataPermissionRule,
  deleteDataPermissionRule
} from '@/api/system/data-permission'

const loading = ref(false)
const saving = ref(false)
const rules = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref(null)
const roleOptions = ref([])
const menuOptions = ref([])
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  roleId: '',
  menuId: '',
  tableName: '',
  status: undefined
})
const form = reactive({
  id: null,
  roleId: '',
  menuId: '',
  tableName: '',
  permissionType: 1,
  ruleExpression: '',
  status: 1,
  remark: ''
})

const canAdd = computed(() => hasPermission('system:data-permission:add'))
const canEdit = computed(() => hasPermission('system:data-permission:edit'))
const canRemove = computed(() => hasPermission('system:data-permission:remove'))
const dialogTitle = computed(() => form.id ? '修改数据权限规则' : '新增数据权限规则')

function positiveInteger(_rule, value, callback) {
  const number = Number(value)
  if (!Number.isInteger(number) || number <= 0) {
    callback(new Error('请输入正整数 ID'))
    return
  }
  callback()
}

const formRules = {
  roleId: [
    { required: true, message: '请输入角色 ID', trigger: 'blur' },
    { validator: positiveInteger, trigger: 'blur' }
  ],
  menuId: [
    { required: true, message: '请输入菜单 ID', trigger: 'blur' },
    { validator: positiveInteger, trigger: 'blur' }
  ],
  tableName: [
    { required: true, message: '请输入表名', trigger: 'blur' },
    { pattern: /^[a-z_][a-z0-9_]*$/, message: '仅支持小写字母、数字和下划线，且不能以数字开头', trigger: 'blur' }
  ],
  ruleExpression: [
    { required: true, message: '请输入规则表达式', trigger: 'blur' }
  ]
}

function roleLabel(roleId) {
  const role = roleOptions.value.find(item => String(item.roleId) === String(roleId))
  return role ? `${role.roleName} (#${roleId})` : `#${roleId}`
}

function menuLabel(menuId) {
  const menu = menuOptions.value.find(item => String(item.menuId) === String(menuId))
  return menu ? `${menu.menuName} (#${menuId})` : `#${menuId}`
}

function getList() {
  loading.value = true
  const params = {}
  for (const [key, value] of Object.entries(queryParams)) {
    if (value !== '' && value !== null && value !== undefined) params[key] = value
  }
  listDataPermissionRules(params)
    .then(res => {
      rules.value = res.data?.records || []
      total.value = Number(res.data?.total || 0)
    })
    .catch(() => {})
    .finally(() => { loading.value = false })
}

function loadOptions() {
  if (hasPermission('system:role:query')) {
    request.get('/system/role/list', { params: { pageNum: 1, pageSize: 500 } })
      .then(res => { roleOptions.value = res.data?.records || [] })
      .catch(() => {})
  }
  request.get('/system/menu/list')
    .then(res => { menuOptions.value = res.data || [] })
    .catch(() => {})
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 10,
    roleId: '',
    menuId: '',
    tableName: '',
    status: undefined
  })
  getList()
}

function handleSizeChange() {
  queryParams.pageNum = 1
  getList()
}

function resetForm() {
  Object.assign(form, {
    id: null,
    roleId: '',
    menuId: '',
    tableName: '',
    permissionType: 1,
    ruleExpression: '',
    status: 1,
    remark: ''
  })
  formRef.value?.clearValidate()
}

function openAdd() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    roleId: String(row.roleId),
    menuId: String(row.menuId),
    tableName: row.tableName,
    permissionType: 1,
    ruleExpression: row.ruleExpression,
    status: row.status,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    saving.value = true
    const payload = {
      ...form,
      id: form.id,
      roleId: Number(form.roleId),
      menuId: Number(form.menuId),
      permissionType: 1,
      tableName: form.tableName.trim(),
      ruleExpression: form.ruleExpression.trim(),
      remark: form.remark?.trim() || ''
    }
    const action = form.id ? updateDataPermissionRule(payload) : createDataPermissionRule(payload)
    action.then(() => {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      getList()
    }).catch(() => {}).finally(() => { saving.value = false })
  })
}

function removeRule(row) {
  ElMessageBox.confirm(`确认删除数据权限规则 #${row.id}？`, '删除确认', { type: 'warning' })
    .then(() => deleteDataPermissionRule(row.id))
    .then(() => {
      ElMessage.success('删除成功')
      if (rules.value.length === 1 && queryParams.pageNum > 1) queryParams.pageNum -= 1
      getList()
    })
    .catch(() => {})
}

onMounted(() => {
  loadOptions()
  getList()
})
</script>

<style scoped>
.data-permission-page { padding: 16px; }
.page-tip { margin-bottom: 16px; }
.page-tip p { margin: 4px 0; line-height: 1.6; }
.page-tip code { padding: 1px 5px; border-radius: 4px; background: #eef2ff; }
.list-card { margin-top: 16px; }
.list-header { display: flex; align-items: center; justify-content: space-between; }
.rule-expression { white-space: pre-wrap; word-break: break-all; font-size: 12px; }
.form-hint { margin-top: 4px; color: #909399; font-size: 12px; line-height: 1.5; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
