package com.projectpilot.service;

import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.cache.ProjectCacheService;
import com.projectpilot.service.impl.ConditionEvaluator;
import com.projectpilot.service.impl.WorkflowExecutionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowExecutionServiceImplTest {

    @Mock private WorkflowExecutionMapper executionMapper;
    @Mock private WorkflowMapper workflowMapper;
    @Mock private WorkflowService workflowService;
    @Mock private TaskMapper taskMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private LeadMapper leadMapper;
    @Mock private ClientMapper clientMapper;
    @Mock private SmartNotificationService notificationService;
    @Mock private ProjectCacheService projectCacheService;
    @Mock private ConditionEvaluator conditionEvaluator;
    @InjectMocks private WorkflowExecutionServiceImpl executionService;

    @BeforeEach
    void setUp() {
        lenient().when(conditionEvaluator.evaluate(nullable(String.class), any(), anyMap())).thenReturn(true);
    }

    @Test
    void executeWorkflow_nullWorkflow() {
        when(workflowMapper.selectById(1L)).thenReturn(null);
        assertThrows(RuntimeException.class, () -> executionService.executeWorkflow(1L, Map.of()));
    }

    @Test
    void executeWorkflow_disabledWorkflow() {
        Workflow wf = new Workflow();
        wf.setId(1L);
        wf.setStatus(0); // disabled
        when(workflowMapper.selectById(1L)).thenReturn(wf);
        assertThrows(RuntimeException.class, () -> executionService.executeWorkflow(1L, Map.of()));
    }

    @Test
    void executeWorkflow_success_noActions() {
        Workflow wf = new Workflow();
        wf.setId(1L);
        wf.setStatus(1);
        wf.setActions(null);
        when(workflowMapper.selectById(1L)).thenReturn(wf);
        when(executionMapper.insert(any())).thenReturn(1);
        when(executionMapper.updateById(any())).thenReturn(1);

        WorkflowExecution result = executionService.executeWorkflow(1L, Map.of("key", "val"));
        assertEquals("completed", result.getExecutionStatus());
    }

    @Test
    void executeWorkflow_createTaskAction() {
        Workflow wf = new Workflow();
        wf.setId(1L);
        wf.setStatus(1);
        wf.setActions(List.of(Map.of("type", "create_task", "title", "Auto Task")));
        when(workflowMapper.selectById(1L)).thenReturn(wf);
        when(executionMapper.insert(any())).thenReturn(1);
        when(executionMapper.updateById(any())).thenReturn(1);
        when(taskMapper.insert(any())).thenReturn(1);

        WorkflowExecution result = executionService.executeWorkflow(1L, Map.of());
        assertEquals("completed", result.getExecutionStatus());
        verify(taskMapper).insert(any(Task.class));
    }

    @Test
    void cancelExecution_success() {
        WorkflowExecution exec = new WorkflowExecution();
        exec.setId(1L);
        exec.setExecutionStatus("running");
        when(executionMapper.selectById(1L)).thenReturn(exec);
        when(executionMapper.updateById(any())).thenReturn(1);

        assertTrue(executionService.cancelExecution(1L));
    }

    @Test
    void cancelExecution_notRunning() {
        WorkflowExecution exec = new WorkflowExecution();
        exec.setId(1L);
        exec.setExecutionStatus("completed");
        when(executionMapper.selectById(1L)).thenReturn(exec);

        assertFalse(executionService.cancelExecution(1L));
    }

    @Test
    void cancelExecution_notFound() {
        when(executionMapper.selectById(99L)).thenReturn(null);
        assertFalse(executionService.cancelExecution(99L));
    }

    @Test
    void retryExecution_notFound() {
        when(executionMapper.selectById(99L)).thenReturn(null);
        assertThrows(RuntimeException.class, () -> executionService.retryExecution(99L));
    }

    @Test
    void getExecutionDetail_success() {
        WorkflowExecution exec = new WorkflowExecution();
        exec.setId(1L);
        when(executionMapper.selectById(1L)).thenReturn(exec);
        assertEquals(1L, executionService.getExecutionDetail(1L).getId());
    }
}
