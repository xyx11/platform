<template>
  <div class="app-container">
    <el-card shadow="never">
      <el-form :model="queryParams" inline label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="queryParams.title" placeholder="工单标题" clearable style="width: 200px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="设备">
          <el-input v-model="queryParams.equipmentName" placeholder="设备名称" clearable style="width: 180px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="(item, key) in statusMap" :key="key" :label="item.label" :value="Number(key)" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-row :gutter="12" class="mb8">
        <el-col :span="4"><div class="stat"><span>全部</span><b>{{ stats.total || 0 }}</b></div></el-col>
        <el-col :span="4"><div class="stat"><span>待派工</span><b>{{ stats.pendingAssign || 0 }}</b></div></el-col>
        <el-col :span="4"><div class="stat"><span>维修中</span><b>{{ stats.inProgress || 0 }}</b></div></el-col>
        <el-col :span="4"><div class="stat"><span>待验收</span><b>{{ stats.pendingAccept || 0 }}</b></div></el-col>
        <el-col :span="4"><div class="stat"><span>已完成</span><b>{{ stats.completed || 0 }}</b></div></el-col>
      </el-row>

      <el-row :gutter="10" class="mb8">
        <el-col :span="3">
          <el-button v-if="can('workorder:add')" type="primary" plain icon="Plus" @click="openCreate">报修</el-button>
        </el-col>
        <right-toolbar :show-search="false" @query-table="getList" />
      </el-row>

      <el-table v-loading="loading" :data="list">
        <el-table-column label="工单号" prop="orderNo" width="190" />
        <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
        <el-table-column label="设备" prop="equipmentName" width="140" />
        <el-table-column label="位置" prop="location" width="120" />
        <el-table-column label="优先级" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusMap[row.status]?.type || 'info'" size="small">{{ statusMap[row.status]?.label || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="维修人" prop="assigneeId" width="110" align="center" />
        <el-table-column label="报修时间" prop="reportTime" width="170" />
        <el-table-column label="操作" width="280" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" icon="View" @click="openDetail(row)">详情</el-button>
            <el-button v-if="can('workorder:assign') && row.status === 0" link type="primary" icon="User" @click="openAssign(row)">派工</el-button>
            <el-button v-if="can('workorder:start') && row.status === 1" link type="success" icon="VideoPlay" @click="handleStart(row)">开始</el-button>
            <el-button v-if="can('workorder:submit') && row.status === 2" link type="warning" icon="Finished" @click="handleSubmit(row)">提交验收</el-button>
            <el-button v-if="can('workorder:accept') && row.status === 3" link type="success" icon="Select" @click="handleAccept(row)">验收</el-button>
            <el-button v-if="can('workorder:cancel') && row.status < 4" link type="danger" icon="Close" @click="handleCancel(row)">取消</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <el-dialog v-model="createVisible" title="设备报修" width="620px" append-to-body>
      <el-form ref="createFormRef" :model="createForm" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="createForm.title" placeholder="例如：3 号注塑机液压异常" />
        </el-form-item>
        <el-form-item label="设备" prop="equipmentName">
          <el-input v-model="createForm.equipmentName" placeholder="设备名称/编号" />
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="createForm.location" placeholder="车间/产线" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="createForm.priority" style="width: 100%">
            <el-option label="低" :value="1" />
            <el-option label="普通" :value="2" />
            <el-option label="高" :value="3" />
            <el-option label="紧急" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input v-model="createForm.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignVisible" title="派工" width="420px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="维修人">
          <el-select v-model="assigneeId" placeholder="请选择维修人" filterable style="width: 100%">
            <el-option
              v-for="item in assigneeOptions"
              :key="item.userId"
              :label="`${item.nickname || item.username} (${item.username})`"
              :value="item.userId"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAssign">确定</el-button>
      </template>
    </el-dialog>

    <WorkOrderDetailDrawer
      v-model="detailVisible"
      :work-order-id="detailId"
      @refresh="getList(); getStats()"
    />
  </div>
</template>

