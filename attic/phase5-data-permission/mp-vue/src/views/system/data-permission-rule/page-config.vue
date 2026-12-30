<template>
  <div class="data-permission-config-container">
    <el-card class="breadcrumb-card">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>系统管理</el-breadcrumb-item>
        <el-breadcrumb-item>数据权限规则</el-breadcrumb-item>
        <el-breadcrumb-item>页面配置</el-breadcrumb-item>
      </el-breadcrumb>
    </el-card>

    <el-card class="config-card">
      <template #header>
        <div class="card-header">
          <span>页面配置</span>
          <el-button type="primary" @click="handleSave">保存配置</el-button>
        </div>
      </template>

      <el-form ref="configFormRef" :model="configForm" label-width="120px" size="small">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="显示字段">
              <el-checkbox-group v-model="configForm.visibleFields">
                <el-checkbox label="ruleName">规则名称</el-checkbox>
                <el-checkbox label="description">描述</el-checkbox>
                <el-checkbox label="expression">表达式</el-checkbox>
                <el-checkbox label="tableName">表名</el-checkbox>
                <el-checkbox label="roleId">角色ID</el-checkbox>
                <el-checkbox label="menuId">菜单ID</el-checkbox>
                <el-checkbox label="permissionType">权限类型</el-checkbox>
                <el-checkbox label="status">状态</el-checkbox>
              </el-checkbox-group>
            </el-form-item>

            <el-form-item label="排序字段">
              <el-select v-model="configForm.sortField" placeholder="请选择排序字段" style="width: 100%">
                <el-option
                  v-for="field in sortFields"
                  :key="field.value"
                  :label="field.label"
                  :value="field.value"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="排序方式">
              <el-radio-group v-model="configForm.sortOrder">
                <el-radio label="asc">升序</el-radio>
                <el-radio label="desc">降序</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="每页显示条数">
              <el-input-number
                v-model="configForm.pageSize"
                :min="10"
                :max="100"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="搜索字段">
              <el-checkbox-group v-model="configForm.searchFields">
                <el-checkbox label="ruleName">规则名称</el-checkbox>
                <el-checkbox label="tableName">表名</el-checkbox>
                <el-checkbox label="description">描述</el-checkbox>
              </el-checkbox-group>
            </el-form-item>

            <el-form-item label="默认状态">
              <el-select v-model="configForm.defaultStatus" placeholder="请选择默认状态" style="width: 100%">
                <el-option
                  v-for="status in statusOptions"
                  :key="status.value"
                  :label="status.label"
                  :value="status.value"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="是否启用缓存">
              <el-switch v-model="configForm.enableCache" active-text="启用" inactive-text="禁用" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card class="preview-card">
      <template #header>
        <div class="card-header">
          <span>配置预览</span>
        </div>
      </template>

      <div class="preview-content">
        <p><strong>当前配置：</strong></p>
        <ul>
          <li>显示字段：{{ configForm.visibleFields.join(', ') }}</li>
          <li>排序字段：{{ configForm.sortField }}</li>
          <li>排序方式：{{ configForm.sortOrder }}</li>
          <li>每页条数：{{ configForm.pageSize }}</li>
          <li>搜索字段：{{ configForm.searchFields.join(', ') }}</li>
          <li>默认状态：{{ statusOptions.find(s => s.value === configForm.defaultStatus)?.label || '无' }}</li>
          <li>缓存状态：{{ configForm.enableCache ? '启用' : '禁用' }}</li>
        </ul>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'

// 配置表单数据
const configForm = ref({
  visibleFields: ['ruleName', 'description', 'expression', 'tableName', 'status'],
  sortField: 'createTime',
  sortOrder: 'desc',
  pageSize: 10,
  searchFields: ['ruleName', 'tableName'],
  defaultStatus: '1',
  enableCache: true
})

// 排序字段选项
const sortFields = ref([
  { value: 'createTime', label: '创建时间' },
  { value: 'updateTime', label: '更新时间' },
  { value: 'ruleName', label: '规则名称' },
  { value: 'tableName', label: '表名' },
  { value: 'status', label: '状态' }
])

// 状态选项
const statusOptions = ref([
  { value: '0', label: '启用' },
  { value: '1', label: '禁用' }
])

// 保存配置
function handleSave() {
  // 这里可以添加实际的保存逻辑
  localStorage.setItem('dataPermissionConfig', JSON.stringify(configForm.value))
  ElMessage.success('配置保存成功')
}

// 模拟从本地存储加载配置
function loadConfig() {
  const savedConfig = localStorage.getItem('dataPermissionConfig')
  if (savedConfig) {
    try {
      const parsedConfig = JSON.parse(savedConfig)
      Object.assign(configForm.value, parsedConfig)
    } catch (e) {
      console.error('加载配置失败', e)
    }
  }
}

// 页面加载时加载配置
loadConfig()
</script>

<style scoped>
.data-permission-config-container {
  padding: 20px;
}

.config-card {
  min-height: 400px;
  margin-bottom: 20px;
}

.preview-card {
  min-height: 200px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.preview-content ul {
  padding-left: 20px;
}

.preview-content li {
  margin: 10px 0;
}
</style>