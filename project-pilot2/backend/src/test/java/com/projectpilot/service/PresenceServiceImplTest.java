package com.projectpilot.service;

import com.projectpilot.entity.PresenceSession;
import com.projectpilot.mapper.PresenceSessionMapper;
import com.projectpilot.service.impl.PresenceServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PresenceServiceImplTest {

    @Mock
    private PresenceSessionMapper presenceMapper;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private PresenceServiceImpl presenceService;

    @Test
    void cleanupExpiredSessions_skipsWhenDatabaseUnavailable() {
        when(presenceMapper.selectList(any()))
                .thenThrow(new RuntimeException(new CannotGetJdbcConnectionException(
                        "db unavailable",
                        new SQLException("Access denied for user 'root'@'localhost' (using password: NO)")
                )));

        assertDoesNotThrow(() -> presenceService.cleanupExpiredSessions());

        verify(presenceMapper, never()).deleteById(anyLong());
        verify(messagingTemplate, never()).convertAndSend(anyString(), org.mockito.ArgumentMatchers.<Object>any());
    }

    @Test
    void cleanupExpiredSessions_deletesExpiredSessionsWhenDatabaseAvailable() {
        PresenceSession session = new PresenceSession();
        session.setId(1L);
        session.setSessionId("session-1");
        session.setEntityType("project");
        session.setEntityId(99L);

        when(presenceMapper.selectList(any())).thenReturn(List.of(session));
        when(presenceMapper.selectActiveSessions("project", 99L)).thenReturn(Collections.emptyList());

        assertDoesNotThrow(() -> presenceService.cleanupExpiredSessions());

        verify(presenceMapper).deleteById(1L);
        verify(messagingTemplate).convertAndSend(
                anyString(),
                org.mockito.ArgumentMatchers.<Object>eq(Collections.emptyList())
        );
    }
}
