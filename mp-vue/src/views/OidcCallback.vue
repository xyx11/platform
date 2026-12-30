<template>
  <div class="oidc-callback">
    <el-card class="oidc-card">
      <el-result
        v-if="status === 'loading'"
        icon="info"
        title="正在完成企业登录"
        sub-title="请稍候，正在校验身份..."
      />
      <div v-else-if="status === 'mfa'" class="mfa-box">
        <h3>二次验证</h3>
        <p class="mfa-tip">请输入身份验证器中的 6 位验证码</p>
        <el-input v-model="mfaCode" maxlength="16" size="large" placeholder="6 位验证码或恢复码"
                  @keyup.enter="submitMfa" />
        <el-button type="primary" class="mfa-btn" :loading="mfaLoading" @click="submitMfa">验证</el-button>
      </div>
      <el-result
        v-else
        icon="error"
        title="企业登录失败"
        sub-title="即将返回登录页，请重试或联系管理员"
      />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const status = ref('loading')
const mfaTicket = ref('')
const mfaCode = ref('')
const mfaLoading = ref(false)

onMounted(() => {
  const error = route.query.error
  const code = route.query.code
  if (error || !code) {
    status.value = 'error'
    setTimeout(() => router.replace('/login'), 1500)
    return
  }

  request.post('/auth/oidc/exchange', { code }).then(async res => {
    if (res.data?.mfaRequired) {
      mfaTicket.value = res.data.mfaTicket
      status.value = 'mfa'
      return
    }
    await finishLogin(res.data)
  }).catch(() => {
    status.value = 'error'
    setTimeout(() => router.replace('/login'), 1500)
  })
})

const finishLogin = async (data) => {
  const { accessToken, refreshToken, username, nickname, avatar, userId } = data
  localStorage.setItem('access_token', accessToken)
  if (refreshToken) localStorage.setItem('refresh_token', refreshToken)
  localStorage.setItem('user_info', JSON.stringify({ userId, username, nickname, avatar }))
  try {
    const me = await request.get('/auth/me', {}, { cache: false })
    localStorage.setItem('user_permissions', JSON.stringify(me.data.permissions || []))
    localStorage.setItem('user_roles', JSON.stringify(me.data.roles || []))
  } catch (e) {
    localStorage.setItem('user_permissions', JSON.stringify([]))
    localStorage.setItem('user_roles', JSON.stringify([]))
  }
  ElMessage.success('登录成功')
  router.replace('/dashboard')
}

const submitMfa = () => {
  if (!mfaCode.value || mfaCode.value.length < 6) {
    ElMessage.warning('请输入 6 位验证码')
    return
  }
  mfaLoading.value = true
  request.post('/auth/mfa/verify', { ticket: mfaTicket.value, code: mfaCode.value })
    .then(res => finishLogin(res.data))
    .catch(() => {
      status.value = 'error'
      setTimeout(() => router.replace('/login'), 1500)
    })
    .finally(() => { mfaLoading.value = false })
}
</script>

<style scoped>
.oidc-callback {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
}
.oidc-card {
  width: 420px;
}
.mfa-box {
  padding: 8px 12px 20px;
}
.mfa-box h3 {
  margin: 0 0 8px;
}
.mfa-tip {
  color: #606266;
  margin-bottom: 12px;
}
.mfa-btn {
  margin-top: 12px;
  width: 100%;
}
</style>
