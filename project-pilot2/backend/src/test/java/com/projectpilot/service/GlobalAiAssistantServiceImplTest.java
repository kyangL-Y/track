package com.projectpilot.service;

import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ai.AiActionExecutionService;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.service.cache.ReportCacheService;
import com.projectpilot.service.impl.GlobalAiAssistantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GlobalAiAssistantServiceImplTest {

    @Mock private QwenService qwenService;
    @Mock private AiActionExecutionService aiActionExecutionService;
    @Mock private ReportCacheService reportCacheService;
    @Mock private AiConversationMapper conversationMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private ClientMapper clientMapper;
    @Mock private TaskMapper taskMapper;
    @Mock private KbDocumentMapper documentMapper;
    @Mock private RiskMapper riskMapper;
    @Mock private LeadMapper leadMapper;
    @Mock private QuoteMapper quoteMapper;
    @Mock private AdminAccessService adminAccessService;
    @InjectMocks private GlobalAiAssistantServiceImpl aiService;

    @BeforeEach
    void setUp() {
        lenient().when(adminAccessService.hasGlobalAccess(nullable(Long.class))).thenReturn(false);
    }

    private Project mockProject(Long id, String name, String status) {
        Project project = new Project();
        project.setId(id);
        project.setName(name);
        project.setStatus(status);
        project.setCreatorUserId(1L);
        return project;
    }

    private Task mockTask(Long id, String title, String status, LocalDate dueDate) {
        Task task = new Task();
        task.setId(id);
        task.setTitle(title);
        task.setStatus(status);
        task.setDueDate(dueDate);
        task.setAssigneeId(1L);
        return task;
    }

    @Test
    void chat_success() {
        when(conversationMapper.insert(any())).thenReturn(1);
        when(conversationMapper.selectBySession(anyLong(), anyString(), anyInt())).thenReturn(List.of());
        when(qwenService.chatWithTools(anyString(), any())).thenReturn(QwenService.ToolCallResult.text("AI回复"));

        Map<String, Object> result = aiService.chat(1L, "你好", "session1", "");
        assertEquals("AI回复", result.get("response"));
        assertEquals("session1", result.get("sessionId"));
        verify(conversationMapper, times(2)).insert(any()); // user + assistant
    }

    @Test
    void chat_projectOverview_shouldUseDirectQueryForOwnedProjects() {
        when(conversationMapper.insert(any())).thenReturn(1);
        Project ownedProject = mockProject(99L, "我的项目", "进行中");
        ownedProject.setHealthScore(88);
        ownedProject.setEndDate(LocalDate.of(2026, 12, 31));

        when(projectMapper.selectList(any())).thenReturn(List.of(ownedProject));

        Map<String, Object> result = aiService.chat(1L, "请给我当前所有项目的状态总览", "session-overview", "");

        assertEquals("session-overview", result.get("sessionId"));
        assertTrue(result.get("response").toString().contains("项目状态总览"));
        assertTrue(result.get("response").toString().contains("我的项目"));
        verify(qwenService, never()).chatWithTools(anyString(), any());
        verify(conversationMapper, times(2)).insert(any());
        verify(taskMapper, never()).selectList(any());
    }

    @Test
    void chat_projectOverview_shouldReturnEmptyMessageWhenNoOwnedProjects() {
        when(conversationMapper.insert(any())).thenReturn(1);
        when(projectMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> result = aiService.chat(1L, "项目状态总览", "session-fallback", "");

        assertEquals("session-fallback", result.get("sessionId"));
        assertEquals("当前未查询到与你相关的项目。", result.get("response"));
        verify(qwenService, never()).chatWithTools(anyString(), any());
        verify(conversationMapper, times(2)).insert(any());
    }

    @Test
    void chat_meetingTemplate_shouldNotBeMisroutedToTodoList() {
        when(conversationMapper.insert(any())).thenReturn(1);
        when(conversationMapper.selectBySession(anyLong(), anyString(), anyInt())).thenReturn(List.of());
        when(qwenService.chatWithTools(anyString(), any()))
                .thenReturn(QwenService.ToolCallResult.text("会议纪要模板：\n1. 会议背景\n2. 核心决策"));

        Map<String, Object> result = aiService.chat(
                1L,
                "请生成会议纪要模板，包含：会议背景、核心决策、待办清单（负责人+截止日）、风险提示、同步对象。",
                "session-template",
                "");

        assertEquals("session-template", result.get("sessionId"));
        assertTrue(result.get("response").toString().contains("会议纪要模板"));
        verify(taskMapper, never()).selectList(any());
        verify(qwenService, times(1)).chatWithTools(anyString(), any());
    }

    @Test
    void chat_projectOverviewTemplate_shouldNotBeMisroutedToProjectOverview() {
        when(conversationMapper.insert(any())).thenReturn(1);
        when(conversationMapper.selectBySession(anyLong(), anyString(), anyInt())).thenReturn(List.of());
        when(qwenService.chatWithTools(anyString(), any()))
                .thenReturn(QwenService.ToolCallResult.text("项目状态总览模板：\n1. 项目名称 2. 状态"));

        Map<String, Object> result = aiService.chat(
                1L,
                "请生成项目状态总览模板，包含项目名称、负责人、风险等级。",
                "session-project-template",
                "");

        assertEquals("session-project-template", result.get("sessionId"));
        assertTrue(result.get("response").toString().contains("模板"));
        verify(projectMapper, never()).selectList(any());
        verify(qwenService, times(1)).chatWithTools(anyString(), any());
    }

    @Test
    void chat_todoListQuery_shouldStillUseDirectQuery() {
        when(conversationMapper.insert(any())).thenReturn(1);
        Task task = new Task();
        task.setId(1L);
        task.setTitle("修复登录问题");
        task.setStatus("todo");
        task.setPriority("P1");
        task.setProjectId(8L);
        when(taskMapper.selectList(any())).thenReturn(List.of(task));

        Map<String, Object> result = aiService.chat(1L, "列出我的待办任务", "session-todo", "");

        assertEquals("session-todo", result.get("sessionId"));
        assertTrue(result.get("response").toString().contains("待办任务"));
        assertTrue(result.get("response").toString().contains("修复登录问题"));
        verify(qwenService, never()).chatWithTools(anyString(), any());
    }

    @Test
    void executeGlobalCommand_projectSummary() {
        when(reportCacheService.getCachedReport(anyString(), any())).thenReturn(null);
        Project activeProject = mockProject(1L, "项目A", "进行中");
        Project completedProject = mockProject(2L, "项目B", "已完成");
        activeProject.setHealthScore(80);
        completedProject.setHealthScore(90);
        when(projectMapper.selectList(any())).thenReturn(List.of(activeProject, completedProject));

        Object result = aiService.executeGlobalCommand(1L, "project_summary", Map.of());
        assertNotNull(result);
        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) result;
        assertEquals(2L, summary.get("totalProjects"));
        assertEquals(1L, summary.get("activeProjects"));
    }

    @Test
    void executeGlobalCommand_unknown() {
        when(reportCacheService.getCachedReport(anyString(), any())).thenReturn(null);
        Object result = aiService.executeGlobalCommand(1L, "unknown_cmd", Map.of());
        assertTrue(result.toString().contains("未知"));
    }

    @Test
    void answerQuestion_success() {
        when(qwenService.chat(anyString())).thenReturn("答案");
        String answer = aiService.answerQuestion(1L, "什么是项目管理？", Map.of());
        assertEquals("答案", answer);
    }

    @Test
    void analyzeData_project() {
        Project activeProject = mockProject(1L, "项目A", "进行中");
        Project completedProject = mockProject(2L, "项目B", "已完成");
        Project delayedProject = mockProject(3L, "项目C", "延期");
        when(projectMapper.selectList(any())).thenReturn(List.of(activeProject, completedProject, delayedProject));
        when(qwenService.chat(anyString())).thenReturn("洞察");

        Map<String, Object> result = aiService.analyzeData(1L, "project", Map.of());
        assertEquals("project", result.get("dataType"));
        assertEquals(3L, result.get("total"));
        assertEquals(1L, result.get("active"));
        assertEquals(1L, result.get("completed"));
        assertEquals(1L, result.get("delayed"));
        assertEquals("洞察", result.get("insights"));
    }

    @Test
    void analyzeData_task() {
        when(projectMapper.selectList(any())).thenReturn(List.of());
        when(taskMapper.selectList(any())).thenReturn(List.of(
                mockTask(1L, "任务A", "todo", LocalDate.now().minusDays(1)),
                mockTask(2L, "任务B", "done", LocalDate.now().minusDays(2))
        ));
        when(qwenService.chat(anyString())).thenReturn("洞察");

        Map<String, Object> result = aiService.analyzeData(1L, "task", Map.of());
        assertEquals("task", result.get("dataType"));
        assertEquals(2L, result.get("total"));
        assertEquals(1L, result.get("done"));
        assertEquals(1L, result.get("overdue"));
    }

    @Test
    void analyzeData_unknownType() {
        Map<String, Object> result = aiService.analyzeData(1L, "unknown", Map.of());
        assertNotNull(result.get("message"));
    }

    @Test
    void naturalLanguageQuery_projectCount() {
        when(projectMapper.selectList(any())).thenReturn(List.of(
                mockProject(1L, "项目1", "进行中"),
                mockProject(2L, "项目2", "进行中"),
                mockProject(3L, "项目3", "进行中")
        ));
        Map<String, Object> result = aiService.naturalLanguageQuery(1L, "系统有多少个项目？");
        assertTrue(result.get("answer").toString().contains("3"));
    }

    @Test
    void naturalLanguageQuery_overdueTasks() {
        when(projectMapper.selectList(any())).thenReturn(List.of());
        when(taskMapper.selectList(any())).thenReturn(List.of(
                mockTask(1L, "任务1", "todo", LocalDate.now().minusDays(1)),
                mockTask(2L, "任务2", "in_progress", LocalDate.now().minusDays(2)),
                mockTask(3L, "任务3", "todo", LocalDate.now().minusDays(3)),
                mockTask(4L, "任务4", "done", LocalDate.now().minusDays(4))
        ));
        Map<String, Object> result = aiService.naturalLanguageQuery(1L, "有哪些逾期任务？");
        assertTrue(result.get("answer").toString().contains("3"));
    }

    @Test
    void naturalLanguageQuery_unknown() {
        Map<String, Object> result = aiService.naturalLanguageQuery(1L, "随便说点什么");
        assertTrue(result.get("answer").toString().contains("暂时无法理解"));
    }

    @Test
    void getAiCapabilities_notEmpty() {
        List<Map<String, Object>> caps = aiService.getAiCapabilities();
        assertFalse(caps.isEmpty());
        assertTrue(caps.stream().anyMatch(c -> "chat".equals(c.get("id"))));
    }

    @Test
    void getRecommendations_projectOptimization() {
        List<Map<String, Object>> recs = aiService.getRecommendations(1L, "project_optimization");
        assertFalse(recs.isEmpty());
        assertEquals("high", recs.get(0).get("priority"));
    }

    @Test
    void getRecommendations_unknownScenario() {
        List<Map<String, Object>> recs = aiService.getRecommendations(1L, "unknown");
        assertTrue(recs.isEmpty());
    }

    @Test
    void clearConversationHistory() {
        assertDoesNotThrow(() -> aiService.clearConversationHistory(1L, "session1"));
        verify(conversationMapper).delete(any());
    }

    @Test
    void generateReport_unknownType() {
        when(reportCacheService.getCachedReport(anyString(), any())).thenReturn(null);
        Map<String, Object> report = aiService.generateReport(1L, "unknown_type", Map.of());
        assertNotNull(report.get("error"));
    }
}
