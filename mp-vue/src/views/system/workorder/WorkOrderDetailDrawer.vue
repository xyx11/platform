<template>
  <el-drawer
    :model-value="modelValue"
    title="工单详情"
    size="60%"
    append-to-body
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="detail">
      <template v-if="detail.order">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="工单号">{{ detail.order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(detail.order.status)">{{ statusLabel(detail.order.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="标题" :span="2">{{ detail.order.title }}</el-descriptions-item>
          <el-descriptions-item label="设备">{{ detail.order.equipmentName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ detail.order.location || '-' }}</el-descriptions-item>
          <el-descriptions-item label="优先级">{{ priorityLabel(detail.order.priority) }}</el-descriptions-item>
          <el-descriptions-item label="报修人">{{ detail.reporterName || detail.order.reporterId }}</el-descriptions-item>
          <el-descriptions-item label="维修人">{{ detail.assigneeName || detail.order.assigneeId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报修时间">{{ detail.order.reportTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="故障描述" :span="2">{{ detail.order.description || '-' }}</el-descriptions-item>
        </el-descriptions>

        <el-tabs v-model="activeTab" class="mt16">
          <el-tab-pane label="流程时间线" name="timeline">
            <el-timeline>
              <el-timeline-item
                v-for="event in detail.events"
                :key="event.eventId || event.eventType + event.createTime"
                :timestamp="event.createTime"
                :type="event.eventType === 'CANCEL' ? 'danger' : 'primary'"
              >
                <b>{{ eventLabel(event.eventType) }}</b>
                <span class="event-extra"> {{ event.operatorName || '' }}</span>
                <div v-if="event.content" class="event-content">{{ event.content }}</div>
              </el-timeline-item>
            </el-timeline>
          </el-tab-pane>

          <el-tab-pane :label="`评论 (${detail.comments?.length || 0})`" name="comments">
            <div class="comment-editor">
              <el-input v-model="commentText" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="填写维修记录或沟通内容" />
              <el-button v-if="detail.canComment" type="primary" :loading="submitting" @click="submitComment">发表评论</el-button>
            </div>
            <div v-for="comment in detail.comments" :key="comment.commentId" class="comment-item">
              <div class="comment-head">
                <b>{{ comment.userName }}</b>
                <span class="muted">{{ comment.createTime }}</span>
                <el-button
                  v-if="canDeleteComment(comment)"
                  link
                  type="danger"
                  size="small"
                  @click="removeComment(comment)"
                >删除</el-button>
              </div>
              <div class="comment-body">{{ comment.content }}</div>
            </div>
            <el-empty v-if="!detail.comments?.length" description="暂无评论" />
          </el-tab-pane>

          <el-tab-pane :label="`附件 (${detail.attachments?.length || 0})`" name="attachments">
            <el-upload
              v-if="detail.canAttach"
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :on-success="onUploadSuccess"
              :on-error="onUploadError"
              :before-upload="beforeUpload"
            >
              <el-button type="primary" plain icon="Upload">上传附件</el-button>
              <template #tip><div class="el-upload__tip">支持图片/PDF，最大 10MB</div></template>
            </el-upload>

            <div v-for="file in detail.attachments" :key="file.attachmentId" class="attachment-item">
              <span class="file-name">{{ file.originalName }}</span>
              <span class="muted">{{ formatSize(file.fileSize) }}</span>
              <span class="muted">{{ file.uploadUserName }}</span>
              <el-button link type="primary" @click="download(file)">下载</el-button>
              <el-button
                v-if="detail.canAttach"
                link
                type="danger"
                @click="removeAttachment(file)"
              >删除</el-button>
            </div>
            <el-empty v-if="!detail.attachments?.length" description="暂无附件" />
          </el-tab-pane>
        </el-tabs>
      </template>
    </div>
  </el-drawer>
</template>

<script setup name="WorkOrderDetailDrawer">
import { computed, getCurrentInstance, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getWorkOrderDetail, addWorkOrderComment, deleteWorkOrderComment,
  deleteWorkOrderAttachment, downloadWorkOrderAttachment
} from '@/api/system/workorder'
import { hasPermission } from '@/utils/permission'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  workOrderId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue', 'refresh'])
const { proxy } = getCurrentInstance()

const loading = ref(false)
const submitting = ref(false)
const activeTab = ref('timeline')
const detail = ref({})
const commentText = ref('')

const uploadUrl = computed(() => `/api/system/workorder/${props.workOrderId}/attachments`)
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('access_token') || ''
  return { Authorization: token.startsWith('Bearer ') ? token : `Bearer ${token}` }
})

function load() {
  if (!props.workOrderId) return
  loading.value = true
  getWorkOrderDetail(props.workOrderId).then(res => {
    detail.value = res.data || {}
  }).finally(() => { loading.value = false })
}

watch(() => [props.modelValue, props.workOrderId], ([visible]) => {
  if (visible) load()
}, { immediate: true })

function statusLabel(s) { return { 0: '待派工', 1: '已派工', 2: '维修中', 3: '待验收', 4: '已完成', 5: '已取消' }[s] || s }
function statusType(s) { return { 0: 'info', 1: 'primary', 2: 'warning', 3: 'warning', 4: 'success', 5: 'info' }[s] || 'info' }
function priorityLabel(p) { return { 1: '低', 2: '普通', 3: '高', 4: '紧急' }[p] || '普通' }
function eventLabel(type) {
  return { CREATE: '报修', ASSIGN: '派工', START: '开始维修', SUBMIT: '提交验收', ACCEPT: '验收完成', CANCEL: '取消工单' }[type] || type
}
function formatSize(size) {
  if (!size) return '0 B'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}
function canDeleteComment(comment) {
  const userInfo = JSON.parse(localStorage.getItem('user_info') || '{}')
  return detail.value.canComment && (String(comment.userId) === String(userInfo.userId) || hasPermission('*'))
}

function submitComment() {
  if (!commentText.value.trim()) return ElMessage.warning('请输入评论内容')
  submitting.value = true
  addWorkOrderComment(props.workOrderId, commentText.value).then(() => {
    commentText.value = ''
    ElMessage.success('评论成功')
    load()
  }).finally(() => { submitting.value = false })
}
function removeComment(comment) {
  proxy.$modal.confirm('确认删除这条评论？').then(() => deleteWorkOrderComment(props.workOrderId, comment.commentId))
    .then(() => { ElMessage.success('已删除'); load() }).catch(() => {})
}
function beforeUpload(file) {
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.error('附件不能超过 10MB')
    return false
  }
  if (!file.type.startsWith('image/') && file.type !== 'application/pdf') {
    ElMessage.error('仅支持图片或 PDF')
    return false
  }
  return true
}
function onUploadSuccess() { ElMessage.success('上传成功'); load(); emit('refresh') }
function onUploadError() { ElMessage.error('上传失败') }
function removeAttachment(file) {
  proxy.$modal.confirm(`确认删除「${file.originalName}」？`).then(() => deleteWorkOrderAttachment(props.workOrderId, file.attachmentId))
    .then(() => { ElMessage.success('已删除'); load() }).catch(() => {})
}
function download(file) {
  downloadWorkOrderAttachment(props.workOrderId, file.attachmentId).then(blob => {
    const url = window.URL.createObjectURL(new Blob([blob]))
    const a = document.createElement('a')
    a.href = url
    a.download = file.originalName || 'attachment'
    a.click()
    window.URL.revokeObjectURL(url)
  })
}
</script>

<style scoped>
.detail { padding: 4px 12px; }
.mt16 { margin-top: 16px; }
.event-extra { color: #909399; font-size: 12px; margin-left: 6px; }
.event-content { color: #606266; margin-top: 4px; }
.comment-editor { display: flex; flex-direction: column; gap: 8px; margin-bottom: 16px; }
.comment-editor .el-button { align-self: flex-end; }
.comment-item { border-bottom: 1px solid #f0f0f0; padding: 10px 0; }
.comment-head { display: flex; align-items: center; gap: 10px; }
.comment-body { margin-top: 6px; white-space: pre-wrap; color: #303133; }
.muted { color: #909399; font-size: 12px; }
.attachment-item { display: flex; align-items: center; gap: 12px; padding: 8px 0; border-bottom: 1px solid #f0f0f0; }
.file-name { flex: 1; }
</style>
