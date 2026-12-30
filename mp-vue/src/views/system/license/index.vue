<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <div class="header">
          <span>License 授权</span>
          <div class="actions">
            <el-button type="primary" plain :loading="loading" @click="loadStatus">刷新</el-button>
            <el-button v-if="canReload" type="warning" plain :loading="reloading" @click="handleReload">
              重新加载
            </el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-if="status.enabled && !status.valid"
        class="license-alert"
        type="error"
        :closable="false"
        show-icon
        title="License 无效或已过期"
        description="当前已停用业务接口和后台任务。请管理员更新 License 文件后点击“重新加载”。"
      />

      <el-descriptions :column="2" border>
        <el-descriptions-item label="启用状态">
          <el-tag :type="status.enabled ? 'success' : 'info'">
            {{ status.enabled ? '已启用' : '未启用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="校验结果">
          <el-tag :type="!status.enabled ? 'info' : status.valid ? 'success' : 'danger'">
            {{ !status.enabled ? '未校验' : status.valid ? '有效' : '无效' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="客户">{{ status.customer || '-' }}</el-descriptions-item>
        <el-descriptions-item label="版本">{{ status.edition || '-' }}</el-descriptions-item>
        <el-descriptions-item label="License ID">{{ status.licenseId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="最大用户数">{{ status.maxUsers ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="签发时间">{{ status.issuedAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="到期时间">{{ status.expiresAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="剩余天数">{{ status.daysRemaining ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="功能">
          <el-tag v-for="feature in status.features || []" :key="feature" class="feature">
            {{ feature }}
          </el-tag>
          <span v-if="!(status.features || []).length">-</span>
        </el-descriptions-item>
        <el-descriptions-item label="说明" :span="2">{{ status.message || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup name="SystemLicense">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { hasPermission } from '@/utils/permission'

const status = ref({})
const loading = ref(false)
const reloading = ref(false)
const canReload = computed(() => hasPermission('system:license:reload'))

const loadStatus = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/license/status', {}, { cache: false })
    status.value = res.data || {}
  } finally {
    loading.value = false
  }
}

const handleReload = async () => {
  reloading.value = true
  try {
    const res = await request.post('/system/license/reload', {}, { cache: false })
    status.value = res.data || {}
    if (status.value.valid) {
      ElMessage.success('License 已重新加载')
    } else {
      ElMessage.warning('已重新加载，但 License 当前无效或已过期')
    }
  } finally {
    reloading.value = false
  }
}

onMounted(() => loadStatus())
</script>

<style scoped>
.app-container { padding: 16px; }
.header { display: flex; align-items: center; justify-content: space-between; }
.actions { display: flex; gap: 8px; }
.license-alert { margin-bottom: 16px; }
.feature { margin-right: 6px; }
</style>
