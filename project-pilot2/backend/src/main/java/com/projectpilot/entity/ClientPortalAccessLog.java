package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("client_portal_access_logs")
public class ClientPortalAccessLog {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("token_id")
    private Long tokenId;

    @TableField("client_id")
    private Long clientId;

    @TableField("action")
    private String action;

    @TableField("entity_type")
    private String entityType;

    @TableField("entity_id")
    private Long entityId;

    @TableField("ip_address")
    private String ipAddress;

    @TableField("user_agent")
    private String userAgent;

    @TableField(value = "accessed_at", fill = FieldFill.INSERT)
    private LocalDateTime accessedAt;
}