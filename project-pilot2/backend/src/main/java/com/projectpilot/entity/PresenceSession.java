package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("presence_sessions")
public class PresenceSession {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("session_id")
    private String sessionId; // WebSocket会话ID

    @TableField("entity_type")
    private String entityType; // document/table

    @TableField("entity_id")
    private Long entityId;

    @TableField(value = "cursor_position", typeHandler = JacksonTypeHandler.class)
    private Object cursorPosition;

    @TableField(value = "selection", typeHandler = JacksonTypeHandler.class)
    private Object selection;

    @TableField(value = "last_seen", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime lastSeen;
}