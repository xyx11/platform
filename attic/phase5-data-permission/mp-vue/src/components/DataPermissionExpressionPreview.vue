<template>
  <div class="expression-preview">
    <el-card>
      <template #header>
        <div class="card-header">表达式预览</div>
      </template>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form label-width="100px" size="small">
            <el-form-item label="变量说明">
              <el-alert
                title="SpEL表达式可用变量"
                type="info"
                description="支持以下变量：#userId (当前用户ID), #roleIds (角色ID列表), #deptId (部门ID), #request (请求对象)"
                show-icon
              />
            </el-form-item>

            <el-form-item label="示例表达式">
              <el-input
                v-model="exampleExpression"
                type="textarea"
                placeholder="示例：#deptId == #request.deptId"
                rows="3"
                readonly
              />
            </el-form-item>
          </el-form>
        </el-col>

        <el-col :span="12">
          <el-card class="variables-card">
            <template #header>
              <div class="card-header">可用变量</div>
            </template>
            <el-descriptions :column="1" size="small">
              <el-descriptions-item label="userId">#userId - 当前用户ID</el-descriptions-item>
              <el-descriptions-item label="roleIds">#roleIds - 角色ID列表</el-descriptions-item>
              <el-descriptions-item label="deptId">#deptId - 部门ID</el-descriptions-item>
              <el-descriptions-item label="request">#request - 请求对象</el-descriptions-item>
            </el-descriptions>
          </el-card>

          <el-card class="help-card">
            <template #header>
              <div class="card-header">帮助信息</div>
            </template>
            <p>SpEL表达式语法支持：</p>
            <ul>
              <li>比较运算符：==, !=, &lt;, &gt;, &lt;=, &gt;=</li>
              <li>逻辑运算符：&&, ||, !</li>
              <li>集合操作：contains(), size()</li>
              <li>字符串操作：startsWith(), endsWith()</li>
            </ul>
          </el-card>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const exampleExpression = ref('#deptId == #request.deptId && #userId != null')
</script>

<style scoped>
.expression-preview {
  margin-bottom: 20px;
}

.variables-card, .help-card {
  margin-top: 15px;
}

.variables-card :deep(.el-descriptions) {
  --el-descriptions-font-size: 12px;
}
</style>