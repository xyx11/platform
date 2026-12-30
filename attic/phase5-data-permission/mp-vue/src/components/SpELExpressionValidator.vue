<template>
  <div class="expression-validator">
    <el-card>
      <template #header>
        <div class="card-header">SpEL表达式验证器</div>
      </template>

      <el-row :gutter="20">
        <el-col :span="16">
          <el-form label-width="80px" size="small">
            <el-form-item label="表达式">
              <el-input
                v-model="expression"
                type="textarea"
                placeholder="输入SpEL表达式，例如：#userId == 1 && #deptId == #request.deptId"
                rows="4"
                @input="validateExpression"
              />
            </el-form-item>

            <el-form-item label="测试数据">
              <el-input
                v-model="testData"
                type="textarea"
                placeholder="输入测试数据JSON格式，例如：{&quot;userId&quot;: 1, &quot;deptId&quot;: 2}"
                rows="3"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="validateExpression">验证表达式</el-button>
              <el-button @click="clearAll">清空</el-button>
            </el-form-item>
          </el-form>
        </el-col>

        <el-col :span="8">
          <el-card class="validation-result">
            <template #header>
              <div class="card-header">验证结果</div>
            </template>

            <div v-if="validationResult" class="result-content">
              <p><strong>状态：</strong>
                <el-tag :type="validationResult.valid ? 'success' : 'danger'">
                  {{ validationResult.valid ? '有效' : '无效' }}
                </el-tag>
              </p>

              <div v-if="!validationResult.valid" class="error-info">
                <p><strong>错误信息：</strong></p>
                <p>{{ validationResult.error }}</p>
              </div>

              <div v-else class="success-info">
                <p><strong>执行结果：</strong></p>
                <p>{{ validationResult.result }}</p>
              </div>
            </div>

            <div v-else class="empty-result">
              <p>请输入表达式并点击验证</p>
            </div>
          </el-card>

          <el-card class="examples-card" style="margin-top: 20px;">
            <template #header>
              <div class="card-header">示例</div>
            </template>

            <el-timeline>
              <el-timeline-item timestamp="用户权限">
                #userId == 1
              </el-timeline-item>
              <el-timeline-item timestamp="部门权限">
                #deptId == #request.deptId
              </el-timeline-item>
              <el-timeline-item timestamp="角色权限">
                #roleIds.contains(2)
              </el-timeline-item>
              <el-timeline-item timestamp="复杂条件">
                (#userId == 1 || #deptId == 3) && #request.status != 'disabled'
              </el-timeline-item>
            </el-timeline>
          </el-card>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const expression = ref('')
const testData = ref('')
const validationResult = ref(null)

// 验证表达式
function validateExpression() {
  if (!expression.value.trim()) {
    validationResult.value = null
    return
  }

  try {
    // 这里模拟表达式验证过程
    // 实际应用中应该调用后端API进行真实验证

    // 模拟验证结果
    const result = {
      valid: true,
      error: null,
      result: '表达式语法正确'
    }

    // 检查是否包含非法字符（简单示例）
    if (expression.value.includes('javascript') || expression.value.includes('eval')) {
      result.valid = false
      result.error = '检测到不安全的表达式内容'
    }

    validationResult.value = result

  } catch (error) {
    validationResult.value = {
      valid: false,
      error: error.message,
      result: null
    }
  }
}

// 清空所有
function clearAll() {
  expression.value = ''
  testData.value = ''
  validationResult.value = null
}
</script>

<style scoped>
.expression-validator {
  margin-bottom: 20px;
}

.validation-result {
  min-height: 200px;
}

.result-content p {
  margin: 8px 0;
}

.error-info {
  color: #f56c6c;
  padding: 10px;
  background-color: #fef0f0;
  border-radius: 4px;
}

.success-info {
  color: #67c23a;
  padding: 10px;
  background-color: #f0f9eb;
  border-radius: 4px;
}

.examples-card :deep(.el-timeline-item__content) {
  font-family: monospace;
  font-size: 12px;
}

.empty-result {
  text-align: center;
  color: #909399;
  padding: 20px;
}
</style>