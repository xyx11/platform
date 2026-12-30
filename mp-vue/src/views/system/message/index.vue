<template>
  <div class="app-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部消息" name="all" />
        <el-tab-pane label="未读消息" name="unread" />
      </el-tabs>

      <el-row :gutter="10" class="mb8">
        <el-col :span="3">
          <el-button type="primary" plain :disabled="!unreadList.length" @click="handleMarkAll">
            本页全部已读
          </el-button>
        </el-col>
        <el-col :span="3">
          <el-button plain @click="getList">刷新</el-button>
        </el-col>
        <el-col v-if="canCleanup" :span="3">
          <el-button type="danger" plain @click="handleCleanup">清理过期</el-button>
        </el-col>
        <el-col :span="6" class="unread-tip">未读：{{ unreadCount }} 条</el-col>
      </el-row>

      <el-table v-loading="loading" :data="list">
        <el-table-column label="级别" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ levelLabel(row.level) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
        <el-table-column label="内容" prop="content" min-width="260" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isRead === 1 ? 'info' : 'warning'" size="small">
              {{ row.isRead === 1 ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" prop="createTime" width="170" />
        <el-table-column label="过期时间" prop="expireTime" width="170" />
        <el-table-column label="操作" width="160" align="center">
          <template #default="{ row }">
            <el-button v-if="row.isRead !== 1" link type="primary" @click="handleRead(row)">标记已读</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        class="mt16"
        @size-change="getList"
        @current-change="getList"
      />
    </el-card>
  </div>
</template>

<script setup name="SysMessage">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMyMessages, getUnreadCount, markMessageRead, batchMarkRead, deleteMyMessage, cleanupMessages } from '@/api/system/message'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const unreadCount = ref(0)
const activeTab = ref('all')
const queryParams = reactive({ pageNum: 1, pageSize: 10, isRead: undefined })
const unreadList = computed(() => list.value.filter(item => item.isRead !== 1))
const canCleanup = computed(() => hasPermission('system:message:remove'))

function getList() {
  loading.value = true
  queryParams.isRead = activeTab.value === 'unread' ? 0 : undefined
  listMyMessages(queryParams).then(res => {
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
    getUnreadCount().then(r => { unreadCount.value = Number(r.data || 0) }).catch(() => {})
  }).finally(() => { loading.value = false })
}

function handleTabChange() {
  queryParams.pageNum = 1
  getList()
}

function handleRead(row) {
  markMessageRead(row.id).then(() => {
    row.isRead = 1
    ElMessage.success('已标记为已读')
    getList()
  })
}

function handleMarkAll() {
  const ids = unreadList.value.map(item => item.id)
  if (!ids.length) return
  batchMarkRead(ids).then(() => {
    ElMessage.success('本页未读已全部标记')
    getList()
  })
}

function handleDelete(row) {
  ElMessageBox.confirm('确认删除这条消息？', '提示', { type: 'warning' }).then(() => deleteMyMessage(row.id))
    .then(() => { ElMessage.success('已删除'); getList() }).catch(() => {})
}

function handleCleanup() {
  ElMessageBox.confirm('将按服务端保留期清理已过期/超期消息，确认继续？', '清理消息', { type: 'warning' })
    .then(() => cleanupMessages())
    .then(res => {
      ElMessage.success(`已清理 ${res.data || 0} 条消息`)
      getList()
      getUnreadCount().then(r => { unreadCount.value = Number(r.data || 0) }).catch(() => {})
    })
    .catch(() => {})
}

function levelLabel(level) { return { 1: '普通', 2: '重要', 3: '紧急' }[level] || '普通' }
function levelType(level) { return { 1: 'info', 2: 'warning', 3: 'danger' }[level] || 'info' }

onMounted(getList)
</script>

<style scoped>
.mb8 { margin-bottom: 8px; }
.mt16 { margin-top: 16px; }
.unread-tip { line-height: 32px; color: #909399; }
</style>
