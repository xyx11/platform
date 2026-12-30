<template>
  <div class="component-properties">
    <el-form label-width="100px" size="small">
      <!-- 数据表组件属性 -->
      <div v-if="component.type === 'data-table'">
        <el-form-item label="表名">
          <el-input v-model="component.tableName" placeholder="请输入表名" />
        </el-form-item>

        <el-form-item label="权限类型">
          <el-select v-model="component.permissionType" placeholder="请选择权限类型">
            <el-option label="行级权限" value="1" />
            <el-option label="列级权限" value="2" />
            <el-option label="字段级权限" value="3" />
          </el-select>
        </el-form-item>

        <el-form-item label="允许列">
          <el-input v-model="component.columns" placeholder="请输入允许访问的列，逗号分隔" />
        </el-form-item>
      </div>

      <!-- 权限条件组件属性 -->
      <div v-else-if="component.type === 'permission-condition'">
        <el-form-item label="表达式">
          <el-input
            v-model="component.expression"
            type="textarea"
            placeholder="请输入SpEL表达式，例如：#userId == 1 && #deptId == #request.deptId"
            rows="3"
          />
        </el-form-item>

        <el-form-item label="变量">
          <el-input
            v-model="component.variables"
            type="textarea"
            placeholder="请输入变量列表，逗号分隔"
            rows="2"
          />
        </el-form-item>

        <el-form-item label="描述">
          <el-input v-model="component.description" placeholder="请输入条件描述" />
        </el-form-item>
      </div>

      <!-- 角色组件属性 -->
      <div v-else-if="component.type === 'role'">
        <el-form-item label="角色ID">
          <el-input-number v-model="component.roleId" placeholder="请输入角色ID" />
        </el-form-item>

        <el-form-item label="角色名称">
          <el-input v-model="component.roleName" placeholder="请输入角色名称" />
        </el-form-item>

        <el-form-item label="权限列表">
          <el-input
            v-model="component.permissions"
            type="textarea"
            placeholder="请输入权限列表，逗号分隔"
            rows="2"
          />
        </el-form-item>
      </div>

      <!-- 用户组件属性 -->
      <div v-else-if="component.type === 'user'">
        <el-form-item label="用户ID">
          <el-input-number v-model="component.userId" placeholder="请输入用户ID" />
        </el-form-item>

        <el-form-item label="用户名">
          <el-input v-model="component.userName" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="角色列表">
          <el-input
            v-model="component.userRoles"
            type="textarea"
            placeholder="请输入用户角色，逗号分隔"
            rows="2"
          />
        </el-form-item>
      </div>

      <el-form-item>
        <el-button type="primary" @click="saveProperties">保存属性</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  component: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['update'])

const localComponent = ref({ ...props.component })

// 监听组件变化
watch(() => props.component, (newVal) => {
  localComponent.value = { ...newVal }
}, { deep: true })

// 保存属性
const saveProperties = () => {
  emit('update', localComponent.value)
}
</script>

<style scoped>
.component-properties {
  width: 100%;
}

.component-properties :deep(.el-form-item) {
  margin-bottom: 15px;
}
</style>