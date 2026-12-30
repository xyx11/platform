# Workflow Developer Skill

## Description
This skill helps developers work with the workflow and form designer components of the micro-platform. It provides guidance on BPMN processes, form definitions, and integration with the system.

## Capabilities
- Explain workflow process design patterns
- Help with form definition creation and configuration
- Assist with BPMN element usage and best practices
- Provide guidance on integrating forms with workflow processes
- Help troubleshoot workflow-related issues

## Usage Examples
- "Explain how to create a user task in BPMN"
- "How do I configure form binding for a workflow?"
- "What are the different types of BPMN elements available?"
- "How do I implement a multi-user approval workflow?"

## Key Components
1. **BPMN Elements**: Start events, user tasks, service tasks, gateways, etc.
2. **Form Integration**: How forms connect to workflow processes
3. **Process Definitions**: Creating and managing workflow processes
4. **Task Assignment**: User assignment and role-based task routing

## Technical Context
The platform uses Flowable BPMN engine for workflow management with:
- Process definition key and task definition key mapping
- Form binding entities (WfFormBinding, WorkflowFormBinding)
- Support for both start forms and task forms
- Integration with the system's authentication and authorization