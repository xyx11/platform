<template>
  <div class="app-container">
    <el-card>
      <el-form :model="queryParams" inline>
        <el-form-item label="收件人">
          <el-input v-model="queryParams.recipient" placeholder="邮箱地址" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 130px">
            <el-option label="待发送" value="PENDING" />
            <el-option label="发送中" value="SENDING" />
            <el-option label="已发送" value="SENT" />
            <el-option label="失败" value="FAILED" />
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
          <el-button v-if="canRetry" type="primary" icon="Promotion" :loading="dispatching" @click="handleDispatch">
            立即调度
          </el-button>
          <span class="tip">邮件先落出箱，由后台按退避重试；SMTP 未启用时队列不会运行。</span>
        </div>
      </template>

      <el-table :data="outboxList" border stripe v-loading="loading">
        <el-table-column prop="recipient" label="收件人" min-width="190" show-overflow-tooltip />
        <el-table-column prop="subject" label="主题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="templateCode" label="模板" width="170" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="重试" width="90" align="center">
          <template #default="{ row }">{{ row.retryCount || 0 }} / {{ row.maxRetry || 0 }}</template>
        </el-table-column>
        <el-table-column prop="nextRetryTime" label="下次重试" width="170" />
        <el-table-column prop="lastError" label="最后错误" min-width="220" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canRetry && row.status !== 'SENT'" link type="primary" @click="handleRetry(row)">
              重试
            </el-button>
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
  </div>
</template>

<script setup name="NotificationOutbox">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hasPermission } from '@/utils/permission'
import {
  listNotificationOutbox,
  retryNotificationOutbox,
  dispatchNotificationOutbox
} from '@/api/system/notification'

const loading = ref(false)
const dispatching = ref(false)
const outboxList = ref([])
const total = ref(0)
const queryParams = reactive({ recipient: '', status: '', pageNum: 1, pageSize: 10 })
const canRetry = computed(() => hasPermission('system:notification:outbox:retry'))

function statusLabel(status) {
  return { PENDING: '待发送', SENDING: '发送中', SENT: '已发送', FAILED: '失败' }[status] || status
}

function statusType(status) {
  return { PENDING: 'warning', SENDING: 'primary', SENT: 'success', FAILED: 'danger' }[status] || 'info'
}

function getList() {
  loading.value = true
  listNotificationOutbox(queryParams).then(res => {
    outboxList.value = res.data?.records || []
    total.value = res.data?.total || 0
  }).finally(() => { loading.value = false })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  Object.assign(queryParams, { recipient: '', status: '', pageNum: 1, pageSize: 10 })
  getList()
}

function handleRetry(row) {
  ElMessageBox.confirm(`确认重试发送到 ${row.recipient} 的邮件？`, '提示', { type: 'warning' })
    .then(() => retryNotificationOutbox(row.id))
    .then(() => { ElMessage.success('已重置为待发送'); getList() })
    .catch(() => {})
}

function handleDispatch() {
  dispatching.value = true
  dispatchNotificationOutbox(20).then(res => {
    ElMessage.success(`本轮发送成功 ${res.data || 0} 条`)
    getList()
  }).finally(() => { dispatching.value = false })
}

onMounted(getList)
</script>

<style scoped>
.app-container { padding: 16px; }
.table-card { margin-top: 12px; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.tip { color: #909399; font-size: 12px; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
