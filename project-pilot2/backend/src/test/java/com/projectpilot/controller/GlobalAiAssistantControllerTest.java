package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.dto.AiChatRequest;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.GlobalAiAssistantService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.AiActionExecutionService;
import com.projectpilot.vo.AiExecutionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalAiAssistantControllerTest {

    @Mock
    private GlobalAiAssistantService aiAssistantService;

    @Mock
    private AiActionExecutionService aiActionExecutionService;

    @InjectMocks
    private GlobalAiAssistantController controller;

    private CustomUserDetails currentUser;

    @BeforeEach
    void setUp() {
        currentUser = new CustomUserDetails(
                "alice",
                "pwd",
                1L,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void confirmAction_shouldRejectMissingPendingAction() {
        Result<Map<String, Object>> result = controller.confirmAction(Map.of(), currentUser);

        assertEquals(400, result.getCode());
        assertEquals("缺少 pendingAction 参数", result.getMessage());
        verify(aiActionExecutionService, never()).executeConfirmed(any(), any(), any());
    }

    @Test
    void confirmAction_shouldRejectBlankAction() {
        Result<Map<String, Object>> result = controller.confirmAction(
                Map.of("pendingAction", Map.of("action", "   ")),
                currentUser
        );

        assertEquals(400, result.getCode());
        assertEquals("缺少 action 参数", result.getMessage());
        verify(aiActionExecutionService, never()).executeConfirmed(any(), any(), any());
    }

    @Test
    void confirmAction_shouldUseEmptySessionIdWhenMissing() {
        AiExecutionResult executionResult = AiExecutionResult.executed("ok", "task", 99L, List.of());
        when(aiActionExecutionService.executeConfirmed(eq("create_task"), any(AiActionContext.class), eq(Map.of("title", "demo"))))
                .thenReturn(executionResult);

        Result<Map<String, Object>> result = controller.confirmAction(
                Map.of("pendingAction", Map.of("action", "create_task", "args", Map.of("title", "demo"))),
                currentUser
        );

        ArgumentCaptor<AiActionContext> ctxCaptor = ArgumentCaptor.forClass(AiActionContext.class);
        verify(aiActionExecutionService).executeConfirmed(eq("create_task"), ctxCaptor.capture(), eq(Map.of("title", "demo")));
        assertEquals(200, result.getCode());
        assertEquals("EXECUTED", result.getData().get("status"));
        assertEquals("", ctxCaptor.getValue().getSessionId());
        assertEquals(1L, ctxCaptor.getValue().getUserId());
    }

    @Test
    void chat_shouldGenerateSessionIdWhenMissing() {
        AiChatRequest request = new AiChatRequest();
        request.setMessage("帮我总结项目进展");
        request.setContext("dashboard");

        when(aiAssistantService.chat(eq(1L), eq("帮我总结项目进展"), any(String.class), eq("dashboard")))
                .thenReturn(Map.of("response", "summary"));

        Result<Map<String, Object>> result = controller.chat(request, currentUser);

        ArgumentCaptor<String> sessionCaptor = ArgumentCaptor.forClass(String.class);
        verify(aiAssistantService).chat(eq(1L), eq("帮我总结项目进展"), sessionCaptor.capture(), eq("dashboard"));
        assertEquals(200, result.getCode());
        assertEquals("summary", result.getData().get("response"));
        assertDoesNotThrow(() -> UUID.fromString(sessionCaptor.getValue()));
    }

    @Test
    void getRecommendations_shouldRejectMismatchedUserId() {
        Result<List<Map<String, Object>>> result = controller.getRecommendations(2L, "project_optimization", currentUser);

        assertEquals(403, result.getCode());
        assertEquals("无权访问其他用户数据", result.getMessage());
        verify(aiAssistantService, never()).getRecommendations(any(), any());
    }

    @Test
    void getConversationHistory_shouldAllowCurrentUserOnly() {
        when(aiAssistantService.getConversationHistory(1L, "s-1", 20))
                .thenReturn(List.of(Map.of("role", "assistant", "content", "ok")));

        Result<List<Map<String, Object>>> result = controller.getConversationHistory(1L, "s-1", 20, currentUser);

        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertTrue(result.getData().size() == 1);
        verify(aiAssistantService).getConversationHistory(1L, "s-1", 20);
    }
}
