package com.micro.platform.system.service;

import cn.dev33.satoken.stp.StpUtil;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.mapper.FormDefinitionMapper;
import com.micro.platform.system.mapper.SysDeptMapper;
import com.micro.platform.system.mapper.SysPostMapper;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.mapper.WorkflowFormBindingMapper;
import com.micro.platform.system.service.impl.WorkflowServiceImpl;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceImplAuthorizationTest {

    @Mock
    private RuntimeService runtimeService;
    @Mock
    private TaskService taskService;
    @Mock
    private HistoryService historyService;
    @Mock
    private RepositoryService repositoryService;
    @Mock
    private WorkflowFormBindingMapper workflowFormBindingMapper;
    @Mock
    private FormDefinitionMapper formDefinitionMapper;
    @Mock
    private SysDeptMapper sysDeptMapper;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SysPostMapper sysPostMapper;
    @Mock
    private TaskQuery taskQuery;
    @Mock
    private Task task;

    @InjectMocks
    private WorkflowServiceImpl workflowService;

    @Test
    void legacyCompleteTaskRejectsNonAssignee() {
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.taskId("task-1")).thenReturn(taskQuery);
        when(taskQuery.singleResult()).thenReturn(task);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginId).thenReturn(7L);
            when(task.getAssignee()).thenReturn("someone-else");

            BusinessException error = assertThrows(BusinessException.class,
                    () -> workflowService.completeTask("task-1", java.util.Map.of()));

            assertEquals(403, error.getCode());
            verify(taskService, never()).complete(anyString(), anyMap());
        }
    }
}
