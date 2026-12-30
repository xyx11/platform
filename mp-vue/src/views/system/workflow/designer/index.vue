<template>
  <div class="workflow-designer">
    <!-- 顶部工具栏 -->
    <div class="designer-header">
      <div class="header-left">
        <el-button-group>
          <el-button @click="newDiagram" title="新建流程 (Ctrl+N)">
            <el-icon><DocumentAdd /></el-icon> 新建
          </el-button>
          <el-button @click="openFile" title="打开文件 (Ctrl+O)">
            <el-icon><FolderOpened /></el-icon> 打开
          </el-button>
          <el-button @click="saveDiagram" title="保存流程 (Ctrl+S)">
            <el-icon><DocumentChecked /></el-icon> 保存
          </el-button>
          <el-button @click="saveAsDiagram" title="另存为">
            <el-icon><Download /></el-icon> 另存为
          </el-button>
          <el-button @click="restoreFromBackup" title="恢复本地备份">
            <el-icon><Refresh /></el-icon> 恢复备份
          </el-button>
        </el-button-group>

        <el-divider direction="vertical" />

        <el-button-group>
          <el-dropdown :hide-on-click="false">
            <el-button>
              <el-icon><Download /></el-icon> 导出
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="exportWithOptions">
                  <el-icon><Setting /></el-icon> 导出选项...
                </el-dropdown-item>
                <el-dropdown-item divided @click="downloadBpmn">
                  BPMN XML
                </el-dropdown-item>
                <el-dropdown-item @click="downloadDiagram">
                  SVG 图片
                </el-dropdown-item>
                <el-dropdown-item @click="downloadPng">
                  PNG 图片
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-button-group>

        <el-divider direction="vertical" />

        <el-button-group>
          <el-button @click="undo" title="撤销 (Ctrl+Z)">
            <el-icon><RefreshLeft /></el-icon>
          </el-button>
          <el-button @click="redo" title="重做 (Ctrl+Y)">
            <el-icon><RefreshRight /></el-icon>
          </el-button>
          <el-button @click="zoomIn" title="放大">
            <el-icon><ZoomIn /></el-icon>
          </el-button>
          <el-button @click="zoomOut" title="缩小">
            <el-icon><ZoomOut /></el-icon>
          </el-button>
          <el-button @click="zoomFit" title="适应屏幕">
            <el-icon><FullScreen /></el-icon>
          </el-button>
        </el-button-group>

        <el-divider direction="vertical" />

        <el-button-group>
          <el-button @click="openNodeProps" :disabled="!selectedNode" title="节点属性">
            <el-icon><Setting /></el-icon> 节点属性
          </el-button>
          <el-button @click="validateDiagram" title="基础验证">
            <el-icon><Checked /></el-icon> 验证
          </el-button>
          <el-button @click="enhancedValidate" title="流程健康度检查">\n            <el-icon><DataAnalysis /></el-icon> 健康度检查\n          </el-button>\n          <el-button @click="previewDiagram" title="预览流程">
            <el-icon><View /></el-icon> 预览
          </el-button>
          <el-button @click="duplicateProcess" :disabled="!saved" title="复制流程">
            <el-icon><DocumentCopy /></el-icon> 复制
          </el-button>
          <el-button @click="showVersionHistory" :disabled="!saved" title="版本历史">
            <el-icon><Document /></el-icon> 历史
          </el-button>
          <el-button @click="exportAsTemplate" :disabled="!saved" title="保存为模板">
            <el-icon><Star /></el-icon> 存为模板
          </el-button>
          <el-button @click="importTemplate" title="导入模板">
            <el-icon><Upload /></el-icon> 导入模板
          </el-button>
          <el-button @click="openBatchDialog" title="批量操作">
            <el-icon><Operation /></el-icon> 批量操作
          </el-button>
          <el-button @click="openAutoLayout" title="自动布局">
            <el-icon><Grid /></el-icon> 自动布局
          </el-button>
          <el-button @click="openTemplateLib" title="模板库">
            <el-icon><Collection /></el-icon> 模板库
          </el-button>
          <el-button @click="openSimulation" title="流程模拟">
            <el-icon><VideoPlay /></el-icon> 模拟
          </el-button>
          <el-button @click="openRecommendation" title="智能推荐">
            <el-icon><Star /></el-icon> 智能推荐
          </el-button>
          <el-button @click="openComments" title="评论批注">
            <el-icon><ChatRound /></el-icon> 评论
          </el-button>
          <el-button @click="openDashboard" title="健康度仪表板">
            <el-icon><Monitor /></el-icon> 健康度
          </el-button>
          <el-button @click="openShortcuts" title="快捷键设置">
            <el-icon><Key /></el-icon> 快捷键
          </el-button>
          <el-button @click="openLegend" title="图例说明">
            <el-icon><QuestionFilled /></el-icon> 图例
          </el-button>
          <el-button @click="openCollab" title="协作编辑">
            <el-icon><User /></el-icon> 协作
          </el-button>
          <el-button @click="showHelp" title="帮助">
            <el-icon><QuestionFilled /></el-icon> 帮助
          </el-button>
        </el-button-group>
        
        <el-divider direction="vertical" />
        
        <el-dropdown :hide-on-click="false">
          <el-button>
            <el-icon><Setting /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item>
                <el-checkbox v-model="gridEnabled" @change="toggleGrid">显示网格</el-checkbox>
              </el-dropdown-item>
              <el-dropdown-item>
                <el-checkbox v-model="showMinimap" @change="toggleMinimap">显示缩略图</el-checkbox>
              </el-dropdown-item>
              <el-dropdown-item divided @click="resetViewPort">适应画布</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>

      <div class="header-right">
        <el-badge :is-dot="hasUnsavedChanges" class="mr-2">
          <el-button @click="openFormConfig" :disabled="!saved">
            <el-icon><Document /></el-icon> 关联表单
          </el-button>
        </el-badge>
        <el-button @click="launchProcess" type="success" :disabled="!deployed">
          <el-icon><VideoPlay /></el-icon> 发起流程
        </el-button>
        <el-button @click="deployDiagram" type="primary" :loading="deploying">
          <el-icon><Upload /></el-icon> {{ deploying ? '部署中...' : '部署流程' }}
        </el-button>
        <el-divider direction="vertical" />
        <span class="save-status">
          <el-icon v-if="autoSaving" class="is-loading"><Loading /></el-icon>
          <el-icon v-else-if="lastSavedTime"><Clock /></el-icon>
          {{ autoSaving ? '保存中...' : (lastSavedTime ? '已保存：' + formatTime(lastSavedTime) : '') }}
        </span>
      </div>
    </div>

    <div class="designer-container">
      <!-- 左侧工具栏 - 参考 SAP NetWeaver BPM 风格 -->
      <div class="palette-container" @mousedown="handlePaletteMouseDown">
        <el-collapse v-model="activePanels" accordion>
          <!-- 事件面板 -->
          <el-collapse-item title="事件 Events" name="events">
            <div class="palette-group">
              <div class="palette-category">开始事件</div>
              <div class="palette-item" draggable="true" data-action="create-start-event" title="开始事件" data-type="开始事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#28c961" stroke="#28c961" stroke-width="2"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-timer-start" title="定时开始事件" data-type="定时开始事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#28c961" stroke="#28c961" stroke-width="2"/><path d="M16 8 L16 16 L22 16" stroke="#fff" stroke-width="2" fill="none"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-message-start" title="消息开始事件" data-type="消息开始事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#28c961" stroke="#28c961" stroke-width="2"/><rect x="8" y="10" width="16" height="12" stroke="#fff" stroke-width="2" fill="none"/></svg>
              </div>

              <div class="palette-category">结束事件</div>
              <div class="palette-item" draggable="true" data-action="create-end-event" title="结束事件" data-type="结束事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#ff3333" stroke="#333" stroke-width="3"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-message-end" title="消息结束事件" data-type="消息结束事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#ff3333" stroke="#333" stroke-width="3"/><rect x="8" y="10" width="16" height="12" stroke="#fff" stroke-width="2" fill="none"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-error-end" title="错误结束事件" data-type="错误结束事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#ff3333" stroke="#333" stroke-width="3"/><path d="M16 10 L20 18 L12 18 Z" fill="#fff"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-terminate-end" title="终止结束事件" data-type="终止结束事件" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="14" fill="#ff3333" stroke="#333" stroke-width="3"/><circle cx="16" cy="16" r="8" fill="#333"/></svg>
              </div>
            </div>
          </el-collapse-item>

          <!-- 任务面板 -->
          <el-collapse-item title="任务 Tasks" name="tasks">
            <div class="palette-group">
              <div class="palette-item" draggable="true" data-action="create-user-task" title="用户任务" data-type="用户任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#58a3d9" stroke="#333" stroke-width="1"/><circle cx="16" cy="14" r="4" fill="#fff"/><path d="M8 24 Q16 18 24 24" fill="#fff"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-service-task" title="服务任务" data-type="服务任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#f5c34f" stroke="#333" stroke-width="1"/><circle cx="16" cy="16" r="8" stroke="#333" stroke-width="2" fill="none"/><path d="M16 10 L16 16 L20 16" stroke="#333" stroke-width="2"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-script-task" title="脚本任务" data-type="脚本任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#78c961" stroke="#333" stroke-width="1"/><text x="6" y="20" font-size="12" fill="#fff">Script</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-send-task" title="发送任务" data-type="发送任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#58a3d9" stroke="#333" stroke-width="1"/><path d="M8 12 L24 12 L24 20 L8 20 Z" fill="#fff"/><path d="M8 12 L16 18 L24 12" fill="none" stroke="#333" stroke-width="1"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-receive-task" title="接收任务" data-type="接收任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#ffffff" stroke="#333" stroke-width="1"/><path d="M6 10 L12 16 L6 22" stroke="#333" stroke-width="2" fill="none"/><text x="14" y="18" font-size="10">收件</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-manual-task" title="手动任务" data-type="手动任务" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#58a3d9" stroke="#333" stroke-width="1"/><text x="6" y="20" font-size="10" fill="#fff">Manual</text></svg>
              </div>
            </div>
          </el-collapse-item>

          <!-- 网管面板 -->
          <el-collapse-item title="网关 Gateways" name="gateways">
            <div class="palette-group">
              <div class="palette-item" draggable="true" data-action="create-exclusive-gateway" title="排他网关 (XOR)" data-type="排他网关 (XOR)" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="4" y="4" width="24" height="24" transform="rotate(45 16 16)" fill="#ffab45" stroke="#333" stroke-width="1"/><text x="16" y="18" font-size="14" text-anchor="middle" fill="#333">X</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-parallel-gateway" title="并行网关 (AND)" data-type="并行网关 (AND)" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="4" y="4" width="24" height="24" transform="rotate(45 16 16)" fill="#58a3d9" stroke="#333" stroke-width="1"/><text x="16" y="18" font-size="14" text-anchor="middle" fill="#333">+</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-inclusive-gateway" title="包容网关 (OR)" data-type="包容网关 (OR)" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="4" y="4" width="24" height="24" transform="rotate(45 16 16)" fill="#a358d9" stroke="#333" stroke-width="1"/><text x="16" y="18" font-size="14" text-anchor="middle" fill="#333">O</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-event-gateway" title="事件网关" data-type="事件网关" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="4" y="4" width="24" height="24" transform="rotate(45 16 16)" fill="#ffffff" stroke="#333" stroke-width="1"/><circle cx="16" cy="16" r="8" stroke="#333" stroke-width="1" fill="none"/></svg>
              </div>
            </div>
          </el-collapse-item>

          <!-- 数据面板 -->
          <el-collapse-item title="数据 Data" name="data">
            <div class="palette-group">
              <div class="palette-item" draggable="true" data-action="create-data-object" title="数据对象" data-type="数据对象" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><path d="M8 4 L24 4 L24 28 L8 28 Z" fill="#fff" stroke="#333" stroke-width="1"/><path d="M24 4 L24 10 L18 4 Z" fill="#e0e0e0"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-data-store" title="数据存储" data-type="数据存储" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><ellipse cx="16" cy="8" rx="12" ry="4" fill="#fff" stroke="#333" stroke-width="1"/><path d="M4 8 L4 24 Q4 28 16 28 Q28 28 28 24 L28 8" fill="none" stroke="#333" stroke-width="1"/><ellipse cx="16" cy="24" rx="12" ry="4" fill="#fff" stroke="#333" stroke-width="1"/></svg>
              </div>
            </div>
          </el-collapse-item>

          <!-- 连接面板 -->
          <el-collapse-item title="连接 Connectors" name="connectors">
            <div class="palette-group">
              <div class="palette-item" draggable="true" data-action="create-sequence-flow" title="顺序流" data-type="顺序流" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><path d="M6 16 L26 16 M20 10 L26 16 L20 22" stroke="#333" stroke-width="2" fill="none"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-message-flow" title="消息流" data-type="消息流" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><path d="M4 16 L28 16" stroke="#333" stroke-width="1" stroke-dasharray="4,2"/><circle cx="8" cy="16" r="3" fill="#fff" stroke="#333" stroke-width="1"/><circle cx="24" cy="16" r="3" fill="#fff" stroke="#333" stroke-width="1"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-association" title="关联" data-type="关联" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><path d="M6 16 L26 16" stroke="#333" stroke-width="1" stroke-dasharray="4,4"/></svg>
              </div>
            </div>
          </el-collapse-item>

          <!-- 子流程面板 -->
          <el-collapse-item title="子流程 Sub-Process" name="subprocess">
            <div class="palette-group">
              <div class="palette-item" draggable="true" data-action="create-subprocess" title="子流程" data-type="子流程" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#fafafa" stroke="#333" stroke-width="2"/><rect x="8" y="12" width="16" height="8" fill="#ddd"/><text x="22" y="22" font-size="8">+</text></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-transaction" title="事务子流程" data-type="事务子流程" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#fafafa" stroke="#333" stroke-width="2"/><rect x="4" y="8" width="24" height="16" rx="2" fill="none" stroke="#28c961" stroke-width="2" stroke-dasharray="2,2"/></svg>
              </div>
              <div class="palette-item" draggable="true" data-action="create-event-subprocess" title="事件子流程" data-type="事件子流程" @dragstart="handlePaletteDragStart">
                <svg viewBox="0 0 32 32"><rect x="2" y="6" width="28" height="20" rx="4" fill="#fafafa" stroke="#333" stroke-width="2"/><circle cx="8" cy="16" r="4" fill="#ff3333" stroke="#333" stroke-width="1"/><text x="22" y="22" font-size="8">+</text></svg>
              </div>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>

      <!-- 画布区域 -->
      <div class="canvas-container">
        <!-- 画布控制栏 -->
        <div class="canvas-controls">
          <div class="canvas-info">
            <span>缩放：{{ currentZoom }}%</span>
            <el-divider direction="vertical" />
            <span>节点：{{ quickStats.nodes }} 连线：{{ quickStats.flows }}</span>
            <el-divider direction="vertical" />
            <span>流程：{{ processInfo.name || '未命名流程' }}</span>
          </div>
          <div class="canvas-actions">
            <el-switch v-model="gridEnabled" active-text="网格" @change="toggleGrid" />
            <el-divider direction="vertical" />
            <!-- 节点搜索 -->
            <el-input v-model="searchNodeText" placeholder="搜索节点..." size="small"
                      style="width: 220px; margin-right: 8px;"
                      @keydown.enter="searchNext" clearable>
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
              <template #append>
                <el-button-group style="display: flex;">
                  <el-button size="small" @click="searchPrevious" title="上一个">
                    <el-icon><ArrowUp /></el-icon>
                  </el-button>
                  <el-button size="small" @click="searchNext" title="下一个">
                    <el-icon><ArrowDown /></el-icon>
                  </el-button>
                </el-button-group>
              </template>
            </el-input>
            <el-button size="small" @click="showStats" title="流程统计">
              <el-icon><DataAnalysis /></el-icon> 统计
            </el-button>
            <el-button size="small" @click="showNodeList" title="节点列表">
              <el-icon><Menu /></el-icon> 节点列表
            </el-button>
          </div>
        </div>
        <div 
          ref="bpmnCanvas" 
          class="bpmn-canvas"
          @dragover="handleCanvasDragOver"
          @dragleave="handleCanvasDragLeave"
          @drop="handleCanvasDrop"
        ></div>
        <!-- 迷你地图 -->
        <div class="minimap-container" v-show="showMinimap">
          <div ref="minimap" class="minimap"></div>
          <el-button size="small" @click="toggleMinimap" class="minimap-close">×</el-button>
        </div>
      </div>

      <!-- 右侧属性面板 -->
      <div class="properties-panel-container">
        <div class="properties-panel-header">
          <span>属性面板</span>
          <el-button link @click="toggleProperties" size="small">
            <el-icon><Close /></el-icon>
          </el-button>
        </div>
        <div ref="propertiesPanel" class="properties-panel-content"></div>
      </div>
    </div>

    <!-- 流程信息对话框 -->
    <el-dialog v-model="processInfoVisible" title="流程信息" width="500px">
      <el-form :model="processInfo" label-width="100px">
        <el-form-item label="流程名称">
          <el-input v-model="processInfo.name" placeholder="请输入流程名称" />
        </el-form-item>
        <el-form-item label="流程 ID">
          <el-input v-model="processInfo.id" placeholder="请输入流程 ID" />
        </el-form-item>
        <el-form-item label="流程版本">
          <el-input v-model="processInfo.version" placeholder="请输入流程版本" />
        </el-form-item>
        <el-form-item label="流程描述">
          <el-input v-model="processInfo.description" type="textarea" :rows="3" placeholder="请输入流程描述" />
        </el-form-item>
        <el-form-item label="流程分类">
          <el-select v-model="processInfo.category" placeholder="请选择流程分类" style="width: 100%">
            <el-option label="人力资源" value="HR" />
            <el-option label="财务管理" value="FIN" />
            <el-option label="采购管理" value="PROC" />
            <el-option label="销售管理" value="SALES" />
            <el-option label="生产管理" value="PROD" />
            <el-option label="行政管理" value="ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="processInfoVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProcessInfo">确定</el-button>
      </template>
    </el-dialog>

    <!-- 版本历史对话框 -->
    <el-dialog v-model="versionVisible" title="版本历史" width="800px">
      <el-table :data="versionList" v-loading="false" border>
        <el-table-column prop="version" label="版本号" width="100" />
        <el-table-column prop="name" label="流程名称" width="200" />
        <el-table-column prop="deployTime" label="部署时间" width="180" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button size="small" @click="loadVersionLegacy(row)">加载</el-button>
            <el-button size="small" type="danger" @click="deleteVersionLegacy(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button type="primary" @click="versionVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 模板管理对话框 -->
    <el-dialog v-model="templateVisible" title="流程模板管理" width="700px">
      <el-tabs v-model="templateTab">
        <el-tab-pane label="保存为模板" name="save">
          <el-form :model="templateForm" label-width="100px">
            <el-form-item label="模板名称">
              <el-input v-model="templateForm.name" placeholder="请输入模板名称" />
            </el-form-item>
            <el-form-item label="模板分类">
              <el-select v-model="templateForm.category" placeholder="请选择分类" style="width: 100%">
                <el-option label="人事流程" value="hr" />
                <el-option label="财务流程" value="finance" />
                <el-option label="行政流程" value="admin" />
                <el-option label="采购流程" value="purchase" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
            <el-form-item label="模板描述">
              <el-input v-model="templateForm.description" type="textarea" :rows="3" placeholder="请输入模板描述" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="templateVisible = false">取消</el-button>
            <el-button type="primary" @click="saveAsTemplate" :loading="savingTemplate">保存</el-button>
          </template>
        </el-tab-pane>
        <el-tab-pane label="导入模板" name="import">
          <el-upload drag :auto-upload="false" :on-change="handleTemplateFile" accept=".json,.bpmn">
            <el-icon class="el-icon--upload"><Upload /></el-icon>
            <div class="el-upload__text">将模板文件拖到此处，或<em>点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip">支持 JSON 和 BPMN 格式的模板文件</div>
            </template>
          </el-upload>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 节点属性对话框 -->
    <el-dialog v-model="nodePropsVisible" title="节点属性配置" width="750px" top="5vh">
      <el-tabs v-if="selectedNode" v-model="activeAttrTab" class="node-attr-tabs">
        <!-- 基础属性 -->
        <el-tab-pane label="基础属性" name="basic">
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-form-item label="节点 ID">
              <el-input v-model="selectedNode.id" disabled placeholder="节点唯一标识">
                <template #append>
                  <el-tooltip content="复制节点 ID" placement="top">
                    <el-button @click="copyToClipboard(selectedNode.id)" :icon="DocumentCopy" circle size="small" />
                  </el-tooltip>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="节点名称" required>
              <el-input v-model="selectedNode.name" placeholder="请输入节点名称，如：部门经理审批" clearable>
                <template #prefix>
                  <el-icon><Edit /></el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="节点类型">
              <el-tag :type="getNodeTagType(selectedNode.type)" size="large" effect="plain">
                <el-icon style="vertical-align: middle; margin-right: 4px">
                  <component :is="getNodeIcon(selectedNode.type)" />
                </el-icon>
                {{ getNodeTypeName(selectedNode.type) }}
              </el-tag>
            </el-form-item>
            <el-form-item label="节点描述">
              <el-input 
                v-model="selectedNode.documentation" 
                type="textarea" 
                :rows="3" 
                placeholder="请输入节点描述信息，用于说明该节点的作用" 
                maxlength="500"
                show-word-limit
                clearable
              />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 用户任务属性 -->
        <el-tab-pane v-if="selectedNode.type === 'userTask'" name="userTask">
          <template #label>
            <span>
              <el-icon><User /></el-icon>
              任务配置
            </span>
          </template>
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-divider title-alignment="left">处理人设置</el-divider>
            <el-form-item label="处理人类型" required>
              <el-select v-model="selectedNode.assigneeType" placeholder="请选择处理人类型" style="width: 100%" clearable>
                <el-option label="👤 指定用户" value="user">
                  <span style="float: left">👤 指定用户</span>
                  <span style="float: right; color: #8492a6; font-size: 12px">直接分配给具体人员</span>
                </el-option>
                <el-option label="🏢 部门负责人" value="deptManager">
                  <span style="float: left">🏢 部门负责人</span>
                  <span style="float: right; color: #8492a6; font-size: 12px">自动获取部门负责人</span>
                </el-option>
                <el-option label="💼 岗位/角色" value="position">
                  <span style="float: left">💼 岗位/角色</span>
                  <span style="float: right; color: #8492a6; font-size: 12px">按岗位或角色分配</span>
                </el-option>
                <el-option label="🔗 流程变量" value="variable">
                  <span style="float: left">🔗 流程变量</span>
                  <span style="float: right; color: #8492a6; font-size: 12px">运行时从变量获取</span>
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item 
              v-if="selectedNode.assigneeType === 'user'" 
              label="指定用户"
              required
            >
              <el-select 
                v-model="selectedNode.assignee" 
                placeholder="搜索并选择用户" 
                filterable 
                remote 
                remote-show-suffix
                :remote-method="searchUsers"
                :loading="userSearchLoading"
                style="width: 100%" 
                clearable
                multiple
                :multiple-limit="5">
                <el-option 
                  v-for="user in userOptions" 
                  :key="user.userId" 
                  :label="user.userName" 
                  :value="user.userId">
                  <div style="display: flex; justify-content: space-between; align-items: center">
                    <span>{{ user.userName }}</span>
                    <el-tag size="small" type="info">{{ user.deptName || '未知部门' }}</el-tag>
                  </div>
                </el-option>
              </el-select>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                支持搜索用户姓名或工号，最多可选择 5 人（会签）
              </div>
            </el-form-item>
            <el-form-item 
              v-else-if="selectedNode.assigneeType === 'deptManager'" 
              label="说明"
            >
              <el-alert 
                title="部门负责人" 
                type="info" 
                :closable="false"
                show-icon>
                <template #default>
                  系统将自动获取发起人所在部门的负责人作为处理人。如未设置部门负责人，将转交给系统管理员。
                </template>
              </el-alert>
            </el-form-item>
            <el-form-item 
              v-else-if="selectedNode.assigneeType === 'position'" 
              label="岗位/角色编码"
              required
            >
              <el-input 
                v-model="selectedNode.assignee" 
                placeholder="请输入岗位或角色编码，如：manager、hr" 
                clearable>
                <template #prefix>
                  <el-icon><Briefcase /></el-icon>
                </template>
                <template #append>
                  <el-button @click="showPositionSelector">选择岗位</el-button>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                具有该岗位或角色的所有用户都可处理任务
              </div>
            </el-form-item>
            <el-form-item 
              v-else-if="selectedNode.assigneeType === 'variable'" 
              label="流程变量名"
              required
            >
              <el-input 
                v-model="selectedNode.assignee" 
                placeholder="请输入存储处理人 ID 的变量名，如：approverId" 
                clearable>
                <template #prefix>
                  <el-icon><Link /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                流程运行时，从指定变量中获取处理人 ID
              </div>
            </el-form-item>
            
            <el-divider title-alignment="left">表单配置</el-divider>
            <el-form-item label="办理表单">
              <el-select 
                v-model="selectedNode.formKey" 
                placeholder="请选择任务办理时使用的表单" 
                filterable 
                style="width: 100%" 
                clearable>
                <el-option 
                  v-for="form in flowFormList" 
                  :key="form.id" 
                  :label="form.formName" 
                  :value="form.formCode">
                  <span>{{ form.formName }}</span>
                  <el-tag size="small" style="margin-left: 8px">{{ form.formCode }}</el-tag>
                </el-option>
              </el-select>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                用于任务处理时填写数据，不选择则使用默认表单
              </div>
            </el-form-item>
            <el-form-item label="优先级">
              <el-rate v-model="selectedNode.priority" :max="3" show-text :texts="['普通', '重要', '紧急']" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 服务任务属性 -->
        <el-tab-pane v-if="selectedNode.type === 'serviceTask'" name="serviceTask">
          <template #label>
            <span>
              <el-icon><Setting /></el-icon>
              服务配置
            </span>
          </template>
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-alert 
              title="服务任务用于自动执行 Java 代码，无需人工干预" 
              type="info" 
              :closable="false"
              show-icon 
              style="margin-bottom: 16px" />
            
            <el-form-item label="服务类" required>
              <el-input 
                v-model="selectedNode.serviceClass" 
                placeholder="com.example.MyServiceTask" 
                clearable>
                <template #prefix>
                  <el-icon><Files /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                实现 JavaDelegate 接口的类的全限定名
              </div>
            </el-form-item>
            <el-form-item label="执行方法" required>
              <el-input 
                v-model="selectedNode.method" 
                placeholder="execute" 
                clearable>
                <template #prefix>
                  <el-icon><VideoPlay /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                要执行的方法名，默认为 execute
              </div>
            </el-form-item>
            <el-form-item label="结果变量">
              <el-input 
                v-model="selectedNode.resultVariable" 
                placeholder="result" 
                clearable>
                <template #prefix>
                  <el-icon><DocumentCopy /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                存储方法返回值的变量名
              </div>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 定时事件配置 -->
        <el-tab-pane v-if="selectedNode.type?.includes('Timer')" name="timer">
          <template #label>
            <span>
              <el-icon><Clock /></el-icon>
              定时配置
            </span>
          </template>
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-alert 
              title="定时事件用于在指定时间触发流程" 
              type="info" 
              :closable="false"
              show-icon 
              style="margin-bottom: 16px" />
            
            <el-form-item label="定时类型">
              <el-radio-group v-model="selectedNode.timerType" size="default">
                <el-radio-button label="duration">相对时间</el-radio-button>
                <el-radio-button label="date">固定时间</el-radio-button>
                <el-radio-button label="cron">Cron 表达式</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item 
              v-if="selectedNode.timerType === 'duration'" 
              label="持续时间"
            >
              <el-input 
                v-model="selectedNode.timerExpression" 
                placeholder="PT1H (1 小时)、P1D (1 天)" 
                clearable>
                <template #prefix>
                  <el-icon><Timer /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                ISO-8601 格式：PT1H=1 小时，P1D=1 天，PT30M=30 分钟
              </div>
            </el-form-item>
            <el-form-item 
              v-if="selectedNode.timerType === 'date'" 
              label="固定时间"
            >
              <el-date-picker 
                v-model="selectedNode.timerExpression" 
                type="datetime" 
                placeholder="选择日期时间" 
                style="width: 100%"
                format="YYYY-MM-DD HH:mm:ss"
                value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
            <el-form-item 
              v-if="selectedNode.timerType === 'cron'" 
              label="Cron 表达式"
            >
              <el-input 
                v-model="selectedNode.timerExpression" 
                placeholder="0 0 12 * * ? (每天中午 12 点)" 
                clearable>
                <template #prefix>
                  <el-icon><Calendar /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                Cron 格式：秒 分 时 日 月 周
              </div>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 条件表达式配置 -->
        <el-tab-pane v-if="selectedNode.type === 'sequenceFlow'" name="condition">
          <template #label>
            <span>
              <el-icon><Connection /></el-icon>
              条件配置
            </span>
          </template>
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-alert 
              title="条件表达式用于决定流程走向哪个分支" 
              type="info" 
              :closable="false"
              show-icon 
              style="margin-bottom: 16px" />
            
            <el-form-item label="条件名称">
              <el-input 
                v-model="selectedNode.conditionName" 
                placeholder="如：经理审批通过" 
                clearable>
                <template #prefix>
                  <el-icon><Edit /></el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="条件表达式" required>
              <el-input 
                v-model="selectedNode.conditionExpression" 
                type="textarea" 
                :rows="4" 
                placeholder="${approved == true || days <= 3}" 
                maxlength="1000"
                show-word-limit
                clearable>
                <template #prefix>
                  <el-icon><Operation /></el-icon>
                </template>
              </el-input>
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                使用 JUEL 表达式，可引用流程变量。示例：${days <= 3}、${approved == true}
              </div>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 高级属性 -->
        <el-tab-pane name="advanced">
          <template #label>
            <span>
              <el-icon><MoreFilled /></el-icon>
              高级设置
            </span>
          </template>
          <el-form :model="selectedNode" label-width="120px" size="default">
            <el-form-item label="分类">
              <el-input v-model="selectedNode.category" placeholder="流程分类，用于分组" clearable>
                <template #prefix>
                  <el-icon><Folder /></el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="异步执行">
              <el-switch v-model="selectedNode.async" active-text="是" inactive-text="否" />
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                异步执行可提高性能，适用于耗时操作
              </div>
            </el-form-item>
            <el-form-item label="独占">
              <el-switch v-model="selectedNode.exclusive" active-text="是" inactive-text="否" />
              <div class="form-tip">
                <el-icon><InfoFilled /></el-icon>
                独占模式下，同一时间只有一个实例执行
              </div>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <el-button @click="resetNodeProps">重置</el-button>
          <div>
            <el-button @click="nodePropsVisible = false">取消</el-button>
            <el-button type="primary" @click="saveNodeProps" :loading="savingNode">保存</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 流程统计对话框 -->
    <el-dialog v-model="statsVisible" title="流程统计" width="600px">
      <el-descriptions :column="2" border v-if="flowStats">
        <el-descriptions-item label="节点总数">{{ flowStats.totalNodes }}</el-descriptions-item>
        <el-descriptions-item label="连线数量">{{ flowStats.totalFlows }}</el-descriptions-item>
        <el-descriptions-item label="开始事件">{{ flowStats.startEvents }}</el-descriptions-item>
        <el-descriptions-item label="结束事件">{{ flowStats.endEvents }}</el-descriptions-item>
        <el-descriptions-item label="用户任务">{{ flowStats.userTasks }}</el-descriptions-item>
        <el-descriptions-item label="服务任务">{{ flowStats.serviceTasks }}</el-descriptions-item>
        <el-descriptions-item label="脚本任务">{{ flowStats.scriptTasks }}</el-descriptions-item>
        <el-descriptions-item label="接收/发送任务">{{ flowStats.sendReceiveTasks }}</el-descriptions-item>
        <el-descriptions-item label="排他网关">{{ flowStats.exclusiveGateways }}</el-descriptions-item>
        <el-descriptions-item label="并行网关">{{ flowStats.parallelGateways }}</el-descriptions-item>
        <el-descriptions-item label="包容网关">{{ flowStats.inclusiveGateways }}</el-descriptions-item>
        <el-descriptions-item label="子流程">{{ flowStats.subProcesses }}</el-descriptions-item>
      </el-descriptions>
      <el-divider>流程复杂度评估</el-divider>
      <el-progress :percentage="complexityScore" :format="complexityFormat" :status="complexityStatus" />
      <el-alert v-if="complexityScore > 70" title="流程复杂度过高，建议简化" type="warning" :closable="false" style="margin-top: 10px" />
      <template #footer>
        <el-button type="primary" @click="statsVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 节点列表对话框 -->
    <el-dialog v-model="nodeListVisible" title="节点列表" width="800px">
      <el-table :data="nodeList" v-loading="false" border stripe @row-click="focusNode">
        <el-table-column prop="id" label="节点 ID" width="180" />
        <el-table-column prop="name" label="节点名称" width="200" show-overflow-tooltip />
        <el-table-column prop="type" label="节点类型" width="150">
          <template #default="{ row }">
            <el-tag size="small" :type="getNodeTagType(row.type)">{{ getNodeTypeName(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assignee" label="处理人" width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click.stop="focusNode(row)">定位</el-button>
            <el-button size="small" @click.stop="editNodeProps(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button type="primary" @click="nodeListVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 右键上下文菜单 -->
    <div v-if="contextMenuVisible" class="context-menu" :style="{ top: contextMenuY + 'px', left: contextMenuX + 'px' }">
      <ul>
        <li @click="contextMenuAction('undo')"><el-icon><RefreshLeft /></el-icon> 撤销</li>
        <li @click="contextMenuAction('redo')"><el-icon><RefreshRight /></el-icon> 重做</li>
        <li class="divider"></li>
        <li @click="contextMenuAction('copy')"><el-icon><DocumentCopy /></el-icon> 复制</li>
        <li @click="contextMenuAction('paste')"><el-icon><Document /></el-icon> 粘贴</li>
        <li @click="contextMenuAction('duplicate')"><el-icon><Files /></el-icon> 快速复制</li>
        <li @click="contextMenuAction('delete')"><el-icon><Delete /></el-icon> 删除</li>
        <li class="divider"></li>
        <li class="submenu-title">对齐
          <span class="submenu-arrow">›</span>
        </li>
        <div class="submenu">
          <li @click="contextMenuAction('alignLeft')">左对齐</li>
          <li @click="contextMenuAction('alignCenter')">水平居中</li>
          <li @click="contextMenuAction('alignRight')">右对齐</li>
          <li class="divider"></li>
          <li @click="contextMenuAction('alignTop')">上对齐</li>
          <li @click="contextMenuAction('alignMiddle')">垂直居中</li>
          <li @click="contextMenuAction('alignBottom')">下对齐</li>
        </div>
        <li class="divider"></li>
        <li @click="contextMenuAction('properties')"><el-icon><Setting /></el-icon> 属性</li>
      </ul>
    </div>

    <!-- 帮助对话框 -->
    <el-dialog v-model="helpVisible" title="快捷键帮助" width="600px">
      <el-descriptions title="键盘快捷键" :column="1" border>
        <el-descriptions-item label="Ctrl+N">新建流程</el-descriptions-item>
        <el-descriptions-item label="Ctrl+O">打开文件</el-descriptions-item>
        <el-descriptions-item label="Ctrl+S">保存流程</el-descriptions-item>
        <el-descriptions-item label="Ctrl+Shift+S">另存为</el-descriptions-item>
        <el-descriptions-item label="Ctrl+D">复制流程</el-descriptions-item>
        <el-descriptions-item label="Ctrl+P">预览流程</el-descriptions-item>
        <el-descriptions-item label="Ctrl+B">部署流程</el-descriptions-item>
        <el-descriptions-item label="Ctrl+Z">撤销</el-descriptions-item>
        <el-descriptions-item label="Ctrl+Y">重做</el-descriptions-item>
        <el-descriptions-item label="Delete/Backspace">删除选中元素</el-descriptions-item>
        <el-descriptions-item label="+/-">放大/缩小</el-descriptions-item>
        <el-descriptions-item label="0">适应屏幕</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="helpVisible = false">知道了</el-button>
      </template>
    </el-dialog>

    <!-- 关联表单对话框 -->
    <el-dialog v-model="formConfigVisible" title="关联表单配置" width="800px">
      <el-form :model="formConfig" label-width="120px">
        <el-alert title="配置说明" type="info" :closable="false" class="mb-4">
          <p>1. 选择流程中的用户任务节点</p>
          <p>2. 为每个任务节点关联对应的表单</p>
          <p>3. 启动表单用于发起流程时填写数据</p>
          <p>4. 办理表单用于任务处理时填写数据</p>
        </el-alert>
        <el-form-item label="启动表单">
          <el-select v-model="flowFormConfig.startForm" placeholder="请选择启动表单" filterable style="width: 100%">
            <el-option v-for="form in flowFormList" :key="form.id" :label="form.formName" :value="form.formCode" />
          </el-select>
          <div class="form-tip">用于流程发起时填写数据</div>
        </el-form-item>
        <el-divider>任务节点表单配置</el-divider>
        <el-table ref="tableRef" :data="flowTaskList" border>
          <el-table-column type="selection" width="55" />
          <el-table-column prop="id" label="任务 ID" width="150" />
          <el-table-column prop="name" label="任务名称" width="200" />
          <el-table-column label="办理表单">
            <template #default="{ row }">
              <el-select v-model="row.formKey" placeholder="请选择表单" filterable style="width: 100%">
                <el-option v-for="form in flowFormList" :key="form.id" :label="form.formName" :value="form.formCode" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="处理人类型" width="150">
            <template #default="{ row }">
              <el-select v-model="row.assigneeType" placeholder="请选择" style="width: 100%">
                <el-option label="指定用户" value="user" />
                <el-option label="部门负责人" value="deptManager" />
                <el-option label="岗位" value="position" />
                <el-option label="变量" value="variable" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="处理人" width="200">
            <template #default="{ row }">
              <el-select 
                v-if="row.assigneeType === 'user'" 
                v-model="row.assignee" 
                placeholder="请选择用户" 
                filterable 
                style="width: 100%" 
                clearable>
                <el-option 
                  v-for="user in userOptions" 
                  :key="user.userId" 
                  :label="user.userName + ' (' + user.deptName + ')'" 
                  :value="user.userId" />
              </el-select>
              <el-input 
                v-else 
                v-model="row.assignee" 
                :placeholder="getAssigneePlaceholder(row.assigneeType)" 
                clearable />
            </template>
          </el-table-column>
        </el-table>
        <div class="batch-actions">
          <el-button size="small" @click="batchSetAssigneeType">批量设置处理人类型</el-button>
          <el-button size="small" @click="clearTaskSelection">清空选择</el-button>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="formConfigVisible = false">取消</el-button>
        <el-button type="primary" @click="saveFormConfig">保存配置</el-button>
      </template>
    </el-dialog>

    <!-- 发起流程对话框 -->
    <el-dialog v-model="launchVisible" title="发起流程" width="800px">
      <el-form :model="launchData" label-width="120px">
        <el-form-item label="选择流程">
          <el-select v-model="launchData.processDefinitionId" placeholder="请选择流程定义" style="width: 100%" @change="loadStartForm">
            <el-option v-for="def in deployedDefinitions" :key="def.id" :label="def.name" :value="def.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="业务 Key">
          <el-input v-model="launchData.businessKey" placeholder="如：请假申请 -20240101-001" />
        </el-form-item>
        <el-divider>表单数据</el-divider>
        <div v-if="startFormComponents.length > 0" class="start-form-container">
          <el-form-item v-for="comp in startFormComponents" :key="comp.id" :label="comp.label" :required="comp.required">
            <el-input v-if="comp.type === 'input'" v-model="launchData.formValues[comp.prop]" :placeholder="comp.placeholder" />
            <el-input v-else-if="comp.type === 'textarea'" v-model="launchData.formValues[comp.prop]" type="textarea" :rows="3" :placeholder="comp.placeholder" />
            <el-input-number v-else-if="comp.type === 'number'" v-model="launchData.formValues[comp.prop]" :min="0" />
            <el-select v-else-if="comp.type === 'select'" v-model="launchData.formValues[comp.prop]" :placeholder="comp.placeholder">
              <el-option v-for="opt in parseOptions(comp.options)" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-radio-group v-else-if="comp.type === 'radio'" v-model="launchData.formValues[comp.prop]">
              <el-radio v-for="opt in parseOptions(comp.options)" :key="opt.value" :label="opt.value">{{ opt.label }}</el-radio>
            </el-radio-group>
            <el-checkbox-group v-else-if="comp.type === 'checkbox'" v-model="launchData.formValues[comp.prop]">
              <el-checkbox v-for="opt in parseOptions(comp.options)" :key="opt.value" :label="opt.value">{{ opt.label }}</el-checkbox>
            </el-checkbox-group>
            <el-date-picker v-else-if="comp.type === 'date'" v-model="launchData.formValues[comp.prop]" type="date" :placeholder="comp.placeholder" />
          </el-form-item>
        </div>
        <el-empty v-else description="该流程没有配置启动表单" />
      </el-form>
      <template #footer>
        <el-button @click="launchVisible = false">取消</el-button>
        <el-button type="primary" @click="submitLaunch" :loading="launching">发起流程</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作对话框 -->
    <el-dialog v-model="batchVisible" title="批量设置节点属性" width="700px">
      <el-form :model="batchForm" label-width="120px">
        <el-form-item label="操作类型">
          <el-select v-model="batchForm.operation" placeholder="请选择操作类型" style="width: 100%" @change="onBatchOperationChange">
            <el-option label="批量设置处理人类型" value="assigneeType" />
            <el-option label="批量设置处理人" value="assignee" />
            <el-option label="批量添加文档" value="documentation" />
            <el-option label="批量设置分类" value="category" />
          </el-select>
        </el-form-item>
        <el-form-item label="节点类型过滤">
          <el-checkbox-group v-model="batchForm.nodeTypes">
            <el-checkbox label="userTask">用户任务</el-checkbox>
            <el-checkbox label="serviceTask">服务任务</el-checkbox>
            <el-checkbox label="scriptTask">脚本任务</el-checkbox>
            <el-checkbox label="sendTask">发送任务</el-checkbox>
            <el-checkbox label="receiveTask">接收任务</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-divider v-if="batchForm.operation" />
        <el-form-item v-if="batchForm.operation === 'assigneeType'" label="处理人类型">
          <el-select v-model="batchForm.assigneeType" placeholder="请选择" style="width: 100%">
            <el-option label="指定用户" value="user" />
            <el-option label="部门负责人" value="deptManager" />
            <el-option label="岗位" value="position" />
            <el-option label="变量" value="variable" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="batchForm.operation === 'assignee'" label="处理人">
          <el-input v-model="batchForm.assignee" placeholder="用户 ID/角色编码" />
        </el-form-item>
        <el-form-item v-if="batchForm.operation === 'documentation'" label="文档内容">
          <el-input v-model="batchForm.documentation" type="textarea" :rows="3" placeholder="文档描述" />
        </el-form-item>
        <el-form-item v-if="batchForm.operation === 'category'" label="分类">
          <el-input v-model="batchForm.category" placeholder="分类名称" />
        </el-form-item>
        <el-alert :title="`将影响 ${affectedNodes} 个节点`" type="info" :closable="false" />
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" @click="executeBatchOperation">执行</el-button>
      </template>
    </el-dialog>

    <!-- 自动布局对话框 -->
    <el-dialog v-model="autoLayoutVisible" title="自动布局" width="500px">
      <el-form :model="autoLayoutForm" label-width="100px">
        <el-form-item label="布局方向">
          <el-radio-group v-model="autoLayoutForm.direction">
            <el-radio label="horizontal">从左到右</el-radio>
            <el-radio label="vertical">从上到下</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="节点间距">
          <el-slider v-model="autoLayoutForm.spacing" :min="50" :max="300" :step="10" />
        </el-form-item>
        <el-form-item label="行间距">
          <el-slider v-model="autoLayoutForm.rowSpacing" :min="50" :max="300" :step="10" />
        </el-form-item>
        <el-alert title="自动布局会重新排列所有节点，请先保存当前流程" type="warning" :closable="false" />
      </el-form>
      <template #footer>
        <el-button @click="autoLayoutVisible = false">取消</el-button>
        <el-button type="primary" @click="executeAutoLayout">执行布局</el-button>
      </template>
    </el-dialog>

    <!-- 流程模板库对话框 -->
    <el-dialog v-model="templateLibVisible" title="流程模板库" width="900px">
      <el-tabs v-model="templateLibTab">
        <el-tab-pane label="常用模板" name="common">
          <el-row :gutter="16">
            <el-col :span="8" v-for="tpl in commonTemplates" :key="tpl.id">
              <el-card shadow="hover" class="template-card" @click="applyTemplate(tpl)">
                <template #header>
                  <div class="template-header">
                    <el-icon :size="20"><component :is="tpl.icon" /></el-icon>
                    <span>{{ tpl.name }}</span>
                  </div>
                </template>
                <div class="template-body">
                  <p>{{ tpl.description }}</p>
                  <el-tag size="small" type="info">{{ tpl.nodeCount }} 个节点</el-tag>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </el-tab-pane>
        <el-tab-pane label="我的模板" name="my">
          <el-table :data="myTemplates" border>
            <el-table-column prop="name" label="模板名称" />
            <el-table-column prop="category" label="分类" width="100" />
            <el-table-column prop="updateTime" label="更新时间" width="180" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button size="small" @click="applyTemplate(row)">应用</el-button>
                <el-button size="small" type="danger" @click="deleteMyTemplate(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 流程模拟对话框 -->
    <el-dialog v-model="simulationVisible" title="流程执行模拟" width="900px">
      <div class="simulation-container">
        <div class="simulation-controls">
          <el-button type="primary" @click="startSimulation" :loading="simulating">
            <el-icon><VideoPlay /></el-icon> 开始模拟
          </el-button>
          <el-button @click="resetSimulation">重置</el-button>
          <el-button @click="nextStep">下一步</el-button>
          <el-select v-model="simulationSpeed" placeholder="模拟速度" size="default" style="width: 120px">
            <el-option label="慢速" value="slow" />
            <el-option label="正常" value="normal" />
            <el-option label="快速" value="fast" />
          </el-select>
        </div>
        <div class="simulation-status">
          <el-steps :active="currentStep" finish-status="success" align-center>
            <el-step v-for="(step, index) in simulationPath" :key="index" :title="step.name" :description="step.type" />
          </el-steps>
        </div>
        <div class="simulation-log">
          <h4>执行日志</h4>
          <ul>
            <li v-for="(log, index) in simulationLogs" :key="index">{{ log }}</li>
          </ul>
        </div>
      </div>
      <template #footer>
        <el-button @click="simulationVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 智能推荐对话框 -->
    <el-dialog v-model="recommendationVisible" title="智能配置推荐" width="700px">
      <el-form :model="recommendationForm" label-width="120px">
        <el-form-item label="流程类型">
          <el-select v-model="recommendationForm.processType" placeholder="请选择流程类型" style="width: 100%" @change="onProcessTypeChange">
            <el-option label="审批流程" value="approval" />
            <el-option label="会签流程" value="countersign" />
            <el-option label="并行流程" value="parallel" />
            <el-option label="条件分支流程" value="conditional" />
            <el-option label="循环流程" value="loop" />
          </el-select>
        </el-form-item>
        <el-alert :title="recommendationForm.processType ? '已为您生成推荐配置' : '请选择流程类型'" type="info" :closable="false" />
        <div class="recommendation-list" v-if="recommendations.length > 0">
          <el-card v-for="(rec, index) in recommendations" :key="index" shadow="hover" class="recommendation-card">
            <div class="recommendation-header">
              <el-tag :type="rec.type === 'required' ? 'danger' : 'warning'">{{ rec.type === 'required' ? '必需' : '建议' }}</el-tag>
              <span class="recommendation-title">{{ rec.title }}</span>
            </div>
            <p class="recommendation-desc">{{ rec.description }}</p>
            <el-button size="small" @click="applyRecommendation(rec)">应用</el-button>
          </el-card>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="recommendationVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 评论批注对话框 -->
    <el-dialog v-model="commentVisible" title="流程评论与批注" width="800px">
      <div class="comment-container">
        <div class="comment-input">
          <el-input v-model="newComment.content" type="textarea" :rows="3" placeholder="请输入评论内容..." />
          <div class="comment-actions">
            <el-select v-model="newComment.type" placeholder="评论类型" style="width: 120px">
              <el-option label="普通评论" value="comment" />
              <el-option label="问题" value="question" />
              <el-option label="建议" value="suggestion" />
              <el-option label="批注" value="annotation" />
            </el-select>
            <el-button type="primary" @click="addComment">发表评论</el-button>
          </div>
        </div>
        <div class="comment-list">
          <div v-for="(comment, index) in comments" :key="index" class="comment-item">
            <div class="comment-avatar">
              <el-avatar :size="40">{{ comment.user?.charAt(0) }}</el-avatar>
            </div>
            <div class="comment-content">
              <div class="comment-meta">
                <span class="comment-user">{{ comment.user }}</span>
                <span class="comment-time">{{ comment.time }}</span>
                <el-tag :type="comment.type === 'question' ? 'danger' : (comment.type === 'suggestion' ? 'warning' : '')" size="small">{{ getCommentTypeNameLegacy(comment.type) }}</el-tag>
              </div>
              <p class="comment-text">{{ comment.content }}</p>
              <div class="comment-actions-row">
                <el-button link size="small" @click="replyCommentLegacy(index)">回复</el-button>
                <el-button link size="small" @click="deleteCommentLegacy(index)">删除</el-button>
              </div>
              <div v-if="comment.replies" class="comment-replies">
                <div v-for="(reply, rIndex) in comment.replies" :key="rIndex" class="reply-item">
                  <span class="reply-user">{{ reply.user }}:</span>
                  <span class="reply-text">{{ reply.content }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="commentVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 导出选项对话框 -->
    <el-dialog v-model="exportOptionsVisible" title="导出流程" width="500px">
      <el-form :model="exportOptions" label-width="100px">
        <el-form-item label="导出格式">
          <el-select v-model="exportOptions.format" placeholder="选择格式" style="width: 100%">
            <el-option label="BPMN 2.0 XML" value="bpmn" />
            <el-option label="SVG 图片" value="svg" />
            <el-option label="PNG 图片" value="png" />
            <el-option label="PDF 文档" value="pdf" />
            <el-option label="JSON 模板" value="json" />
          </el-select>
        </el-form-item>
        <el-form-item label="包含内容" v-if="exportOptions.format === 'json'">
          <el-checkbox-group v-model="exportOptions.include">
            <el-checkbox label="formConfig">表单配置</el-checkbox>
            <el-checkbox label="comments">评论批注</el-checkbox>
            <el-checkbox label="history">版本历史</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="文件名">
          <el-input v-model="exportOptions.filename" placeholder="请输入文件名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="exportOptionsVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmExport">导出</el-button>
      </template>
    </el-dialog>

    <!-- 流程健康度仪表板 -->
    <el-dialog v-model="dashboardVisible" title="流程健康度仪表板" width="900px">
      <div class="dashboard-grid">
        <div class="dashboard-card">
          <h4>流程结构</h4>
          <el-progress :percentage="structureScore" :status="structureScore >= 80 ? 'success' : 'warning'" :format="() => structureScore + '分'" />
          <ul class="score-items">
            <li :class="{ error: structureIssues.length > 0 }">开始事件：{{ startEventCount }} 个</li>
            <li :class="{ error: endEventCount === 0 }">结束事件：{{ endEventCount }} 个</li>
            <li :class="{ warning: orphanNodes > 0 }">孤立节点：{{ orphanNodes }} 个</li>
          </ul>
        </div>
        <div class="dashboard-card">
          <h4>性能指标</h4>
          <el-progress :percentage="performanceScore" :status="performanceScore >= 80 ? 'success' : 'warning'" :format="() => performanceScore + '分'" />
          <ul class="score-items">
            <li>节点总数：{{ totalNodes }}</li>
            <li :class="{ warning: totalNodes > 50 }">建议：≤50 节点</li>
            <li>网关数量：{{ gatewayCount }}</li>
          </ul>
        </div>
        <div class="dashboard-card">
          <h4>完整性</h4>
          <el-progress :percentage="completenessScore" :status="completenessScore >= 80 ? 'success' : 'warning'" :format="() => completenessScore + '分'" />
          <ul class="score-items">
            <li :class="{ error: !processInfo.name }">流程名称：{{ processInfo.name || '未设置' }}</li>
            <li :class="{ error: !flowFormConfig.startForm }">启动表单：{{ flowFormConfig.startForm || '未关联' }}</li>
            <li>任务表单：{{ taskFormCount }} 个</li>
          </ul>
        </div>
        <div class="dashboard-card">
          <h4>规范度</h4>
          <el-progress :percentage="standardScore" :status="standardScore >= 80 ? 'success' : 'warning'" :format="() => standardScore + '分'" />
          <ul class="score-items">
            <li :class="{ warning: unnamedNodes > 0 }">未命名节点：{{ unnamedNodes }} 个</li>
            <li :class="{ warning: noAssigneeTasks > 0 }">无处理人任务：{{ noAssigneeTasks }} 个</li>
          </ul>
        </div>
      </div>
      <el-divider />
      <div class="dashboard-summary">
        <h4>综合得分：<span :class="overallScore >= 80 ? 'score-good' : 'score-warning'">{{ overallScore }} 分</span></h4>
        <p>{{ getOverallComment() }}</p>
      </div>
      <template #footer>
        <el-button @click="dashboardVisible = false">关闭</el-button>
        <el-button type="primary" @click="fixAllIssues">一键修复</el-button>
      </template>
    </el-dialog>

    <!-- 快捷键自定义对话框 -->
    <el-dialog v-model="shortcutsVisible" title="自定义快捷键" width="700px">
      <el-table :data="shortcutList" border>
        <el-table-column prop="action" label="操作" width="150" />
        <el-table-column prop="description" label="说明" width="200" />
        <el-table-column label="快捷键">
          <template #default="{ row }">
            <el-input v-model="row.shortcut" placeholder="点击输入快捷键" @focus="recordingShortcut = row" />
          </template>
        </el-table-column>
        <el-table-column width="100" label="操作">
          <template #default="{ row, $index }">
            <el-button size="small" @click="resetShortcut($index)">重置</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="resetAllShortcuts">恢复默认</el-button>
        <el-button type="primary" @click="saveShortcuts">保存</el-button>
      </template>
    </el-dialog>

    <!-- 图例说明对话框 -->
    <el-dialog v-model="legendVisible" title="流程图例说明" width="600px">
      <div class="legend-container">
        <div class="legend-section">
          <h4>事件</h4>
          <div class="legend-item"><span class="legend-icon start-event"></span> 开始事件</div>
          <div class="legend-item"><span class="legend-icon end-event"></span> 结束事件</div>
          <div class="legend-item"><span class="legend-icon timer-event"></span> 定时事件</div>
          <div class="legend-item"><span class="legend-icon message-event"></span> 消息事件</div>
        </div>
        <div class="legend-section">
          <h4>任务</h4>
          <div class="legend-item"><span class="legend-icon user-task"></span> 用户任务</div>
          <div class="legend-item"><span class="legend-icon service-task"></span> 服务任务</div>
          <div class="legend-item"><span class="legend-icon script-task"></span> 脚本任务</div>
          <div class="legend-item"><span class="legend-icon mail-task"></span> 邮件任务</div>
        </div>
        <div class="legend-section">
          <h4>网关</h4>
          <div class="legend-item"><span class="legend-icon exclusive-gateway"></span> 排他网关 (XOR)</div>
          <div class="legend-item"><span class="legend-icon parallel-gateway"></span> 并行网关 (AND)</div>
          <div class="legend-item"><span class="legend-icon inclusive-gateway"></span> 包容网关 (OR)</div>
        </div>
        <div class="legend-section">
          <h4>连线</h4>
          <div class="legend-item"><span class="legend-line sequence-flow"></span> 顺序流</div>
          <div class="legend-item"><span class="legend-line message-flow"></span> 消息流</div>
          <div class="legend-item"><span class="legend-line association"></span> 关联线</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="legendVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 协作编辑提示 -->
    <el-dialog v-model="collabVisible" title="协作编辑" width="500px">
      <div class="collab-container">
        <div class="online-users">
          <h4>当前在线用户</h4>
          <div class="user-list">
            <div class="online-user" v-for="user in onlineUsers" :key="user.id">
              <el-avatar :size="32" :style="{ backgroundColor: user.color }">{{ user.name.charAt(0) }}</el-avatar>
              <span>{{ user.name }}</span>
              <el-tag v-if="user.isEditing" size="small" type="info">编辑中</el-tag>
            </div>
          </div>
        </div>
        <el-divider />
        <div class="edit-lock">
          <h4>编辑锁</h4>
          <el-alert v-if="isLocked" title="当前流程已被锁定，无法编辑" type="warning" :closable="false" />
          <el-alert v-else title="您可以锁定流程以防止他人同时编辑" type="info" :closable="false" />
          <el-button :type="isLocked ? 'danger' : 'primary'" @click="toggleLock">
            {{ isLocked ? '解锁' : '锁定流程' }}
          </el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="collabVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 流程导航面板 -->
    <div class="breadcrumb-nav" v-if="showBreadcrumb">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item>流程：{{ processInfo.name || '未命名' }}</el-breadcrumb-item>
        <el-breadcrumb-item v-if="selectedNode">选中：{{ selectedNode.name || selectedNode.id }}</el-breadcrumb-item>
      </el-breadcrumb>
      <el-button size="small" @click="showBreadcrumb = false" class="close-breadcrumb">×</el-button>
    </div>

    <!-- 迷你工具栏 -->
    <div class="mini-toolbar" v-show="showMiniToolbar">
      <el-button-group>
        <el-button size="small" @click="undo" title="撤销"><el-icon><RefreshLeft /></el-icon></el-button>
        <el-button size="small" @click="redo" title="重做"><el-icon><RefreshRight /></el-icon></el-button>
        <el-button size="small" @click="deleteSelected" title="删除"><el-icon><Delete /></el-icon></el-button>
        <el-divider direction="vertical" />
        <el-button size="small" @click="zoomIn" title="放大"><el-icon><ZoomIn /></el-icon></el-button>
        <el-button size="small" @click="zoomOut" title="缩小"><el-icon><ZoomOut /></el-icon></el-button>
        <el-divider direction="vertical" />
        <el-button size="small" @click="showMiniToolbar = false" title="关闭"><el-icon><Close /></el-icon></el-button>
      </el-button-group>
    </div>

    <!-- 快速添加节点菜单 -->
    <div class="quick-add-menu" v-if="quickAddVisible" :style="{ top: quickAddY + 'px', left: quickAddX + 'px' }">
      <h4>快速添加</h4>
      <ul>
        <li @click="quickAddNode('bpmn:UserTask')">用户任务</li>
        <li @click="quickAddNode('bpmn:ServiceTask')">服务任务</li>
        <li @click="quickAddNode('bpmn:ExclusiveGateway')">排他网关</li>
        <li @click="quickAddNode('bpmn:ParallelGateway')">并行网关</li>
        <li class="divider"></li>
        <li @click="quickAddNode('bpmn:StartEvent')">开始事件</li>
        <li @click="quickAddNode('bpmn:EndEvent')">结束事件</li>
      </ul>
    </div>
  </div>
</template>

<script setup name="WorkflowDesigner">
import { ref, reactive, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { logger } from '@/utils/logger'
// ========== 导入流程设计器组合式函数模块 ==========
import {
  useBpmnModeler,
  useFlowElements,
  useFlowPersistence,
  useFlowForms,
  useFlowStats,
  useExport,
  useVersion,
  useTemplate,
  useBatchOperation,
  useAutoLayout,
  useSimulation,
  useDashboard,
  useShortcuts,
  useContextMenu,
  useCollaboration,
  useNodeSearch,
  useNodeProperties,
  useComments
} from './composables'
// 常量
import { BPMN_ELEMENTS, ACTION_TO_ELEMENT, ACTION_MESSAGES, SKIP_SUCCESS_ACTIONS } from './constants/bpmnElements'
import { DESIGNER_CONFIG, DEFAULT_SHORTCUTS, PROCESS_CATEGORIES } from './constants/designerConfig'
// 工具函数
import { validateBpmn } from './utils/bpmnValidator'
import { getFlowStatistics } from './utils/bpmnStatistics'
import { debounce, throttle } from './utils/commonUtils'

import request from '@/utils/request'
import router from '@/router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DocumentAdd,
  FolderOpened,
  Document,
  DocumentChecked,
  Picture,
  PictureFilled,
  Download,
  RefreshLeft,
  RefreshRight,
  ZoomIn,
  ZoomOut,
  FullScreen,
  Checked,
  View,
  Close,
  VideoPlay,
  Files,
  Loading,
  Clock,
  DocumentCopy, Star, Upload, Setting,
  QuestionFilled,
  Tickets,
  Operation, Grid, Collection,
  ChatRound,
  Monitor, Key, User,
  Search,
  DataAnalysis,
  Menu,
  Delete
} from '@element-plus/icons-vue'

// ========== 1. 核心组合式函数调用 ==========
// BPMN 画布和属性面板引用
const bpmnCanvas = ref(null)
const propertiesPanel = ref(null)
const minimap = ref(null)

// 流程信息
const processInfo = ref({
  name: '',
  id: '',
  version: '1.0',
  description: '',
  category: ''
})

// 使用 useBpmnModeler - BPMN 模型器管理
const {
  bpmnModeler,
  currentZoom,
  isInitialized,
  importXML,
  saveXML,
  saveSVG,
  undo: undoModel,
  redo: redoModel,
  zoom: zoomModel,
  initModeler,
  disposeModeler
} = useBpmnModeler(bpmnCanvas, propertiesPanel)

// 使用 useFlowElements - 流程元素操作
const {
  selectedNode,
  handlePaletteClick,
  deleteSelected,
  undo,
  redo,
  zoomIn,
  zoomOut,
  zoomFit,
  setZoom,
  updateNodeProperties,
  getCanvasCenter,
  createBpmnElement
} = useFlowElements(bpmnModeler)

// 使用 useFlowPersistence - 流程保存与部署
const {
  saving,
  deploying,
  saved,
  deployed,
  autoSaving,
  lastSavedTime,
  hasUnsavedChanges,
  deployedDefinitions,
  doSave,
  saveToServer,
  deployToServer,
  deployDiagram,
  enableAutoSave,
  disableAutoSave,
  loadDeployedDefinitions
} = useFlowPersistence({
  bpmnModeler,
  processInfo,
  onSaved: (data) => {
    logger.log('保存成功', data)
    processInfoVisible.value = false
  },
  onDeployed: (data) => {
    logger.log('部署成功', data)
  }
})

// 使用 useFlowStats - 流程统计
const {
  flowStats,
  nodeList,
  quickStats,
  calculateStats,
  getNodeList
} = useFlowStats(bpmnModeler)

// 使用 useExport - 导出功能
const {
  exporting,
  exportOptionsVisible,
  exportOptions,
  exportBpmn,
  exportSvg,
  exportPng,
  exportPdf,
  downloadFile
} = useExport({ bpmnModeler, processInfo })

// 使用 useFlowForms - 表单配置管理
const {
  formList: flowFormList,
  taskList: flowTaskList,
  formConfig: flowFormConfig,
  loading: formLoading,
  loadFormList,
  loadUserTasks,
  saveFormConfig: saveFlowFormConfig,
  loadFormConfig,
  clearSelection: clearTaskSelection,
  getFormName
} = useFlowForms({ bpmnModeler, processInfo })

// 用户搜索相关
const userOptions = ref([])
const userSearchLoading = ref(false)

// 搜索用户
const searchUsers = async (keyword) => {
  if (!keyword || keyword.length < 1) {
    userOptions.value = []
    return
  }
  
  userSearchLoading.value = true
  try {
    const request = await import('@/utils/request')
    const { data } = await request.default.get('/system/user/list', {
      params: { 
        pageNum: 1, 
        pageSize: 20,
        userName: keyword 
      }
    })
    
    if (data && data.records) {
      userOptions.value = data.records.map(user => ({
        userId: user.userId,
        userName: user.userName,
        deptName: user.deptName || '未知部门'
      }))
    }
  } catch (error) {
    console.error('搜索用户失败:', error)
  } finally {
    userSearchLoading.value = false
  }
}

// 获取处理人占位符
const getAssigneePlaceholder = (type) => {
  const placeholders = {
    'user': '请选择用户或手动输入 ID',
    'deptManager': '部门负责人（自动获取）',
    'position': '岗位编码，如 manager',
    'variable': '流程变量名，如 approverId'
  }
  return placeholders[type] || '请输入'
}

// 获取处理人提示
const getAssigneeTip = (type) => {
  const tips = {
    'user': '可选择系统用户，也可手动输入用户 ID',
    'deptManager': '系统将自动获取申请人所在部门的负责人',
    'position': '请输入岗位编码，系统会查找对应岗位的所有用户',
    'variable': '请输入流程变量名，运行时从变量中获取处理人 ID'
  }
  return tips[type] || ''
}


// ========== 2. UI 状态 ==========
// UI 面板显示控制
const processInfoVisible = ref(false)
const formConfigVisible = ref(false)
const helpVisible = ref(false)
const launchVisible = ref(false)
const activePanels = ref(['events']) // 默认展开事件面板
const templateVisible = ref(false)
const templateTab = ref('save')
const savingTemplate = ref(false)
const nodePropsVisible = ref(false)
const statsVisible = ref(false)
const nodeListVisible = ref(false)
const contextMenuVisible = ref(false)
const contextMenuX = ref(0)
const contextMenuY = ref(0)

// 搜索功能
const searchNodeText = ref("")
const searchResults = ref([])
const currentSearchIndex = ref(-1)

// 右键菜单目标
const contextMenuTarget = ref(null)

// 批量操作 - 使用 useBatchOperation 组合式函数
const {
  batchVisible,
  batchForm,
  affectedNodes,
  openBatchOperation,
  executeBatchOperation,
  onBatchOperationChange,
  calculateAffectedNodes
} = useBatchOperation({ bpmnModeler, processInfo })

// 自动布局 - 使用 useAutoLayout 组合式函数
const {
  autoLayoutVisible,
  autoLayoutForm,
  openAutoLayout,
  executeAutoLayout
} = useAutoLayout({ bpmnModeler, processInfo })

// 模板库 - 使用 useTemplate 组合式函数
const {
  templateLibVisible,
  templateLibTab,
  myTemplates,
  openTemplateLib,
  applyTemplate,
  deleteMyTemplate,
  importTemplate,
  exportAsTemplate
} = useTemplate({ bpmnModeler, processInfo })
// 流程模拟
// 流程模拟 - 使用 useSimulation 组合式函数
const {
  simulationVisible,
  simulationSpeed,
  simulating,
  currentStep,
  simulationPath,
  simulationLogs,
  openSimulation,
  startSimulation,
  resetSimulation,
  nextStep
} = useSimulation({ bpmnModeler, processInfo })

// 兼容旧代码的别名
const simulationSpeedLocal = ref('normal')

// 智能推荐
const recommendationVisible = ref(false)
const recommendationForm = reactive({
  processType: '',
  businessScenario: ''
})

// 常用模板
// 导航功能
// 5. 导航功能
const showBreadcrumb = ref(true)
const showMiniToolbar = ref(true)
const quickAddVisible = ref(false)
const quickAddX = ref(0)
const quickAddY = ref(0)

// 6. 健康度仪表板 - 使用 useDashboard 组合式函数
const {
  dashboardVisible,
  structureScore,
  performanceScore,
  completenessScore,
  standardScore,
  overallScore,
  scoreLevel,
  metrics,
  issues,
  suggestions,
  calculating,
  openDashboard,
  closeDashboard,
  calculateScores
} = useDashboard({ bpmnModeler, processInfo })

// 兼容旧代码的别名
const startEventCount = computed(() => metrics.startEventCount)
const endEventCount = computed(() => metrics.endEventCount)
const orphanNodes = computed(() => metrics.orphanNodes)
const totalNodes = computed(() => metrics.totalNodes)
const gatewayCount = computed(() => metrics.gatewayCount)
const unnamedNodes = computed(() => metrics.unnamedNodes)
const noAssigneeTasks = computed(() => metrics.noAssigneeTasks)
const taskFormCount = computed(() => metrics.userTaskCount)
// 快捷键自定义 - 使用 useShortcuts 组合式函数
const {
  shortcutsVisible,
  recordingShortcut,
  customShortcuts,
  openShortcuts,
  loadCustomShortcuts,
  saveCustomShortcuts,
  resetShortcuts,
  getShortcutAction,
  handleKeyDown
} = useShortcuts({})

// 快捷键列表（用于显示）
const shortcutList = ref([
  { action: 'newDiagram', description: '新建流程', shortcut: 'Ctrl+N' },
  { action: 'saveDiagram', description: '保存流程', shortcut: 'Ctrl+S' },
  { action: 'undo', description: '撤销', shortcut: 'Ctrl+Z' },
  { action: 'redo', description: '重做', shortcut: 'Ctrl+Y' },
  { action: 'deleteSelected', description: '删除', shortcut: 'Delete' },
  { action: 'zoomIn', description: '放大', shortcut: 'Ctrl++' },
  { action: 'zoomOut', description: '缩小', shortcut: 'Ctrl+-' }
])

// 图例
const legendVisible = ref(false)

// 协作编辑
// 8. 协作编辑 - 使用 useCollaboration 组合式函数
const {
  collabVisible,
  connected,
  isLocked,
  lockedBy,
  onlineUsers,
  currentUser,
  operationHistory,
  getOnlineCount,
  getEditingUsers,
  getStatusName,
  getStatusColor,
  initCollaboration,
  disconnectCollaboration,
  lockProcess,
  unlockProcess
} = useCollaboration({ bpmnModeler, processInfo })


// 评论批注
// 9. 评论批注 - 使用 useComments 组合式函数
const {
  commentVisible,
  comments,
  selectedComment,
  commentFilter,
  newComment,
  replyForm,
  stats,
  filteredComments,
  openComments,
  closeComments,
  loadComments,
  saveComments,
  addComment,
  replyComment,
  deleteComment,
  deleteReply,
  resolveQuestion,
  reopenQuestion,
  getCommentTypeName,
  getCommentTypeColor,
  getCommentTypeIcon
} = useComments({ bpmnModeler, processInfo })

// 导出选项由 useExport 管理

const commonTemplates = ref([
  { id: 1, name: '请假流程', description: '包含申请、审批、销假流程', nodeCount: 5, icon: 'Document', bpmn: '' },
  { id: 2, name: '报销流程', description: '包含申请、财务审核、打款流程', nodeCount: 6, icon: 'Money', bpmn: '' },
  { id: 3, name: '采购流程', description: '包含申请、比价、订单、验收流程', nodeCount: 8, icon: 'ShoppingCart', bpmn: '' },
  { id: 4, name: '入职流程', description: '包含 HR 录入、部门安排、设备领取流程', nodeCount: 7, icon: 'User', bpmn: '' },
  { id: 5, name: '合同审批流程', description: '包含起草、法务审核、签署流程', nodeCount: 5, icon: 'File', bpmn: '' },
  { id: 6, name: '出差流程', description: '包含申请、审批、报销流程', nodeCount: 5, icon: 'Airplane', bpmn: '' }
])

const templateForm = reactive({
  name: '',
  category: 'hr',
  description: ''
})


/**
 * 流程设计器 - 组合式函数导入优化
 * 所有 composables 统一从 index.js 导出
 */

// 流程启动状态
const launching = ref(false)

// 版本管理 - 使用 useVersion 组合式函数
const {
  versionVisible,
  versionList,
  currentVersion,
  comparing,
  compareSource,
  compareTarget,
  compareResult,
  versionStats,
  openVersionHistory,
  closeVersionHistory,
  loadVersions,
  saveVersion,
  loadVersion,
  rollbackVersion,
  deleteVersion,
  deployVersion,
  startCompare,
  compareVersions,
  clearCompare,
  getActionName,
  getActionColor,
  exportVersion
} = useVersion({ bpmnModeler, processInfo })

const formList = ref([])
const taskList = ref([])
let autoSaveTimer = null
const startFormComponents = ref([])

// 流程信息已在组合式函数中定义

const formConfig = ref({
  startForm: '',
  tasks: []
})




const launchData = ref({
  processDefinitionId: '',
  businessKey: '',
  formValues: {}
})





// 快捷键配置（支持自定义）
// 快捷键动作映射





onMounted(() => {
  // 初始化 BPMN Modeler
  initModeler()
  // 初始化画布事件
  initCanvasEvents()
  // 加载上一个图表
  loadLastDiagram()
  loadDeployedDefinitions()
  
  // 监听页面关闭，提醒未保存的更改
  window.addEventListener('beforeunload', (e) => {
    if (hasUnsavedChanges.value) {
      e.preventDefault()
      e.returnValue = ''
    }
  })
})

onBeforeUnmount(() => {
  // 清理 Modeler 资源
  disposeModeler()
})
// ========== 3. 函数包装器（用于模板绑定） ==========
// 流程操作
const newDiagram = () => {
  ElMessageBox.confirm('确定要新建流程吗？未保存的更改将丢失。', '提示', { type: 'warning' })
    .then(() => importXML(DEFAULT_BPMN_XML))
    .catch(() => {})
}

const openFile = () => {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = '.bpmn,.xml'
  input.onchange = (e) => {
    const file = e.target.files[0]
    const reader = new FileReader()
    reader.onload = (event) => {
      importXML(event.target.result)
      ElMessage.success('打开文件成功')
    }
    reader.readAsText(file)
  }
  input.click()
}

const saveDiagram = async () => {
  if (!processInfo.value.name) {
    processInfoVisible.value = true
    return
  }
  await doSave()
}

const saveAsDiagram = async () => {
  processInfoVisible.value = true
}

const restoreFromBackup = () => {
  const backup = localStorage.getItem('workflow_auto_backup')
  if (!backup) {
    ElMessage.warning('没有找到备份数据')
    return
  }
  ElMessageBox.confirm('确定要恢复备份吗？当前未保存的更改将丢失。', '提示', { type: 'warning' })
    .then(() => {
      const data = JSON.parse(backup)
      importXML(data.xml)
      ElMessage.success('恢复备份成功')
    })
    .catch(() => {})
}

// 导出功能包装器
// 画布控制
// 自动布局对话框
const openAutoLayoutLegacy = () => {
  autoLayoutVisible.value = true
}

// 模板库对话框
const openTemplateLibLegacy = () => {
  templateLibVisible.value = true
}

// 适应画布
// 新建流程
// 打开文件
// 另存为
// 恢复本地备份
// 保存到服务器
// 部署到服务器
// 打开表单配置
// 加载表单列表
// 加载用户任务列表
// 批量设置处理人类型
const tableRef = ref(null)

// 清空选择
// 保存表单配置
// 加载已部署的流程定义
// 加载启动表单
// 发起流程
// 复制流程
// 显示版本历史
// 加载版本
// 删除版本
// 保存为模板
// 保存模板
// 导入模板
// 处理模板文件
const handleTemplateFileLegacy = (file) => {
  const reader = new FileReader()
  reader.onload = async (e) => {
    try {
      const templateData = JSON.parse(e.target.result)
      if (templateData.bpmnXml) {
        await bpmnModeler.value.importXML(templateData.bpmnXml)
        processInfo.value.name = templateData.name?.replace(' 模板', '') || '新流程'
        hasUnsavedChanges.value = true
        ElMessage.success('模板导入成功')
        templateVisible.value = false
      } else {
        ElMessage.error('无效的模板文件')
      }
    } catch (error) {
      logger.error('导入模板失败:', error)
      ElMessage.error('导入模板失败：文件格式不正确')
    }
  }
  reader.readAsText(file.raw)
}

// 打开流程发起对话框
const launchProcess = () => {
  launchVisible.value = true
}

// 加载启动表单
const loadStartForm = async () => {
  if (!launchData.value.processDefinitionId) return
  
  try {
    // /form/start 需要流程 key，而不是 processDefinitionId（key:version:id）。
    const selected = deployedDefinitions.value.find(def => def.id === launchData.value.processDefinitionId)
    const processKey = selected?.key || launchData.value.processDefinitionId.split(':')[0]
    const response = await request.get(`/system/workflow/form/start/${encodeURIComponent(processKey)}`)
    
    // 解析后端返回的表单 schema
    // 后端返回格式：{ formKey, formName, formContent }
    // formContent 是 JSON 字符串格式的表单 schema
    if (response && response.code === 200 && response.data) {
      const formContent = response.data.formContent
      if (formContent) {
        try {
          // 解析表单 schema
          const schema = typeof formContent === 'string' ? JSON.parse(formContent) : formContent
          // 从 schema 中提取 components
          startFormComponents.value = schema?.fields || schema?.components || schema?.items || []
        } catch (e) {
          logger.error('解析表单 schema 失败:', e)
          startFormComponents.value = []
        }
      } else {
        startFormComponents.value = []
      }
    } else {
      startFormComponents.value = []
    }
  } catch (error) {
    logger.error('加载启动表单失败:', error)
    startFormComponents.value = []
  }
}

// 发起流程
const submitLaunch = async () => {
  if (!launchData.value.processDefinitionId) {
    ElMessage.warning('请选择流程')
    return
  }
  
  launching.value = true
  try {
    const response = await request.post('/system/workflow/instance/start', launchData.value.formValues || {}, {
      params: {
        processDefinitionId: launchData.value.processDefinitionId,
        businessKey: launchData.value.businessKey
      }
    })
    
    if (response && response.code === 200) {
      ElMessage.success('流程发起成功')
      launchVisible.value = false
      launchData.value = {
        processDefinitionId: '',
        businessKey: '',
        formValues: {}
      }
    } else {
      ElMessage.error(response?.message || '流程发起失败')
    }
  } catch (error) {
    logger.error('流程发起失败:', error)
    ElMessage.error('流程发起失败：' + (error.response?.data?.message || error.message))
  } finally {
    launching.value = false
  }
}

// 获取节点类型名称
const getNodeTypeName = (type) => {
  const typeMap = {
    'bpmn:StartEvent': '开始事件',
    'bpmn:EndEvent': '结束事件',
    'bpmn:UserTask': '用户任务',
    'bpmn:ServiceTask': '服务任务',
    'bpmn:ExclusiveGateway': '排他网关',
    'bpmn:ParallelGateway': '并行网关',
    'bpmn:SequenceFlow': '顺序流'
  }
  return typeMap[type] || type
}

// 打开节点属性对话框
// 保存节点属性
// 复制到剪贴板
const copyToClipboard = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch (err) {
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success('已复制到剪贴板')
  }
}

// 显示帮助
// 打开流程发起对话框
// 下载 BPMN
// 下载 SVG
// 下载 PNG
// 撤销
// 命令栈操作
const executeCommand = (action) => {
  const commandStack = bpmnModeler.value.get('commandStack')
  const actions = {
    undo: () => commandStack.undo(),
    redo: () => commandStack.redo(),
    clear: () => commandStack.clear()
  }
  actions[action]?.()
}

// 删除选中元素
// 缩放控制
const zoomCanvas = (action) => {
  const canvas = bpmnModeler.value.get('canvas')
  const actions = {
    in: 'step-in',
    out: 'step-out',
    fit: 'fit-viewport'
  }
  canvas.zoom(actions[action] || 'step-in')
}

// 切换网格
// 切换迷你地图
// 切换属性面板
const toggleProperties = () => {
  const panel = document.querySelector('.properties-panel-container')
  panel.style.display = panel.style.display === 'none' ? 'block' : 'none'
}


// 流程健康度快速检查
const quickHealthCheck = () => {
  const elementRegistry = bpmnModeler.value.get('elementRegistry')
  const elements = elementRegistry.getAll()
  
  const stats = {
    total: elements.length,
    startEvents: 0,
    endEvents: 0,
    tasks: 0,
    gateways: 0,
    issues: []
  }
  
  elements.forEach(el => {
    const type = el.type
    const bo = el.businessObject
    
    if (type === 'bpmn:StartEvent') stats.startEvents++
    else if (type === 'bpmn:EndEvent') stats.endEvents++
    else if (type?.includes('Task')) stats.tasks++
    else if (type?.includes('Gateway')) stats.gateways++
    
    // 检查未命名的节点
    if (bo && !bo.name && !type?.includes('bpmn:Process')) {
      stats.issues.push({ type: 'warning', message: `节点 ${el.id} 未命名` })
    }
  })
  
  // 验证流程结构
  if (stats.startEvents === 0) {
    stats.issues.push({ type: 'error', message: '缺少开始事件' })
  } else if (stats.startEvents > 1) {
    stats.issues.push({ type: 'warning', message: `存在${stats.startEvents}个开始事件` })
  }
  
  if (stats.endEvents === 0) {
    stats.issues.push({ type: 'error', message: '缺少结束事件' })
  }
  
  return stats
}

// 验证流程

// 详细验证（返回验证结果对象）
const validateDiagramDetailed = async () => {
  const elementRegistry = bpmnModeler.value.get('elementRegistry')
  const elements = elementRegistry.getAll()
  const root = elementRegistry.getRoot()
  
  const warnings = []
  const errors = []
  
  // 检查开始事件
  const startEvents = elements.filter(e => e.type === 'bpmn:StartEvent')
  if (startEvents.length === 0) {
    errors.push('错误：缺少开始事件')
  } else if (startEvents.length > 1) {
    warnings.push('警告：存在多个开始事件（可能存在并行启动）')
  }
  
  // 检查结束事件
  const endEvents = elements.filter(e => e.type === 'bpmn:EndEvent')
  if (endEvents.length === 0) {
    warnings.push('警告：缺少结束事件')
  }
  
  // 检查用户任务是否有处理人
  const userTasks = elements.filter(e => e.type === 'bpmn:UserTask')
  userTasks.forEach(task => {
    const bo = task.businessObject
    if (!bo.name) {
      warnings.push(`警告：用户任务 "${task.id}" 缺少名称`)
    }
    if (!bo.assignee && !bo['camunda:assignee']) {
      warnings.push(`警告：用户任务 "${bo.name || task.id}" 未指定处理人`)
    }
  })
  
  // 检查服务任务是否有实现
  const serviceTasks = elements.filter(e => e.type === 'bpmn:ServiceTask')
  serviceTasks.forEach(task => {
    const bo = task.businessObject
    if (!bo.name) {
      warnings.push(`警告：服务任务 "${task.id}" 缺少名称`)
    }
    if (!bo['camunda:class'] && !bo['camunda:delegateExpression'] && !bo['camunda:expression']) {
      warnings.push(`警告：服务任务 "${bo.name || task.id}" 未指定实现类`)
    }
  })
  
  // 检查网关
  const gateways = elements.filter(e => e.type === 'bpmn:ExclusiveGateway' || e.type === 'bpmn:ParallelGateway')
  const flows = elements.filter(e => e.type === 'bpmn:SequenceFlow')
  
  gateways.forEach(gw => {
    const outgoing = flows.filter(f => f.source?.id === gw.id)
    if (outgoing.length === 0) {
      warnings.push(`警告：网关 "${gw.businessObject.name || gw.id}" 没有流出分支`)
    }
    if (outgoing.length === 1 && gw.type === 'bpmn:ExclusiveGateway') {
      warnings.push(`提示：排他网关 "${gw.businessObject.name || gw.id}" 只有一个流出分支`)
    }
  })
  
  // 检查是否有孤立节点（除了开始事件）
  const flowSourceIds = new Set(flows.map(f => f.source?.id))
  const flowTargetIds = new Set(flows.map(f => f.target?.id))
  
  const activities = elements.filter(e => 
    ['bpmn:UserTask', 'bpmn:ServiceTask', 'bpmn:ExclusiveGateway', 'bpmn:ParallelGateway'].includes(e.type)
  )
  
  activities.forEach(activity => {
    if (!flowTargetIds.has(activity.id)) {
      warnings.push(`警告：节点 "${activity.businessObject.name || activity.id}" 没有流入连接`)
    }
  })
  
  return {
    valid: errors.length === 0,
    errors,
    warnings: [...errors, ...warnings]
  }
}


// 增强验证 - 添加流程健康度检查
// 构建图
const buildGraph = (elements, flows) => {
  const graph = new Map()
  elements.forEach(el => {
    if (!graph.has(el.id)) graph.set(el.id, [])
  })
  flows.forEach(flow => {
    const source = flow.source?.id
    const target = flow.target?.id
    if (source && target && graph.has(source)) {
      graph.get(source).push(target)
    }
  })
  return graph
}

// 检测环
const detectCycle = (graph) => {
  const visited = new Set()
  const recStack = new Set()
  
  const dfs = (node) => {
    visited.add(node)
    recStack.add(node)
    for (const neighbor of (graph.get(node) || [])) {
      if (!visited.has(neighbor)) {
        if (dfs(neighbor)) return true
      } else if (recStack.has(neighbor)) {
        return true
      }
    }
    recStack.delete(node)
    return false
  }
  
  for (const [node] of graph) {
    if (!visited.has(node) && dfs(node)) return true
  }
  return false
}

// 找最长路径
const findLongestPath = (graph) => {
  const memo = new Map()
  const dfs = (node) => {
    if (memo.has(node)) return memo.get(node)
    let max = 0
    for (const neighbor of (graph.get(node) || [])) {
      max = Math.max(max, 1 + dfs(neighbor))
    }
    memo.set(node, max)
    return max
  }
  
  let longest = 0
  for (const [node] of graph) {
    longest = Math.max(longest, dfs(node))
  }
  return longest
}


// 预览流程
// 部署流程
// 部署选项
const deployOptions = {
  overwrite: false,
  notifyUsers: false
}



// 执行部署
const performDeployment = async () => {
  deploying.value = true
  const loading = ElMessage({ message: '正在部署流程...', type: 'info', duration: 0 })
  
  try {
    const { xml } = await bpmnModeler.value.saveXML({ format: true })
    
    // 模拟部署耗时（实际项目中替换为真实 API 调用）
    await new Promise(resolve => setTimeout(resolve, 1500))
    
    const result = await deployToServer({
      name: processInfo.value.name || processInfo.value.name,
      bpmnXml: xml,
      version: processInfo.value.version,
      overwrite: deployOptions.overwrite
    })
    
    loading.close()
    
    if (result) {
      deployed.value = true
      hasUnsavedChanges.value = false
      ElMessage.success('部署成功！')
      
      // 记录部署历史
      saveDeploymentHistory({
        name: processInfo.value.name,
        version: processInfo.value.version,
        timestamp: new Date(),
        xml: xml
      })
      
      // 询问是否配置表单
      setTimeout(() => {
        ElMessageBox.confirm('是否需要为流程节点关联表单？', '部署完成', {
          confirmButtonText: '关联表单',
          cancelButtonText: '稍后配置',
          type: 'success'
        }).then(() => openFormConfig()).catch(() => {})
      }, 500)
    }
  } catch (err) {
    logger.error('部署失败:', err)
    ElMessage.error('部署失败：' + (err.message || '未知错误'))
  } finally {
    deploying.value = false
  }
}

// 保存部署历史（本地存储）
const saveDeploymentHistory = (record) => {
  const history = JSON.parse(localStorage.getItem('deploymentHistory') || '[]')
  history.unshift(record)
  if (history.length > 10) history.length = 10 // 只保留最近 10 条
  localStorage.setItem('deploymentHistory', JSON.stringify(history))
}


// 初始化画布事件
const initCanvasEvents = () => {
  if (!bpmnModeler.value) return
  
  const eventBus = bpmnModeler.value.get('eventBus')
  
  // 监听元素变化，标记未保存
  eventBus.on('commandStack.changed', () => {
    hasUnsavedChanges.value = true
  })
  
  // 监听元素点击
  eventBus.on('element.click', (event) => {
    const element = event.element
    if (element && element.id !== '__implicitroot') {
      // 可以在这里添加元素点击处理逻辑
    }
  })
}

// 网格开关状态
const gridEnabled = ref(true)

// 切换网格
const toggleGrid = () => {
  gridEnabled.value = !gridEnabled.value
  if (!bpmnModeler.value) return
  const canvas = bpmnModeler.value.get('canvas')
  // 简单切换网格样式
  const gridContainer = document.querySelector('.bjs-grid')
  if (gridContainer) {
    gridContainer.style.display = gridEnabled.value ? 'block' : 'none'
  }
}

// 显示统计面板
const showStats = () => { statsVisible.value = true }

// 显示节点列表
const showNodeList = () => { nodeListVisible.value = true }

// 显示小地图
const showMinimap = ref(false)

// 切换小地图
const toggleMinimap = () => {
  showMinimap.value = !showMinimap.value
}

// 导出选项
const exportWithOptions = ref(false)

// 下载 BPMN
const downloadBpmn = async () => {
  const { xml } = await bpmnModeler.value.saveXML({ format: true })
  const blob = new Blob([xml], { type: 'application/bpmn20-xml' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = (processInfo.value.name || '流程') + '.bpmn'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('下载 BPMN 成功')
}

// 下载图表
const downloadDiagram = downloadBpmn

// 下载 PNG
const downloadPng = async () => {
  const { svg } = await bpmnModeler.value.saveSVG()
  const blob = new Blob([svg], { type: 'image/svg+xml' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = (processInfo.value.name || '流程') + '.svg'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('下载 SVG 成功')
}

// 打开节点属性
const openNodeProps = () => {
  nodePropsVisible.value = true
}

// ========== 拖拽功能 ==========

// 处理拖拽开始
const handlePaletteDragStart = (e) => {
  const paletteItem = e.target.closest('.palette-item')
  if (!paletteItem) return
  
  const action = paletteItem.getAttribute('data-action')
  e.dataTransfer.effectAllowed = 'copy'
  e.dataTransfer.setData('application/x-bpmn-action', action)
}

// 处理画布拖拽进入
const handleCanvasDragOver = (e) => {
  e.preventDefault()
  e.dataTransfer.dropEffect = 'copy'
}

// 处理画布拖拽离开
const handleCanvasDragLeave = (e) => {
  e.preventDefault()
}

// 处理画布释放
const handleCanvasDrop = (e) => {
  e.preventDefault()
  
  if (!bpmnModeler.value) return
  
  const action = e.dataTransfer.getData('application/x-bpmn-action')
  if (!action) return
  
  const canvas = bpmnModeler.value.get('canvas')
  const rootElement = canvas.getRootElement()
  const viewbox = canvas.viewbox()
  const scale = viewbox.scale
  
  // 计算画布坐标
  const rect = canvas._container.getBoundingClientRect()
  const canvasX = ((e.clientX - rect.left) / scale) + viewbox.x
  const canvasY = ((e.clientY - rect.top) / scale) + viewbox.y
  
  // Action 到元素类型映射
  const actionToTypeMap = {
    'create-start-event': { type: 'bpmn:StartEvent', name: '开始事件' },
    'create-end-event': { type: 'bpmn:EndEvent', name: '结束事件' },
    'create-user-task': { type: 'bpmn:UserTask', name: '用户任务' },
    'create-service-task': { type: 'bpmn:ServiceTask', name: '服务任务' },
    'create-script-task': { type: 'bpmn:ScriptTask', name: '脚本任务' },
    'create-send-task': { type: 'bpmn:SendTask', name: '发送任务' },
    'create-receive-task': { type: 'bpmn:ReceiveTask', name: '接收任务' },
    'create-exclusive-gateway': { type: 'bpmn:ExclusiveGateway', name: '排他网关' },
    'create-parallel-gateway': { type: 'bpmn:ParallelGateway', name: '并行网关' },
    'create-inclusive-gateway': { type: 'bpmn:InclusiveGateway', name: '包容网关' }
  }
  
  const config = actionToTypeMap[action]
  if (!config) {
    ElMessage.warning('未知的操作类型：' + action)
    return
  }
  
  const modeling = bpmnModeler.value.get('modeling')
  modeling.createShape({ type: config.type, name: config.name }, { x: canvasX, y: canvasY }, rootElement)
  ElMessage.success('已添加：' + config.name)
}



// 验证流程
const validateDiagram = async () => {
  const { xml } = await bpmnModeler.value.saveXML()
  const parser = new DOMParser()
  const xmlDoc = parser.parseFromString(xml, 'text/xml')
  
  const startEvents = xmlDoc.getElementsByTagName('bpmn:startEvent')
  const endEvents = xmlDoc.getElementsByTagName('bpmn:endEvent')
  
  if (startEvents.length === 0) {
    ElMessage.error('流程缺少开始事件')
    return false
  }
  if (endEvents.length === 0) {
    ElMessage.error('流程缺少结束事件')
    return false
  }
  ElMessage.success('流程验证通过')
  return true
}

// 增强验证
const enhancedValidate = async () => {
  const valid = await validateDiagram()
  if (!valid) return false
  // 可以添加更多验证逻辑
  return true
}

// 预览流程
const previewDiagram = () => {
  ElMessage.info('预览功能开发中')
}

// 复制流程
const duplicateProcess = async () => {
  const { xml } = await bpmnModeler.value.saveXML()
  processInfo.value.name = processInfo.value.name + '_副本'
  processInfo.value.id = ''
  await bpmnModeler.value.importXML(xml)
  ElMessage.success('流程复制成功')
}

// 显示版本历史
const showVersionHistory = () => {
  versionVisible.value = true
}

// 打开批量操作对话框
const openBatchDialog = () => {
  batchVisible.value = true
}

// 打开推荐
const openRecommendation = () => {
  ElMessage.info('智能推荐功能开发中')
}

// 打开图例
const openLegend = () => {
  legendVisible.value = true
}

// 打开协作
const openCollab = () => {
  collabVisible.value = true
}

// 显示帮助
const showHelp = () => {
  helpVisible.value = true
}

// 重置视图
const resetViewPort = () => {
  if (!bpmnModeler.value) return
  const canvas = bpmnModeler.value.get('canvas')
  canvas.zoom('fit-viewport')
  ElMessage.success('视图已重置')
}


// 打开表单配置
const openFormConfig = async () => {
  if (!saved.value) {
    ElMessage.warning('请先保存流程')
    return
  }
  
  // 加载表单列表
  await loadFormList()
  
  // 加载用户任务
  await loadUserTasks()
  
  // 加载已保存的配置
  if (processInfo.value.id) {
    const savedConfig = await loadFormConfig(processInfo.value.id)
    if (savedConfig) {
      // 应用启动表单配置
      if (savedConfig.startForm) {
        flowFormConfig.startForm = savedConfig.startForm
      }
      // 应用配置到任务列表
      if (savedConfig.tasks) {
        savedConfig.tasks.forEach(savedTask => {
          const task = flowTaskList.value.find(t => t.id === savedTask.taskDefinitionKey)
          if (task) {
            task.formKey = savedTask.formKey || ''
            task.assigneeType = savedTask.assigneeType || 'user'
            task.assignee = savedTask.assignee || ''
          }
        })
      }
    }
  }
  
  formConfigVisible.value = true
}

// 保存表单配置
const saveFormConfig = async () => {
  const result = await saveFlowFormConfig()
  if (result) {
    formConfigVisible.value = false
  }
}

// 批量设置处理人类型
const batchSetAssigneeType = () => {
  const selectedRows = tableRef.value?.getSelectionRows?.() || []
  if (selectedRows.length === 0) {
    ElMessage.warning('请先选择任务')
    return
  }
  
  ElMessageBox.prompt('请输入处理人类型', '批量设置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputType: 'select',
    inputOptions: [
      { label: '指定用户', value: 'user' },
      { label: '部门负责人', value: 'deptManager' },
      { label: '岗位', value: 'position' },
      { label: '变量', value: 'variable' }
    ]
  }).then(({ value }) => {
    if (value) {
      selectedRows.forEach(task => {
        task.assigneeType = value
      })
      ElMessage.success(`已为 ${selectedRows.length} 个任务设置处理人类型`)
    }
  }).catch(() => {})
}

// 批量设置处理人
const batchSetAssignee = () => {
  const selectedRows = tableRef.value?.getSelectionRows?.() || []
  if (selectedRows.length === 0) {
    ElMessage.warning('请先选择任务')
    return
  }
  
  ElMessageBox.prompt('请输入处理人', '批量设置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(({ value }) => {
    if (value) {
      selectedRows.forEach(task => {
        task.assignee = value
      })
      ElMessage.success(`已为 ${selectedRows.length} 个任务设置处理人`)
    }
  }).catch(() => {})
}

// 批量设置表单
const batchSetForm = () => {
  const selectedRows = tableRef.value?.getSelectionRows?.() || []
  if (selectedRows.length === 0) {
    ElMessage.warning('请先选择任务')
    return
  }
  
  ElMessageBox.prompt('请输入表单 Key', '批量设置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(({ value }) => {
    if (value) {
      selectedRows.forEach(task => {
        task.formKey = value
      })
      ElMessage.success(`已为 ${selectedRows.length} 个任务设置表单`)
    }
  }).catch(() => {})
}


const loadLastDiagram = () => {
  const saved = localStorage.getItem('lastDiagram')
  if (saved) {
    try {
      bpmnModeler.value.importXML(saved)
      ElMessage.info('已恢复上次编辑的流程')
    } catch (err) {
      logger.error('恢复失败:', err)
    }
  }
}


// 验证 BPMN

// 自动保存（每 5 分钟）
setInterval(async () => {
  const { xml } = await bpmnModeler.value.saveXML({ format: true })
  localStorage.setItem('lastDiagram', xml)
}, 300000)

// 解析选项
const parseOptions = (optionsStr) => {
  if (!optionsStr) return []
  return optionsStr.split('\n').filter(line => line.includes(':')).map(line => {
    const [label, value] = line.split(':')
    return { label: label.trim(), value: value.trim() }
  })
}

// 格式化时间
const formatTime = (date) => {
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return d.getMonth() + 1 + '月' + d.getDate() + '日 ' + d.getHours().toString().padStart(2, '0') + ':' + d.getMinutes().toString().padStart(2, '0')
}

// 流程统计
// 复杂度计算
const complexityScore = computed(() => {
  if (!flowStats.value) return 0
  const stats = flowStats.value
  let score = 0
  score += stats.totalNodes * 2
  score += stats.totalFlows * 1.5
  score += stats.exclusiveGateways * 5
  score += stats.parallelGateways * 8
  score += stats.subProcesses * 10
  return Math.min(100, Math.round(score))
})

const complexityFormat = (percentage) => {
  if (percentage < 30) return '简单流程'
  if (percentage < 50) return '中等复杂度'
  if (percentage < 70) return '复杂流程'
  return '高度复杂'
}

const complexityStatus = computed(() => {
  const score = complexityScore.value
  if (score < 50) return 'success'
  if (score < 70) return 'warning'
  return 'exception'
})

// 显示节点列表
// 获取节点标签类型
const getNodeTagType = (type) => {
  const typeMap = {
    'bpmn:StartEvent': 'success',
    'bpmn:EndEvent': 'danger',
    'bpmn:UserTask': 'primary',
    'bpmn:ServiceTask': 'warning',
    'bpmn:ScriptTask': 'info',
    'bpmn:ExclusiveGateway': 'warning',
    'bpmn:ParallelGateway': 'primary',
    'bpmn:InclusiveGateway': 'danger'
  }
  return typeMap[type] || ''
}

// 聚焦节点
const focusNode = (row) => {
  const elementRegistry = bpmnModeler.value.get('elementRegistry')
  const selection = bpmnModeler.value.get('selection')
  const canvas = bpmnModeler.value.get('canvas')

  const element = elementRegistry.get(row.id)
  if (element) {
    selection.select(element)
    canvas.scrollToElement(element, 200)
  }
  nodeListVisible.value = false
}

// 编辑节点属性
const editNodeProps = (row) => {
  focusNode(row)
  openNodeProps()
}

// 搜索节点（增强版 - 支持查找所有匹配项和导航）
// 查找下一个
const searchNext = () => {
  if (searchResults.value.length === 0) {
    searchNode()
    return
  }
  
  if (currentSearchIndex.value < searchResults.value.length - 1) {
    currentSearchIndex.value++
    navigateToSearchResult(currentSearchIndex.value)
  } else {
    // 循环回到第一个
    currentSearchIndex.value = 0
    navigateToSearchResult(0)
    ElMessage.info('已搜索到末尾，回到第一个结果')
  }
}

// 查找上一个
const searchPrevious = () => {
  if (searchResults.value.length === 0) {
    searchNode()
    return
  }
  
  if (currentSearchIndex.value > 0) {
    currentSearchIndex.value--
    navigateToSearchResult(currentSearchIndex.value)
  } else {
    // 循环到最后一个
    currentSearchIndex.value = searchResults.value.length - 1
    navigateToSearchResult(currentSearchIndex.value)
    ElMessage.info('已搜索到开头，回到最后一个结果')
  }
}

// 导航到搜索结果
const navigateToSearchResult = (index) => {
  if (index < 0 || index >= searchResults.value.length) return
  
  const element = searchResults.value[index]
  const selection = bpmnModeler.value.get('selection')
  const canvas = bpmnModeler.value.get('canvas')
  
  selection.select(element)
  canvas.scrollToElement(element, 300)
  highlightElementLegacy(element, '#409EFF', 1500)
  
  const total = searchResults.value.length
  const current = index + 1
  ElMessage.success({
    message: `第 ${current}/${total} 个：${element.businessObject?.name || element.id}`,
    duration: 1500
  })
}

// 高亮元素（带动画效果）
const highlightElementLegacy = (element, color = '#409EFF', duration = 2000) => {
  const canvas = bpmnModeler.value.get('canvas')
  const gfx = canvas._svg.querySelector(`[data-element-id="${element.id}"]`)
  
  if (gfx) {
    const originalStroke = gfx.getAttribute('stroke') || '#000'
    const originalStrokeWidth = gfx.getAttribute('stroke-width') || '2'
    
    // 添加高亮效果
    gfx.setAttribute('stroke', color)
    gfx.setAttribute('stroke-width', '4')
    gfx.style.filter = 'drop-shadow(0 0 8px ' + color + ')'
    
    // 恢复原始状态
    setTimeout(() => {
      gfx.setAttribute('stroke', originalStroke)
      gfx.setAttribute('stroke-width', originalStrokeWidth)
      gfx.style.filter = ''
    }, duration)
  }
}

// 右键菜单
// 右键菜单操作
const contextMenuAction = (action) => {
  contextMenuVisible.value = false
  
  switch (action) {
    case 'undo':
      undo()
      break
    case 'redo':
      redo()
      break
    case 'delete':
      deleteSelected()
      break
    case 'duplicate':
      quickCopyNode()
      break
    case 'properties':
      openNodeProps()
      break
    case 'alignLeft':
    case 'alignCenter':
    case 'alignRight':
    case 'alignTop':
    case 'alignMiddle':
    case 'alignBottom':
      alignNodes(action.replace('align', ''))
      break
    default:
      break
  }
}



// 监听属性面板引用变化
watch(propertiesPanel, (newPanel) => {
  if (newPanel && bpmnModeler.value) {
    bpmnModeler.value.get('propertiesPanel').attachTo(newPanel)
  }
})

// ========== 流程对比功能 ==========
// 显示版本对比
const compareVersionsLegacy = async (version1, version2) => {
  try {
    // 获取两个版本的 BPMN
    const bpmn1 = version1.bpmn || localStorage.getItem(`workflow_version_${version1.id}`)
    const bpmn2 = version2.bpmn || localStorage.getItem(`workflow_version_${version2.id}`)
    
    if (!bpmn1 || !bpmn2) {
      ElMessage.warning('无法获取版本内容')
      return
    }
    
    // 解析 BPMN
    const parser = new DOMParser()
    const xml1 = parser.parseFromString(bpmn1, 'text/xml')
    const xml2 = parser.parseFromString(bpmn2, 'text/xml')
    
    // 提取节点信息
    const extractNodes = (xml) => {
      const nodes = []
      const elements = xml.getElementsByTagName('*')
      for (let i = 0; i < elements.length; i++) {
        const el = elements[i]
        if (el.nodeName.includes('Task') || el.nodeName.includes('Event') || el.nodeName.includes('Gateway')) {
          nodes.push({
            id: el.getAttribute('id'),
            name: el.getAttribute('name') || '',
            type: el.nodeName
          })
        }
      }
      return nodes
    }
    
    const nodes1 = extractNodes(xml1)
    const nodes2 = extractNodes(xml2)
    
    // 对比差异
    const added = nodes2.filter(n2 => !nodes1.find(n1 => n1.id === n2.id))
    const removed = nodes1.filter(n1 => !nodes2.find(n2 => n2.id === n1.id))
    const modified = []
    
    // 检查同名节点的属性变化
    nodes1.forEach(n1 => {
      const n2 = nodes2.find(n => n.id === n1.id)
      if (n2 && n1.name !== n2.name) {
        modified.push({ id: n1.id, oldName: n1.name, newName: n2.name })
      }
    })
    
    // 显示对比结果
    let html = '<div style="text-align: left; max-height: 400px; overflow-y: auto;">'
    
    if (added.length > 0) {
      html += '<h4 style="color: #67C23A;">➕ 新增节点 (' + added.length + ')</h4>'
      html += '<ul style="color: #67C23A;">'
      added.forEach(n => html += '<li>' + n.name + ' (' + n.type + ')</li>')
      html += '</ul>'
    }
    
    if (removed.length > 0) {
      html += '<h4 style="color: #F56C6C;">➖ 删除节点 (' + removed.length + ')</h4>'
      html += '<ul style="color: #F56C6C;">'
      removed.forEach(n => html += '<li>' + n.name + ' (' + n.type + ')</li>')
      html += '</ul>'
    }
    
    if (modified.length > 0) {
      html += '<h4 style="color: #E6A23C;">✏️ 修改节点 (' + modified.length + ')</h4>'
      html += '<ul style="color: #E6A23C;">'
      modified.forEach(m => html += '<li>' + m.oldName + ' → ' + m.newName + '</li>')
      html += '</ul>'
    }
    
    if (added.length === 0 && removed.length === 0 && modified.length === 0) {
      html += '<p>两个版本内容相同</p>'
    }
    
    html += '</div>'
    
    await ElMessageBox.alert(html, '版本对比结果：' + version1.version + ' vs ' + version2.version, {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '关闭',
      showClose: true
    })
  } catch (error) {
    logger.error('版本对比失败:', error)
    ElMessage.error('版本对比失败：' + error.message)
  }
}

// ========== 节点快捷操作 ==========
// 快速复制节点
const quickCopyNode = async () => {
  const selection = bpmnModeler.value.get('selection')
  const selected = selection.get()
  
  if (selected.length === 0) {
    ElMessage.warning('请先选择要复制的节点')
    return
  }
  
  try {
    const modeling = bpmnModeler.value.get('modeling')
    const selectedCopy = [...selected]
    
    // 向右下方偏移复制
    modeling.moveElements(selectedCopy, { x: 50, y: 50 })
    
    ElMessage.success('复制成功')
  } catch (error) {
    logger.error('复制失败:', error)
    ElMessage.error('复制失败：' + error.message)
  }
}

// 快速对齐节点
const alignNodes = async (alignment) => {
  const selection = bpmnModeler.value.get('selection')
  const selected = selection.get()
  
  if (selected.length < 2) {
    ElMessage.warning('请选择至少两个节点进行对齐')
    return
  }
  
  try {
    const modeling = bpmnModeler.value.get('modeling')
    
    // 获取参考位置
    const refElement = selected[0]
    const refBounds = refElement.di.get('bounds')
    
    selected.forEach((el, index) => {
      if (index === 0) return
      const bounds = el.di.get('bounds')
      let dx = 0, dy = 0
      
      if (alignment === 'left') {
        dx = refBounds.x - bounds.x
      } else if (alignment === 'center') {
        dx = refBounds.x + refBounds.width / 2 - (bounds.x + bounds.width / 2)
      } else if (alignment === 'right') {
        dx = refBounds.x + refBounds.width - (bounds.x + bounds.width)
      } else if (alignment === 'top') {
        dy = refBounds.y - bounds.y
      } else if (alignment === 'middle') {
        dy = refBounds.y + refBounds.height / 2 - (bounds.y + bounds.height / 2)
      } else if (alignment === 'bottom') {
        dy = refBounds.y + refBounds.height - (bounds.y + bounds.height)
      }
      
      if (dx !== 0 || dy !== 0) {
        modeling.moveElements([el], { x: dx, y: dy })
      }
    })
    
    ElMessage.success('对齐完成')
  } catch (error) {
    logger.error('对齐失败:', error)
    ElMessage.error('对齐失败：' + error.message)
  }
}

// 分布节点
const distributeNodes = async (direction) => {
  const selection = bpmnModeler.value.get('selection')
  const selected = selection.get()
  
  if (selected.length < 3) {
    ElMessage.warning('请选择至少三个节点进行分布')
    return
  }
  
  try {
    const modeling = bpmnModeler.value.get('modeling')
    
    // 按位置排序
    const sorted = [...selected].sort((a, b) => {
      const aBounds = a.di.get('bounds')
      const bBounds = b.di.get('bounds')
      return direction === 'horizontal' ? aBounds.x - bBounds.x : aBounds.y - bBounds.y
    })
    
    // 计算间距
    const firstBounds = sorted[0].di.get('bounds')
    const lastBounds = sorted[sorted.length - 1].di.get('bounds')
    
    const totalSpace = direction === 'horizontal' 
      ? lastBounds.x - firstBounds.x
      : lastBounds.y - firstBounds.y
    
    const nodeSize = direction === 'horizontal'
      ? sorted.reduce((sum, el) => sum + el.di.get('bounds').width, 0)
      : sorted.reduce((sum, el) => sum + el.di.get('bounds').height, 0)
    
    const spacing = (totalSpace - nodeSize) / (sorted.length - 1)
    
    // 分布节点
    let position = direction === 'horizontal' ? firstBounds.x : firstBounds.y
    
    sorted.forEach((el, index) => {
      if (index === 0) return
      const bounds = el.di.get('bounds')
      const size = direction === 'horizontal' ? bounds.width : bounds.height
      const currentPos = direction === 'horizontal' ? bounds.x : bounds.y
      const targetPos = position + spacing + (direction === 'horizontal' ? sorted[index - 1].di.get('bounds').width : sorted[index - 1].di.get('bounds').height)
      
      const delta = direction === 'horizontal' ? targetPos - currentPos : 0
      const deltaY = direction === 'vertical' ? targetPos - currentPos : 0
      
      modeling.moveElements([el], { x: delta, y: deltaY })
      position = targetPos
    })
    
    ElMessage.success('分布完成')
  } catch (error) {
    logger.error('分布失败:', error)
    ElMessage.error('分布失败：' + error.message)
  }
}


// ========== 流程模拟功能 ==========
const openSimulationLegacy = async () => {
  await buildSimulationPath()
  simulationVisible.value = true
}

const buildSimulationPath = async () => {
  try {
    const { xml } = await bpmnModeler.value.saveXML()
    const parser = new DOMParser()
    const xmlDoc = parser.parseFromString(xml, 'text/xml')
    
    const path = []
    const elements = xmlDoc.getElementsByTagName('*')
    
    // 找到开始事件
    for (let i = 0; i < elements.length; i++) {
      const el = elements[i]
      if (el.nodeName.includes('StartEvent')) {
        path.push({
          id: el.getAttribute('id'),
          name: el.getAttribute('name') || el.nodeName,
          type: '开始',
          status: 'pending'
        })
      }
    }
    
    // 简单模拟：按顺序收集所有节点
    const taskTypes = ['UserTask', 'ServiceTask', 'ScriptTask', 'SendTask', 'ReceiveTask']
    const gatewayTypes = ['ExclusiveGateway', 'ParallelGateway', 'InclusiveGateway']
    const endTypes = ['EndEvent']
    
    for (let i = 0; i < elements.length; i++) {
      const el = elements[i]
      const nodeName = el.nodeName.replace('bpmn:', '')
      
      if (taskTypes.some(t => el.nodeName.includes(t))) {
        path.push({
          id: el.getAttribute('id'),
          name: el.getAttribute('name') || nodeName,
          type: '任务',
          status: 'pending'
        })
      } else if (gatewayTypes.some(t => el.nodeName.includes(t))) {
        path.push({
          id: el.getAttribute('id'),
          name: el.getAttribute('name') || nodeName,
          type: '网关',
          status: 'pending'
        })
      } else if (endTypes.some(t => el.nodeName.includes(t))) {
        path.push({
          id: el.getAttribute('id'),
          name: el.getAttribute('name') || nodeName,
          type: '结束',
          status: 'pending'
        })
      }
    }
    
    simulationPath.value = path
    currentStep.value = -1
    simulationLogs.value = ['模拟路径已生成，共 ' + path.length + ' 个节点']
  } catch (error) {
    logger.error('构建模拟路径失败:', error)
    ElMessage.error('构建模拟路径失败')
  }
}

const startSimulationLegacy = () => {
  if (simulationPath.value.length === 0) {
    ElMessage.warning('没有可模拟的路径')
    return
  }
  
  simulating.value = true
  currentStep.value = 0
  simulationLogs.value = ['开始模拟流程...']
  
  const speedMap = { slow: 1000, normal: 500, fast: 200 }
  const speed = speedMap[simulationSpeed.value] || 500
  
  const runSimulation = async () => {
    for (let i = 0; i < simulationPath.value.length; i++) {
      await new Promise(resolve => setTimeout(resolve, speed))
      currentStep.value = i
      const node = simulationPath.value[i]
      simulationLogs.value.push(`[${new Date().toLocaleTimeString()}] 执行：${node.name} (${node.type})`)
      
      // 高亮当前节点
      highlightSimulationNode(node.id)
    }
    
    simulating.value = false
    simulationLogs.value.push('流程模拟完成！')
  }
  
  runSimulation()
}

const resetSimulationLegacy = () => {
  currentStep.value = -1
  simulationLogs.value = ['模拟已重置']
  simulating.value = false
  clearSimulationHighlight()
}

const nextStepLegacy = () => {
  if (currentStep.value < simulationPath.value.length - 1) {
    currentStep.value++
    const node = simulationPath.value[currentStep.value]
    simulationLogs.value.push(`[${new Date().toLocaleTimeString()}] 执行：${node.name} (${node.type})`)
    highlightSimulationNode(node.id)
  }
}

const highlightSimulationNode = (nodeId) => {
  const elementRegistry = bpmnModeler.value.get('elementRegistry')
  const element = elementRegistry.get(nodeId)
  if (element) {
    const selection = bpmnModeler.value.get('selection')
    selection.select(element)
  }
}

const clearSimulationHighlight = () => {
  const selection = bpmnModeler.value.get('selection')
  selection.select(null)
}

// ========== 智能推荐功能 ==========
const onProcessTypeChange = () => {
  const type = recommendationForm.processType
  recommendations.value = getRecommendationsByType(type)
}

const getRecommendationsByType = (type) => {
  const recommendationMap = {
    approval: [
      { type: 'required', title: '添加审批人', description: '为审批任务设置处理人，支持指定用户、角色或变量', action: 'addAssignee' },
      { type: 'suggested', title: '添加超时处理', description: '配置审批超时自动通过或转办', action: 'addTimeout' },
      { type: 'suggested', title: '添加审批意见字段', description: '为审批任务添加意见填写字段', action: 'addCommentField' }
    ],
    countersign: [
      { type: 'required', title: '配置会签规则', description: '设置会签通过条件（全部通过/多数通过/一人通过）', action: 'setMultiInstance' },
      { type: 'required', title: '设置会签人数', description: '配置参与会签的用户列表', action: 'setAssignees' },
      { type: 'suggested', title: '添加完成百分比', description: '显示当前会签完成进度', action: 'addProgress' }
    ],
    parallel: [
      { type: 'required', title: '添加并行网关', description: '使用并行网关拆分和汇聚分支', action: 'addParallelGateway' },
      { type: 'suggested', title: '添加分支条件', description: '为各分支设置执行条件', action: 'addBranchCondition' },
      { type: 'suggested', title: '添加异常处理', description: '为并行分支添加错误处理', action: 'addErrorHandler' }
    ],
    conditional: [
      { type: 'required', title: '添加排他网关', description: '使用排他网关进行条件分支', action: 'addExclusiveGateway' },
      { type: 'required', title: '配置条件表达式', description: '为每个分支设置条件表达式', action: 'setConditions' },
      { type: 'suggested', title: '添加默认分支', description: '设置条件都不满足时的默认路径', action: 'addDefaultFlow' }
    ],
    loop: [
      { type: 'required', title: '配置循环条件', description: '设置循环执行的条件', action: 'setLoopCondition' },
      { type: 'suggested', title: '添加最大循环次数', description: '防止无限循环，设置最大执行次数', action: 'setMaxLoops' },
      { type: 'suggested', title: '添加循环计数器', description: '记录当前循环次数', action: 'addLoopCounter' }
    ]
  }
  
  return recommendationMap[type] || []
}

const applyRecommendation = (rec) => {
  ElMessage.success('已应用推荐：' + rec.title)
  // 实际应用中这里执行具体操作
}

// ========== 评论批注功能 ==========
const openCommentsLegacy = () => {
  loadCommentsLegacy()
  commentVisible.value = true
}

const loadCommentsLegacy = () => {
  // 从 localStorage 加载评论
  const saved = localStorage.getItem('workflow_comments_' + processInfo.value.id)
  if (saved) {
    comments.value = JSON.parse(saved)
  } else {
    // 默认评论
    comments.value = [
      {
        user: '张三',
        time: '2024-01-10 10:30',
        type: 'question',
        content: '这个审批流程是否需要添加财务审核环节？',
        replies: [
          { user: '李四', content: '建议添加，金额超过 1 万的需要财务审核' }
        ]
      }
    ]
  }
}

const addCommentLegacy = () => {
  if (!newComment.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  
  comments.value.unshift({
    user: '当前用户',
    time: new Date().toLocaleString('zh-CN'),
    type: newComment.type,
    content: newComment.content,
    replies: []
  })
  
  newComment.content = ''
  saveCommentsLegacy()
  ElMessage.success('评论已添加')
}

const replyCommentLegacy = (index) => {
  ElMessageBox.prompt('请输入回复内容', '回复评论', {
    confirmButtonText: '发送',
    cancelButtonText: '取消'
  }).then(({ value }) => {
    if (value) {
      if (!comments.value[index].replies) {
        comments.value[index].replies = []
      }
      comments.value[index].replies.push({
        user: '当前用户',
        content: value
      })
      saveCommentsLegacy()
      ElMessage.success('回复已发送')
    }
  }).catch(() => {})
}

const deleteCommentLegacy = (index) => {
  ElMessageBox.confirm('确定删除此评论吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    comments.value.splice(index, 1)
    saveCommentsLegacy()
    ElMessage.success('评论已删除')
  }).catch(() => {})
}

const saveCommentsLegacy = () => {
  localStorage.setItem('workflow_comments_' + processInfo.value.id, JSON.stringify(comments.value))
}

const getCommentTypeNameLegacy = (type) => {
  const names = {
    comment: '评论',
    question: '问题',
    suggestion: '建议',
    annotation: '批注'
  }
  return names[type] || '评论'
}

// ========== 导出功能 ==========
const confirmExport = async () => {
  try {
    let content = ''
    let mimeType = 'text/plain'
    let extension = exportOptions.format
    
    if (exportOptions.format === 'bpmn') {
      const { xml } = await bpmnModeler.value.saveXML({ format: true })
      content = xml
      mimeType = 'application/xml'
    } else if (exportOptions.format === 'json') {
      const { xml } = await bpmnModeler.value.saveXML()
      const data = {
        bpmn: xml,
        processInfo: processInfo.value
      }
      if (exportOptions.include.includes('formConfig')) {
        data.formConfig = formConfig.value
      }
      if (exportOptions.include.includes('comments')) {
        data.comments = comments.value
      }
      content = JSON.stringify(data, null, 2)
      mimeType = 'application/json'
    } else if (exportOptions.format === 'svg') {
      const { svg } = await bpmnModeler.value.saveSVG()
      content = svg
      mimeType = 'image/svg+xml'
    }
    
    // 下载文件
    const blob = new Blob([content], { type: mimeType })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = exportOptions.filename + '.' + extension
    a.click()
    URL.revokeObjectURL(url)
    
    ElMessage.success('导出成功')
    exportOptionsVisible.value = false
  } catch (error) {
    logger.error('导出失败:', error)
    ElMessage.error('导出失败：' + error.message)
  }
}


// ========== 健康度仪表板功能 ==========
// ========== 健康度仪表板功能已迁移到 useDashboard 组合式函数 ==========
// 使用 openDashboard() 打开仪表板
// 使用 calculateScores() 计算分数
// 使用 overallScore 获取综合评分
// 使用 issues 和 suggestions 获取问题和建议列表

// ========== 快捷键自定义功能 ==========
const openShortcutsLegacy = () => {
  loadShortcuts()
  shortcutsVisible.value = true
}

const loadShortcutsLegacy = () => {
  const saved = localStorage.getItem('workflow_shortcuts')
  if (saved) {
    shortcutList.value = JSON.parse(saved)
  }
}

const resetShortcutLegacy = (index) => {
  const defaults = {
    'newDiagram': 'Ctrl+N',
    'saveDiagram': 'Ctrl+S',
    'undo': 'Ctrl+Z',
    'redo': 'Ctrl+Y',
    'deleteSelected': 'Delete',
    'zoomIn': 'Ctrl++',
    'zoomOut': 'Ctrl+-'
  }
  shortcutList.value[index].shortcut = defaults[shortcutList.value[index].action]
}

const resetAllShortcutsLegacy = () => {
  const defaults = [
    { action: 'newDiagram', description: '新建流程', shortcut: 'Ctrl+N' },
    { action: 'saveDiagram', description: '保存流程', shortcut: 'Ctrl+S' },
    { action: 'undo', description: '撤销', shortcut: 'Ctrl+Z' },
    { action: 'redo', description: '重做', shortcut: 'Ctrl+Y' },
    { action: 'deleteSelected', description: '删除', shortcut: 'Delete' },
    { action: 'zoomIn', description: '放大', shortcut: 'Ctrl++' },
    { action: 'zoomOut', description: '缩小', shortcut: 'Ctrl+-' }
  ]
  shortcutList.value = defaults
}

const saveShortcutsLegacy = () => {
  localStorage.setItem('workflow_shortcuts', JSON.stringify(shortcutList.value))
  ElMessage.success('快捷键设置已保存')
  shortcutsVisible.value = false
}

// ========== 图例功能 ==========
// ========== 协作编辑功能 ==========
const toggleLock = () => {
  isLocked.value = !isLocked.value
  ElMessage.success(isLocked.value ? '流程已锁定' : '流程已解锁')
}


// ========== 导航功能 ==========
// 快速添加节点
const quickAddNode = (type) => {
  const modeling = bpmnModeler.value.get('modeling')
  const canvas = bpmnModeler.value.get('canvas')
  
  const viewbox = canvas.viewbox()
  const centerX = viewbox.x + viewbox.width / 2
  const centerY = viewbox.y + viewbox.height / 2
  
  const shape = {
    type: type,
    x: centerX,
    y: centerY,
    width: 100,
    height: 80
  }
  
  if (type.includes('Event')) {
    shape.width = 60
    shape.height = 60
  } else if (type.includes('Gateway')) {
    shape.width = 50
    shape.height = 50
  }
  
  modeling.createShape(shape, { x: centerX, y: centerY }, canvas.getRootElement())
  quickAddVisible.value = false
  ElMessage.success('已添加 ' + type)
}

// 显示快速添加菜单
const showQuickAdd = (e) => {
  quickAddX.value = e.clientX
  quickAddY.value = e.clientY
  quickAddVisible.value = true
  
  setTimeout(() => {
    document.addEventListener('click', hideQuickAdd, { once: true })
  }, 100)
}

const hideQuickAdd = () => {
  quickAddVisible.value = false
}

// 双击画布快速添加
const initDoubleClick = () => {
  const canvas = bpmnCanvas.value
  if (!canvas) return
  
  canvas.addEventListener('dblclick', (e) => {
    if (e.target.classList.contains('bpmn-canvas')) {
      showQuickAdd(e)
    }
  })
}

// 在 onMounted 中调用
// initDoubleClick()

</script>

<style scoped lang="scss">
// CSS 变量
:root {
  --palette-width: 260px;
  --properties-panel-width: 340px;
  --header-height: 56px;
}

.workflow-designer {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #fff;
  overflow: hidden;
}

// 顶部工具栏
.designer-header {
  height: var(--header-height);
  padding: 0 20px;
  border-bottom: 1px solid #e4e7ed;
  background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  z-index: 100;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;

    .el-button-group .el-button {
      padding: 8px 12px;
      font-size: 13px;
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;

    .save-status {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      color: #909399;

      .is-loading {
        animation: rotating 1s linear infinite;
      }
    }
  }
}

@keyframes rotating {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

// 主体容器
.designer-container {
  flex: 1;
  display: flex;
  overflow: hidden;
}

// 左侧工具栏
.palette-container {
  width: var(--palette-width);
  border-right: 1px solid #e4e7ed;
  background: #fafafa;
  overflow-y: auto;
  overflow-x: hidden;

  &:hover {
    box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  }

  :deep(.el-collapse) {
    border: none;

    .el-collapse-item {
      border: none;
    }

    .el-collapse-item__header {
      background: #f0f0f0;
      border: none !important;
      padding: 12px 16px;
      font-weight: 600;
      font-size: 13px;
      color: #333;
      transition: all 0.2s;

      &:hover {
        background: #e8e8e8;
        color: #409EFF;
      }

      &.is-active {
        background: #e8f4ff;
        color: #409EFF;
      }
    }

    .el-collapse-item__wrap {
      border: none;
      background: #fafafa;
    }
  }

  .palette-group {
    padding: 12px;
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;

    .palette-item {
      width: 100%;
      aspect-ratio: 1;
      min-height: 64px;
      border: 1px solid #dcdfe6;
      border-radius: 6px;
      background: #fff;
      cursor: pointer;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 4px;
      transition: all 0.25s;

      &:hover {
        border-color: #409EFF;
        background: linear-gradient(135deg, #e6f1ff, #f0f7ff);
        transform: translateY(-3px);
        box-shadow: 0 4px 12px rgba(64, 158, 255, 0.25);
      }

      svg {
        width: 32px;
        height: 32px;
      }

      .palette-label {
        font-size: 11px;
        color: #606266;
        text-align: center;
      }
    }
  }

  // 滚动条美化
  &::-webkit-scrollbar {
    width: 6px;
  }

  &::-webkit-scrollbar-track {
    background: #f0f0f0;
  }

  &::-webkit-scrollbar-thumb {
    background: #c0c4cc;
    border-radius: 3px;
  }
}

// 画布区域
.canvas-container {
  flex: 1;
  position: relative;
  overflow: hidden;
  background:
    linear-gradient(rgba(64, 158, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(64, 158, 255, 0.03) 1px, transparent 1px),
    #f5f5f5;
  background-size: 20px 20px;

  .canvas-controls {
    position: absolute;
    top: 16px;
    left: 16px;
    z-index: 100;
    display: flex;
    gap: 8px;
    background: #fff;
    border-radius: 8px;
    padding: 8px 12px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
    border: 1px solid #e4e7ed;

    .canvas-info {
      font-size: 12px;
      color: #909399;
      display: flex;
      align-items: center;
      gap: 12px;
      padding-right: 12px;
      border-right: 1px solid #e4e7ed;
    }

    .canvas-actions {
      display: flex;
      align-items: center;
      gap: 4px;
    }
  }

  .bpmn-canvas {
    width: 100%;
    height: 100%;
    outline: none;
  }

  // 迷你地图
  .minimap-container {
    position: absolute;
    bottom: 20px;
    right: 20px;
    width: 220px;
    height: 160px;
    background: #fff;
    border: 1px solid #e4e7ed;
    border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
    z-index: 100;
    overflow: hidden;

    .minimap {
      width: 100%;
      height: 100%;
    }

    .minimap-close {
      position: absolute;
      top: 4px;
      right: 4px;
      width: 24px;
      height: 24px;
      padding: 0;
      border-radius: 4px;
      font-size: 14px;
    }
  }
}

// 右侧属性面板
.properties-panel-container {
  width: var(--properties-panel-width);
  border-left: 1px solid #e4e7ed;
  background: #fafafa;
  display: flex;
  flex-direction: column;

  .properties-panel-header {
    height: 44px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 0 16px;
    background: #f0f0f0;
    border-bottom: 1px solid #e4e7ed;
    font-weight: 600;
    font-size: 14px;
    color: #333;
  }

  .properties-panel-content {
    flex: 1;
    overflow-y: auto;
  }

  // 滚动条美化
  &::-webkit-scrollbar {
    width: 6px;
  }

  &::-webkit-scrollbar-track {
    background: #f0f0f0;
  }

  &::-webkit-scrollbar-thumb {
    background: #c0c4cc;
    border-radius: 3px;
  }
}

.properties-panel-container :deep(.bio-properties-panel) {
  background: transparent;
}

// 统计卡片
.stat-card-container {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.stat-card {
  background: linear-gradient(135deg, #f5f7fa, #ffffff);
  border-radius: 8px;
  padding: 16px;
  text-align: center;
  border: 1px solid #e4e7ed;
  transition: all 0.3s;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  .stat-value {
    font-size: 28px;
    font-weight: bold;
    color: #409EFF;
  }

  .stat-label {
    font-size: 12px;
    color: #909399;
    margin-top: 6px;
  }
}

// 上下文菜单
.context-menu {
  position: fixed;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  z-index: 9999;
  padding: 8px 0;
  min-width: 150px;

  ul {
    list-style: none;
    margin: 0;
    padding: 0;
  }

  li {
    padding: 8px 16px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    color: #606266;

    &:hover {
      background: #f5f7fa;
    }
  }

  .divider {
    height: 1px;
    background: #ebeef5;
    margin: 8px 0;
  }
}

// 辅助类
.mr-2 { margin-right: 8px; }
.ml-2 { margin-left: 8px; }
.mt-2 { margin-top: 8px; }
.mb-2 { margin-bottom: 8px; }
.mb-4 { margin-bottom: 16px; }

// 表单提示
.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

// 响应式
@media (max-width: 1400px) {
  :root {
    --palette-width: 220px;
    --properties-panel-width: 300px;
  }
}

@media (max-width: 1200px) {
  :root {
    --palette-width: 180px;
  }
}
</style>
