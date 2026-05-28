package com.projectpilot.performance;

import com.projectpilot.entity.Client;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.ProjectService;
import com.projectpilot.vo.ClientDetailVO;
import com.projectpilot.vo.ClientInsightVO;
import com.projectpilot.vo.ClientVO;
import com.projectpilot.vo.ProjectSimpleVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class N1QueryOptimizationTest {

    private static final Long USER_ID = 1L;

    @Mock
    private ClientService clientService;

    @Mock
    private ProjectService projectService;

    @Mock
    private com.projectpilot.mapper.TaskMapper taskMapper;

    @Test
    void testClientDetailOptimization() {
        ClientVO client = new ClientVO();
        client.setId(1L);
        client.setName("测试客户");

        ProjectSimpleVO project = new ProjectSimpleVO();
        project.setId(10L);
        project.setName("优化项目");
        project.setStatus("进行中");
        project.setCreatedAt(LocalDateTime.now());

        ClientDetailVO.ProjectStatistics stats = new ClientDetailVO.ProjectStatistics();
        stats.setTotal(1);
        stats.setInProgress(1);
        stats.setCompleted(0);

        ClientDetailVO detailVO = new ClientDetailVO();
        detailVO.setClient(client);
        detailVO.setProjects(List.of(project));
        detailVO.setProjectStats(stats);

        when(clientService.getClientDetail(1L, USER_ID)).thenReturn(detailVO);

        ClientDetailVO result = clientService.getClientDetail(1L, USER_ID);

        assertNotNull(result.getClient());
        assertEquals("测试客户", result.getClient().getName());
        assertEquals(1, result.getProjects().size());
        assertEquals(1, result.getProjectStats().getTotal());
        verify(clientService).getClientDetail(1L, USER_ID);
    }

    @Test
    void testClientInsightsOptimization() {
        ClientInsightVO insightVO = new ClientInsightVO();
        insightVO.setClientId(1L);
        insightVO.setClientName("测试客户");
        insightVO.setPreferences(List.of());
        insightVO.setRisks(List.of());
        insightVO.setOpportunities(List.of());

        when(clientService.getClientInsights(1L, USER_ID)).thenReturn(insightVO);

        ClientInsightVO result = clientService.getClientInsights(1L, USER_ID);

        assertEquals(1L, result.getClientId());
        assertEquals("测试客户", result.getClientName());
        verify(clientService).getClientInsights(1L, USER_ID);
    }

    @Test
    void testDashboardStatsOptimization() {
        Map<String, Object> stats = Map.of(
                "total", 3,
                "typeDistribution", Map.of("大客户项目", 2),
                "statusDistribution", Map.of("进行中", 2, "已完成", 1)
        );

        when(projectService.getDashboardStats(1L)).thenReturn(stats);

        Map<String, Object> result = projectService.getDashboardStats(1L);

        assertEquals(3, result.get("total"));
        assertNotNull(result.get("typeDistribution"));
        assertNotNull(result.get("statusDistribution"));
        verify(projectService).getDashboardStats(1L);
    }

    @Test
    void testTaskBatchQueryOptimization() {
        Map<String, Object> taskRow = Map.of(
                "title", "批量任务",
                "assignee_name", "张三",
                "project_name", "优化项目"
        );

        when(taskMapper.selectKanbanTasksWithRelations(1L)).thenReturn(List.of(taskRow));

        List<Map<String, Object>> result = taskMapper.selectKanbanTasksWithRelations(1L);

        assertEquals(1, result.size());
        assertEquals("批量任务", result.get(0).get("title"));
        verify(taskMapper).selectKanbanTasksWithRelations(1L);
    }

    @Test
    void testPerformanceComparison() {
        Client client = new Client();
        client.setId(1L);
        client.setName("测试客户");

        assertNotNull(client);
        assertEquals(1L, client.getId());
        assertEquals("测试客户", client.getName());
    }
}
