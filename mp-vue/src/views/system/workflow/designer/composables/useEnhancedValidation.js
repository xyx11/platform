/**
 * 增强的 BPMN 验证功能组合式函数
 * 提供更全面和实时的流程验证
 */
import { ref, watch } from 'vue'
import { validateBpmn } from '../utils/bpmnValidator'

export function useEnhancedValidation() {
  const validationResults = ref({
    isValid: true,
    errors: [],
    warnings: [],
    info: []
  })

  const isValidationRunning = ref(false)

  /**
   * 执行增强验证
   * @param {string} xml - BPMN XML 字符串
   * @param {Object} options - 验证选项
   * @returns {Object} 验证结果
   */
  const validate = async (xml, options = {}) => {
    if (!xml) {
      return {
        isValid: false,
        errors: ['流程数据为空'],
        warnings: [],
        info: []
      }
    }

    isValidationRunning.value = true

    try {
      // 基础验证
      const basicResult = validateBpmn(xml, options)

      // 增强验证规则
      const enhancedErrors = []
      const enhancedWarnings = []

      // 1. 检查流程变量命名规范
      const variableErrors = checkVariableNaming(xml)
      if (variableErrors.length > 0) {
        enhancedErrors.push(...variableErrors)
      }

      // 2. 检查任务名称规范
      const taskErrors = checkTaskNaming(xml)
      if (taskErrors.length > 0) {
        enhancedErrors.push(...taskErrors)
      }

      // 3. 检查网关配置
      const gatewayWarnings = checkGatewayConfig(xml)
      if (gatewayWarnings.length > 0) {
        enhancedWarnings.push(...gatewayWarnings)
      }

      // 4. 检查数据流完整性
      const dataFlowWarnings = checkDataFlow(xml)
      if (dataFlowWarnings.length > 0) {
        enhancedWarnings.push(...dataFlowWarnings)
      }

      // 5. 检查循环路径
      const cycleWarnings = checkForCycles(xml)
      if (cycleWarnings.length > 0) {
        enhancedWarnings.push(...cycleWarnings)
      }

      // 合并结果
      const finalResult = {
        isValid: basicResult.valid && enhancedErrors.length === 0,
        errors: [...basicResult.errors, ...enhancedErrors],
        warnings: [...basicResult.warnings, ...enhancedWarnings],
        info: basicResult.info || []
      }

      validationResults.value = finalResult
      return finalResult

    } catch (error) {
      console.error('增强验证失败:', error)
      return {
        isValid: false,
        errors: ['验证过程中发生错误: ' + error.message],
        warnings: [],
        info: []
      }
    } finally {
      isValidationRunning.value = false
    }
  }

  /**
   * 检查流程变量命名规范
   */
  function checkVariableNaming(xml) {
    const errors = []
    try {
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(xml, 'text/xml')
      const process = xmlDoc.getElementsByTagName('bpmn:process')[0]

      if (process) {
        const variables = process.getElementsByTagName('bpmn:variable')
        for (let i = 0; i < variables.length; i++) {
          const variable = variables[i]
          const name = variable.getAttribute('name')

          if (name && name.length > 0) {
            // 检查命名是否符合规范（小写字母开头，只包含字母数字下划线）
            if (!/^[a-z][a-zA-Z0-9_]*$/.test(name)) {
              errors.push(`流程变量 "${name}" 命名不规范，应使用小写字母开头的字母数字下划线格式`)
            }
          }
        }
      }
    } catch (e) {
      errors.push('变量命名检查失败: ' + e.message)
    }

    return errors
  }

  /**
   * 检查任务命名规范
   */
  function checkTaskNaming(xml) {
    const errors = []
    try {
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(xml, 'text/xml')

      // 检查用户任务
      const userTasks = xmlDoc.getElementsByTagName('bpmn:userTask')
      for (let i = 0; i < userTasks.length; i++) {
        const task = userTasks[i]
        const name = task.getAttribute('name')

        if (!name || name.trim() === '') {
          errors.push(`用户任务 ${i+1} 缺少名称`)
        } else if (name.length > 50) {
          errors.push(`用户任务 "${name}" 名称过长（超过50字符）`)
        }
      }

      // 检查服务任务
      const serviceTasks = xmlDoc.getElementsByTagName('bpmn:serviceTask')
      for (let i = 0; i < serviceTasks.length; i++) {
        const task = serviceTasks[i]
        const name = task.getAttribute('name')

        if (!name || name.trim() === '') {
          errors.push(`服务任务 ${i+1} 缺少名称`)
        } else if (name.length > 50) {
          errors.push(`服务任务 "${name}" 名称过长（超过50字符）`)
        }
      }

    } catch (e) {
      errors.push('任务命名检查失败: ' + e.message)
    }

    return errors
  }

  /**
   * 检查网关配置
   */
  function checkGatewayConfig(xml) {
    const warnings = []
    try {
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(xml, 'text/xml')

      // 检查排他网关
      const exclusiveGateways = xmlDoc.getElementsByTagName('bpmn:exclusiveGateway')
      for (let i = 0; i < exclusiveGateways.length; i++) {
        const gateway = exclusiveGateways[i]
        const outgoing = gateway.getElementsByTagName('bpmn:outgoing')

        if (outgoing.length === 0) {
          warnings.push(`排他网关 "${gateway.getAttribute('name') || '无名网关'}" 没有输出流`)
        }
      }

      // 检查并行网关
      const parallelGateways = xmlDoc.getElementsByTagName('bpmn:parallelGateway')
      for (let i = 0; i < parallelGateways.length; i++) {
        const gateway = parallelGateways[i]
        const outgoing = gateway.getElementsByTagName('bpmn:outgoing')

        if (outgoing.length === 0) {
          warnings.push(`并行网关 "${gateway.getAttribute('name') || '无名网关'}" 没有输出流`)
        }
      }

    } catch (e) {
      warnings.push('网关配置检查失败: ' + e.message)
    }

    return warnings
  }

  /**
   * 检查数据流完整性
   */
  function checkDataFlow(xml) {
    const warnings = []
    try {
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(xml, 'text/xml')

      // 检查是否有未使用的流程变量
      const process = xmlDoc.getElementsByTagName('bpmn:process')[0]
      if (process) {
        const variables = process.getElementsByTagName('bpmn:variable')
        if (variables.length > 0) {
          // 简单检查：如果流程变量被引用，则视为有效
          // 这里可以扩展更复杂的引用检查逻辑
        }
      }

    } catch (e) {
      warnings.push('数据流检查失败: ' + e.message)
    }

    return warnings
  }

  /**
   * 检查循环路径
   */
  function checkForCycles(xml) {
    const warnings = []
    try {
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(xml, 'text/xml')

      // 检查是否有循环路径（简单实现）
      const sequenceFlows = xmlDoc.getElementsByTagName('bpmn:sequenceFlow')
      const flowMap = new Map()

      for (let i = 0; i < sequenceFlows.length; i++) {
        const flow = sequenceFlows[i]
        const source = flow.getAttribute('sourceRef')
        const target = flow.getAttribute('targetRef')

        if (source && target) {
          if (!flowMap.has(source)) {
            flowMap.set(source, [])
          }
          flowMap.get(source).push(target)
        }
      }

      // 简单循环检测（只检测直接循环）
      for (const [source, targets] of flowMap.entries()) {
        if (targets.includes(source)) {
          warnings.push(`检测到从节点 "${source}" 到自身的循环路径`)
        }
      }

    } catch (e) {
      warnings.push('循环检测失败: ' + e.message)
    }

    return warnings
  }

  /**
   * 实时验证（防抖）
   */
  const debouncedValidate = debounce(validate, 500)

  /**
   * 防抖函数
   */
  function debounce(func, wait) {
    let timeout
    return function executedFunction(...args) {
      const later = () => {
        clearTimeout(timeout)
        func(...args)
      }
      clearTimeout(timeout)
      timeout = setTimeout(later, wait)
    }
  }

  return {
    validationResults,
    isValidationRunning,
    validate,
    debouncedValidate
  }
}