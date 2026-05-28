package com.projectpilot.service;

import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.service.impl.ProjectHealthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectHealthServiceImplTest {

    @Mock private ProjectHealthMapper healthMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private TaskMapper taskMapper;
    @Mock private RiskMapper riskMapper;
    @Mock private QwenService qwenService;
    @InjectMocks private ProjectHealthServiceImpl healthService;

    private Project mockProject() {
        Project p = new Project();
        p.setId(1L);
        p.setName("Test");
        p.setStatus("进行中");
        p.setStartDate(LocalDate.now().minusDays(30));
        p.setEndDate(LocalDate.now().plusDays(30));
        p.setBudget(BigDecimal.valueOf(100000));
        p.setActualCost(BigDecimal.valueOf(50000));
        return p;
    }

    @Test
    void calculateProjectHealth_projectNotFound() {
        when(projectMapper.selectById(99L)).thenReturn(null);
        assertThrows(RuntimeException.class, () -> healthService.calculateProjectHealth(99L));
    }

    @Test
    void calculateProjectHealth_success() {
        Project project = mockProject();
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(taskMapper.selectList(any())).thenReturn(List.of());
        when(riskMapper.selectCount(any())).thenReturn(0L);
        when(riskMapper.selectList(any())).thenReturn(List.of());
        when(qwenService.chat(anyString())).thenReturn("AI预测结果");
        when(healthMapper.insert(any())).thenReturn(1);

        ProjectHealthMetrics result = healthService.calculateProjectHealth(1L);
        assertNotNull(result);
        assertNotNull(result.getHealthScore());
    }

    @Test
    void getHealthConfig_returnsDefaults() {
        Map<String, Object> config = healthService.getHealthConfig(1L);
        assertEquals(0.25, config.get("scheduleWeight"));
        assertEquals(0.20, config.get("budgetWeight"));
        assertEquals(0.20, config.get("riskWeight"));
        assertEquals(0.25, config.get("taskWeight"));
        assertEquals(0.10, config.get("teamWeight"));
        assertNotNull(config.get("thresholds"));
        assertEquals(1L, config.get("projectId"));
    }

    @Test
    void setHealthThresholds_projectNotFound() {
        when(projectMapper.selectById(99L)).thenReturn(null);
        assertThrows(RuntimeException.class, () ->
                healthService.setHealthThresholds(99L, Map.of("healthy", BigDecimal.valueOf(80))));
    }

    @Test
    void setHealthThresholds_success() {
        when(projectMapper.selectById(1L)).thenReturn(mockProject());
        assertDoesNotThrow(() ->
                healthService.setHealthThresholds(1L, Map.of("healthy", BigDecimal.valueOf(80))));
    }

    @Test
    void getHealthRecommendations_noMetrics() {
        when(healthMapper.selectOne(any())).thenReturn(null);
        List<String> recs = healthService.getHealthRecommendations(1L);
        assertTrue(recs.isEmpty());
    }

    @Test
    void getHealthRecommendations_withIssues() {
        ProjectHealthMetrics metrics = new ProjectHealthMetrics();
        metrics.setScheduleAdherence(BigDecimal.valueOf(50));
        metrics.setBudgetUtilization(BigDecimal.valueOf(95));
        metrics.setRiskCount(8);
        metrics.setTeamVelocity(BigDecimal.valueOf(30));
        metrics.setHealthScore(BigDecimal.valueOf(55));
        when(healthMapper.selectOne(any())).thenReturn(metrics);

        List<String> recs = healthService.getHealthRecommendations(1L);
        assertEquals(4, recs.size());
    }

    @Test
    void getHealthTrend_noHistory() {
        when(healthMapper.selectList(any())).thenReturn(List.of());
        Map<String, Object> trend = healthService.getHealthTrend(1L, 30);
        assertEquals("stable", trend.get("trend"));
    }

    @Test
    void getAllProjectsHealthOverview_empty() {
        when(projectMapper.selectList(any())).thenReturn(List.of());
        Map<String, Object> overview = healthService.getAllProjectsHealthOverview();
        assertEquals(0, overview.get("totalProjects"));
    }
}
