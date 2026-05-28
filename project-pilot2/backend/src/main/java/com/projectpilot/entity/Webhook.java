package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "webhooks", autoResultMap = true)
public class Webhook {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String description;
    private String entityType;
    private String method;
    private String endPoint;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object headers;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object queryParams;

    private String payloadType;
    private String rawPayloadType;
    private String payload;
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