<script setup name="MaintWorkOrder">
import { getCurrentInstance, reactive, ref } from 'vue'
import {
  listWorkOrder, getWorkOrderStats, addWorkOrder, assignWorkOrder,
  startWorkOrder, submitWorkOrder, acceptWorkOrder, cancelWorkOrder, listAssignees
} from '@/api/system/workorder'
import { hasPermission } from '@/utils/permission'
import WorkOrderDetailDrawer from './WorkOrderDetailDrawer.vue'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const stats = ref({})
const createVisible = ref(false)
const assignVisible = ref(false)
const assigneeId = ref(null)
const assigneeOptions = ref([])
const currentId = ref(null)
const createFormRef = ref(null)
const detailVisible = ref(false)
const detailId = ref(null)

const statusMap = {
  0: { label: '待派工', type: 'info' },
  1: { label: '已派工', type: 'primary' },
  2: { label: '维修中', type: 'warning' },
  3: { label: '待验收', type: 'warning' },
  4: { label: '已完成', type: 'success' },
  5: { label: '已取消', type: 'info' }
}

const queryParams = reactive({ pageNum: 1, pageSize: 10, title: undefined, equipmentName: undefined, status: undefined })
const createForm = reactive({ title: '', equipmentName: '', location: '', priority: 2, description: '' })
const rules = {
  title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  equipmentName: [{ required: true, message: '设备不能为空', trigger: 'blur' }]
}

const can = permission => hasPermission(permission)

function priorityLabel(p) { return { 1: '低', 2: '普通', 3: '高', 4: '紧急' }[p] || '普通' }
function priorityType(p) { return { 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[p] || '' }

function getList() {
  loading.value = true
  listWorkOrder(queryParams).then(res => {
    list.value = res.data.records || []
    total.value = res.data.total || 0
  }).finally(() => { loading.value = false })
}

function getStats() {
  getWorkOrderStats().then(res => { stats.value = res.data || {} }).catch(() => {})
}

function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() {
  queryParams.title = undefined
  queryParams.equipmentName = undefined
  queryParams.status = undefined
  handleQuery()
}

function openCreate() {
  Object.assign(createForm, { title: '', equipmentName: '', location: '', priority: 2, description: '' })
  createVisible.value = true
}

function submitCreate() {
  createFormRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    addWorkOrder(createForm).then(() => {
      proxy.$modal.msgSuccess('报修成功')
      createVisible.value = false
      getList(); getStats()
    }).finally(() => { submitting.value = false })
  })
}

function openDetail(row) {
  detailId.value = row.workOrderId
  detailVisible.value = true
}

function openAssign(row) {
  currentId.value = row.workOrderId
  assigneeId.value = row.assigneeId || null
  listAssignees().then(res => {
    assigneeOptions.value = res.data || []
    if (!assigneeId.value && assigneeOptions.value.length) {
      assigneeId.value = assigneeOptions.value[0].userId
    }
    assignVisible.value = true
  })
}

function submitAssign() {
  submitting.value = true
  assignWorkOrder(currentId.value, assigneeId.value).then(() => {
    proxy.$modal.msgSuccess('派工成功')
    assignVisible.value = false
    getList(); getStats()
  }).finally(() => { submitting.value = false })
}

function handleStart(row) { startWorkOrder(row.workOrderId).then(() => { proxy.$modal.msgSuccess('已开始维修'); getList(); getStats() }) }
function handleSubmit(row) { submitWorkOrder(row.workOrderId).then(() => { proxy.$modal.msgSuccess('已提交验收'); getList(); getStats() }) }
function handleAccept(row) { acceptWorkOrder(row.workOrderId).then(() => { proxy.$modal.msgSuccess('验收完成'); getList(); getStats() }) }
function handleCancel(row) {
  proxy.$modal.confirm(`确认取消工单「${row.title}」？`).then(() => cancelWorkOrder(row.workOrderId)).then(() => {
    proxy.$modal.msgSuccess('已取消'); getList(); getStats()
  }).catch(() => {})
}

getList()
getStats()
</script>

<style scoped>
.stat {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 8px 12px;
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}
.stat b { font-size: 18px; }
</style>
