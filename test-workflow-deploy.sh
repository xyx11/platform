#!/bin/bash

# 测试工作流部署
echo "开始测试工作流部署功能..."

# 获取访问令牌（假设已登录）
echo "请确保系统已启动并可以访问"
echo "请使用以下API端点进行测试："
echo "POST /system/workflow/deploy"
echo "参数：name=TestProcess, bpmnXml=流程定义XML内容"

echo "测试流程定义内容："
cat /tmp/test-workflow.bpmn20.xml

echo ""
echo "部署后可以使用以下API测试流程实例："
echo "POST /system/workflow/start/{processDefinitionKey}"
echo "GET /system/workflow/todo"
echo "POST /system/workflow/complete/{taskId}"