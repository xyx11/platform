<template>
  <div class="app-container">
    <el-card>
      <el-form :model="queryParams" inline>
        <el-form-item label="模板编码">
          <el-input v-model="queryParams.templateCode" placeholder="如 WORKORDER_ASSIGN" clearable />
        </el-form-item>
        <el-form-item label="模板名称">
          <el-input v-model="queryParams.templateName" placeholder="请输入模板名称" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.enabled" placeholder="全部" clearable style="width: 120px">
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

    <el-card class="table-card">
      <template #header>
        <div class="header-actions">
          <el-button v-if="canAdd" type="primary" icon="Plus" @click="handleAdd">新增模板</el-button>
          <span class="tip">变量写法：${orderNo}、${orderTitle}、${equipmentName}；内置模板可停用、不可删除。</span>
        </div>
      </template>

      <el-table :data="templateList" border stripe v-loading="loading">
        <el-table-column prop="templateCode" label="编码" width="190" />
        <el-table-column prop="templateName" label="名称" width="170" />
        <el-table-column label="渠道" width="150">
          <template #default="{ row }">
            <el-tag v-for="channel in splitChannels(row.channels)" :key="channel" size="small" class="channel-tag">
              {{ channel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="titleTemplate" label="标题模板" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canEdit" link type="primary" icon="Edit" @click="handleUpdate(row)">修改</el-button>
            <el-button v-if="canRemove" link type="danger" icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.templateId ? '修改通知模板' : '新增通知模板'" width="680px" @close="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="模板编码" prop="templateCode">
          <el-input v-model="form.templateCode" :disabled="isBuiltin" placeholder="大写字母/数字/下划线，如 WORKORDER_ASSIGN" />
        </el-form-item>
        <el-form-item label="模板名称" prop="templateName">
          <el-input v-model="form.templateName" placeholder="请输入模板名称" />
        </el-form-item>
        <el-form-item label="发送渠道" prop="channelList">
          <el-checkbox-group v-model="form.channelList">
            <el-checkbox label="INAPP">站内信</el-checkbox>
            <el-checkbox label="EMAIL">邮件</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="标题模板" prop="titleTemplate">
          <el-input v-model="form.titleTemplate" placeholder="如：新维修工单：${orderTitle}" />
        </el-form-item>
        <el-form-item label="内容模板" prop="contentTemplate">
          <el-input v-model="form.contentTemplate" type="textarea" :rows="4" placeholder="如：工单 ${orderNo} 已派给你，请及时处理。" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="NotificationTemplate">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hasPermission } from '@/utils/permission'
import {
  listNotificationTemplates,
  addNotificationTemplate,
  updateNotificationTemplate,
  deleteNotificationTemplate
} from '@/api/system/notification'

const BUILTIN_CODES = ['WORKORDER_ASSIGN', 'WORKORDER_SUBMIT', 'WORKORDER_ACCEPT']

const loading = ref(false)
const submitting = ref(false)
const templateList = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref()
const queryParams = reactive({ templateCode: '', templateName: '', enabled: undefined, pageNum: 1, pageSize: 10 })
const form = reactive(emptyForm())

const canAdd = computed(() => hasPermission('system:notification:template:add'))
const canEdit = computed(() => hasPermission('system:notification:template:edit'))
const canRemove = computed(() => hasPermission('system:notification:template:remove'))
const isBuiltin = computed(() => BUILTIN_CODES.includes(form.templateCode))

const rules = {
  templateCode: [
    { required: true, message: '模板编码不能为空', trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]{1,63}$/, message: '只能包含大写字母、数字和下划线，且以字母开头', trigger: 'blur' }
  ],
  templateName: [{ required: true, message: '模板名称不能为空', trigger: 'blur' }],
  channelList: [{ type: 'array', required: true, min: 1, message: '至少选择一个渠道', trigger: 'change' }],
  titleTemplate: [{ required: true, message: '标题模板不能为空', trigger: 'blur' }],
  contentTemplate: [{ required: true, message: '内容模板不能为空', trigger: 'blur' }]
}

function emptyForm() {
  return {
    templateId: null,
    templateCode: '',
    templateName: '',
    channelList: ['INAPP'],
    titleTemplate: '',
    contentTemplate: '',
    enabled: 1,
    remark: ''
  }
}

function splitChannels(channels) {
  return (channels || '').split(',').map(item => item.trim()).filter(Boolean)
}

function getList() {
  loading.value = true
  listNotificationTemplates(queryParams).then(res => {
    templateList.value = res.data?.records || []
    total.value = res.data?.total || 0
  }).finally(() => { loading.value = false })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  Object.assign(queryParams, { templateCode: '', templateName: '', enabled: undefined, pageNum: 1, pageSize: 10 })
  getList()
}

function handleAdd() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function handleUpdate(row) {
  Object.assign(form, {
    templateId: row.templateId,
    templateCode: row.templateCode,
    templateName: row.templateName,
    channelList: splitChannels(row.channels),
    titleTemplate: row.titleTemplate,
    contentTemplate: row.contentTemplate,
    enabled: row.enabled,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

function resetForm() {
  formRef.value?.clearValidate()
  Object.assign(form, emptyForm())
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const payload = {
      templateId: form.templateId,
      templateCode: form.templateCode,
      templateName: form.templateName,
      channels: form.channelList.join(','),
      titleTemplate: form.titleTemplate,
      contentTemplate: form.contentTemplate,
      enabled: form.enabled,
      remark: form.remark
    }
    const request = form.templateId ? updateNotificationTemplate(payload) : addNotificationTemplate(payload)
    request.then(() => {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      getList()
    }).finally(() => { submitting.value = false })
  })
}

function handleDelete(row) {
  ElMessageBox.confirm(`确认删除模板 ${row.templateCode}？`, '提示', { type: 'warning' })
    .then(() => deleteNotificationTemplate(row.templateId))
    .then(() => { ElMessage.success('已删除'); getList() })
    .catch(() => {})
}

onMounted(getList)
</script>

<style scoped>
.app-container { padding: 16px; }
.table-card { margin-top: 12px; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.tip { color: #909399; font-size: 12px; }
.channel-tag { margin-right: 4px; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
