<template>
  <div class="page-configurator">
    <el-card class="config-header">
      <el-row :gutter="20">
        <el-col :span="16">
          <h3>页面配置管理器</h3>
          <p>通过拖拽组件构建数据权限规则页面</p>
        </el-col>
        <el-col :span="8" class="config-actions">
          <el-button type="primary" @click="handleSaveConfig">保存配置</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <el-row :gutter="20" class="config-main">
      <el-col :span="6">
        <el-card class="component-panel">
          <template #header>
            <div class="card-header">组件库</div>
          </template>

          <div class="component-list">
            <el-card
              v-for="component in components"
              :key="component.type"
              class="component-item"
              draggable="true"
              @dragstart="handleDragStart($event, component)"
            >
              <div class="component-icon">
                <i :class="component.icon"></i>
              </div>
              <div class="component-name">{{ component.name }}</div>
              <div class="component-desc">{{ component.description }}</div>
            </el-card>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card class="canvas-panel">
          <template #header>
            <div class="card-header">配置画布</div>
          </template>

          <div class="canvas-area" @dragover.prevent="handleDragOver" @drop="handleDrop">
            <div
              v-for="(item, index) in canvasComponents"
              :key="index"
              class="canvas-component"
              :class="{ 'selected': selectedItem === index }"
              @click="selectComponent(index)"
            >
              <div class="component-header">
                <span>{{ item.name }}</span>
                <el-button
                  type="danger"
                  size="small"
                  @click.stop="removeComponent(index)"
                  icon="Delete"
                />
              </div>
              <div class="component-content">
                <p><strong>类型：</strong>{{ item.type }}</p>
                <p><strong>属性：</strong>{{ JSON.stringify(item.properties) }}</p>
              </div>
            </div>

            <div v-if="canvasComponents.length === 0" class="empty-canvas">
              <p>拖拽组件到此处进行配置</p>
              <p class="tip">支持的组件类型：</p>
              <ul>
                <li>数据表组件</li>
                <li>权限条件组件</li>
                <li>角色组件</li>
                <li>用户组件</li>
              </ul>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="property-panel">
          <template #header>
            <div class="card-header">属性面板</div>
          </template>

          <div v-if="selectedItem !== null" class="property-content">
            <el-form label-position="top" size="small">
              <el-form-item label="组件名称">
                <el-input v-model="canvasComponents[selectedItem].name" />
              </el-form-item>
              <el-form-item label="组件类型">
                <el-input v-model="canvasComponents[selectedItem].type" readonly />
              </el-form-item>
              <el-form-item label="属性配置">
                <el-input
                  v-model="canvasComponents[selectedItem].properties"
                  type="textarea"
                  :rows="4"
                  placeholder="请输入属性配置（JSON格式）"
                />
              </el-form-item>
            </el-form>

            <el-button type="primary" @click="updateComponent" style="width: 100%;">更新组件</el-button>
          </div>

          <div v-else class="empty-property">
            <p>请选择一个组件查看属性</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'

const components = ref([
  {
    type: 'table',
    name: '数据表组件',
    description: '配置数据表权限规则',
    icon: 'Document'
  },
  {
    type: 'condition',
    name: '权限条件组件',
    description: '配置权限判断条件',
    icon: 'Check'
  },
  {
    type: 'role',
    name: '角色组件',
    description: '配置角色权限',
    icon: 'Avatar'
  },
  {
    type: 'user',
    name: '用户组件',
    description: '配置用户权限',
    icon: 'User'
  }
])

const canvasComponents = ref([])
const selectedItem = ref(null)

// 处理拖拽开始
function handleDragStart(event, component) {
  event.dataTransfer.setData('component', JSON.stringify(component))
}

// 处理拖拽经过
function handleDragOver(event) {
  event.preventDefault()
}

// 处理放置
function handleDrop(event) {
  const componentData = event.dataTransfer.getData('component')
  if (componentData) {
    const component = JSON.parse(componentData)
    canvasComponents.value.push({
      ...component,
      id: Date.now(),
      properties: {}
    })
    ElMessage.success('组件添加成功')
  }
}

// 选择组件
function selectComponent(index) {
  selectedItem.value = index
}

// 更新组件
function updateComponent() {
  if (selectedItem.value !== null) {
    ElMessage.success('组件更新成功')
  }
}

// 删除组件
function removeComponent(index) {
  canvasComponents.value.splice(index, 1)
  selectedItem.value = null
  ElMessage.success('组件删除成功')
}

// 保存配置
function handleSaveConfig() {
  if (canvasComponents.value.length === 0) {
    ElMessage.warning('请至少添加一个组件')
    return
  }

  ElMessage.success('配置保存成功')
}

// 重置配置
function handleReset() {
  canvasComponents.value = []
  selectedItem.value = null
  ElMessage.success('配置已重置')
}
</script>

<style scoped>
.page-configurator {
  padding: 20px;
}

.config-header {
  margin-bottom: 20px;
}

.config-actions {
  text-align: right;
}

.config-main {
  gap: 20px;
}

.component-panel,
.canvas-panel,
.property-panel {
  height: 600px;
  overflow-y: auto;
}

.component-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.component-item {
  cursor: move;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 15px;
  transition: all 0.3s;
}

.component-item:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.component-icon {
  font-size: 24px;
  margin-bottom: 10px;
  color: #409eff;
}

.component-name {
  font-weight: bold;
  margin-bottom: 5px;
}

.component-desc {
  font-size: 12px;
  color: #909399;
}

.canvas-area {
  min-height: 400px;
  border: 1px dashed #ebeef5;
  border-radius: 4px;
  padding: 20px;
  background-color: #fafafa;
}

.canvas-component {
  margin-bottom: 10px;
  padding: 15px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}

.canvas-component:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.canvas-component.selected {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.component-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.component-content p {
  margin: 5px 0;
  font-size: 12px;
}

.empty-canvas,
.empty-property {
  text-align: center;
  color: #909399;
  padding: 40px 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>