/**
 * 增强的流程元素操作组合式函数
 * 提供更丰富的 BPMN 元素操作和管理功能
 */
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { BPMN_ELEMENTS, ACTION_TO_ELEMENT, ACTION_MESSAGES, SKIP_SUCCESS_ACTIONS } from '../constants/bpmnElements'
import { logger } from '@/utils/logger'

/**
 * 增强的流程元素操作
 * @param {Ref<Object>} bpmnModeler - BPMN Modeler 引用
 * @returns {Object} 元素操作 API
 */
export function useEnhancedFlowElements(bpmnModeler) {
  const selectedNode = ref(null)
  const elementHistory = ref([])

  /**
   * 获取画布中心位置
   */
  const getCanvasCenter = () => {
    if (!bpmnModeler.value) return { x: 0, y: 0 }
    const canvas = bpmnModeler.value.get('canvas')
    const viewbox = canvas.viewbox()
    return {
      x: viewbox.x + viewbox.width / 2,
      y: viewbox.y + viewbox.height / 2
    }
  }

  /**
   * 创建 BPMN 元素
   */
  const createBpmnElement = (type, name, position, extraProps = {}) => {
    if (!bpmnModeler.value) return

    const modeling = bpmnModeler.value.get('modeling')
    const canvas = bpmnModeler.value.get('canvas')
    const rootElement = canvas.getRootElement()

    const shape = { type, name, ...extraProps }
    const element = modeling.createShape(shape, position, rootElement)

    // 添加创建元素的视觉反馈
    if (element) {
      const selection = bpmnModeler.value.get('selection')
      selection.select(element)

      // 记录历史
      elementHistory.value.push({
        id: element.id,
        type: element.type,
        name: element.name,
        timestamp: Date.now()
      })
    }

    return element
  }

  /**
   * 创建带有属性的 BPMN 元素
   */
  const createBpmnElementWithProperties = (type, properties) => {
    if (!bpmnModeler.value) return null

    try {
      const center = getCanvasCenter()
      const config = BPMN_ELEMENTS[type]

      if (!config) {
        ElMessage.error('不支持的元素类型：' + type)
        return null
      }

      const element = createBpmnElement(
        config.type,
        config.name,
        { x: center.x + config.offset.x, y: center.y + config.offset.y },
        { ...config, ...properties }
      )

      if (element) {
        ElMessage.success({
          message: '已创建 ' + config.name,
          duration: 1500,
          showClose: true
        })
      }

      return element
    } catch (error) {
      logger.error('创建元素失败:', error)
      ElMessage.error('创建元素失败：' + error.message)
      return null
    }
  }

  /**
   * 批量创建元素
   */
  const createMultipleElements = (elementsConfig) => {
    if (!bpmnModeler.value || !Array.isArray(elementsConfig)) return []

    const createdElements = []

    elementsConfig.forEach((config, index) => {
      try {
        const center = getCanvasCenter()
        const position = {
          x: center.x + config.offset?.x || 0,
          y: center.y + config.offset?.y || 0
        }

        const element = createBpmnElement(config.type, config.name, position, config)
        if (element) {
          createdElements.push(element)
        }
      } catch (error) {
        logger.error('批量创建元素失败:', error)
        ElMessage.error('批量创建元素失败：' + error.message)
      }
    })

    return createdElements
  }

  /**
   * 获取所有支持的 BPMN 元素类型
   */
  const getAllSupportedElements = () => {
    return Object.keys(BPMN_ELEMENTS).map(key => ({
      key,
      ...BPMN_ELEMENTS[key]
    }))
  }

  /**
   * 获取元素类型分组
   */
  const getElementGroups = () => {
    return {
      events: ['START_EVENT', 'TIMER_START', 'MESSAGE_START', 'END_EVENT', 'MESSAGE_END', 'ERROR_END', 'TERMINATE_END'],
      tasks: ['USER_TASK', 'SERVICE_TASK', 'SCRIPT_TASK', 'SEND_TASK', 'RECEIVE_TASK', 'MANUAL_TASK', 'BUSINESS_RULE_TASK'],
      gateways: ['EXCLUSIVE_GATEWAY', 'PARALLEL_GATEWAY', 'INCLUSIVE_GATEWAY', 'EVENT_GATEWAY'],
      data: ['DATA_OBJECT', 'DATA_STORE'],
      subprocesses: ['SUBPROCESS', 'TRANSACTION', 'EVENT_SUBPROCESS']
    }
  }

  /**
   * 检查元素是否为特定类型
   */
  const isElementType = (element, type) => {
    if (!element || !element.type) return false
    return element.type.includes(type)
  }

  /**
   * 获取所有已创建的元素历史
   */
  const getElementsHistory = () => {
    return elementHistory.value
  }

  /**
   * 清除元素历史
   */
  const clearHistory = () => {
    elementHistory.value = []
  }

  /**
   * 处理工具栏点击
   */
  const handlePaletteClick = (action) => {
    // 处理连接类操作
    if (ACTION_MESSAGES[action]) {
      ElMessage.info(ACTION_MESSAGES[action])
      return
    }

    // 获取元素配置
    const elementKey = ACTION_TO_ELEMENT[action]
    if (!elementKey || !BPMN_ELEMENTS[elementKey]) {
      ElMessage.warning('未知操作：' + action)
      return
    }

    const config = BPMN_ELEMENTS[elementKey]
    const center = getCanvasCenter()
    const position = {
      x: center.x + config.offset.x,
      y: center.y + config.offset.y
    }

    try {
      const element = createBpmnElement(config.type, config.name, position, config)

      // 显示成功提示（连接类操作除外）
      if (!SKIP_SUCCESS_ACTIONS.includes(action)) {
        ElMessage.success({
          message: '已添加 ' + config.name,
          duration: 1500,
          showClose: true
        })
      }

      // 元素创建后自动选中
      if (element && bpmnModeler.value) {
        const selection = bpmnModeler.value.get('selection')
        selection.select(element)
      }
    } catch (err) {
      logger.error('创建元素失败:', err)
      ElMessage.error('创建元素失败：' + err.message)
    }
  }

  /**
   * 处理拖拽创建元素
   */
  const handleDragCreate = (elementData, position) => {
    if (!bpmnModeler.value) return

    try {
      const element = createBpmnElement(elementData.type, elementData.name, position, elementData)

      // 添加拖拽反馈
      ElMessage.success({
        message: '元素已拖拽创建',
        duration: 1000,
        showClose: true
      })

      return element
    } catch (err) {
      logger.error('拖拽创建元素失败:', err)
      ElMessage.error('拖拽创建元素失败：' + err.message)
      return null
    }
  }

  /**
   * 删除选中元素
   */
  const deleteSelected = () => {
    if (!bpmnModeler.value) return

    const modeling = bpmnModeler.value.get('modeling')
    const selection = bpmnModeler.value.get('selection')
    const selected = selection.get()

    if (selected.length > 0) {
      modeling.removeElements(selected)
      ElMessage.success('已删除')
    } else {
      ElMessage.warning('请先选择要删除的元素')
    }
  }

  /**
   * 撤销
   */
  const undo = () => {
    if (!bpmnModeler.value) return
    bpmnModeler.value.get('commandStack').undo()
    ElMessage.success('已撤销')
  }

  /**
   * 重做
   */
  const redo = () => {
    if (!bpmnModeler.value) return
    bpmnModeler.value.get('commandStack').redo()
    ElMessage.success('已重做')
  }

  /**
   * 缩放控制
   */
  const zoom = (action) => {
    if (!bpmnModeler.value) return
    const canvas = bpmnModeler.value.get('canvas')
    const actions = {
      in: 'step-in',
      out: 'step-out',
      fit: 'fit-viewport'
    }
    canvas.zoom(actions[action] || 'step-in')
  }

  const zoomIn = () => zoom('in')
  const zoomOut = () => zoom('out')
  const zoomFit = () => zoom('fit')

  /**
   * 设置缩放比例
   */
  const setZoom = (percent) => {
    if (!bpmnModeler.value) return
    const canvas = bpmnModeler.value.get('canvas')
    const viewbox = canvas.viewbox()
    const scale = percent / 100
    canvas.zoom(viewbox.scale / scale)
  }

  /**
   * 更新节点属性
   */
  const updateNodeProperties = (nodeData) => {
    if (!bpmnModeler.value || !nodeData) return false

    const elementRegistry = bpmnModeler.value.get('elementRegistry')
    const modeling = bpmnModeler.value.get('modeling')
    const element = elementRegistry.get(nodeData.id)

    if (!element) return false

    const bo = element.businessObject
    const updates = {
      name: nodeData.name || ''
    }

    // 用户任务属性
    if (nodeData.type?.includes('UserTask')) {
      updates.assignee = nodeData.assignee || ''
      if (nodeData.assigneeType) {
        updates['camunda:assigneeType'] = nodeData.assigneeType
      }
    }

    // 服务任务属性
    if (nodeData.type?.includes('ServiceTask')) {
      updates['camunda:class'] = nodeData.serviceClass || ''
      if (nodeData.method) {
        updates['camunda:method'] = nodeData.method
      }
      if (nodeData.resultVariable) {
        updates['camunda:resultVariable'] = nodeData.resultVariable
      }
    }

    // 文档注释
    if (nodeData.documentation) {
      updates.documentation = [{ body: nodeData.documentation }]
    }

    // 定时器表达式
    if (nodeData.timerExpression) {
      updates.eventDefinitions = [{
        $type: 'bpmn:TimerEventDefinition',
        timeDuration: { body: nodeData.timerExpression }
      }]
    }

    // 条件表达式
    if (nodeData.conditionExpression !== undefined) {
      updates.conditionExpression = { body: nodeData.conditionExpression }
    }

    // 增加对更多 BPMN 元素属性的支持
    if (nodeData.type?.includes('Task') || nodeData.type?.includes('Gateway')) {
      // 为任务和网关添加更多通用属性
      if (nodeData.isAsync !== undefined) {
        updates.isAsync = nodeData.isAsync
      }
      if (nodeData.priority) {
        updates.priority = nodeData.priority
      }
    }

    // 处理子流程属性
    if (nodeData.type?.includes('SubProcess')) {
      if (nodeData.triggeredByEvent !== undefined) {
        updates.triggeredByEvent = nodeData.triggeredByEvent
      }
    }

    // 处理流程属性
    if (nodeData.type === 'bpmn:Process') {
      if (nodeData.executable !== undefined) {
        updates.executable = nodeData.executable
      }
    }

    // 添加更多 BPMN 元素类型支持
    if (nodeData.type?.includes('BusinessRuleTask')) {
      updates['camunda:ruleKey'] = nodeData.ruleKey || ''
      updates['camunda:decisionRef'] = nodeData.decisionRef || ''
      updates['camunda:decisionRefBinding'] = nodeData.decisionRefBinding || 'latest'
    }

    if (nodeData.type?.includes('ManualTask')) {
      updates.isAsync = nodeData.isAsync
    }

    if (nodeData.type?.includes('ReceiveTask')) {
      updates.messageRef = nodeData.messageRef || ''
      updates.instantiate = nodeData.instantiate || false
    }

    modeling.updateProperties(element, updates)
    return true
  }

  /**
   * 获取节点属性
   */
  const getNodeProperties = (nodeId) => {
    if (!bpmnModeler.value || !nodeId) return null

    const elementRegistry = bpmnModeler.value.get('elementRegistry')
    const element = elementRegistry.get(nodeId)

    if (!element) return null

    const bo = element.businessObject
    return {
      id: bo.id,
      name: bo.name || '',
      type: bo.$type,
      assignee: bo.assignee || '',
      assigneeType: bo['camunda:assigneeType'] || 'user',
      serviceClass: bo['camunda:class'] || '',
      method: bo['camunda:method'] || '',
      resultVariable: bo['camunda:resultVariable'] || '',
      documentation: bo.documentation?.[0]?.body || '',
      timerExpression: bo.eventDefinitions?.[0]?.timeDuration?.body || '',
      conditionExpression: bo.conditionExpression?.body || '',
      ruleKey: bo['camunda:ruleKey'] || '',
      decisionRef: bo['camunda:decisionRef'] || '',
      decisionRefBinding: bo['camunda:decisionRefBinding'] || 'latest',
      messageRef: bo['camunda:messageRef'] || '',
      instantiate: bo['camunda:instantiate'] || false,
      isAsync: bo.isAsync || false,
      priority: bo.priority || ''
    }
  }

  return {
    // 状态
    selectedNode,
    elementHistory,

    // 基础方法
    handlePaletteClick,
    handleDragCreate,
    deleteSelected,
    undo,
    redo,
    zoomIn,
    zoomOut,
    zoomFit,
    setZoom,
    updateNodeProperties,
    getNodeProperties,
    createBpmnElement,
    getCanvasCenter,

    // 增强方法
    createBpmnElementWithProperties,
    createMultipleElements,
    getAllSupportedElements,
    getElementGroups,
    isElementType,
    getElementsHistory,
    clearHistory
  }
}