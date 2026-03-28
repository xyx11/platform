#!/bin/bash

echo "=== 工作流功能测试 ==="

# 检查系统是否已启动
echo "检查系统服务状态..."

# 查看是否有运行中的Java进程
if pgrep -f "java.*mp-" > /dev/null; then
    echo "系统服务正在运行"
else
    echo "系统服务未运行，请先启动服务"
    echo "可以使用以下命令启动："
    echo "./start-all.sh"
    exit 1
fi

# 检查服务是否启动完成
echo "等待服务启动完成..."
sleep 5

# 测试工作流API
echo "测试工作流部署接口..."
curl -X POST "http://localhost:8082/system/workflow/deploy" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer test-token" \
  -d '{
    "name": "TestProcess",
    "bpmnXml": "<?xml version=\"1.0\" encoding=\"UTF-8\"?><definitions xmlns=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\" xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\" id=\"Definitions_1\" targetNamespace=\"http://bpmn.io/schema/bpmn\"><process id=\"TestProcess\" isExecutable=\"true\"><startEvent id=\"StartEvent_1\" name=\"开始\"><outgoing>SequenceFlow_1</outgoing></startEvent><userTask id=\"UserTask_1\" name=\"审批任务\"><incoming>SequenceFlow_1</incoming><outgoing>SequenceFlow_2</outgoing></userTask><endEvent id=\"EndEvent_1\" name=\"结束\"><incoming>SequenceFlow_2</incoming></endEvent><sequenceFlow id=\"SequenceFlow_1\" sourceRef=\"StartEvent_1\" targetRef=\"UserTask_1\" /><sequenceFlow id=\"SequenceFlow_2\" sourceRef=\"UserTask_1\" targetRef=\"EndEvent_1\" /></process></definitions>"
  }' 2>/dev/null

echo ""
echo "测试完成。如果服务运行正常，应该能看到部署响应。"
echo "实际测试需要完整的系统环境和数据库配置。"