<template>
  <div class="data-permission-test-container">
    <el-card class="breadcrumb-card">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>系统管理</el-breadcrumb-item>
        <el-breadcrumb-item>数据权限规则</el-breadcrumb-item>
        <el-breadcrumb-item>规则测试</el-breadcrumb-item>
      </el-breadcrumb>
    </el-card>

    <el-card class="test-card">
      <template #header>
        <div class="card-header">
          <span>规则表达式测试</span>
          <el-button type="primary" @click="handleTest">测试</el-button>
          <el-button @click="handleValidate">验证表达式</el-button>
          <el-button @click="handleClear">清空</el-button>
        </div>
      </template>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form ref="testFormRef" :model="testForm" label-width="100px" size="small">
            <el-form-item label="表达式">
              <el-input
                v-model="testForm.expression"
                type="textarea"
                placeholder="请输入SpEL表达式，例如：#userId == 1 && #deptId == #request.deptId"
                rows="8"
              />
            </el-form-item>
            <el-form-item label="上下文变量">
              <el-input
                v-model="testForm.contextVariables"
                type="textarea"
                placeholder='请输入JSON格式的上下文变量，例如：{"userId": 1, "deptId": 2}'
                rows="4"
              />
            </el-form-item>
          </el-form>
        </el-col>

        <el-col :span="12">
          <el-card class="result-card">
            <template #header>
              <div class="card-header">测试结果</div>
            </template>

            <div v-if="testResult" class="result-content">
              <el-alert
                :title="testResult.passed ? '测试通过' : '测试失败'"
                :type="testResult.passed ? 'success' : 'error'"
                show-icon
                closable
              />
              <div class="result-details">
                <p><strong>消息：</strong>{{ testResult.message }}</p>
                <p><strong>结果：</strong>{{ testResult.result }}</p>
              </div>
            </div>

            <div v-else class="empty-result">
              <p>请输入表达式并点击测试按钮</p>
            </div>
          </el-card>

          <el-card class="validation-card" style="margin-top: 20px;">
            <template #header>
              <div class="card-header">表达式验证</div>
            </template>

            <div v-if="validationResult" class="validation-content">
              <el-alert
                :title="validationResult.valid ? '表达式有效' : '表达式无效'"
                :type="validationResult.valid ? 'success' : 'error'"
                show-icon
                closable
              />
              <div class="validation-details">
                <p><strong>消息：</strong>{{ validationResult.message }}</p>
                <p v-if="validationResult.error"><strong>错误：</strong>{{ validationResult.error }}</p>
              </div>
            </div>

            <div v-else class="empty-validation">
              <p>点击验证按钮检查表达式语法</p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-card>

    <el-card class="examples-card">
      <template #header>
        <div class="card-header">
          <span>表达式示例</span>
        </div>
      </template>

      <el-descriptions :column="1" border>
        <el-descriptions-item label="基本比较">
          #userId == 1
        </el-descriptions-item>
        <el-descriptions-item label="复杂条件">
          #userId == 1 && #deptId == #request.deptId
        </el-descriptions-item>
        <el-descriptions-item label="字符串操作">
          #user.getName().startsWith("张")
        </el-descriptions-item>
        <el-descriptions-item label="集合操作">
          #roleIds.contains(3)
        </el-descriptions-item>
        <el-descriptions-item label="时间条件">
          #createTime >= #request.startDate
        </el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '@/utils/request'

const testForm = ref({
  expression: '',
  contextVariables: ''
})

const testResult = ref(null)
const validationResult = ref(null)

// 测试规则
function handleTest() {
  if (!testForm.value.expression) {
    ElMessage.warning('请输入表达式')
    return
  }

  let contextVars = {}
  if (testForm.value.contextVariables) {
    try {
      contextVars = JSON.parse(testForm.value.contextVariables)
    } catch (e) {
      ElMessage.error('上下文变量格式错误，请输入有效的JSON格式')
      return
    }
  }

  const requestData = {
    expression: testForm.value.expression,
    contextVariables: contextVars
  }

  axios.post('/system/data-permission-rule/test', requestData)
    .then(response => {
      testResult.value = response.data
      ElMessage.success('测试成功')
    })
    .catch(error => {
      ElMessage.error('测试失败：' + error.message)
    })
}

// 验证表达式
function handleValidate() {
  if (!testForm.value.expression) {
    ElMessage.warning('请输入表达式')
    return
  }

  const requestData = {
    expression: testForm.value.expression,
    contextVariables: {}
  }

  axios.post('/system/data-permission-rule/validate-expression', requestData)
    .then(response => {
      validationResult.value = response.data
      ElMessage.success('验证完成')
    })
    .catch(error => {
      ElMessage.error('验证失败：' + error.message)
    })
}

// 清空表单
function handleClear() {
  testForm.value = {
    expression: '',
    contextVariables: ''
  }
  testResult.value = null
  validationResult.value = null
}
</script>

<style scoped>
.data-permission-test-container {
  padding: 20px;
}

.test-card {
  min-height: 500px;
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.result-card,
.validation-card {
  height: 300px;
}

.result-details p,
.validation-details p {
  margin: 10px 0;
  font-size: 14px;
}

.empty-result,
.empty-validation {
  text-align: center;
  color: #909399;
  padding: 40px 20px;
}

.examples-card {
  margin-top: 20px;
}
</style>